package rescue.model;


public final class RunViolation {
    private final int id;
    private final int runId;
    private final int stepNumber;
    private final String description;

    public RunViolation(int id, int runId, int stepNumber, String description) {
        this.id = id;
        this.runId = runId;
        this.stepNumber = stepNumber;
        this.description = description;
    }

    public int getId() { return id; }

    public int getRunId() { return runId; }

    public int getStepNumber() { return stepNumber; }

    public String getDescription() { return description; }
}
