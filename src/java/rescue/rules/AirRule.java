package rescue.rules;

import java.util.Map;

public final class AirRule extends ThresholdRule {
    public AirRule() { super("превышен запас воздуха"); }
    @Override
    protected Integer limit(int roomId, int airReserveS, Map<Integer, Integer> blockedAt) { return airReserveS; }
    @Override
    protected boolean exceeded(int elapsedS, int limit) { return elapsedS > limit; }
}
