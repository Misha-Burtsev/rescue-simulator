package rescue.model;


public final class Room {
    private final int id;
    private final TrainingObject object;
    private final String name;
    private final int floor;
    private final boolean entrance;

    public Room(int id, TrainingObject object, String name, int floor, boolean entrance) {
        this.id = id;
        this.object = object;
        this.name = name;
        this.floor = floor;
        this.entrance = entrance;
    }

    public int getId() { return id; }

    public TrainingObject getObject() { return object; }

    public String getName() { return name; }

    public int getFloor() { return floor; }

    public boolean getEntrance() { return entrance; }
}
