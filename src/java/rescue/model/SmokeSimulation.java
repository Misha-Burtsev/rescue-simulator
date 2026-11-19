package rescue.model;

import java.util.*;
import java.util.stream.Collectors;

public final class SmokeSimulation {
    private final List<Map<Integer, Integer>> states;
    private final Map<Integer, Integer> blockedAt;

    public SmokeSimulation(List<Map<Integer, Integer>> states, Map<Integer, Integer> blockedAt) {
        this.states = states.stream().map(Map::copyOf).collect(Collectors.toUnmodifiableList());
        this.blockedAt = Map.copyOf(blockedAt);
    }
    public List<Map<Integer, Integer>> getStates() { return states; }
    public Map<Integer, Integer> getBlockedAt() { return blockedAt; }
}
