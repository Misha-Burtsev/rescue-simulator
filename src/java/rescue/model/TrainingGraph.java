package rescue.model;

import java.util.*;

public final class TrainingGraph {
    private final Map<Integer, Room> rooms = new LinkedHashMap<>();
    private final Map<Integer, List<Passage>> adjacency = new LinkedHashMap<>();

    public TrainingGraph(List<Room> rooms, List<Passage> passages) {
        for (Room room : rooms) {
            this.rooms.put(room.getId(), room);
            adjacency.put(room.getId(), new ArrayList<>());
        }
        for (Passage passage : passages) {
            if (passage.getTravelTimeS() <= 0) throw new IllegalArgumentException("Время прохода должно быть положительным.");
            adjacency.get(passage.getFirst().getId()).add(passage);
            adjacency.get(passage.getSecond().getId()).add(passage);
        }
    }

    public Collection<Room> getRooms() { return Collections.unmodifiableCollection(rooms.values()); }
    public Room getRoom(int id) { return rooms.get(id); }
    public List<Passage> getPassages(int roomId) { return Collections.unmodifiableList(adjacency.get(roomId)); }
    public int neighbour(Passage passage, int roomId) {
        return passage.getFirst().getId() == roomId ? passage.getSecond().getId() : passage.getFirst().getId();
    }
    public int entranceId(TrainingObject object) {
        return rooms.values().stream().filter(r -> r.getObject() == object && r.getEntrance())
                .mapToInt(Room::getId).findFirst().orElseThrow(() -> new IllegalArgumentException("Вход не задан."));
    }
    public Integer travelTime(int from, int to) {
        Integer shortest = null;
        for (Passage passage : adjacency.get(from)) {
            int time = passage.getTravelTimeS();
            if (neighbour(passage, from) == to && (shortest == null || time < shortest)) {
                shortest = time;
            }
        }
        return shortest;
    }
}
