package com.seriousandroid;

import android.content.Context;
import android.content.SharedPreferences;

/** Cada proceso aloja un único motor durante toda su vida. */
public final class GameRuntime {
    private static GameVariant selected;
    private GameRuntime() {}

    public static synchronized void select(GameVariant variant) {
        if (selected != null && selected != variant) {
            throw new IllegalStateException("Cannot switch native engines in a running process");
        }
        selected = variant;
    }

    public static synchronized GameVariant current() {
        if (selected == null) throw new IllegalStateException("No game selected in this process");
        return selected;
    }

    public static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences(current().preferencesName(), Context.MODE_PRIVATE);
    }
}
