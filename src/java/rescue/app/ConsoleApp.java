package rescue.app;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;
import org.postgresql.ds.PGSimpleDataSource;
import rescue.model.*;
import rescue.rules.*;
import rescue.io.PostgresStore;

public final class ConsoleApp {
    private final PostgresStore store;
    private final Scanner input;
    private final List<SafetyRule> rules = List.of(new SmokeRule(), new AirRule());

    public ConsoleApp(PostgresStore store, Scanner input) { this.store = store; this.input = input; }
    public static void main(String[] args) {
        try (Scanner input = new Scanner(System.in)) {
            PGSimpleDataSource dataSource = new PGSimpleDataSource();
            dataSource.setURL(environment("RESCUE_DB_URL"));
            dataSource.setUser(environment("RESCUE_DB_USER"));
            dataSource.setPassword(environment("RESCUE_DB_PASSWORD"));
            new ConsoleApp(new PostgresStore(dataSource), input).run();
        } catch (NoSuchElementException e) {
            System.out.println("Ввод закончился, работа завершена.");
        } catch (SQLException e) {
            System.err.println("Ошибка работы с PostgreSQL: " + e.getMessage());
            System.exit(1);
        } catch (IllegalArgumentException | ArithmeticException e) {
            System.err.println("Ошибка: " + e.getMessage());
            System.exit(1);
        }
    }
    private static String environment(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Задайте переменную " + name + ".");
        return value;
    }
    public void run() throws SQLException {
        while (true) {
            System.out.println("\n=== Тренажёр подготовки спасателей ===");
            System.out.println("  1 – помещения объекта\n  2 – расчёт задымления по сценарию\n  3 – объявить учебную задачу (эталонный маршрут)\n  4 – зачесть прогон обучаемого\n  5 – журнал прогонов\n  0 – выход");
            int choice = askInt("Выбор: ", Set.of(0, 1, 2, 3, 4, 5));
            if (choice == 0) { System.out.println("Завершение работы."); return; }
            if (choice >= 2 && choice <= 4 && store.getScenarios().isEmpty()) {
                System.out.println("Сценариев нет.");
                continue;
            }
            if (choice == 4 && store.getTrainees().isEmpty()) {
                System.out.println("Обучаемых нет.");
                continue;
            }
            switch (choice) {
                case 1: showRooms(); break;
                case 2: showSmoke(); break;
                case 3: showRoute(); break;
                case 4: registerRun(); break;
                case 5: showRuns(); break;
                default: throw new IllegalStateException();
            }
        }
    }
    private String askLine(String prompt) { System.out.print(prompt); return input.nextLine().strip(); }
    private int askInt(String prompt, Set<Integer> allowed) {
        while (true) {
            String raw = askLine(prompt);
            try {
                if (raw.matches("[0-9]+")) {
                    int value = Integer.parseInt(raw);
                    if (allowed.contains(value)) return value;
                }
            } catch (NumberFormatException ignored) { }
            System.out.println("  Нужно ввести одно из значений: " + allowed.stream().sorted()
                    .map(String::valueOf).collect(Collectors.joining(", ")));
        }
    }
    private Scenario chooseScenario() {
        System.out.println("\nСценарии:");
        for (Scenario s : store.getScenarios()) System.out.printf("  %d. %s%n", s.getId(), s.getName());
        Set<Integer> ids = store.getScenarios().stream().map(Scenario::getId).collect(Collectors.toSet());
        return store.getScenario(askInt("Номер сценария: ", ids));
    }
    private void showRooms() {
        System.out.println("\nПомещения объекта:");
        for (Room room : store.getGraph().getRooms()) System.out.printf("  %2d. %-24s этаж %d%s%n",
                room.getId(), room.getName(), room.getFloor(), room.getEntrance() ? " (вход)" : "");
        System.out.println("Проходов между помещениями: " + store.getPassageCount());
    }
    private void showSmoke() {
        Scenario scenario = chooseScenario();
        SmokeSimulation smoke = scenario.simulateSmoke(store.getGraph());
        System.out.printf("%nОчаг: помещение %d, шаг моделирования %d c, горизонт %d c%n",
                scenario.getFireRoom().getId(), scenario.getSmokeStepS(), scenario.getAirReserveS());
        for (Room room : store.getGraph().getRooms()) {
            Integer time = smoke.getBlockedAt().get(room.getId());
            if (time == null) System.out.printf("  %-24s не блокируется%n", room.getName());
            else System.out.printf("  %-24s блокируется на %4d c%n", room.getName(), time);
        }
        int last = smoke.getStates().size() - 1;
        int blocked = smoke.getStates().get(last).values().stream().mapToInt(Integer::intValue).sum();
        System.out.printf("  шагов моделирования: %d, задымлено к концу: %d из %d%n",
                last + 1, blocked, store.getGraph().getRooms().size());
    }
    private void showRoute() {
        Scenario scenario = chooseScenario();
        SmokeSimulation smoke = scenario.simulateSmoke(store.getGraph());
        RoutePlan plan = scenario.planReferenceRoute(store.getGraph(), smoke.getBlockedAt());
        if (plan == null) { System.out.println("\nДопустимого маршрута нет: помещение пострадавшего недостижимо при текущем запасе воздуха и скорости задымления."); return; }
        System.out.println("\nУчебная задача: " + scenario.getName());
        System.out.println("Эталонный маршрут: " + plan.getRoomIds().stream()
                .map(id -> store.getGraph().getRoom(id).getName()).collect(Collectors.joining(" -> ")));
        System.out.printf("Эталонное время: %d c, запас воздуха: %d c%n", plan.getTimeS(), scenario.getAirReserveS());
    }
    public List<Integer> parseRunRoute(String text, int start, int target) {
        List<Integer> route = new ArrayList<>();
        String[] tokens = text.isBlank() ? new String[0] : text.strip().split("\\s+");
        if (tokens.length < 2) throw new IllegalArgumentException("Маршрут должен содержать хотя бы два помещения.");
        for (String token : tokens) {
            try {
                if (!token.matches("[0-9]+")) throw new NumberFormatException();
                int id = Integer.parseInt(token);
                if (store.getGraph().getRoom(id) == null) throw new NumberFormatException();
                route.add(id);
            } catch (NumberFormatException e) { throw new IllegalArgumentException("Маршрут содержит неверный номер помещения: " + token + "."); }
        }
        if (route.get(0) != start) throw new IllegalArgumentException("Маршрут должен начинаться во входном помещении.");
        if (route.get(route.size() - 1) != target) throw new IllegalArgumentException("Маршрут должен заканчиваться в помещении пострадавшего.");
        return route;
    }
    private void registerRun() throws SQLException {
        Scenario scenario = chooseScenario();
        SmokeSimulation smoke = scenario.simulateSmoke(store.getGraph());
        RoutePlan plan = scenario.planReferenceRoute(store.getGraph(), smoke.getBlockedAt());
        if (plan == null) { System.out.println("\nПо этому сценарию нет допустимого эталонного маршрута, зачесть прогон нельзя."); return; }
        System.out.println("\nОбучаемые:");
        for (Trainee t : store.getTrainees()) System.out.printf("  %d. %s%n", t.getId(), t.getName());
        Set<Integer> ids = store.getTrainees().stream().map(Trainee::getId).collect(Collectors.toSet());
        Trainee trainee = store.getTrainee(askInt("Номер обучаемого: ", ids));
        System.out.println("Введите маршрут звена – номера помещений через пробел,");
        System.out.println("начиная с входного (эталон: " + plan.getRoomIds().stream().map(String::valueOf).collect(Collectors.joining(" ")) + ").");
        List<Integer> route;
        try { route = parseRunRoute(askLine("Маршрут: "), plan.getRoomIds().get(0), scenario.getVictimRoom().getId()); }
        catch (IllegalArgumentException e) { System.out.println("  " + e.getMessage() + " Прогон не сохранён."); return; }
        Run run = new Run(0, trainee, scenario, LocalDate.now(), 0, 0, List.of());
        run.trackRoute(store.getGraph(), smoke.getBlockedAt(), route, rules);
        run.gradeRun(plan.getTimeS());
        System.out.printf("%nЗатраченное время: %d c (эталон %d c)%n", run.getSpentTimeS(), plan.getTimeS());
        System.out.println("Остаток воздуха: " + run.getAirLeftS() + " c");
        if (run.getViolations().isEmpty()) System.out.println("Ошибок нет.");
        else {
            System.out.println("Ошибки:");
            for (RunViolation v : run.getViolations()) System.out.printf("  - шаг %d: %s%n", v.getStepNumber(), v.getDescription());
        }
        System.out.println("Оценка: " + run.getMark());
        int runId = store.saveRunResult(run);
        System.out.println("Результат внесён в учебную документацию, номер прогона " + runId + ".");
    }
    private void showRuns() throws SQLException {
        List<Run> runs = store.getRuns();
        if (runs.isEmpty()) { System.out.println("\nЖурнал пуст."); return; }
        System.out.printf("%n%-4s %-20s %-36s %-12s %-8s %s%n", "№", "Обучаемый", "Сценарий", "Дата", "Время", "Оценка");
        for (Run run : runs) {
            System.out.printf("%-4d %-20s %-36s %-12s %-8d %d%n", run.getId(), run.getTrainee().getName(),
                    run.getScenario().getName(), run.getDate(), run.getSpentTimeS(), run.getMark());
            for (RunViolation v : run.getViolations()) System.out.printf("  шаг %d: %s%n", v.getStepNumber(), v.getDescription());
        }
    }
}
