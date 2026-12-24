package com.seriousandroid;

import org.greenrobot.eventbus.EventBus;
import java.lang.ref.WeakReference;

// Invocado desde el motor nativo.
public class NativeEvents {
    private static volatile WeakReference<MainActivity> activity = new WeakReference<>(null);

    public static boolean isSpanishLocale() { return "es".equals(java.util.Locale.getDefault().getLanguage()); }
    public static void reportFrameSample(long ns,int frames,int late60,int late30) {
        com.seriousandroid.graphics.PerformanceEvaluator.sample(ns,frames,late60,late30);
    }

    static void attachActivity(MainActivity current) {
        activity = new WeakReference<>(current);
    }

    // Se invoca antes de que el motor salga de su proceso dedicado.
    public static void finishGame() {
        MainActivity current = activity.get();
        if (current != null) current.finish();
    }

	public static void reportError(boolean fatal, String message) {
        MainActivity current = activity.get();
        if (current != null && message != null) {
            try (java.io.FileOutputStream out = current.openFileOutput("last-engine-error-" + GameRuntime.current().id + ".txt", android.content.Context.MODE_PRIVATE)) {
                out.write(message.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.getFD().sync();
            } catch (Exception ignored) { }
        }
		EventBus.getDefault().postSticky(new ErrorEvent(fatal, message));
	}

	public static void reportStateChange(int state, int bombs) {
		EventBus.getDefault().postSticky(new StateChangeEvent(GameState.values()[state], bombs));
	}

	public static void openSettings() {
		EventBus.getDefault().post(new OpenSettingsEvent());
	}

	public static void updateUI() {
		EventBus.getDefault().post(new UpdateUIEvent());
	}
	
	public static void requestRestard() {
		EventBus.getDefault().post(new RestartEvent());
	}

	public static void editText(String defaultText) {
		EventBus.getDefault().post(new EditTextEvent(defaultText));
	}

	public static class ErrorEvent {
		public final boolean fatal;
		public final String message;

		public ErrorEvent(boolean fatal, String message) {
			this.fatal = fatal;
			this.message = message;
		}
	}

	public static class StateChangeEvent {
		public final GameState state;
		public final int bombs;

		public StateChangeEvent(GameState state, int bombs) {
			this.state = state;
			this.bombs = bombs;
		}
	}

	public static class OpenSettingsEvent {
	}
	
	public static class UpdateUIEvent {
	}

	public static class RestartEvent {
	}

	public static class EditTextEvent {
		public final String defaultText;

		public EditTextEvent(String defaultText) {
			this.defaultText = defaultText;
		}
	}

	enum GameState {
		LOADING,
		INTRO,
		MENU,
		DEMO,
		CONSOLE,
		COMPUTER,
		NORMAL,
		QUIT_SCREEN,
	}
}
