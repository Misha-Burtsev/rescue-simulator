package rescue.model;

import java.time.LocalDate;
import java.util.*;
import rescue.rules.SafetyRule;

public final class Run {
    private final int id;
    private final Trainee trainee;
    private final Scenario scenario;
    private final LocalDate date;
    private int spentTimeS;
    private int mark;
    private final List<RunViolation> violations = new ArrayList<>();

    public Run(int id, Trainee trainee, Scenario scenario, LocalDate date, int spentTimeS, int mark,
               List<RunViolation> violations) {
        this.id = id; this.trainee = trainee; this.scenario = scenario; this.date = date;
        this.spentTimeS = spentTimeS; this.mark = mark; this.violations.addAll(violations);
    }
    public int getId() { return id; }
    public Trainee getTrainee() { return trainee; }
    public Scenario getScenario() { return scenario; }
    public LocalDate getDate() { return date; }
    public int getSpentTimeS() { return spentTimeS; }
    public int getMark() { return mark; }
    public List<RunViolation> getViolations() { return Collections.unmodifiableList(violations); }
    public int getAirLeftS() { return Math.max(0, scenario.getAirReserveS() - spentTimeS); }

    public void trackRunStep(TrainingGraph graph, Map<Integer, Integer> blockedAt,
                             int current, int next, int stepNumber, List<SafetyRule> rules) {
        Integer time = graph.travelTime(current, next);
        if (time == null) {
            violations.add(new RunViolation(0, id, stepNumber, "переход между помещениями, не соединёнными проходом"));
            return;
        }
        spentTimeS = Math.addExact(spentTimeS, time);
        for (SafetyRule rule : rules) {
            String error = rule.check(next, spentTimeS, scenario.getAirReserveS(), blockedAt);
            if (error != null) violations.add(new RunViolation(0, id, stepNumber, error));
        }
    }
    public void trackRoute(TrainingGraph graph, Map<Integer, Integer> blockedAt,
                           List<Integer> route, List<SafetyRule> rules) {
        spentTimeS = 0; violations.clear();
        for (int i = 0; i < route.size() - 1; i++) {
            trackRunStep(graph, blockedAt, route.get(i), route.get(i + 1), i + 1, rules);
        }
    }
    public void gradeRun(int referenceTimeS) {
        if (referenceTimeS <= 0) throw new IllegalArgumentException("Эталонное время должно быть положительным.");
        if (!violations.isEmpty() || spentTimeS > scenario.getAirReserveS()) { mark = 2; return; }
        double ratio = (double) spentTimeS / referenceTimeS;
        mark = ratio <= 1.2 ? 5 : ratio <= 1.5 ? 4 : ratio <= 2.0 ? 3 : 2;
    }
}
