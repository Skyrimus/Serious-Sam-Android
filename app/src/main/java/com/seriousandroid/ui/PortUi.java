package com.seriousandroid.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Componentes compartidos por las pantallas Android; el motor conserva su propia interfaz. */
public final class PortUi {
    public static final int BACKGROUND = 0xff15171b;
    public static final int SURFACE = 0xff25282e;
    public static final int ACCENT = 0xffffd447;
    public static final int TEXT = 0xfff2f2f2;
    public static final int MUTED = 0xffbfc4ce;
    private PortUi() {}

    public static int dp(Context context, float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    public static GradientDrawable surface(Context context, int color, int stroke) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(context, 10));
        if (stroke != 0) shape.setStroke(dp(context, 2), stroke);
        return shape;
    }

    public static LinearLayout column(Context context) {
        LinearLayout view = new LinearLayout(context);
        view.setOrientation(LinearLayout.VERTICAL);
        return view;
    }

    public static TextView text(Context context, CharSequence value, int size, int color, boolean bold) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    public static TextView heading(LinearLayout parent, int title) {
        Context context = parent.getContext();
        TextView view = text(context, context.getString(title), 18, ACCENT, true);
        view.setPadding(0, dp(context, 18), 0, dp(context, 8));
        parent.addView(view);
        return view;
    }

    public static Button button(Context context, CharSequence title, boolean primary, Runnable action) {
        Button view = new Button(context);
        view.setText(title);
        view.setAllCaps(false);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER);
        view.setMinHeight(dp(context, 48));
        view.setMinimumHeight(dp(context, 48));
        view.setPadding(dp(context, 12), dp(context, 8), dp(context, 12), dp(context, 8));
        view.setFocusable(true);
        StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{-android.R.attr.state_enabled}, surface(context, 0xff34363b, 0));
        states.addState(new int[]{android.R.attr.state_pressed}, surface(context, 0xffb69125, TEXT));
        states.addState(new int[]{android.R.attr.state_focused}, surface(context, primary ? ACCENT : 0xff3b3b2d, primary ? TEXT : ACCENT));
        states.addState(new int[]{}, surface(context, primary ? ACCENT : 0xff353840, 0));
        view.setBackground(states);
        view.setBackgroundTintList(null);
        view.setTextColor(new android.content.res.ColorStateList(
                new int[][]{new int[]{-android.R.attr.state_enabled}, new int[]{}},
                new int[]{0xffa3a6ad, primary ? BACKGROUND : TEXT}));
        view.setOnClickListener(v -> action.run());
        return view;
    }

    public static Button addButton(LinearLayout parent, CharSequence title, boolean primary, Runnable action) {
        Button button = button(parent.getContext(), title, primary, action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(parent.getContext(), 6);
        parent.addView(button, lp);
        return button;
    }
}
