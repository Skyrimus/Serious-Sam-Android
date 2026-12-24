package com.seriousandroid;

import android.content.Context;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.content.SharedPreferences;

public class SeriousSamSurface extends SurfaceView implements GestureDetector.OnGestureListener, GestureDetector.OnDoubleTapListener {
	private final GestureDetector gestureDetector;
	private MainActivity activity;
	public float scale = 1.0f;
	private String scale_FactorSet;
	private int bufferWidth = -1, bufferHeight = -1;
	
	public SeriousSamSurface(Context context) {
		this(context, null);
	}

	public void syncOptions() {
		SharedPreferences preferences = GameRuntime.preferences(this.activity);
		scale_FactorSet = preferences.getString("scale_FactorSet", "Full");
		scaleFactorSet();
		requestLayout();
	}

	public void scaleFactorSet() {
		if ("Full".equalsIgnoreCase(scale_FactorSet)) {
			scale = 1.0f;
		} else if ("ThreeQuarter".equalsIgnoreCase(scale_FactorSet)) {
            scale = 0.75f;
        } else if ("Half".equalsIgnoreCase(scale_FactorSet)) {
			scale = 0.5f;
		} else if ("Quarter".equalsIgnoreCase(scale_FactorSet)) {
			scale = 0.25f;
		} else {
			scale = 1.0f;
		}
	}

	public SeriousSamSurface(Context context, AttributeSet attrs) {
		super(context, attrs);

		// Carga la biblioteca nativa.
		loadNativeLibrary();

		gestureDetector = new GestureDetector(context, this);
		gestureDetector.setIsLongpressEnabled(false);
		gestureDetector.setOnDoubleTapListener(this);

		getHolder().setKeepScreenOn(true);
		getHolder().addCallback(new SurfaceHolder.Callback() {
			@Override
			public void surfaceCreated(SurfaceHolder holder) {
			}

			@Override
			public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
				nSetSurface(holder.getSurface());
			}

			@Override
			public void surfaceDestroyed(SurfaceHolder holder) {
				nSetSurface(null);
			}
		});

		setFocusable(true);
		setFocusableInTouchMode(true);
	}

	void start() {
		nOnStart();
	}

	void stop() {
		nOnStop();
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		super.onMeasure(widthMeasureSpec, heightMeasureSpec);
		float width = MeasureSpec.getSize(widthMeasureSpec);
		float height = MeasureSpec.getSize(heightMeasureSpec);
		int w = Math.max(1, (int) (width * scale));
        int h = Math.max(1, (int) (height * scale));
        // Evita recreaciones redundantes del búfer durante el layout.
        if (w != bufferWidth || h != bufferHeight) {
            bufferWidth = w;
            bufferHeight = h;
            getHolder().setFixedSize(w, h);
        }
	}

	public float getScale() {
		return scale;
	}

	@Override
	public boolean onTouchEvent(MotionEvent event) {
		if (android.os.Build.VERSION.SDK_INT >= 21) {
			requestUnbufferedDispatch(event);
		}
		int x,y;
		switch(event.getAction()) {
		case MotionEvent.ACTION_DOWN:
			x = (int) (event.getX() * scale);
			y = (int) (event.getY() * scale);
			MainActivity.executeShell("TouchDown(" + x + ", " + y + ");");
			break;
		case MotionEvent.ACTION_MOVE:
			x = (int) (event.getX() * scale);
			y = (int) (event.getY() * scale);
			MainActivity.executeShell("TouchMove(" + x + ", " + y + ");");
			break;
		case MotionEvent.ACTION_UP:
			x = (int) (event.getX() * scale);
			y = (int) (event.getY() * scale);
			MainActivity.executeShell("TouchUp(" + x + ", " + y + ");");
			break;
		default:
			return true;
		}
		gestureDetector.onTouchEvent(event);
		return true;
	}

	@Override
	public boolean onSingleTapConfirmed(MotionEvent e) {
		return false;
	}

	@Override
	public boolean onDoubleTap(MotionEvent e) {
		return false;
	}

	@Override
	public boolean onDoubleTapEvent(MotionEvent e) {
		return false;
	}

	@Override
	public boolean onDown(MotionEvent e) {
		return true;
	}

	@Override
	public void onShowPress(MotionEvent e) {
	}

	@Override
	public boolean onSingleTapUp(MotionEvent e) {
		return false;
	}

	@Override
	public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
		return false;
	}

	@Override
	public void onLongPress(MotionEvent e) {
	}

	@Override
	public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
		return false;
	}

	@Override
	public boolean onKeyPreIme(int keyCode, KeyEvent event) {
		if (keyCode == KeyEvent.KEYCODE_BACK && this.activity != null) {
			this.activity.keyboardHidden();
		}
		return super.onKeyPreIme(keyCode, event);
	}

	private static void loadNativeLibrary() {
		synchronized (SeriousSamSurface.class) {
			if (!isLoaded) {
				System.loadLibrary(GameRuntime.current().libraryName);
				isLoaded = true;
			}
		}
	}

	public static void initializeLibrary(String homeDir, String libDir, String dataDir) {
		loadNativeLibrary();
		synchronized (SeriousSamSurface.class) {
			if (!isInitialized) {
				nInitialize(homeDir, libDir, dataDir);
				isInitialized = true;
			}
		}
	}

	public void setActivity(MainActivity activity) {
		this.activity = activity;
	}

	// native bindings
	private static boolean isLoaded, isInitialized;
	private static native void nInitialize(String homeDir, String libDir, String dataDir);
	private static native void nSetSurface(Surface surface);
	private static native void nOnStart();
	private static native void nOnStop();

}
