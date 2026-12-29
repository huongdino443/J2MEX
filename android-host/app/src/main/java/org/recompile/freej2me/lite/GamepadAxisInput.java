/*
 * Adapted from J2ME Loader's KeyMapper.
 *
 * Copyright 2018 Nikita Shakarun
 * Copyright 2021 Yury Kharchenko
 * Copyright 2023 Cansor
 *
 * Licensed under the Apache License, Version 2.0.
 */
package org.recompile.freej2me.lite;

import android.content.Context;
import android.view.InputDevice;
import android.view.MotionEvent;

final class GamepadAxisInput {
    static final int RIGHT_STICK_UP = -101;
    static final int RIGHT_STICK_DOWN = -102;
    static final int RIGHT_STICK_LEFT = -103;
    static final int RIGHT_STICK_RIGHT = -104;
    static final int LEFT_TRIGGER = -105;
    static final int RIGHT_TRIGGER = -106;
    static final int LEFT_STICK_UP = -107;
    static final int LEFT_STICK_DOWN = -108;
    static final int LEFT_STICK_LEFT = -109;
    static final int LEFT_STICK_RIGHT = -110;

    private static final int[] AXIS_CODES = {
            RIGHT_STICK_UP, RIGHT_STICK_DOWN, RIGHT_STICK_LEFT, RIGHT_STICK_RIGHT,
            LEFT_TRIGGER, RIGHT_TRIGGER,
            LEFT_STICK_UP, LEFT_STICK_DOWN, LEFT_STICK_LEFT, LEFT_STICK_RIGHT
    };
    private static final float STICK_THRESHOLD = 0.5f;
    private static final float TRIGGER_THRESHOLD = 0.5f;

    private GamepadAxisInput() { }

    static boolean isGamepadEvent(MotionEvent event) {
        return event != null && event.isFromSource(InputDevice.SOURCE_JOYSTICK);
    }

    static int captureKeyCode(MotionEvent event) {
        int mask = activeMask(event);
        if (mask == 0) return 0;
        int bit = Integer.lowestOneBit(mask);
        return AXIS_CODES[Integer.numberOfTrailingZeros(bit)];
    }

    static int[] activeKeyCodes(MotionEvent event) {
        int mask = activeMask(event);
        int count = Integer.bitCount(mask);
        int[] active = new int[count];
        int index = 0;
        for (int bit = 1, code = 0; code < AXIS_CODES.length; bit <<= 1, code++) {
            if ((mask & bit) != 0) active[index++] = AXIS_CODES[code];
        }
        return active;
    }

    static String keyLabel(Context context, int keyCode) {
        switch (keyCode) {
            case RIGHT_STICK_UP:
                return AppLocalization.text(context, "Cần phải ↑");
            case RIGHT_STICK_DOWN:
                return AppLocalization.text(context, "Cần phải ↓");
            case RIGHT_STICK_LEFT:
                return AppLocalization.text(context, "Cần phải ←");
            case RIGHT_STICK_RIGHT:
                return AppLocalization.text(context, "Cần phải →");
            case LEFT_TRIGGER:
                return AppLocalization.text(context, "Cò trái");
            case RIGHT_TRIGGER:
                return AppLocalization.text(context, "Cò phải");
            case LEFT_STICK_UP:
                return AppLocalization.text(context, "Cần trái ↑");
            case LEFT_STICK_DOWN:
                return AppLocalization.text(context, "Cần trái ↓");
            case LEFT_STICK_LEFT:
                return AppLocalization.text(context, "Cần trái ←");
            case LEFT_STICK_RIGHT:
                return AppLocalization.text(context, "Cần trái →");
            default: return null;
        }
    }

    static boolean isAxisKeyCode(int keyCode) {
        for (int axisCode : AXIS_CODES) if (axisCode == keyCode) return true;
        return false;
    }

    private static int activeMask(MotionEvent event) {
        if (!isGamepadEvent(event) || event.getActionMasked() != MotionEvent.ACTION_MOVE)
            return 0;
        return triggerMask(event) | rightStickMask(event) | leftStickMask(event);
    }

    private static int rightStickMask(MotionEvent event) {
        InputDevice device = event.getDevice();
        int source = event.getSource();
        int axisX = MotionEvent.AXIS_RX;
        int axisY = MotionEvent.AXIS_RY;
        if (device != null && !hasMotionRange(device, source, axisX)) {
            axisX = MotionEvent.AXIS_Z;
            axisY = MotionEvent.AXIS_RZ;
        }
        return directionMask(event.getAxisValue(axisX), event.getAxisValue(axisY),
                1, 2, 4, 8);
    }

    private static int leftStickMask(MotionEvent event) {
        return directionMask(event.getAxisValue(MotionEvent.AXIS_X),
                event.getAxisValue(MotionEvent.AXIS_Y), 64, 128, 256, 512);
    }

    private static int triggerMask(MotionEvent event) {
        int mask = 0;
        if (isTriggerPressed(event, MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_BRAKE))
            mask |= 16;
        if (isTriggerPressed(event, MotionEvent.AXIS_RTRIGGER, MotionEvent.AXIS_GAS))
            mask |= 32;
        return mask;
    }

    private static boolean isTriggerPressed(
            MotionEvent event, int primaryAxis, int fallbackAxis) {
        int axis = hasMotionRange(event, primaryAxis) ? primaryAxis : fallbackAxis;
        return hasMotionRange(event, axis)
                && event.getAxisValue(axis) >= TRIGGER_THRESHOLD;
    }

    private static int directionMask(
            float x, float y, int up, int down, int left, int right) {
        int mask = 0;
        if (y <= -STICK_THRESHOLD) mask |= up;
        else if (y >= STICK_THRESHOLD) mask |= down;
        if (x <= -STICK_THRESHOLD) mask |= left;
        else if (x >= STICK_THRESHOLD) mask |= right;
        return mask;
    }

    private static boolean hasMotionRange(MotionEvent event, int axis) {
        InputDevice device = event.getDevice();
        return device != null && hasMotionRange(device, event.getSource(), axis);
    }

    private static boolean hasMotionRange(InputDevice device, int source, int axis) {
        InputDevice.MotionRange range = device.getMotionRange(axis, source);
        if (range == null) range = device.getMotionRange(axis);
        return range != null && range.getMax() > range.getMin();
    }
}
