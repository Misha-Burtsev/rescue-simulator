package rescue.io;

import java.sql.*;
import java.time.LocalDate;
import java.util.*;
import javax.sql.DataSource;
import rescue.model.*;

public final class PostgresStore {
    private final DataSource dataSource;
    private final Map<Integer, Scenario> scenarios = new LinkedHashMap<>();
    private final Map<Integer, Trainee> trainees = new LinkedHashMap<>();
    private final TrainingGraph graph;
    private final int passageCount;

    public PostgresStore(DataSource dataSource) throws SQLException {
        this.dataSource = dataSource;
        Map<Integer, TrainingObject> objects = new HashMap<>();
        Map<Integer, Room> rooms = new LinkedHashMap<>();
        Map<Integer, StudyGroup> groups = new HashMap<>();
        List<Passage> passages = new ArrayList<>();

        try (Connection connection = dataSource.getConnection()) {
            connection.setReadOnly(true);
            connection.setTransactionIsolation(Connection.TRANSACTION_REPEATABLE_READ);
            connection.setAutoCommit(false);
            read(connection, "SELECT object_id, name, address, floors FROM objects", row -> {
                int id = row.getInt("object_id");
                objects.put(id, new TrainingObject(id, row.getString("name"), row.getString("address"), row.getInt("floors")));
            });
            read(connection, "SELECT room_id, object_id, name, floor, is_entrance FROM rooms ORDER BY room_id", row -> {
                int id = row.getInt("room_id");
                rooms.put(id, new Room(id, objects.get(row.getInt("object_id")), row.getString("name"),
                        row.getInt("floor"), row.getBoolean("is_entrance")));
            });
            read(connection, "SELECT passage_id, room_id_1, room_id_2, travel_time_s FROM passages ORDER BY passage_id",
                    row -> passages.add(new Passage(row.getInt("passage_id"), rooms.get(row.getInt("room_id_1")),
                            rooms.get(row.getInt("room_id_2")), row.getInt("travel_time_s"))));
            read(connection, "SELECT group_id, code, course FROM groups", row -> {
                int id = row.getInt("group_id");
                groups.put(id, new StudyGroup(id, row.getString("code"), row.getInt("course")));
            });
            read(connection, "SELECT trainee_id, group_id, name, admission_date FROM trainees ORDER BY trainee_id", row -> {
                int id = row.getInt("trainee_id");
                trainees.put(id, new Trainee(id, groups.get(row.getInt("group_id")), row.getString("name"),
                        row.getObject("admission_date", LocalDate.class)));
            });
            read(connection, """
                    SELECT scenario_id, name, victim_room_id, fire_room_id, smoke_step_s, air_reserve_s
                    FROM scenarios ORDER BY scenario_id
                    """, row -> {
                int id = row.getInt("scenario_id");
                scenarios.put(id, new Scenario(id, row.getString("name"), rooms.get(row.getInt("victim_room_id")),
                        rooms.get(row.getInt("fire_room_id")), row.getInt("smoke_step_s"), row.getInt("air_reserve_s")));
            });
            connection.commit();
        }
        graph = new TrainingGraph(new ArrayList<>(rooms.values()), passages);
        passageCount = passages.size();
    }

    public TrainingGraph getGraph() { return graph; }
    public int getPassageCount() { return passageCount; }
    public Collection<Scenario> getScenarios() { return Collections.unmodifiableCollection(scenarios.values()); }
    public Collection<Trainee> getTrainees() { return Collections.unmodifiableCollection(trainees.values()); }
    public Scenario getScenario(int id) { return scenarios.get(id); }
    public Trainee getTrainee(int id) { return trainees.get(id); }

    public int saveRunResult(Run run) throws SQLException {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                int id = insertRun(connection, run);
                try (PreparedStatement statement = connection.prepareStatement("""
                        INSERT INTO run_violations (run_id, step_number, description) VALUES (?, ?, ?)
                        """)) {
                    for (RunViolation violation : run.getViolations()) {
                        statement.setInt(1, id);
                        statement.setInt(2, violation.getStepNumber());
                        statement.setString(3, violation.getDescription());
                        statement.addBatch();
                    }
                    statement.executeBatch();
                }
                connection.commit();
                return id;
            } catch (SQLException | RuntimeException error) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackError) {
                    error.addSuppressed(rollbackError);
                }
                throw error;
            }
        }
    }

    private int insertRun(Connection connection, Run run) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                INSERT INTO runs (trainee_id, scenario_id, run_date, spent_time_s, mark)
                VALUES (?, ?, ?, ?, ?) RETURNING run_id
                """)) {
            statement.setInt(1, run.getTrainee().getId());
            statement.setInt(2, run.getScenario().getId());
            statement.setObject(3, run.getDate());
            statement.setInt(4, run.getSpentTimeS());
            statement.setInt(5, run.getMark());
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) throw new SQLException("База не вернула номер прогона.");
                return row.getInt("run_id");
            }
        }
    }

    public List<Run> getRuns() throws SQLException {
        List<Run> runs = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                SELECT r.run_id, r.trainee_id, r.scenario_id, r.run_date, r.spent_time_s, r.mark,
                       v.violation_id, v.step_number, v.description
                FROM runs r LEFT JOIN run_violations v ON v.run_id = r.run_id
                ORDER BY r.run_id, v.step_number, v.violation_id
                """); ResultSet row = statement.executeQuery()) {
            boolean hasRow = row.next();
            while (hasRow) {
                int id = row.getInt("run_id");
                Trainee trainee = trainees.get(row.getInt("trainee_id"));
                Scenario scenario = scenarios.get(row.getInt("scenario_id"));
                if (trainee == null || scenario == null) {
                    throw new SQLException("Справочники изменились. Перезапустите программу.");
                }
                LocalDate date = row.getObject("run_date", LocalDate.class);
                int time = row.getInt("spent_time_s");
                int mark = row.getInt("mark");
                List<RunViolation> violations = new ArrayList<>();
                do {
                    Integer violationId = row.getObject("violation_id", Integer.class);
                    if (violationId != null) {
                        violations.add(new RunViolation(violationId, id, row.getInt("step_number"), row.getString("description")));
                    }
                    hasRow = row.next();
                } while (hasRow && row.getInt("run_id") == id);
                runs.add(new Run(id, trainee, scenario, date, time, mark, violations));
            }
        }
        return runs;
    }

    private void read(Connection connection, String sql, RowAction action) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql); ResultSet row = statement.executeQuery()) {
            while (row.next()) action.accept(row);
        }
    }

    @FunctionalInterface
    private interface RowAction {
        void accept(ResultSet row) throws SQLException;
    }
}
