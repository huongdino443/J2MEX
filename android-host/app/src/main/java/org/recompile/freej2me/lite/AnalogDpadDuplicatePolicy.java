package org.recompile.freej2me.lite;

final class AnalogDpadDuplicatePolicy {
    static final long RELEASE_GRACE_MS = 300L;

    private AnalogDpadDuplicatePolicy() { }

    static boolean shouldSuppress(
            int dpadTarget,
            int analogTarget,
            int movementTarget,
            int keypadTarget,
            boolean analogActive,
            long analogReleasedAtMs,
            long eventTimeMs) {
        boolean standardMapping = analogTarget == movementTarget
                && dpadTarget == keypadTarget;
        boolean reversedMapping = analogTarget == keypadTarget
                && dpadTarget == movementTarget;
        if (!standardMapping && !reversedMapping) return false;
        if (analogActive) return true;
        if (analogReleasedAtMs == Long.MIN_VALUE || eventTimeMs < analogReleasedAtMs)
            return false;
        return eventTimeMs - analogReleasedAtMs <= RELEASE_GRACE_MS;
    }
}
