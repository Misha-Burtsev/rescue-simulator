import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import rescue.model.*;
import rescue.rules.*;
import rescue.io.CsvStore;

public final class RegressionTest {
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
    }
    public static void main(String[] args) throws Exception {
        Path source = Path.of("data");
        Path copy = Files.createTempDirectory("rescue-test-");
        try {
            try (var files = Files.list(source)) {
                for (Path file : files.toList()) Files.copy(file, copy.resolve(file.getFileName()));
            }
            CsvStore store = new CsvStore(copy);
            Scenario scenario = store.getScenario(1);
            SmokeSimulation smoke = scenario.simulateSmoke(store.getGraph());
            RoutePlan route = scenario.planReferenceRoute(store.getGraph(), smoke.getBlockedAt());
            check(route.getRoomIds().equals(List.of(1, 2, 5, 6, 8, 9)) && route.getTimeS() == 98, "reference route");
            Run run = new Run(store.nextRunId(), store.getTrainee(1), scenario, LocalDate.of(2026, 11, 19), 0, 0, List.of());
            List<SafetyRule> rules = List.of(new SmokeRule(), new AirRule());
            run.trackRoute(store.getGraph(), smoke.getBlockedAt(), List.of(1, 2, 4, 5, 6, 8, 9), rules);
            run.gradeRun(98);
            check(run.getSpentTimeS() == 145 && run.getMark() == 4 && run.getAirLeftS() == 155, "normal run");
            check(run.getViolations().isEmpty(), "no violations");
            store.saveRunResult(run);
            Run bad = new Run(store.nextRunId(), store.getTrainee(1), scenario, LocalDate.of(2026, 11, 19), 0, 0, List.of());
            bad.trackRoute(store.getGraph(), smoke.getBlockedAt(), List.of(1, 3, 9), rules);
            bad.gradeRun(98);
            check(bad.getMark() == 2 && bad.getViolations().size() == 2, "disconnected transitions");
            store.saveRunResult(bad);
            CsvStore reloaded = new CsvStore(copy);
            Run restored = reloaded.getRuns().stream().filter(r -> r.getId() == bad.getId()).findFirst().orElseThrow();
            check(restored.getViolations().size() == 2 && restored.getViolations().get(0).getStepNumber() == 1, "violation persistence");
            check(restored.getViolations().get(0).getId() != restored.getViolations().get(1).getId(), "violation IDs");
            check(!Files.readString(copy.resolve("runs.csv")).contains("air_left_s"), "no derived column");
            check(new SmokeRule().check(2, 5, 10, Map.of(2, 5)) != null, "smoke exact boundary");
            check(new SmokeRule().check(2, 4, 10, Map.of(2, 5)) == null, "smoke before boundary");
            check(new AirRule().check(2, 10, 10, Map.of()) == null, "air exact boundary");
            check(new AirRule().check(2, 11, 10, Map.of()) != null, "air exhausted");
            TrainingObject object = new TrainingObject(1, "test", "", 1);
            Room start = new Room(1, object, "entry", 1, true);
            Room victim = new Room(2, object, "target", 1, false);
            Room fire = new Room(3, object, "fire", 1, false);
            TrainingGraph graph = new TrainingGraph(List.of(start, victim, fire), List.of(new Passage(1, start, victim, 5)));
            Scenario boundary = new Scenario(1, "test", victim, fire, 4, 9);
            check(boundary.planReferenceRoute(graph, Map.of(2, 5)) == null, "blocked route");
            check(boundary.planReferenceRoute(graph, Map.of(2, 6)).getTimeS() == 5, "allowed route");
            Scenario noAir = new Scenario(2, "test", victim, fire, 4, 4);
            check(noAir.planReferenceRoute(graph, Map.of()) == null, "insufficient air");
            Scenario isolated = new Scenario(3, "test", fire, victim, 4, 9);
            check(isolated.planReferenceRoute(graph, Map.of()) == null, "isolated target");
            SmokeSimulation states = new Scenario(4, "test", victim, start, 4, 9).simulateSmoke(graph);
            check(states.getStates().size() == 3 && states.getBlockedAt().get(2) == 4, "integer smoke steps");
            check(states.getStates().get(0).get(2) == 0 && states.getStates().get(1).get(2) == 1, "independent snapshots");
            check(smoke.getStates().size() == 7, "scenario smoke horizon");
            System.out.println("OK: route, grading, safety boundaries, persistence, smoke snapshots");
        } finally {
            try (var files = Files.list(copy)) {
                for (Path file : files.toList()) Files.delete(file);
            }
            Files.delete(copy);
        }
    }
}
