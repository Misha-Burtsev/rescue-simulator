package rescue.model;


public final class TrainingObject {
    private final int id;
    private final String name;
    private final String address;
    private final int floors;

    public TrainingObject(int id, String name, String address, int floors) {
        this.id = id;
        this.name = name;
        this.address = address;
        this.floors = floors;
    }

    public int getId() { return id; }

    public String getName() { return name; }

    public String getAddress() { return address; }

    public int getFloors() { return floors; }
}
