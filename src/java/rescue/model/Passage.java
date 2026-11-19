package rescue.model;


public final class Passage {
    private final int id;
    private final Room first;
    private final Room second;
    private final int travelTimeS;

    public Passage(int id, Room first, Room second, int travelTimeS) {
        this.id = id;
        this.first = first;
        this.second = second;
        this.travelTimeS = travelTimeS;
    }

    public int getId() { return id; }

    public Room getFirst() { return first; }

    public Room getSecond() { return second; }

    public int getTravelTimeS() { return travelTimeS; }
}
