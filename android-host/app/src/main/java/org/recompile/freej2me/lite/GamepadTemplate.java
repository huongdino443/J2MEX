package org.recompile.freej2me.lite;

import java.util.ArrayList;
import java.util.List;

final class GamepadTemplate {
    static final String COORDINATE_MODE_FULLSCREEN = "screen-aspect-v7-complete-cells";
    static final int JOYSTICK_CODE = -1000;
    static final int DIAGONAL_UP_LEFT_CODE = -1001;
    static final int DIAGONAL_UP_RIGHT_CODE = -1002;
    static final int DIAGONAL_DOWN_LEFT_CODE = -1003;
    static final int DIAGONAL_DOWN_RIGHT_CODE = -1004;

    static final class Key {
        String label;
        int code;
        int size;
        float x;
        float y;
        boolean visible = true;

        Key(String label, int code, float x, float y, int size) {
            this.label = label;
            this.code = code;
            this.x = x;
            this.y = y;
            this.size = size;
        }

        int width() {
            return code == JOYSTICK_CODE ? 3 : (size == 0 ? 1 : 2);
        }

        int height() {
            return code == JOYSTICK_CODE ? 3 : (size == 2 ? 2 : 1);
        }

        Key copy() {
            Key result = new Key(label, code, x, y, size);
            result.visible = visible;
            return result;
        }
    }

    static final class Layout {
        int columns = 6;
        int rows = 6;
        int screenWidth;
        int screenHeight;
        float cellSizeRatio;
        float gridOriginXRatio;
        float gridOriginYRatio;
        final List<Key> keys = new ArrayList<>();

        Layout copy() {
            Layout result = new Layout();
            result.columns = columns;
            result.rows = rows;
            result.screenWidth = screenWidth;
            result.screenHeight = screenHeight;
            result.cellSizeRatio = cellSizeRatio;
            result.gridOriginXRatio = gridOriginXRatio;
            result.gridOriginYRatio = gridOriginYRatio;
            for (Key key : keys) result.keys.add(key.copy());
            return result;
        }
    }

    String id;
    String name;
    String coordinateMode = "screen-aspect-v5";
    int builtinIndex = -1;
    Layout portrait = new Layout();
    Layout landscape = new Layout();

    boolean isCustom() {
        return builtinIndex < 0;
    }

    Layout layout(boolean isLandscape) {
        return isLandscape ? landscape : portrait;
    }

    GamepadTemplate copy() {
        GamepadTemplate result = new GamepadTemplate();
        result.id = id;
        result.name = name;
        result.coordinateMode = coordinateMode;
        result.builtinIndex = builtinIndex;
        result.portrait = portrait.copy();
        result.landscape = landscape.copy();
        return result;
    }
}
