package rescue.model;

import java.util.*;

public final class Scenario {
    private final int id;
    private final String name;
    private final Room victimRoom;
    private final Room fireRoom;
    private final int smokeStepS;
    private final int airReserveS;

    public Scenario(int id, String name, Room victimRoom, Room fireRoom, int smokeStepS, int airReserveS) {
        if (smokeStepS <= 0 || airReserveS <= 0) throw new IllegalArgumentException("Неверные параметры сценария.");
        if (victimRoom.getObject() != fireRoom.getObject()) throw new IllegalArgumentException("Помещения сценария относятся к разным объектам.");
        this.id = id; this.name = name; this.victimRoom = victimRoom; this.fireRoom = fireRoom;
        this.smokeStepS = smokeStepS; this.airReserveS = airReserveS;
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public Room getVictimRoom() { return victimRoom; }
    public Room getFireRoom() { return fireRoom; }
    public int getSmokeStepS() { return smokeStepS; }
    public int getAirReserveS() { return airReserveS; }

    public SmokeSimulation simulateSmoke(TrainingGraph graph) {
        Map<Integer, Integer> state = new LinkedHashMap<>();
        for (Room room : graph.getRooms()) state.put(room.getId(), 0);
        state.put(fireRoom.getId(), 1);
        Map<Integer, Integer> blockedAt = new HashMap<>();
        blockedAt.put(fireRoom.getId(), 0);
        List<Map<Integer, Integer>> states = new ArrayList<>();
        states.add(new HashMap<>(state));
        int steps = airReserveS / smokeStepS + 1;
        for (int step = 1; step < steps; step++) {
            Map<Integer, Integer> next = new HashMap<>(state);
            for (Room room : graph.getRooms()) {
                if (state.get(room.getId()) == 1) {
                    for (Passage passage : graph.getPassages(room.getId())) {
                        int neighbour = graph.neighbour(passage, room.getId());
                        if (next.get(neighbour) == 0) {
                            next.put(neighbour, 1);
                            blockedAt.put(neighbour, step * smokeStepS);
                        }
                    }
                }
            }
            state = next;
            states.add(new HashMap<>(state));
        }
        return new SmokeSimulation(states, blockedAt);
    }

    public RoutePlan planReferenceRoute(TrainingGraph graph, Map<Integer, Integer> blockedAt) {
        int start = graph.entranceId(victimRoom.getObject());
        if (blockedAt.containsKey(start) && blockedAt.get(start) <= 0) return null;
        int target = victimRoom.getId();
        Map<Integer, Integer> bestTime = new HashMap<>();
        Map<Integer, Integer> previous = new HashMap<>();
        Set<Integer> visited = new HashSet<>();
        PriorityQueue<Map.Entry<Integer, Integer>> queue = new PriorityQueue<>(
                Comparator.<Map.Entry<Integer, Integer>>comparingInt(Map.Entry::getValue)
                        .thenComparingInt(Map.Entry::getKey));
        bestTime.put(start, 0);
        queue.add(Map.entry(start, 0));
        while (!queue.isEmpty()) {
            Map.Entry<Integer, Integer> current = queue.remove();
            int room = current.getKey();
            if (!visited.add(room)) continue;
            if (room == target) break;
            for (Passage passage : graph.getPassages(room)) {
                int neighbour = graph.neighbour(passage, room);
                long next = (long) current.getValue() + passage.getTravelTimeS();
                if (next > airReserveS) continue;
                if (blockedAt.containsKey(neighbour) && next >= blockedAt.get(neighbour)) continue;
                if (!bestTime.containsKey(neighbour) || next < bestTime.get(neighbour)) {
                    bestTime.put(neighbour, (int) next);
                    previous.put(neighbour, room);
                    queue.add(Map.entry(neighbour, (int) next));
                }
            }
        }
        if (!bestTime.containsKey(target)) return null;
        List<Integer> route = new ArrayList<>();
        for (int room = target; room != start; room = previous.get(room)) route.add(room);
        route.add(start);
        Collections.reverse(route);
        return new RoutePlan(route, bestTime.get(target));
    }
}
