package rescue.rules;

import java.util.Map;

public final class SmokeRule extends ThresholdRule {
    public SmokeRule() { super("вход в помещение, заблокированное задымлением"); }
    @Override
    protected Integer limit(int roomId, int airReserveS, Map<Integer, Integer> blockedAt) { return blockedAt.get(roomId); }
    @Override
    protected boolean exceeded(int elapsedS, int limit) { return elapsedS >= limit; }
}
