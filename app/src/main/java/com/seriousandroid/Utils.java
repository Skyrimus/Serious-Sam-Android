package com.seriousandroid;

import android.content.Context;
import android.util.DisplayMetrics;
import android.view.InputDevice;

public class Utils {
	public static float convertDpToPixel(float dp, Context context) {
		return dp * ((float) context.getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT);
	}

	public static float convertPixelsToDp(float px, Context context) {
		return px / ((float) context.getResources().getDisplayMetrics().densityDpi / DisplayMetrics.DENSITY_DEFAULT);
	}

    static boolean isPhysicalController(InputDevice device) {
        return device != null && !device.isVirtual()
                && com.seriousandroid.input.ControllerDevices.isController(device);
    }

	static boolean isThereControllers() {
        for (int id : InputDevice.getDeviceIds()) {
            InputDevice device = InputDevice.getDevice(id);
            if (isPhysicalController(device)) return true;
        }
        return false;
    }
}
