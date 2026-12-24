package com.seriousandroid.input;

import android.app.Activity;
import android.content.Context;
import android.graphics.Typeface;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.seriousandroid.R;
import com.seriousandroid.ui.PortUi;
import android.view.MenuItem;

import java.util.Locale;

/** Pantalla de diagnóstico: no envía entradas a JNI ni modifica el juego. */
public final class ControllerMonitorActivity extends Activity
        implements InputManager.InputDeviceListener {
    private InputManager inputManager;
    private TextView devicesText;
    private TextView keysText;
    private TextView axesText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle(R.string.input_monitor_title);
        if (getActionBar() != null) getActionBar().setDisplayHomeAsUpEnabled(true);
        inputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(PortUi.BACKGROUND);
        int padding = (int) (16 * getResources().getDisplayMetrics().density + 0.5f);
        root.setPadding(padding, padding, padding, padding);

        PortUi.addButton(root, getString(R.string.input_monitor_close), false, this::finish);

        addText(root, R.string.input_monitor_hint, false);
        LinearLayout columns = new LinearLayout(this);
        columns.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(columns, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout live = addColumn(columns, padding);
        addText(live, R.string.input_monitor_keys, false);
        keysText = addText(live, R.string.input_monitor_no_events, true);
        addText(live, R.string.input_monitor_axes, false);
        axesText = addText(live, R.string.input_monitor_no_events, true);

        LinearLayout devices = addColumn(columns, padding);
        addText(devices, R.string.input_monitor_devices, false);
        devicesText = addText(devices, R.string.input_monitor_no_devices, true);
        setContentView(root);
    }

    private LinearLayout addColumn(LinearLayout parent, int padding) {
        ScrollView scroll = new ScrollView(this);
        parent.addView(scroll, new LinearLayout.LayoutParams(0, -1, 1));
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, padding, 0);
        scroll.addView(content);
        return content;
    }

    private TextView addText(LinearLayout parent, int stringId, boolean mono) {
        TextView view = new TextView(this);
        view.setText(stringId);
        view.setTextIsSelectable(false);
        view.setTextSize(mono ? 13 : 16);
        if (mono) view.setTypeface(Typeface.MONOSPACE);
        else view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        int spacing = (int) (8 * getResources().getDisplayMetrics().density + 0.5f);
        view.setPadding(0, spacing, 0, spacing);
        parent.addView(view);
        return view;
    }

    @Override public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onStart() {
        super.onStart();
        inputManager.registerInputDeviceListener(this, null);
        refreshDevices();
    }

    @Override
    protected void onStop() {
        inputManager.unregisterInputDeviceListener(this);
        super.onStop();
    }

    @Override public void onInputDeviceAdded(int id) { refreshDevices(); }
    @Override public void onInputDeviceRemoved(int id) { refreshDevices(); }
    @Override public void onInputDeviceChanged(int id) { refreshDevices(); }

    private void refreshDevices() {
        StringBuilder text = new StringBuilder();
        for (InputDevice device : ControllerDevices.connected()) {
            if (text.length() > 0) text.append("\n\n");
            text.append(device.getName());
            text.append(String.format(Locale.US, "\nID=%d  VID=%04x  PID=%04x  source=0x%x",
                    device.getId(), device.getVendorId(), device.getProductId(), device.getSources()));
            text.append("\n").append(device.getDescriptor());
            for (InputDevice.MotionRange range : device.getMotionRanges()) {
                if ((range.getSource() & InputDevice.SOURCE_CLASS_JOYSTICK) == 0) continue;
                text.append(String.format(Locale.US, "\n  %s [%.3f, %.3f] flat=%.3f source=0x%x",
                        MotionEvent.axisToString(range.getAxis()), range.getMin(), range.getMax(),
                        range.getFlat(), range.getSource()));
            }
        }
        if (text.length() == 0) devicesText.setText(R.string.input_monitor_no_devices);
        else devicesText.setText(text.toString());
        keysText.setText(R.string.input_monitor_no_events);
        axesText.setText(R.string.input_monitor_no_events);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        int code = event.getKeyCode();
        // Respeta la navegación y el volumen del sistema.
        if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_HOME
                || code == KeyEvent.KEYCODE_VOLUME_UP || code == KeyEvent.KEYCODE_VOLUME_DOWN
                || code == KeyEvent.KEYCODE_VOLUME_MUTE || code == KeyEvent.KEYCODE_POWER) {
            return super.dispatchKeyEvent(event);
        }
        if (code == KeyEvent.KEYCODE_ESCAPE && event.getAction() == KeyEvent.ACTION_DOWN) {
            finish();
            return true;
        }
        InputDevice device = event.getDevice();
        if (!ControllerDevices.isController(device)) return super.dispatchKeyEvent(event);
        if (event.getAction() != KeyEvent.ACTION_DOWN && event.getAction() != KeyEvent.ACTION_UP) {
            return super.dispatchKeyEvent(event);
        }
        keysText.setText(String.format(Locale.US,
                "%s (ID=%d)\n%s %s (%d)\nscan=%d source=0x%x repeat=%d",
                device.getName(), device.getId(),
                event.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" : "UP",
                KeyEvent.keyCodeToString(code), code, event.getScanCode(),
                event.getSource(), event.getRepeatCount()));
        return true;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        InputDevice device = event.getDevice();
        if (!ControllerDevices.isController(device)
                || !event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                || event.getActionMasked() != MotionEvent.ACTION_MOVE) {
            return super.dispatchGenericMotionEvent(event);
        }
        StringBuilder text = new StringBuilder(device.getName())
                .append(" (ID=").append(device.getId()).append(")");
        for (InputDevice.MotionRange range : device.getMotionRanges()) {
            if (range.getSource() != event.getSource()) continue;
            text.append(String.format(Locale.US, "\n%s: %+.4f",
                    MotionEvent.axisToString(range.getAxis()), event.getAxisValue(range.getAxis())));
        }
        String updated = text.toString();
        if (!updated.contentEquals(axesText.getText())) axesText.setText(updated);
        return true;
    }
}
