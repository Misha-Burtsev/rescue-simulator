package rescue.model;

import java.util.List;

public final class RoutePlan {
    private final List<Integer> roomIds;
    private final int timeS;

    public RoutePlan(List<Integer> roomIds, int timeS) {
        this.roomIds = List.copyOf(roomIds);
        this.timeS = timeS;
    }

    public List<Integer> getRoomIds() { return roomIds; }

    public int getTimeS() { return timeS; }
}
