package com.seriousandroid.ui;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import com.seriousandroid.input.ControllerDevices;
import java.util.function.Predicate;

/** Traduce los botones de confirmación y regreso sin alterar la captura del mapper. */
public final class PortNavigation {
    private int stickDirection;
    private int stickDevice = -1;
    public boolean key(KeyEvent event, Predicate<KeyEvent> dispatch) {
        if (!ControllerDevices.isController(event.getDevice())) return dispatch.test(event);
        int code = event.getKeyCode();
        int target = code == KeyEvent.KEYCODE_BUTTON_A ? KeyEvent.KEYCODE_DPAD_CENTER
                : code == KeyEvent.KEYCODE_BUTTON_B ? KeyEvent.KEYCODE_BACK : code;
        if (target == code) return dispatch.test(event);
        KeyEvent translated = new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(),
                target, event.getRepeatCount(), event.getMetaState(), event.getDeviceId(),
                event.getScanCode(), event.getFlags(), event.getSource());
        return dispatch.test(translated);
    }

    /** El stick navega por flancos. La cruceta queda a cargo del despacho normal de Android. */
    public boolean motion(MotionEvent event, Predicate<KeyEvent> dispatch) {
        if (!ControllerDevices.isController(event.getDevice())
                || !event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                || event.getActionMasked() != MotionEvent.ACTION_MOVE) return false;
        if (stickDevice != event.getDeviceId()) {
            stickDirection = 0;
            stickDevice = event.getDeviceId();
        }
        float x = event.getAxisValue(MotionEvent.AXIS_X), y = event.getAxisValue(MotionEvent.AXIS_Y);
        if (Math.abs(event.getAxisValue(MotionEvent.AXIS_HAT_X)) > .35f
                || Math.abs(event.getAxisValue(MotionEvent.AXIS_HAT_Y)) > .35f) {
            stickDirection = 0;
            return false;
        }
        float magnitude = Math.max(Math.abs(x), Math.abs(y));
        if (magnitude < .35f) { stickDirection = 0; return false; }
        if (magnitude < .65f || stickDirection != 0) return true;
        int code = Math.abs(x) > Math.abs(y)
                ? (x < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT)
                : (y < 0 ? KeyEvent.KEYCODE_DPAD_UP : KeyEvent.KEYCODE_DPAD_DOWN);
        stickDirection = code;
        long time = event.getEventTime();
        dispatch.test(new KeyEvent(time, time, KeyEvent.ACTION_DOWN, code, 0));
        dispatch.test(new KeyEvent(time, time, KeyEvent.ACTION_UP, code, 0));
        return true;
    }

    public void reset() { stickDirection = 0; stickDevice = -1; }
}
