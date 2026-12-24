package com.seriousandroid.input;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntConsumer;

/** Una acción por pulsación, incluso si Android notifica una tecla y un eje. */
public final class NetricsaInputState {
    private static final long CROSS_SOURCE_GAP_MS = 60;
    private final Map<Integer, Integer> keys = new HashMap<>();
    private final Set<Integer> axes = new LinkedHashSet<>();
    private final Set<Integer> held = new HashSet<>();
    private final Map<Integer, Long> lastRelease = new HashMap<>();
    private final Map<Integer, Boolean> lastWasAxis = new HashMap<>();

    public void key(int key, int action, boolean down, boolean repeat, long now, IntConsumer sink) {
        if (down) {
            if (repeat || keys.containsKey(key)) return;
            keys.put(key, action);
        } else {
            keys.remove(key);
        }
        publish(false, now, sink);
    }

    public void motion(Set<Integer> actions, long now, IntConsumer sink) {
        axes.clear();
        axes.addAll(actions);
        publish(true, now, sink);
    }

    private void publish(boolean fromAxis, long now, IntConsumer sink) {
        Set<Integer> active = new LinkedHashSet<>(keys.values());
        active.addAll(axes);
        for (int action : held) {
            if (!active.contains(action)) lastRelease.put(action, now);
        }
        held.retainAll(active);
        for (int action : active) {
            if (!held.add(action)) continue;
            Long previous = lastRelease.get(action);
            // Algunos controladores emiten pulsos digitales y analógicos sin solaparlos.
            // Solo combina intervalos breves entre fuentes distintas; conserva pulsaciones rápidas.
            if (previous != null && lastWasAxis.get(action) != fromAxis
                    && now >= previous && now - previous < CROSS_SOURCE_GAP_MS) continue;
            lastWasAxis.put(action, fromAxis);
            sink.accept(action);
        }
    }

    /** Histéresis: el ruido cerca del umbral no rearma un eje pulsado. */
    public static boolean pressed(float value, boolean wasPressed) {
        return value >= (wasPressed ? .35f : .65f);
    }
}
