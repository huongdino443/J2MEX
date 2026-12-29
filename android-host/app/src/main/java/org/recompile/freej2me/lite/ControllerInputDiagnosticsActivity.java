package org.recompile.freej2me.lite;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Temporary, on-device input probe for controller and handheld key events. */
public final class ControllerInputDiagnosticsActivity extends LocalizedActivity
        implements InputManager.InputDeviceListener {
    private static final int BACKGROUND = Color.rgb(10, 17, 26);
    private static final int SURFACE = Color.rgb(23, 36, 52);
    private static final int TEXT = Color.rgb(235, 241, 248);
    private static final int MUTED = Color.rgb(164, 176, 192);
    private static final int ACCENT = Color.rgb(185, 195, 255);
    private static final int MAX_EVENTS = 45;
    private static final int REQUEST_SAVE_LOG = 7124;
    private static final int[] COMMON_AXES = {
            MotionEvent.AXIS_X, MotionEvent.AXIS_Y,
            MotionEvent.AXIS_Z, MotionEvent.AXIS_RZ,
            MotionEvent.AXIS_RX, MotionEvent.AXIS_RY,
            MotionEvent.AXIS_HAT_X, MotionEvent.AXIS_HAT_Y,
            MotionEvent.AXIS_LTRIGGER, MotionEvent.AXIS_RTRIGGER,
            MotionEvent.AXIS_BRAKE, MotionEvent.AXIS_GAS
    };

    private final ArrayDeque<String> events = new ArrayDeque<>();
    private final StringBuilder lastMotionValues = new StringBuilder();
    private InputManager inputManager;
    private TextView devicesText;
    private TextView eventsText;
    private ScrollView pageScroll;
    private long lastMotionLogTime;
    private long eventCounter;
    private String lastMotionSignature = "";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        Window window = getWindow();
        window.setStatusBarColor(BACKGROUND);
        window.setNavigationBarColor(BACKGROUND);
        window.getDecorView().setSystemUiVisibility(0);

        inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
        buildContent();
        refreshDevices();
        appendEvent(getString("Sẵn sàng. Thử D-pad trước, sau đó nghiêng cần analog.",
                "Ready. Test the D-pad first, then move the analog sticks."));
    }

    @Override protected void onResume() {
        super.onResume();
        if (inputManager != null)
            inputManager.registerInputDeviceListener(this, null);
        refreshDevices();
    }

    @Override protected void onPause() {
        if (inputManager != null)
            inputManager.unregisterInputDeviceListener(this);
        super.onPause();
    }

    private void buildContent() {
        pageScroll = new ScrollView(this);
        pageScroll.setFillViewport(true);
        pageScroll.setClipToPadding(false);
        pageScroll.setBackgroundColor(BACKGROUND);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(12));
        root.setBackgroundColor(BACKGROUND);

        TextView title = new TextView(this);
        title.setText(getString("Chẩn đoán tay cầm", "Controller diagnostics"));
        title.setTextColor(TEXT);
        title.setTextSize(22);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        root.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView instructions = new TextView(this);
        instructions.setText(getString(
                "Nhấn từng hướng trên D-pad, rồi nghiêng cần trái và phải. "
                        + "Chụp màn hình hoặc chia sẻ log.",
                "Press each D-pad direction, then move the left and right sticks. "
                        + "Take a screenshot or share the log."));
        instructions.setTextColor(MUTED);
        instructions.setTextSize(14);
        instructions.setPadding(0, dp(7), 0, dp(12));
        root.addView(instructions, new LinearLayout.LayoutParams(-1, -2));

        TextView devicesLabel = sectionLabel(
                getString("Thiết bị và trục được nhận", "Detected devices and axes"));
        root.addView(devicesLabel, new LinearLayout.LayoutParams(-1, -2));
        devicesText = new TextView(this);
        devicesText.setTextColor(TEXT);
        devicesText.setTextSize(12);
        devicesText.setTypeface(Typeface.MONOSPACE);
        devicesText.setPadding(dp(12), dp(10), dp(12), dp(10));
        devicesText.setBackground(roundRect(SURFACE, dp(12)));
        LinearLayout.LayoutParams devicesParams =
                new LinearLayout.LayoutParams(-1, -2);
        devicesParams.bottomMargin = dp(12);
        root.addView(devicesText, devicesParams);

        LinearLayout eventHeading = new LinearLayout(this);
        eventHeading.setGravity(Gravity.CENTER_VERTICAL);
        TextView eventLabel = sectionLabel(
                getString("Sự kiện trực tiếp", "Live events"));
        eventHeading.addView(eventLabel,
                new LinearLayout.LayoutParams(0, -2, 1f));
        Button clearButton = actionButton(getString("Xóa", "Clear"));
        clearButton.setOnClickListener(view -> clearEvents());
        eventHeading.addView(clearButton, new LinearLayout.LayoutParams(-2, dp(40)));
        Button saveButton = actionButton(getString("Lưu", "Save"));
        saveButton.setOnClickListener(view -> saveEvents());
        LinearLayout.LayoutParams saveParams =
                new LinearLayout.LayoutParams(-2, dp(40));
        saveParams.leftMargin = dp(8);
        eventHeading.addView(saveButton, saveParams);
        Button shareButton = actionButton(getString("Chia sẻ", "Share"));
        shareButton.setOnClickListener(view -> shareEvents());
        LinearLayout.LayoutParams shareParams =
                new LinearLayout.LayoutParams(-2, dp(40));
        shareParams.leftMargin = dp(8);
        eventHeading.addView(shareButton, shareParams);
        root.addView(eventHeading, new LinearLayout.LayoutParams(-1, -2));

        eventsText = new TextView(this);
        eventsText.setTextColor(TEXT);
        eventsText.setTextSize(12);
        eventsText.setTypeface(Typeface.MONOSPACE);
        eventsText.setTextIsSelectable(true);
        eventsText.setPadding(dp(12), dp(10), dp(12), dp(10));
        eventsText.setBackground(roundRect(SURFACE, dp(12)));
        LinearLayout.LayoutParams logParams =
                new LinearLayout.LayoutParams(-1, -2);
        logParams.topMargin = dp(6);
        root.addView(eventsText, logParams);

        pageScroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        setContentView(pageScroll);
    }

    private TextView sectionLabel(String text) {
        TextView label = new TextView(this);
        label.setText(text);
        label.setTextColor(ACCENT);
        label.setTextSize(14);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setPadding(dp(2), dp(4), dp(2), dp(6));
        return label;
    }

    private Button actionButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(12);
        button.setTextColor(TEXT);
        button.setAllCaps(false);
        button.setMinWidth(dp(56));
        button.setBackground(roundRect(SURFACE, dp(10)));
        button.setBackgroundTintList(ColorStateList.valueOf(SURFACE));
        return button;
    }

    private void refreshDevices() {
        if (devicesText == null) return;
        StringBuilder text = new StringBuilder();
        int[] ids = InputDevice.getDeviceIds();
        for (int id : ids) {
            InputDevice device = InputDevice.getDevice(id);
            if (device == null || !isControllerSource(device.getSources())) continue;
            if (text.length() > 0) text.append('\n');
            text.append(device.getName())
                    .append("  id=").append(id)
                    .append("  ").append(sourceNames(device.getSources()));
            List<String> axes = new ArrayList<>();
            for (InputDevice.MotionRange range : device.getMotionRanges()) {
                int axis = range.getAxis();
                String name = MotionEvent.axisToString(axis);
                String entry = name + "[" + format(range.getMin()) + ".."
                        + format(range.getMax()) + ", flat=" + format(range.getFlat()) + "]";
                if (!axes.contains(entry)) axes.add(entry);
            }
            if (!axes.isEmpty()) text.append("\n  axes: ").append(TextUtils.join(", ", axes));
        }
        if (text.length() == 0) {
            text.append(getString(
                    "Chưa thấy thiết bị D-pad, tay cầm hoặc cần analog.",
                    "No D-pad, gamepad, or joystick device found."));
        }
        devicesText.setText(text.toString());
    }

    @Override public boolean dispatchKeyEvent(KeyEvent event) {
        InputDevice device = event.getDevice();
        int source = event.getSource();
        boolean controller = isControllerSource(source)
                || (device != null && isControllerSource(device.getSources()));
        if (!controller || event.getKeyCode() == KeyEvent.KEYCODE_BACK)
            return super.dispatchKeyEvent(event);

        String action = event.getAction() == KeyEvent.ACTION_UP ? "UP" : "DOWN";
        appendEvent("KEY " + action
                + "  " + KeyEvent.keyCodeToString(event.getKeyCode())
                + "  scan=" + event.getScanCode()
                + "  repeat=" + event.getRepeatCount()
                + "\n  device=" + deviceName(device)
                + "  source=" + sourceNames(source)
                + " (0x" + Integer.toHexString(source) + ")");
        return true;
    }

    @Override public boolean onGenericMotionEvent(MotionEvent event) {
        int source = event.getSource();
        if (event.getActionMasked() != MotionEvent.ACTION_MOVE
                || !isControllerSource(source))
            return super.onGenericMotionEvent(event);

        InputDevice device = event.getDevice();
        StringBuilder values = lastMotionValues;
        values.setLength(0);
        if (device != null) {
            for (InputDevice.MotionRange range : device.getMotionRanges()) {
                int axis = range.getAxis();
                float value = event.getAxisValue(axis);
                if (values.length() > 0) values.append("  ");
                values.append(MotionEvent.axisToString(axis))
                        .append('=').append(format(value));
            }
        }
        if (values.length() == 0) {
            for (int axis : COMMON_AXES) {
                float value = event.getAxisValue(axis);
                if (Math.abs(value) < 0.01f) continue;
                if (values.length() > 0) values.append("  ");
                values.append(MotionEvent.axisToString(axis))
                        .append('=').append(format(value));
            }
        }
        String signature = deviceName(device) + "|" + source + "|" + values;
        long now = android.os.SystemClock.uptimeMillis();
        if (!signature.equals(lastMotionSignature) && now - lastMotionLogTime >= 70) {
            lastMotionSignature = signature;
            lastMotionLogTime = now;
            appendEvent("MOTION " + MotionEvent.actionToString(event.getActionMasked())
                    + "\n  " + deviceName(device)
                    + "  " + sourceNames(source)
                    + "  " + (values.length() == 0 ? "(axes centered)" : values.toString()));
        }
        return true;
    }

    private void appendEvent(String line) {
        if (line == null || line.isEmpty()) return;
        events.addLast(String.format(Locale.ROOT, "%02d  %s", ++eventCounter, line));
        while (events.size() > MAX_EVENTS) events.removeFirst();
        StringBuilder output = new StringBuilder();
        for (String item : events) {
            if (output.length() > 0) output.append("\n\n");
            output.append(item);
        }
        eventsText.setText(output.toString());
        pageScroll.post(() -> pageScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void clearEvents() {
        events.clear();
        eventCounter = 0;
        lastMotionSignature = "";
        appendEvent(getString("Đã xóa log.", "Log cleared."));
    }

    private void shareEvents() {
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT,
                getString("Log chẩn đoán tay cầm J2MEX", "J2MEX controller diagnostics"));
        send.putExtra(Intent.EXTRA_TEXT, exportLogText());
        startActivity(Intent.createChooser(send,
                getString("Chia sẻ log", "Share diagnostic log")));
    }

    private void saveEvents() {
        Intent create = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        create.addCategory(Intent.CATEGORY_OPENABLE);
        create.setType("text/plain");
        create.putExtra(Intent.EXTRA_TITLE, "j2mex-controller-input-diagnostic.txt");
        try {
            startActivityForResult(create, REQUEST_SAVE_LOG);
        } catch (android.content.ActivityNotFoundException unavailable) {
            Toast.makeText(this,
                    getString("Không tìm thấy ứng dụng lưu tệp.",
                            "No app is available to save a file."),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_SAVE_LOG || resultCode != RESULT_OK
                || data == null || data.getData() == null) return;
        try (OutputStream output = getContentResolver().openOutputStream(data.getData())) {
            if (output == null) throw new IOException("Couldn't open the selected file.");
            output.write(exportLogText().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            Toast.makeText(this, getString("Đã lưu log.", "Log saved."),
                    Toast.LENGTH_SHORT).show();
        } catch (IOException error) {
            Toast.makeText(this, getString("Không thể lưu log.", "Couldn't save the log."),
                    Toast.LENGTH_LONG).show();
        }
    }

    private String exportLogText() {
        StringBuilder output = new StringBuilder();
        output.append(devicesText.getText()).append("\n\n");
        for (String item : events) output.append(item).append("\n\n");
        return output.toString();
    }

    private static boolean isControllerSource(int source) {
        return (source & InputDevice.SOURCE_CLASS_JOYSTICK)
                    == InputDevice.SOURCE_CLASS_JOYSTICK
                || (source & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (source & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD;
    }

    private static String sourceNames(int sources) {
        List<String> names = new ArrayList<>();
        if ((sources & InputDevice.SOURCE_DPAD) == InputDevice.SOURCE_DPAD)
            names.add("DPAD");
        if ((sources & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD)
            names.add("GAMEPAD");
        if ((sources & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK)
            names.add("JOYSTICK");
        if ((sources & InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD)
            names.add("KEYBOARD");
        return names.isEmpty() ? "other" : TextUtils.join("|", names);
    }

    private static String deviceName(InputDevice device) {
        return device == null ? "unknown" : device.getName() + "#" + device.getId();
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private android.graphics.drawable.GradientDrawable roundRect(int color, int radius) {
        android.graphics.drawable.GradientDrawable drawable =
                new android.graphics.drawable.GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radius);
        return drawable;
    }

    private String getString(String vietnamese, String english) {
        return AppLocalization.isEnglish(this) ? english : vietnamese;
    }

    @Override public void onInputDeviceAdded(int deviceId) {
        refreshDevices();
        InputDevice device = InputDevice.getDevice(deviceId);
        appendEvent(getString("Đã kết nối: ", "Connected: ") + deviceName(device));
    }

    @Override public void onInputDeviceRemoved(int deviceId) {
        refreshDevices();
        appendEvent(getString("Đã ngắt thiết bị id=", "Disconnected device id=") + deviceId);
    }

    @Override public void onInputDeviceChanged(int deviceId) {
        refreshDevices();
    }
}
