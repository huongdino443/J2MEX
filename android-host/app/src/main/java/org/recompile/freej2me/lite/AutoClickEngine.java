package org.recompile.freej2me.lite;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Schedules key presses and canvas taps. Free of Android types so it can be smoke tested. */
final class AutoClickEngine {
    static final long MAX_TIME_MS = 600_000L;
    static final long MIN_INTERVAL_MS = 50L;
    static final long MIN_HOLD_MS = 50L;

    static final class Action {
        boolean point;
        int keyCode;
        /** Position as a fraction of the logical game canvas. */
        float x, y;
        long delayMs;
        long intervalMs = 500L;
        long holdMs = 80L;

        static Action key(int code) {
            Action action = new Action();
            action.keyCode = code;
            return action;
        }

        static Action point(float x, float y) {
            Action action = new Action();
            action.point = true;
            action.x = x;
            action.y = y;
            return action;
        }

        Action sanitize() {
            x = Math.max(0f, Math.min(1f, x));
            y = Math.max(0f, Math.min(1f, y));
            delayMs = Math.max(0L, Math.min(MAX_TIME_MS, delayMs));
            intervalMs = Math.max(MIN_INTERVAL_MS, Math.min(MAX_TIME_MS, intervalMs));
            holdMs = Math.max(MIN_HOLD_MS, Math.min(intervalMs, holdMs));
            return this;
        }
    }

    interface Host {
        long now();
        void schedule(Runnable task, long atMillis);
        void unschedule(Runnable task);
        /** False means the game cannot take this input right now; that press is skipped. */
        boolean press(Action action);
        void release(Action action);
    }

    private static final class State {
        final Action action;
        long nextPressAt;
        long releaseAt = -1L;
        boolean queued;
        State(Action action) { this.action = action; }
    }

    private final Host host;
    private final List<State> states = new ArrayList<>();
    private final ArrayDeque<State> pointerQueue = new ArrayDeque<>();
    private State pointerOwner;
    private boolean running;
    private final Runnable tick = this::tick;

    AutoClickEngine(Host host) { this.host = host; }

    synchronized boolean isRunning() { return running; }

    synchronized void start(List<Action> actions) {
        stop();
        if (actions.isEmpty()) return;
        long now = host.now();
        for (Action action : actions) {
            State state = new State(action);
            state.nextPressAt = now + action.delayMs;
            states.add(state);
        }
        running = true;
        // Schedule even an immediate first press on the dedicated timing thread.
        host.schedule(tick, now);
    }

    synchronized void stop() {
        running = false;
        host.unschedule(tick);
        for (State state : states) release(state);
        states.clear();
        pointerQueue.clear();
        pointerOwner = null;
    }

    /** The player touched the canvas: give the single MIDP pointer back immediately. */
    synchronized void releasePointer() {
        if (pointerOwner != null) release(pointerOwner);
        for (State state : pointerQueue) state.queued = false;
        pointerQueue.clear();
    }

    private void release(State state) {
        if (state.releaseAt < 0) return;
        state.releaseAt = -1L;
        if (pointerOwner == state) pointerOwner = null;
        host.release(state.action);
    }

    private void press(State state, long now) {
        if (!host.press(state.action)) return;
        state.releaseAt = now + state.action.holdMs;
        if (state.action.point) pointerOwner = state;
    }

    private synchronized void tick() {
        if (!running) return;
        host.unschedule(tick);
        long now = host.now();
        for (State state : states)
            if (state.releaseAt >= 0 && state.releaseAt <= now) release(state);
        // Taps that waited for the single pointer go first, in the order they became due.
        while (pointerOwner == null && !pointerQueue.isEmpty()) {
            State waiting = pointerQueue.removeFirst();
            waiting.queued = false;
            press(waiting, now);
        }
        for (State state : states) {
            if (state.nextPressAt > now) continue;
            long missed = (now - state.nextPressAt) / state.action.intervalMs;
            state.nextPressAt += (missed + 1) * state.action.intervalMs;
            if (state.releaseAt >= 0 || state.queued) continue;
            if (state.action.point && pointerOwner != null) {
                state.queued = true;
                pointerQueue.addLast(state);
            } else {
                press(state, now);
            }
        }
        long next = Long.MAX_VALUE;
        for (State state : states) {
            next = Math.min(next, state.nextPressAt);
            if (state.releaseAt >= 0) next = Math.min(next, state.releaseAt);
        }
        host.schedule(tick, next);
    }
}
