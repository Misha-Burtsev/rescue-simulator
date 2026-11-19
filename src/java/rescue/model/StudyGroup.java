package rescue.model;


public final class StudyGroup {
    private final int id;
    private final String code;
    private final int course;

    public StudyGroup(int id, String code, int course) {
        this.id = id;
        this.code = code;
        this.course = course;
    }

    public int getId() { return id; }

    public String getCode() { return code; }

    public int getCourse() { return course; }
}
