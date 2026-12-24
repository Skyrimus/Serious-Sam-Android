package com.seriousandroid.input;

import android.view.InputDevice;

import java.util.ArrayList;
import java.util.List;

/** Enumera los dispositivos de Android sin asumir marca ni distribución. */
public final class ControllerDevices {
    private ControllerDevices() {}

    public static boolean isController(InputDevice device) {
        return device != null && (device.supportsSource(InputDevice.SOURCE_GAMEPAD)
                || device.supportsSource(InputDevice.SOURCE_JOYSTICK)
                || (!device.isVirtual() && device.supportsSource(InputDevice.SOURCE_DPAD)
                && device.getKeyboardType() != InputDevice.KEYBOARD_TYPE_ALPHABETIC));
    }

    public static List<InputDevice> connected() {
        List<InputDevice> devices = new ArrayList<>();
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (isController(device)) devices.add(device);
        }
        return devices;
    }
}
