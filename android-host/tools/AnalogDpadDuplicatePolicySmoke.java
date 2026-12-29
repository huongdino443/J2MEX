package org.recompile.freej2me.lite;

public final class AnalogDpadDuplicatePolicySmoke {
    private static final int MOVE_LEFT = -3;
    private static final int NUMBER_4 = '4';

    public static void main(String[] args) {
        check("standard mapping while active", true,
                shouldSuppress(NUMBER_4, MOVE_LEFT, true, -1, 0));
        check("standard mapping at 263 ms after release", true,
                shouldSuppress(NUMBER_4, MOVE_LEFT, false, 1_000, 1_263));
        check("standard mapping at 300 ms after release", true,
                shouldSuppress(NUMBER_4, MOVE_LEFT, false, 1_000, 1_300));
        check("standard mapping outside grace", false,
                shouldSuppress(NUMBER_4, MOVE_LEFT, false, 1_000, 1_301));

        check("reversed mapping while active", true,
                shouldSuppress(MOVE_LEFT, NUMBER_4, true, -1, 0));
        check("reversed mapping at 263 ms after release", true,
                shouldSuppress(MOVE_LEFT, NUMBER_4, false, 1_000, 1_263));
        check("reversed mapping outside grace", false,
                shouldSuppress(MOVE_LEFT, NUMBER_4, false, 1_000, 1_301));

        check("different direction is not suppressed", false,
                shouldSuppress(NUMBER_4, -4, true, -1, 0));
        check("non-conflicting mapping is not suppressed", false,
                shouldSuppress(MOVE_LEFT, MOVE_LEFT, true, -1, 0));
        check("no release timestamp is not suppressed", false,
                shouldSuppress(NUMBER_4, MOVE_LEFT, false, Long.MIN_VALUE, 1_000));
        check("event before release is not suppressed", false,
                shouldSuppress(NUMBER_4, MOVE_LEFT, false, 1_000, 999));

        System.out.println("PASS: bidirectional analog/D-pad duplicate policy");
    }

    private static boolean shouldSuppress(
            int dpadTarget, int analogTarget, boolean active,
            long releasedAtMs, long eventTimeMs) {
        return AnalogDpadDuplicatePolicy.shouldSuppress(
                dpadTarget, analogTarget, MOVE_LEFT, NUMBER_4,
                active, releasedAtMs, eventTimeMs);
    }

    private static void check(String name, boolean expected, boolean actual) {
        if (expected != actual) {
            throw new AssertionError(name + ": expected " + expected + ", got " + actual);
        }
    }
}
