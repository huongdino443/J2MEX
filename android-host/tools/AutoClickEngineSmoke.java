package org.recompile.freej2me.lite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class AutoClickEngineSmoke {
    private static final class FakeHost implements AutoClickEngine.Host {
        long now;
        long taskAt;
        Runnable task;
        boolean accept = true;
        final List<String> events = new ArrayList<>();

        @Override public long now() { return now; }
        @Override public void schedule(Runnable value, long at) { task = value; taskAt = at; }
        @Override public void unschedule(Runnable value) { task = null; }
        @Override public boolean press(AutoClickEngine.Action action) {
            if (accept) events.add(now + " down " + name(action));
            return accept;
        }
        @Override public void release(AutoClickEngine.Action action) {
            events.add(now + " up " + name(action));
        }
        private String name(AutoClickEngine.Action action) {
            return action.point ? "p" + Math.round(action.x * 10) : "k" + action.keyCode;
        }
        void runUntil(long end) {
            while (task != null && taskAt <= end) {
                now = taskAt;
                Runnable next = task;
                task = null;
                next.run();
            }
            now = end;
        }
    }

    private static AutoClickEngine.Action timed(AutoClickEngine.Action action,
            long delay, long interval, long hold) {
        action.delayMs = delay;
        action.intervalMs = interval;
        action.holdMs = hold;
        return action.sanitize();
    }

    private static void check(String label, List<String> actual, String... expected) {
        if (!actual.equals(Arrays.asList(expected)))
            throw new AssertionError(label + ": " + actual);
    }

    public static void main(String[] args) {
        FakeHost host = new FakeHost();
        AutoClickEngine engine = new AutoClickEngine(host);
        engine.start(Arrays.asList(
                timed(AutoClickEngine.Action.key(5), 0, 500, 100),
                timed(AutoClickEngine.Action.key(6), 300, 500, 50)));
        host.runUntil(600);
        check("independent delays", host.events, "0 down k5", "100 up k5", "300 down k6",
                "350 up k6", "500 down k5", "600 up k5");

        engine.stop();
        host.events.clear();
        host.now = 1000;
        engine.start(Arrays.asList(
                timed(AutoClickEngine.Action.point(0.1f, 0f), 0, 500, 80),
                timed(AutoClickEngine.Action.point(0.2f, 0f), 0, 500, 80)));
        host.runUntil(1200);
        check("single pointer is serialised", host.events, "1000 down p1", "1080 up p1",
                "1080 down p2", "1160 up p2");

        engine.stop();
        host.events.clear();
        host.now = 2000;
        engine.start(Arrays.asList(timed(AutoClickEngine.Action.key(1), 0, 100, 80)));
        host.runUntil(2050);
        engine.stop();
        host.runUntil(3000);
        check("stop releases held key", host.events, "2000 down k1", "2050 up k1");

        host.events.clear();
        host.accept = false;
        engine.start(Arrays.asList(timed(AutoClickEngine.Action.key(1), 0, 100, 20)));
        host.runUntil(3550);
        host.accept = true;
        host.runUntil(3620);
        engine.stop();
        check("blocked presses are not replayed", host.events, "3600 down k1", "3620 up k1");

        host.events.clear();
        engine.start(Arrays.asList(timed(AutoClickEngine.Action.point(0.3f, 0f), 0, 500, 200)));
        host.runUntil(host.now);
        engine.releasePointer();
        engine.stop();
        check("player touch takes pointer once", host.events, "3620 down p3", "3620 up p3");

        AutoClickEngine.Action clamped = timed(AutoClickEngine.Action.key(1), -5, 10, 9999);
        if (clamped.delayMs != 0 || clamped.intervalMs != 50 || clamped.holdMs != 50)
            throw new AssertionError("clamping");
        AutoClickEngine.Action requested = timed(AutoClickEngine.Action.key(1), 0, 50, 50);
        if (requested.intervalMs != 50 || requested.holdMs != 50)
            throw new AssertionError("minimum effective timings were changed");

        host.events.clear();
        host.now = 4000;
        engine.start(Arrays.asList(
                timed(AutoClickEngine.Action.key(2), 0, 10, 1)));
        host.runUntil(4150);
        check("sub-50 ms timings become 50 ms", host.events,
                "4000 down k2", "4050 up k2", "4050 down k2", "4100 up k2",
                "4100 down k2", "4150 up k2", "4150 down k2");
        engine.stop();
        System.out.println("AutoClickEngine smoke OK");
    }
}
