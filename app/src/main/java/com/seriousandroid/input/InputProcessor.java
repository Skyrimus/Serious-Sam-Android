package com.seriousandroid.input;

import android.content.Context;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Un mando activo; combina señales digitales y analógicas antes de emitir acciones. */
public final class InputProcessor {
    public interface Sink {
        void action(String action, boolean down);
        void axes(float moveX, float moveY, float lookX, float lookY);
    }

    private final Context context;
    private final Sink sink;
    private ControllerProfile profile;
    private int active = -1;
    private final Map<Integer, ControllerProfile> menuProfiles = new HashMap<>();
    private final Set<Integer> keys = new HashSet<>();
    private final Set<String> analog = new HashSet<>();
    private final Set<String> sent = new HashSet<>();

    public InputProcessor(Context context, Sink sink) {
        this.context = context;
        this.sink = sink;
    }

    private void select(InputDevice device) {
        if (active == device.getId() && profile != null) return;
        clear();
        active = device.getId();
        profile = ControllerProfile.load(context, device);
    }

    public void clear() {
        for (String action : sent) sink.action(action, false);
        sent.clear();
        keys.clear();
        analog.clear();
        sink.axes(0, 0, 0, 0);
        active = -1;
        profile = null;
        menuProfiles.clear();
    }

    public void disconnected(int id) {
        menuProfiles.remove(id);
        if (active == id) clear();
    }

    public boolean key(KeyEvent event) {
        InputDevice device = event.getDevice();
        if (!ControllerDevices.isController(device)) return false;
        int code = event.getKeyCode();
        if (event.getAction() != KeyEvent.ACTION_DOWN && event.getAction() != KeyEvent.ACTION_UP) return false;
        // Una liberación de otro mando no cambia el dispositivo activo.
        if (event.getAction() == KeyEvent.ACTION_UP && active != device.getId()) return true;
        select(device);
        boolean mapped = false;
        for (ControllerProfile.Binding binding : profile.buttons.values()) {
            if (binding.key == code) { mapped = true; break; }
        }
        if (mapped) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                if (event.getRepeatCount() == 0) keys.add(code);
            } else keys.remove(code);
            publish();
            return true;
        }
        return KeyEvent.isGamepadButton(code) || code == KeyEvent.KEYCODE_DPAD_LEFT
                || code == KeyEvent.KEYCODE_DPAD_RIGHT || code == KeyEvent.KEYCODE_DPAD_UP
                || code == KeyEvent.KEYCODE_DPAD_DOWN;
    }

    public boolean motion(MotionEvent event, float defaultDeadZone, float defaultSensitivity) {
        InputDevice device = event.getDevice();
        if (!ControllerDevices.isController(device) || !event.isFromSource(InputDevice.SOURCE_JOYSTICK)
                || event.getActionMasked() != MotionEvent.ACTION_MOVE) return false;
        // Un eje en reposo de otro mando no cambia el dispositivo activo.
        if (active != -1 && active != device.getId()) {
            boolean moved = false;
            for (InputDevice.MotionRange range : device.getMotionRanges()) {
                if (Math.abs(ControllerProfile.axisValue(event, range.getAxis())) > .25f) {
                    moved = true;
                    break;
                }
            }
            if (!moved) return true;
        }
        select(device);
        float deadZone = profile.deadZone < 0 ? defaultDeadZone : profile.deadZone / 100f;
        deadZone = Math.max(0, Math.min(.95f, deadZone));
        float sensitivity = profile.sensitivity < 0 ? defaultSensitivity : profile.sensitivity / 100f;
        sink.axes(axis(event, "MoveX", deadZone), axis(event, "MoveY", deadZone),
                axis(event, "LookX", deadZone) * sensitivity, axis(event, "LookY", deadZone) * sensitivity);
        for (Map.Entry<String, ControllerProfile.Binding> entry : profile.buttons.entrySet()) {
            ControllerProfile.Binding binding = entry.getValue();
            if (binding.axis < 0) continue;
            float value = ControllerProfile.axisValue(event, binding.axis) * binding.direction;
            if (value > (analog.contains(entry.getKey()) ? .40f : .60f)) analog.add(entry.getKey());
            else analog.remove(entry.getKey());
        }
        publish();
        return true;
    }

    private float axis(MotionEvent event, String action, float deadZone) {
        ControllerProfile.Binding binding = profile.axes.get(action);
        float value = ControllerProfile.axisValue(event, binding.axis) * binding.direction;
        return Math.abs(value) <= deadZone ? 0 : Math.copySign((Math.abs(value) - deadZone) / (1 - deadZone), value);
    }

    private void publish() {
        for (Map.Entry<String, ControllerProfile.Binding> entry : profile.buttons.entrySet()) {
            String action = entry.getKey();
            boolean down = keys.contains(entry.getValue().key) || analog.contains(action);
            if (down != sent.contains(action)) {
                if (down) sent.add(action);
                else sent.remove(action);
                sink.action(action, down);
            }
        }
    }

    /** Evita leer y analizar el mismo JSON por cada tecla de menú. */
    public boolean matchesKey(KeyEvent event, String action) {
        InputDevice device = event.getDevice();
        if (!ControllerDevices.isController(device)) return false;
        ControllerProfile selected = active == device.getId() && profile != null ? profile
                : menuProfiles.computeIfAbsent(device.getId(), id -> ControllerProfile.load(context, device));
        ControllerProfile.Binding binding = selected.buttons.get(action);
        return binding != null && binding.key == event.getKeyCode();
    }
}
