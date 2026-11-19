package rescue.model;

import java.time.LocalDate;

public final class Trainee {
    private final int id;
    private final StudyGroup group;
    private final String name;
    private final LocalDate admissionDate;

    public Trainee(int id, StudyGroup group, String name, LocalDate admissionDate) {
        this.id = id;
        this.group = group;
        this.name = name;
        this.admissionDate = admissionDate;
    }

    public int getId() { return id; }

    public StudyGroup getGroup() { return group; }

    public String getName() { return name; }

    public LocalDate getAdmissionDate() { return admissionDate; }
}
