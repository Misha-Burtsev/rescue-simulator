package rescue.rules;

import java.util.Map;

public interface SafetyRule {
    String check(int roomId, int elapsedS, int airReserveS, Map<Integer, Integer> blockedAt);
}
