package rescue.rules;

import java.util.Map;

public abstract class ThresholdRule implements SafetyRule {
    private final String description;

    protected ThresholdRule(String description) { this.description = description; }
    @Override
    public final String check(int roomId, int elapsedS, int airReserveS, Map<Integer, Integer> blockedAt) {
        Integer limit = limit(roomId, airReserveS, blockedAt);
        return limit != null && exceeded(elapsedS, limit) ? description : null;
    }
    protected abstract Integer limit(int roomId, int airReserveS, Map<Integer, Integer> blockedAt);
    protected abstract boolean exceeded(int elapsedS, int limit);
}
