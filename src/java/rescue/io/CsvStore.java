package rescue.io;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import rescue.model.*;

public final class CsvStore {
    private final Path directory;
    private final Map<Integer, TrainingObject> objects = new LinkedHashMap<>();
    private final Map<Integer, Room> rooms = new LinkedHashMap<>();
    private final List<Passage> passages = new ArrayList<>();
    private final Map<Integer, StudyGroup> groups = new LinkedHashMap<>();
    private final Map<Integer, Trainee> trainees = new LinkedHashMap<>();
    private final Map<Integer, Scenario> scenarios = new LinkedHashMap<>();
    private final Map<Integer, Run> runs = new LinkedHashMap<>();
    private final TrainingGraph graph;

    public CsvStore(Path directory) throws IOException {
        this.directory = directory;
        for (Map<String, String> r : readTable("objects.csv")) {
            int id = number(r, "object_id");
            put(objects, id, new TrainingObject(id, r.get("name"), r.get("address"), number(r, "floors")));
        }
        for (Map<String, String> r : readTable("rooms.csv")) {
            int id = number(r, "room_id");
            put(rooms, id, new Room(id, require(objects, number(r, "object_id")), r.get("name"),
                    number(r, "floor"), number(r, "is_entrance") == 1));
        }
        for (Map<String, String> r : readTable("passages.csv")) {
            passages.add(new Passage(number(r, "passage_id"), require(rooms, number(r, "room_id_1")),
                    require(rooms, number(r, "room_id_2")), number(r, "travel_time_s")));
        }
        for (Map<String, String> r : readTable("groups.csv")) {
            int id = number(r, "group_id");
            put(groups, id, new StudyGroup(id, r.get("code"), number(r, "course")));
        }
        for (Map<String, String> r : readTable("trainees.csv")) {
            int id = number(r, "trainee_id");
            put(trainees, id, new Trainee(id, require(groups, number(r, "group_id")), r.get("name"),
                    LocalDate.parse(r.get("admission_date"))));
        }
        for (Map<String, String> r : readTable("scenarios.csv")) {
            int id = number(r, "scenario_id");
            put(scenarios, id, new Scenario(id, r.get("name"), require(rooms, number(r, "victim_room_id")),
                    require(rooms, number(r, "fire_room_id")), number(r, "smoke_step_s"), number(r, "air_reserve_s")));
        }
        Map<Integer, List<RunViolation>> errors = new HashMap<>();
        for (Map<String, String> r : readTable("run_violations.csv")) {
            int runId = number(r, "run_id");
            errors.computeIfAbsent(runId, k -> new ArrayList<>()).add(new RunViolation(number(r, "violation_id"),
                    runId, number(r, "step_number"), r.get("description")));
        }
        for (Map<String, String> r : readTable("runs.csv")) {
            int id = number(r, "run_id");
            put(runs, id, new Run(id, require(trainees, number(r, "trainee_id")), require(scenarios, number(r, "scenario_id")),
                    LocalDate.parse(r.get("run_date")), number(r, "spent_time_s"), number(r, "mark"),
                    errors.getOrDefault(id, List.of())));
        }
        for (int runId : errors.keySet()) require(runs, runId);
        graph = new TrainingGraph(new ArrayList<>(rooms.values()), passages);
    }
    public TrainingGraph getGraph() { return graph; }
    public Collection<Scenario> getScenarios() { return Collections.unmodifiableCollection(scenarios.values()); }
    public Collection<Trainee> getTrainees() { return Collections.unmodifiableCollection(trainees.values()); }
    public Collection<Run> getRuns() { return Collections.unmodifiableCollection(runs.values()); }
    public int getPassageCount() { return passages.size(); }
    public Scenario getScenario(int id) { return require(scenarios, id); }
    public Trainee getTrainee(int id) { return require(trainees, id); }
    public int nextRunId() { return runs.keySet().stream().mapToInt(Integer::intValue).max().orElse(0) + 1; }

    public void saveRunResult(Run run) throws IOException {
        if (runs.containsKey(run.getId())) throw new IllegalArgumentException("Прогон уже записан.");
        int nextViolationId = runs.values().stream().flatMap(r -> r.getViolations().stream())
                .mapToInt(RunViolation::getId).max().orElse(0) + 1;
        List<RunViolation> saved = new ArrayList<>();
        StringBuilder errors = new StringBuilder();
        for (RunViolation v : run.getViolations()) {
            RunViolation copy = new RunViolation(nextViolationId++, run.getId(), v.getStepNumber(), v.getDescription());
            saved.add(copy);
            errors.append(csvLine(List.of(copy.getId(), copy.getRunId(), copy.getStepNumber(), copy.getDescription())));
        }
        appendRecords("runs.csv", csvLine(List.of(run.getId(), run.getTrainee().getId(),
                run.getScenario().getId(), run.getDate(), run.getSpentTimeS(), run.getMark())));
        if (errors.length() > 0) appendRecords("run_violations.csv", errors.toString());
        runs.put(run.getId(), new Run(run.getId(), run.getTrainee(), run.getScenario(), run.getDate(),
                run.getSpentTimeS(), run.getMark(), saved));
    }
    private void appendRecords(String name, String records) throws IOException {
        Path path = directory.resolve(name);
        try (var file = Files.newByteChannel(path)) {
            long length = file.size();
            if (length > 0) {
                ByteBuffer last = ByteBuffer.allocate(1);
                file.position(length - 1);
                if (file.read(last) == 1 && last.get(0) != '\n' && last.get(0) != '\r') {
                    records = "\n" + records;
                }
            }
        }
        Files.writeString(path, records, StandardCharsets.UTF_8, StandardOpenOption.APPEND);
    }
    private int number(Map<String, String> row, String key) { return Integer.parseInt(row.get(key)); }
    private <T> T require(Map<Integer, T> values, int id) {
        T value = values.get(id);
        if (value == null) throw new IllegalArgumentException("Не найдена связанная запись: " + id);
        return value;
    }
    private <T> void put(Map<Integer, T> values, int id, T value) {
        if (values.putIfAbsent(id, value) != null) throw new IllegalArgumentException("Повторный идентификатор: " + id);
    }
    private String csvLine(List<?> values) {
        List<String> escaped = new ArrayList<>();
        for (Object value : values) escaped.add("\"" + value.toString().replace("\"", "\"\"") + "\"");
        return String.join(",", escaped) + "\n";
    }
    private List<Map<String, String>> readTable(String name) throws IOException {
        String source = Files.readString(directory.resolve(name), StandardCharsets.UTF_8);
        List<List<String>> records = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '"') {
                if (quoted && i + 1 < source.length() && source.charAt(i + 1) == '"') { field.append('"'); i++; }
                else quoted = !quoted;
            } else if (c == ',' && !quoted) { row.add(field.toString()); field.setLength(0); }
            else if ((c == '\n' || c == '\r') && !quoted) {
                if (c == '\r' && i + 1 < source.length() && source.charAt(i + 1) == '\n') i++;
                row.add(field.toString()); field.setLength(0);
                if (row.size() > 1 || !row.get(0).isEmpty()) records.add(row);
                row = new ArrayList<>();
            } else field.append(c);
        }
        if (quoted) throw new IllegalArgumentException("Незакрытая кавычка в " + name);
        if (field.length() > 0 || !row.isEmpty()) { row.add(field.toString()); records.add(row); }
        if (records.isEmpty()) throw new IllegalArgumentException("Нет заголовка CSV: " + name);
        List<String> headers = records.get(0);
        List<Map<String, String>> result = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            if (records.get(i).size() != headers.size()) throw new IllegalArgumentException("Неверное число столбцов: " + name);
            Map<String, String> values = new LinkedHashMap<>();
            for (int j = 0; j < headers.size(); j++) values.put(headers.get(j), records.get(i).get(j));
            result.add(values);
        }
        return result;
    }
}
