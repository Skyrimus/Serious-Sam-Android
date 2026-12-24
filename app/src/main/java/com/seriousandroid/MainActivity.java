package com.seriousandroid;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.ProgressDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.AssetManager;
import android.content.pm.ActivityInfo;
import android.graphics.Point;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.input.InputManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.annotation.NonNull;

import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Display;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import com.seriousandroid.lists.*;
import com.seriousandroid.views.ButtonView;
import com.seriousandroid.views.JoystickView;
import com.hold1.keyboardheightprovider.KeyboardHeightProvider;

import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;

import java.util.ArrayList;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.BufferedReader;
import java.io.OutputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.IOException;
import java.io.Writer;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Collections;
import android.view.InputDevice;
import com.seriousandroid.input.NetricsaInputState;
import com.seriousandroid.input.ControllerDevices;
import com.seriousandroid.input.ControllerProfile;
import java.net.*;

import java.util.Enumeration;
import java.lang.StringBuilder;


import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import static com.seriousandroid.NativeEvents.EditTextEvent;
import static com.seriousandroid.NativeEvents.ErrorEvent;
import static com.seriousandroid.NativeEvents.GameState;
import static com.seriousandroid.NativeEvents.OpenSettingsEvent;
import static com.seriousandroid.NativeEvents.UpdateUIEvent;
import static com.seriousandroid.NativeEvents.RestartEvent;
import static com.seriousandroid.NativeEvents.StateChangeEvent;
import static com.seriousandroid.input.VirtualKeyboard.*;
import static com.seriousandroid.views.JoystickView.Listener;

public abstract class MainActivity extends Activity {
    public static final class Tfe extends MainActivity {
        @Override protected GameVariant variant() { return GameVariant.TFE; }
    }
    public static final class Tse extends MainActivity {
        @Override protected GameVariant variant() { return GameVariant.TSE; }
    }
    protected abstract GameVariant variant();

	public static final String TAG = "SeriousSamJava";

	private static final int AXIS_MOVE_LR = 1;
	private static final int AXIS_MOVE_FB = 2;
	private static final int AXIS_LOOK_UD = 6;
	private static final int AXIS_LOOK_LR = 7;

	private static final float MULT_VIEW_CONTROLLER = 2.5f;
	private static final float MULT_VIEW_TRACKER = 0.4f;
	private static final float MULT_VIEW_GYROSCOPE = 0.8f;


	private SeriousSamSurface glSurfaceView;
	private File homeDir;
	private boolean isGameStarted = false;
    private InputManager gameInputManager;
    private InputManager.InputDeviceListener gameInputListener;
    private com.seriousandroid.input.InputProcessor controllerInput;
    private boolean foreground;
	private SensorManager sensorManager;
	private SensorEventListener motionListener;
	private volatile GameState gameState = GameState.LOADING;
	private volatile int bombs = 0;
	private boolean useGyroscope;
	private String showTouchController;
	private float gyroSensibility;
	private float aimViewSensibility;
	private float ctrlAimSensibility;
	public float deadZone;
	private boolean enableTouchController;
	private String din_uiScale;
	private String ui_drawBanner;
	private boolean useAimAssist;
	private float autoAimSens;
	public float uiScale;
	public boolean ButtonsMapping = false;
    private View selectedTouchControl;
    private final Map<Integer, NetricsaInputState> netricsaInputs = new HashMap<>();
    private final Map<Integer, Set<Integer>> netricsaAxes = new HashMap<>();
    private final Set<Integer> observedControllers = new HashSet<>();

    private void computerKey(int vk) {
        if (vk == VK_ESCAPE) executeShell("HideComputer();");
        else executeShell("MenuEvent(" + vk + ");");
    }
    private NetricsaInputState computerInput(int id) {
        return netricsaInputs.computeIfAbsent(id, ignored -> new NetricsaInputState());
    }
    private void clearComputerInput() {
        netricsaInputs.clear();
        netricsaAxes.clear();
    }
    private void observeController(int id) {
        if (observedControllers.add(id)) updateSoftKeyboardVisible();
    }
    private boolean hasPhysicalController() {
        observedControllers.removeIf(id -> InputDevice.getDevice(id) == null);
        return !observedControllers.isEmpty() || Utils.isThereControllers();
    }
    private void releaseTouchInput(){
        if(!isGameStarted)return;
        for(String action:EXTRA_TOUCH_ACTIONS)nTouchKeyEvent(action,0);
        setAxisValue(AXIS_MOVE_LR,0);setAxisValue(AXIS_MOVE_FB,0);
    }
    private void beginTouchEdit() {
        if(gameState!=GameState.NORMAL || !ControlsInitialized || ButtonsMapping)return;
        if(!generateTouchControlsJson())return;
        if(controllerInput!=null)controllerInput.clear();
        releaseTouchInput();
        ButtonsMapping=true;selectedTouchControl=null;
        for(int id:new int[]{R.id.buttonApply,R.id.buttonPlus,R.id.buttonMinus,R.id.buttonTouchTools})findViewById(id).bringToFront();
        updateSoftKeyboardVisible();
        Toast.makeText(this,R.string.touch_edit_active,Toast.LENGTH_LONG).show();
    }
    private void selectTouchControl(View v) {
        if(selectedTouchControl!=null)selectedTouchControl.setSelected(false);
        selectedTouchControl=v;v.setSelected(true);v.invalidate();
    }
    private void moveTouchControl(View v,float x,float y) {
        View parent=(View)v.getParent();
        v.setX(Math.max(0,Math.min(Math.max(0,parent.getWidth()-v.getWidth()),x)));
        v.setY(Math.max(0,Math.min(Math.max(0,parent.getHeight()-v.getHeight()),y)));
    }
    private void maybeEditTouch() {
        SharedPreferences prefs=GameRuntime.preferences(this);
        if(gameState==GameState.NORMAL && ControlsInitialized && prefs.getBoolean("touch_edit_pending",false)){
            prefs.edit().remove("touch_edit_pending").apply();beginTouchEdit();
        }
    }
	public boolean isTracking;
	public boolean ControlsInitialized = false;
	public int transparency;
	private boolean useVolumeKeys;
	public String volumeUpKey, volumeDownKey;

	private InputMethodManager inputMethodManager;
	private KeyboardHeightProvider keyboardHeightProvider;
	float pxToDp = 0.0f;
	float lookScale = 0.0f;
	private KeyboardHeightProvider.KeyboardListener listener = new KeyboardHeightProvider.KeyboardListener() {
		@Override
		public void onHeightChanged(int height) {
			Display display = getWindowManager().getDefaultDisplay();
			Point size = new Point();
			display.getSize(size);
			executeShell(String.format(Locale.ENGLISH, "con_fHeightFactor = %.6f", (size.y - height) / (float) size.y));
		}
	};

    public String getWifiIP() {
        try {
            Enumeration<NetworkInterface> networkInterfaces = NetworkInterface.getNetworkInterfaces();
            while (networkInterfaces.hasMoreElements()) {
                NetworkInterface networkInterface = networkInterfaces.nextElement();
                if (networkInterface.getName().equals("wlan0") || networkInterface.getName().equals("ap0")) {
                    if (networkInterface.isUp()) {
                        Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
                        while (addresses.hasMoreElements()) {
                            InetAddress address = addresses.nextElement();
                            if (!address.isLoopbackAddress() && address instanceof Inet4Address) {
                                return address.getHostAddress();
                            }
                        }
                    }
                }
            }
        } catch (SocketException e) {
            return "Error occurred while retrieving IP: " + e.getMessage();
        }
        return "Wifi or AP not started";
    }

	private void copyFile(String filename)  throws IOException {
		AssetManager assetManager = getAssets();
		try (InputStream in = assetManager.open(filename);
			 OutputStream out = new FileOutputStream(new File(homeDir, filename))) {
			byte[] buffer = new byte[1024];
			int read;
			while ((read = in.read(buffer)) != -1) {
				out.write(buffer, 0, read);
			}
		}
	}

	private void copyFolderOrFile(String name) throws IOException {
		AssetManager assetManager = getAssets();
		String[] files = assetManager.list(name);
		if (files == null) {
			return;
		}
		
		if (files.length == 0) {
			copyFile(name);
		} else {
			File outputFolder = new File(homeDir, name);
			outputFolder.mkdirs();

			for (String filename : files) {
				try (InputStream in = assetManager.open(name + "/" + filename);
					 OutputStream out = new FileOutputStream(new File(outputFolder, filename))) {
					byte[] buffer = new byte[1024];
					int read;
					while ((read = in.read(buffer)) != -1) {
						out.write(buffer, 0, read);
					}
				}
			}
		}
	}

	@Override
	@SuppressLint("ClickableViewAccessibility")
	protected void onCreate(Bundle savedInstanceState) {
		GameRuntime.select(variant());
        super.onCreate(savedInstanceState);
        try {
            GamePaths.ensure(this, variant());
            GamePaths.lockRuntime(this, variant());
            if (!GamePaths.isReady(this, variant())) {
                Toast.makeText(this, R.string.launcher_missing_data, Toast.LENGTH_LONG).show();
                GamePaths.unlockUnstartedRuntime();
                finish();
                return;
            }
        } catch (IOException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        NativeEvents.attachActivity(this);

		inputMethodManager = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);

		setContentView(R.layout.main_screen);
		glSurfaceView = findViewById(R.id.main_content);
		glSurfaceView.setActivity(this);
        controllerInput = new com.seriousandroid.input.InputProcessor(this, new com.seriousandroid.input.InputProcessor.Sink() {
            @Override public void action(String action, boolean down) {
                if ("Pause".equals(action)) { if (down) executeShell("sam_bMenu=1;"); }
                else if ("Console".equals(action)) { if (down) executeShell("sam_bToggleConsole=1;"); }
                else nTouchKeyEvent(action, down ? 1 : 0);
            }
            @Override public void axes(float x,float y,float lx,float ly) {
                setAxisValue(AXIS_MOVE_LR,-x); setAxisValue(AXIS_MOVE_FB,-y);
                setAxisValue(AXIS_LOOK_LR,-lx*MULT_VIEW_CONTROLLER); setAxisValue(AXIS_LOOK_UD,-ly*MULT_VIEW_CONTROLLER);
            }
        });
		
		Button loadBtn = findViewById(R.id.buttonLoad);
		loadBtn.setOnLongClickListener(new View.OnLongClickListener() {
			@Override
			public boolean onLongClick(View v) {
				executeShell("sam_bMenuLoad=1;");
				return true;
			}
		});

		Button saveBtn = findViewById(R.id.buttonSave);
		saveBtn.setOnLongClickListener(new View.OnLongClickListener() {
			@Override
			public boolean onLongClick(View v) {
				executeShell("sam_bMenuSave=1;");
				return true;
			}
		});

		Button settingsBtn = findViewById(R.id.settingsBtn);
		settingsBtn.setOnLongClickListener(new View.OnLongClickListener() {
			@Override
			public boolean onLongClick(View v) {
				beginTouchEdit();
				return true;
			}
		});
		
		ButtonView use = findViewById(R.id.input_use);
		use.setKeycode("Use");
		
		ButtonView crouch = findViewById(R.id.input_crouch);
		crouch.setKeycode("Crouch");
		
		ButtonView jump = findViewById(R.id.input_jump);
		jump.setKeycode("Jump");
		
		ButtonView prev = findViewById(R.id.buttonPrev);
		prev.setKeycode("PrevWeapon");
		
		ButtonView next = findViewById(R.id.buttonNext);
		next.setKeycode("NextWeapon");
		
		ButtonView fire = findViewById(R.id.input_fire);
		fire.setKeycode("Fire");
		
		ButtonView bomb = findViewById(R.id.input_SeriousBomb);
		bomb.setKeycode("SeriousBomb");
		
		findViewById(R.id.bgTrackerView).setOnTouchListener(new MyBtnListener());

		JoystickView joystick = findViewById(R.id.input_overlay);
        joystick.setOnTouchListener(new View.OnTouchListener() {
            float dx,dy;
            public boolean onTouch(View v,MotionEvent e) {
                if(!ButtonsMapping)return false;
                if(e.getActionMasked()==MotionEvent.ACTION_DOWN){selectTouchControl(v);dx=v.getX()-e.getRawX();dy=v.getY()-e.getRawY();}
                else if(e.getActionMasked()==MotionEvent.ACTION_MOVE)moveTouchControl(v,e.getRawX()+dx,e.getRawY()+dy);
                return true;
            }
        });
        joystick.setListener((deltaX,deltaY,ev)->{
            if(gameState==GameState.NORMAL&&!ButtonsMapping&&enableTouchController){setAxisValue(AXIS_MOVE_LR,deltaX);setAxisValue(AXIS_MOVE_FB,deltaY);}
        });
        for(ButtonView v:new ButtonView[]{use,crouch,jump,prev,next,fire,bomb})v.setOnTouchListener(new MyBtnListener(v.getKeycode()));

		gameInputManager = (InputManager) getSystemService(Context.INPUT_SERVICE);
		gameInputListener = new InputManager.InputDeviceListener() {
			@Override
			public void onInputDeviceAdded(int deviceId) {
				updateSoftKeyboardVisible();
			}

			@Override
			public void onInputDeviceRemoved(int deviceId) {
                if (controllerInput != null) controllerInput.disconnected(deviceId);
                observedControllers.remove(deviceId);
                netricsaInputs.remove(deviceId);
                netricsaAxes.remove(deviceId);
				updateSoftKeyboardVisible();
			}

			@Override
			public void onInputDeviceChanged(int deviceId) {
                if (controllerInput != null) controllerInput.disconnected(deviceId);
                netricsaInputs.remove(deviceId);
                netricsaAxes.remove(deviceId);
				updateSoftKeyboardVisible();
			}
		};
        gameInputManager.registerInputDeviceListener(gameInputListener, null);

		homeDir = getHomeDir();
		Log.wtf(TAG, "HomeDir: " + homeDir);
		Log.wtf(TAG, "LibDir: " + getLibDir(this));

		sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);

		motionListener = new SensorEventListener() {
			@Override
			public void onSensorChanged(SensorEvent event) {
				if (event.sensor.getType() == Sensor.TYPE_GYROSCOPE && gameState == GameState.NORMAL && !ButtonsMapping && useGyroscope && enableTouchController) {
					float axisX = event.values[0];
					float axisY = event.values[1];
					float axisZ = event.values[2];
					shiftAxisValue(AXIS_LOOK_LR, axisX * MULT_VIEW_GYROSCOPE * gyroSensibility);
					shiftAxisValue(AXIS_LOOK_UD, -axisY * MULT_VIEW_GYROSCOPE * gyroSensibility);
				}
			}

			@Override
			public void onAccuracyChanged(Sensor sensor, int accuracy) {
			}
		};
		
		startGame();

		updateSoftKeyboardVisible();

		keyboardHeightProvider = new KeyboardHeightProvider(this);

		executeShell("net_WifiIP=\""+getWifiIP()+"\"");
		//setupTouchControls();
//		getWindow().getDecorView().getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
//			@Override
//			public boolean onPreDraw() {
//				return true;
//			}
//		});

//		getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
//			@Override
//			public void onGlobalLayout() {
//
//			}
//		});
	}

	public void AimAssistState() {
		if (!useAimAssist) {
			executeShell("plr_fAutoAimSensitivity=0.0f;");		
			Log.wtf(TAG, "AimAssist disabled");
		}
	}

	public void DinamicUI() {
		if ("On".equalsIgnoreCase(din_uiScale)) {
			uiScale = Utils.convertDpToPixel(1.0f, this) * glSurfaceView.getScale();
			Log.wtf(TAG, "Dinamic UI Enabled");
		} else if ("Off".equalsIgnoreCase(din_uiScale)) {
			uiScale = 1.0f;
			Log.wtf(TAG, "Dinamic UI Disabled");
		} else {
			uiScale = Utils.convertDpToPixel(1.0f, this) * glSurfaceView.getScale();
			Log.wtf(TAG, "Dinamic UI Enabled");
		}
	}

	public void drawBanner() {
		if ("On".equalsIgnoreCase(ui_drawBanner)) {
			executeShell("ui_drawBanner=1;");
			Log.wtf(TAG, "DrawBanner Enabled");
		} else if ("Off".equalsIgnoreCase(ui_drawBanner)) {
			executeShell("ui_drawBanner=0;");
			Log.wtf(TAG, "DrawBanner Disabled");
		} else {
			executeShell("ui_drawBanner=1;");
			Log.wtf(TAG, "DrawBanner Enabled");
		}
	}

	public void updateSoftKeyboardVisible() {
        boolean wasVisible = enableTouchController;
		enableTouchController = false;
		if (gameState == GameState.NORMAL) {
			if ("Yes".equalsIgnoreCase(showTouchController)) {
				enableTouchController = true;
			} else if ("No".equalsIgnoreCase(showTouchController)) {
				enableTouchController = false;
			} else {
				enableTouchController = !hasPhysicalController();
			}
		}
		if(ButtonsMapping && gameState==GameState.NORMAL)enableTouchController=true;
        if (wasVisible && !enableTouchController && gameState == GameState.NORMAL) releaseTouchInput();
        int keyboardVisibility = enableTouchController ? View.VISIBLE : View.INVISIBLE;

		ConstraintLayout constraintView = findViewById(R.id.constraint_content);
		ViewGroup parent = (ViewGroup) constraintView;

		if (parent != null) {
			for(int i=0; i < parent.getChildCount(); i++) {
				View child = parent.getChildAt(i);
                child.setVisibility(keyboardVisibility);
                child.setAlpha(1f);
                if(ButtonsMapping && (child.getId()==R.id.buttonConsole || child.getId()==R.id.buttonLoad || child.getId()==R.id.buttonSave || child.getId()==R.id.settingsBtn))child.setVisibility(View.INVISIBLE);

				if (child instanceof Button && !(child instanceof ButtonView)) {
					if (child.getId() == R.id.buttonTouchTools || child.getId() == R.id.buttonApply
						|| child.getId() == R.id.buttonPlus 
							|| child.getId() == R.id.buttonMinus) {
						child.setVisibility(enableTouchController && ButtonsMapping ? View.VISIBLE : View.GONE);
					}
				} 
			}
		}
		
		try {
			ButtonView bomb = findViewById(R.id.input_SeriousBomb);
			if (bomb != null) {
				bomb.setVisibility(View.INVISIBLE);
			}
		} finally {}
		
		if (parent != null) {
			for(int i=0; i < parent.getChildCount(); i++) {
				View child = parent.getChildAt(i);
				if (child instanceof ButtonView) {
					ButtonView btn = (ButtonView) child;
					if (btn != null) {
						String key = btn.getKeycode();
						int currentBombs = bombs;
						if ("SeriousBomb".equals(key)) {
							btn.setVisibility(enableTouchController && variant()==GameVariant.TSE && (ButtonsMapping || currentBombs != 0) ? View.VISIBLE : View.INVISIBLE);
							break;
						}
					}
				}
			}
		} 
		
		Button settingsBtn = findViewById(R.id.settingsBtn);
		settingsBtn.getBackground().setAlpha(255 - transparency);
		
		Button buttonConsole = findViewById(R.id.buttonConsole);
		buttonConsole.getBackground().setAlpha(255 - transparency);
		
		Button buttonLoad = findViewById(R.id.buttonLoad);
		buttonLoad.getBackground().setAlpha(255 - transparency);
		
		Button buttonSave = findViewById(R.id.buttonSave);
		buttonSave.getBackground().setAlpha(255 - transparency);
		
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
		getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

		if (gameState == GameState.MENU || gameState == GameState.CONSOLE) {
			getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN);
		} else {
			getWindow().getDecorView().setSystemUiVisibility(
					View.SYSTEM_UI_FLAG_LAYOUT_STABLE |
							View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION |
							View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN |
							View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
							View.SYSTEM_UI_FLAG_FULLSCREEN |
							View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
		}

		if (gameState == GameState.CONSOLE) {
			if (glSurfaceView.requestFocus()) {
				inputMethodManager.showSoftInput(glSurfaceView, 0);
			}
		}
	}

	@Override
	protected void onStart() {
		super.onStart();
        if (glSurfaceView == null) return;
		sensorManager.registerListener(motionListener, sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE), 10000);
		EventBus.getDefault().register(this);
		keyboardHeightProvider.addKeyboardListener(listener);
	}

	@Override
	protected void onStop() {
		super.onStop();
        if (glSurfaceView == null) return;
		sensorManager.unregisterListener(motionListener);
		EventBus.getDefault().unregister(this);
		keyboardHeightProvider.removeKeyboardListener(listener);
	}

    @Override
    protected void onDestroy() {
        if (gameInputManager != null && gameInputListener != null) {
            gameInputManager.unregisterInputDeviceListener(gameInputListener);
        }
        super.onDestroy();
        // A native engine cannot be safely initialized twice in one process.
        if (isFinishing() && isGameStarted) android.os.Process.killProcess(android.os.Process.myPid());
        else if (!isGameStarted) GamePaths.unlockUnstartedRuntime();
    }

	@Subscribe(sticky = true, threadMode = ThreadMode.MAIN)
	public void onFatalError(final ErrorEvent event) {
		AlertDialog.Builder dlgAlert = new AlertDialog.Builder(this);
		dlgAlert.setMessage(event.message);
		dlgAlert.setTitle(R.string.ui_fatal_title);
		dlgAlert.setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				if (event.fatal) {
                    finish();
					System.exit(1);
				}
			}
		});
		dlgAlert.setCancelable(false);
		dlgAlert.create().show();
	}

	@Subscribe(sticky = true, threadMode = ThreadMode.MAIN)
	public void onConsoleVisibilityChange(StateChangeEvent event) {
		if (gameState != event.state) {
            if(controllerInput!=null)controllerInput.clear();
            if(gameState==GameState.NORMAL)releaseTouchInput();
            clearComputerInput();
            if(ButtonsMapping && event.state!=GameState.NORMAL)cancelTouchEdit();
        }
        gameState = event.state;
        maybeEditTouch();
		if (event.bombs > 0) {
			bombs = event.bombs;
		} else {
			bombs = 0;
		}
		updateSoftKeyboardVisible();
	}

	@Subscribe(threadMode = ThreadMode.MAIN)
	public void openSettings(OpenSettingsEvent event) {
		startActivity(new Intent(this, variant().settingsActivity()));
	}

	@Subscribe(threadMode = ThreadMode.MAIN)
	public void editText(final EditTextEvent event) {
		AlertDialog.Builder builder = new AlertDialog.Builder(this);

		// Set up the input
		final EditText input = new EditText(this);
		input.setText(event.defaultText);
		builder.setView(input);

		// Set up the buttons
		builder.setPositiveButton("OK", new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				nConfirmEditText(input.getText().toString());
			}
		});
		builder.setNegativeButton("Cancel", new DialogInterface.OnClickListener() {
			@Override
			public void onClick(DialogInterface dialog, int which) {
				dialog.cancel();
				nCancelEditText();
			}
		});

		builder.show();
	}

	@Override
	protected void onResume() {
		super.onResume();
        if (glSurfaceView == null) return;
		// hide verything from the screen
		setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE);

		foreground = true;
        com.seriousandroid.graphics.PerformanceEvaluator.foreground(true);
        if (controllerInput != null) controllerInput.clear();
        if (isGameStarted) {
			glSurfaceView.start();
		}

		glSurfaceView.syncOptions();
		syncOptions();
		keyboardHeightProvider.onResume();
        maybeEditTouch();
	}

	@Override
	protected void onPause() {
		super.onPause();
        foreground = false;
        clearComputerInput();
        releaseTouchInput();
        com.seriousandroid.graphics.PerformanceEvaluator.foreground(false);
        if (controllerInput != null) controllerInput.clear();
        if (glSurfaceView == null) return;
		glSurfaceView.stop();
		executeShell("HideConsole();");
		executeShell("HideComputer();");
		executeShell("SaveOptions();");
		keyboardHeightProvider.onPause();
	}

	@Subscribe(threadMode = ThreadMode.MAIN)
	public void restartEvent(RestartEvent event) {
		final MainActivity context = MainActivity.this;
		runOnUiThread(new Runnable() {
			public void run() {
				ProgressDialog dialog = new ProgressDialog(context);
				dialog.setProgressStyle(ProgressDialog.STYLE_SPINNER);
				dialog.setTitle("SeriousSam");
				dialog.setMessage(getString(R.string.ui_restart));
				dialog.setCancelable(false);
				dialog.setMax(0);
				dialog.show();
			}
		});
		new Handler().postDelayed(new Runnable() {
			public void run() {
				// restart
				PendingIntent mPendingIntent = PendingIntent.getActivity(MainActivity.this, 1000, getIntent(), PendingIntent.FLAG_CANCEL_CURRENT | PendingIntent.FLAG_IMMUTABLE);
				AlarmManager mgr = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
				mgr.set(AlarmManager.RTC, System.currentTimeMillis() + 100, mPendingIntent);
				System.exit(0);
			}
		}, 1000);
	}


    private void computerAxis(Set<Integer> next, Set<Integer> previous, int action, float value) {
        if (NetricsaInputState.pressed(value, previous.contains(action))) next.add(action);
    }

    @Override public boolean dispatchGenericMotionEvent(MotionEvent ev) {
        boolean joystick = foreground && isGameStarted
                && ev.getActionMasked() == MotionEvent.ACTION_MOVE
                && ev.isFromSource(InputDevice.SOURCE_JOYSTICK)
                && ControllerDevices.isController(ev.getDevice());
        if (joystick) observeController(ev.getDeviceId());
        if (joystick && gameState == GameState.MENU) {
            int id = ev.getDeviceId();
            Set<Integer> previous = netricsaAxes.getOrDefault(id, Collections.emptySet());
            Set<Integer> next = new LinkedHashSet<>();
            float x = ev.getAxisValue(MotionEvent.AXIS_X), y = ev.getAxisValue(MotionEvent.AXIS_Y);
            float hx = ev.getAxisValue(MotionEvent.AXIS_HAT_X), hy = ev.getAxisValue(MotionEvent.AXIS_HAT_Y);
            if (Math.abs(hx) >= .35f || Math.abs(hy) >= .35f) { x = hx; y = hy; }
            if (Math.abs(x) > Math.abs(y)) { computerAxis(next, previous, VK_LEFT, -x); computerAxis(next, previous, VK_RIGHT, x); }
            else { computerAxis(next, previous, VK_UP, -y); computerAxis(next, previous, VK_DOWN, y); }
            netricsaAxes.put(id, next);
            computerInput(id).motion(next, android.os.SystemClock.uptimeMillis(), this::computerKey);
            return true;
        }
        if (joystick && gameState == GameState.COMPUTER) {
            int id = ev.getDeviceId();
            Set<Integer> previous = netricsaAxes.getOrDefault(id, Collections.emptySet());
            Set<Integer> next = new LinkedHashSet<>();
            float hx = ev.getAxisValue(MotionEvent.AXIS_HAT_X), hy = ev.getAxisValue(MotionEvent.AXIS_HAT_Y);
            float x = ev.getAxisValue(MotionEvent.AXIS_X), y = ev.getAxisValue(MotionEvent.AXIS_Y);
            // Prioriza la cruceta para no procesar dos veces su señal.
            if (Math.abs(hx) >= .35f || Math.abs(hy) >= .35f) { x = hx; y = hy; }
            if (Math.abs(x) >= Math.abs(y)) {
                computerAxis(next, previous, 219, -x);
                computerAxis(next, previous, 221, x);
            } else {
                computerAxis(next, previous, VK_UP, -y);
                computerAxis(next, previous, VK_DOWN, y);
            }
            float l = ControllerProfile.axisValue(ev, MotionEvent.AXIS_LTRIGGER);
            float r = ControllerProfile.axisValue(ev, MotionEvent.AXIS_RTRIGGER);
            computerAxis(next, previous, VK_PRIOR, l);
            computerAxis(next, previous, VK_NEXT, r);
            // Right stick also scrolls pages; give triggers priority.
            if (l < .35f && r < .35f) {
                float ry = ControllerProfile.axisValue(ev, MotionEvent.AXIS_RZ);
                computerAxis(next, previous, VK_PRIOR, -ry);
                computerAxis(next, previous, VK_NEXT, ry);
            }
            netricsaAxes.put(id, next);
            computerInput(id).motion(next, android.os.SystemClock.uptimeMillis(), this::computerKey);
            return true;
        }
        if (foreground && isGameStarted && gameState == GameState.NORMAL && !ButtonsMapping && controllerInput != null
                && controllerInput.motion(ev,deadZone,ctrlAimSensibility)) return true;
        return super.dispatchGenericMotionEvent(ev);
    }

    @NonNull
    private static String getLibDir(Context context) {
        return context.getApplicationInfo().nativeLibraryDir;
    }

    @NonNull
    private File getHomeDir() {
        return GamePaths.home(this, variant());
    }

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		int keyCode = event.getKeyCode();
        if (!isGameStarted || !foreground) return super.dispatchKeyEvent(event);
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0
                && event.getDevice() != null && (KeyEvent.isGamepadButton(keyCode)
                || Utils.isPhysicalController(event.getDevice())
                || event.isFromSource(InputDevice.SOURCE_GAMEPAD))) {
            observeController(event.getDeviceId());
        }
        if (ButtonsMapping && com.seriousandroid.input.ControllerDevices.isController(event.getDevice())) return true;
        if (controllerInput != null && gameState == GameState.NORMAL && controllerInput.key(event)) return true;
        if (gameState == GameState.MENU || gameState == GameState.CONSOLE) {
            boolean pause = controllerInput != null && controllerInput.matchesKey(event,"Pause");
            boolean console = controllerInput != null && controllerInput.matchesKey(event,"Console");
            if (pause || console) {
                if (event.getAction()==KeyEvent.ACTION_DOWN && event.getRepeatCount()==0) {
                    if (gameState == GameState.CONSOLE) { executeShell("HideConsole();"); keyboardHeightProvider.hideKeyboard(); }
                    else if (pause) executeShell("GoMenuBack();");
                    else executeShell("sam_bToggleConsole=1;");
                }
                return true;
            }
        }
		if (keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
			if (!useVolumeKeys) {
				return false;			
			} else {
				switch(event.getAction()) {
					case KeyEvent.ACTION_DOWN:
						nTouchKeyEvent(volumeUpKey, 1);
						return true;
					case KeyEvent.ACTION_UP:
						nTouchKeyEvent(volumeUpKey, 0);
						return true;
				}
			}
		}
		
		if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN) {
			if (!useVolumeKeys) {
				return false;			
			} else {
				switch(event.getAction()) {
					case KeyEvent.ACTION_DOWN:
						nTouchKeyEvent(volumeDownKey, 1);
						return true;
					case KeyEvent.ACTION_UP:
						nTouchKeyEvent(volumeDownKey, 0);
						return true;
				}
			}
		}
		
        if (gameState == GameState.MENU && ControllerDevices.isController(event.getDevice())) {
            int direction = 0;
            switch(keyCode) {
                case KeyEvent.KEYCODE_DPAD_UP: direction = VK_UP; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: direction = VK_DOWN; break;
                case KeyEvent.KEYCODE_DPAD_LEFT: direction = VK_LEFT; break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: direction = VK_RIGHT; break;
            }
            if (direction != 0) {
                computerInput(event.getDeviceId()).key(keyCode, direction, event.getAction() == KeyEvent.ACTION_DOWN,
                        event.getRepeatCount() != 0, android.os.SystemClock.uptimeMillis(), this::computerKey);
                return true;
            }
        }
		if (gameState == GameState.MENU || gameState == GameState.CONSOLE) {
			executeShell("input_iIsShiftPressed = " + (event.isShiftPressed() ? 1 : 0));
			if (event.getAction() == KeyEvent.ACTION_DOWN) {

				// La entrada normal no necesita escritura por evento en el registro.

				switch (keyCode) {
					case KeyEvent.KEYCODE_DPAD_DOWN:
						executeShell("MenuEvent(" + VK_DOWN + ")");
						break;
					case KeyEvent.KEYCODE_DPAD_RIGHT:
						executeShell("MenuEvent(" + VK_RIGHT + ")");
						break;
					case KeyEvent.KEYCODE_DPAD_UP:
						executeShell("MenuEvent(" + VK_UP + ")");
						break;
					case KeyEvent.KEYCODE_DPAD_LEFT:
						executeShell("MenuEvent(" + VK_LEFT + ")");
						break;
					case KeyEvent.KEYCODE_MOVE_HOME:
						executeShell("MenuEvent(" + VK_HOME + ")");
						break;
					case KeyEvent.KEYCODE_MOVE_END:
						executeShell("MenuEvent(" + VK_END + ")");
						break;
					case KeyEvent.KEYCODE_DEL:
						executeShell("MenuEvent(" + VK_BACK + ")");
						break;
					case KeyEvent.KEYCODE_FORWARD_DEL:
						executeShell("MenuEvent(" + VK_DELETE + ")");
						break;
					case KeyEvent.KEYCODE_ENTER:
					case KeyEvent.KEYCODE_NUMPAD_ENTER:
					case KeyEvent.KEYCODE_BUTTON_A:
						executeShell("MenuEvent(" + VK_RETURN + ")");
						break;
					case KeyEvent.KEYCODE_BUTTON_B:
					case KeyEvent.KEYCODE_ESCAPE:
					case KeyEvent.KEYCODE_BACK:
						executeShell("GoMenuBack()");
						break;
					case KeyEvent.KEYCODE_F1:
						executeShell("MenuEvent(" + VK_F1 + ")");
						break;
					case KeyEvent.KEYCODE_F2:
						executeShell("MenuEvent(" + VK_F2 + ")");
						break;
					case KeyEvent.KEYCODE_F3:
						executeShell("MenuEvent(" + VK_F3 + ")");
						break;
					case KeyEvent.KEYCODE_F4:
						executeShell("MenuEvent(" + VK_F4 + ")");
						break;
					case KeyEvent.KEYCODE_F5:
						executeShell("MenuEvent(" + VK_F5 + ")");
						break;
					case KeyEvent.KEYCODE_F6:
						executeShell("MenuEvent(" + VK_F6 + ")");
						break;
					case KeyEvent.KEYCODE_F7:
						executeShell("MenuEvent(" + VK_F7 + ")");
						break;
					case KeyEvent.KEYCODE_F8:
						executeShell("MenuEvent(" + VK_F8 + ")");
						break;
					case KeyEvent.KEYCODE_F9:
						executeShell("MenuEvent(" + VK_F9 + ")");
						break;
					case KeyEvent.KEYCODE_F10:
						executeShell("MenuEvent(" + VK_F10 + ")");
						break;
					case KeyEvent.KEYCODE_F11:
						executeShell("MenuEvent(" + VK_F11 + ")");
						break;
					case KeyEvent.KEYCODE_F12:
						executeShell("MenuEvent(" + VK_F12 + ")");
						break;
					case KeyEvent.KEYCODE_TAB:
						executeShell("MenuEvent(" + VK_TAB + ")");
						break;
					case KeyEvent.KEYCODE_PAGE_UP:
						executeShell("MenuEvent(" + VK_PRIOR + ")");
						break;
					case KeyEvent.KEYCODE_PAGE_DOWN:
						executeShell("MenuEvent(" + VK_NEXT + ")");
						break;
				}
			}
        } else if (gameState == GameState.COMPUTER) {
            int action = 0;
            if (event.getAction() == KeyEvent.ACTION_UP) {
                computerInput(event.getDeviceId()).key(keyCode, 0, false, false,
                        android.os.SystemClock.uptimeMillis(), this::computerKey);
                return true;
            }
            if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) return true;
            if (controllerInput != null && (controllerInput.matchesKey(event,"Computer")
                    || controllerInput.matchesKey(event,"Pause"))) action = VK_ESCAPE;
            else switch (keyCode) {
                case KeyEvent.KEYCODE_BUTTON_B: case KeyEvent.KEYCODE_ESCAPE: case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_BUTTON_START: action=VK_ESCAPE; break;
                case KeyEvent.KEYCODE_DPAD_UP: action=VK_UP; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: action=VK_DOWN; break;
                case KeyEvent.KEYCODE_DPAD_LEFT: action=219; break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: action=221; break;
                case KeyEvent.KEYCODE_BUTTON_L1: action=VK_LEFT; break;
                case KeyEvent.KEYCODE_BUTTON_R1: action=VK_RIGHT; break;
                case KeyEvent.KEYCODE_BUTTON_L2: case KeyEvent.KEYCODE_PAGE_UP: action=VK_PRIOR; break;
                case KeyEvent.KEYCODE_BUTTON_R2: case KeyEvent.KEYCODE_PAGE_DOWN: action=VK_NEXT; break;
                case KeyEvent.KEYCODE_BUTTON_A: case KeyEvent.KEYCODE_ENTER: action=VK_RETURN; break;
                case KeyEvent.KEYCODE_BUTTON_X: case KeyEvent.KEYCODE_SPACE: action=VK_SPACE; break;
                case KeyEvent.KEYCODE_BUTTON_Y: action='5'; break;
            }
            if (action != 0) computerInput(event.getDeviceId()).key(keyCode, action, true, false,
                    android.os.SystemClock.uptimeMillis(), this::computerKey);
            return true;
		} else if (gameState != GameState.INTRO) {
			if (event.getRepeatCount() == 0) {
				if (event.getAction() == KeyEvent.ACTION_DOWN) {
					if (keyCode == KeyEvent.KEYCODE_ESCAPE) {
						executeShell("sam_bMenu=1;");
					}
					nDispatchKeyEvent(keyCode, 1);
				}
				if (event.getAction() == KeyEvent.ACTION_UP) {
					nDispatchKeyEvent(keyCode, 0);
				}
			}
		}
		int unicodeChar = event.getUnicodeChar();
		if (event.getAction() == KeyEvent.ACTION_DOWN && unicodeChar > 0) {
			executeShell("MenuChar(" + unicodeChar + ")");
		}
		return true;
	}


	// ui listeners
	public void showMenu(View view) {
		executeShell("sam_bMenu=1;");
		executeShell("net_WifiIP=\""+getWifiIP()+"\"");
	}

	public void doProfiling(View view) {
		executeShell("RecordProfile();");
	}

	public void doConsole(View view) {
		executeShell("ToggleConsole();");
	}

	public void keyboardHidden() {
		executeShell("HideConsole();");
	}

	public void doQuickLoad(View view) {
		executeShell("gam_bQuickLoad=1;");
	}

	public void doQuickSave(View view) {
		executeShell("gam_bQuickSave=1;");
	}
	
    public void changeButtonSize(String mode) {
        if(!ButtonsMapping||selectedTouchControl==null)return;
        View v=selectedTouchControl;View parent=(View)v.getParent();
        int step=(int)Utils.convertDpToPixel(8,this)*(mode.equals("+")?1:-1);
        int min=(int)Utils.convertDpToPixel(v instanceof JoystickView?100:44,this);
        int max=Math.max(min,Math.min(parent.getWidth(),parent.getHeight())/2);
        ViewGroup.LayoutParams lp=v.getLayoutParams();
        int size=Math.max(min,Math.min(max,v.getWidth()+step));lp.width=size;lp.height=size;v.setLayoutParams(lp);
        v.post(()->moveTouchControl(v,v.getX(),v.getY()));
    }
    public void btnApply(View view) {
        if(!ButtonsMapping)return;
        if(!generateTouchControlsJson())return;
        ButtonsMapping=false;
        if(selectedTouchControl!=null)selectedTouchControl.setSelected(false);
        selectedTouchControl=null;updateSoftKeyboardVisible();
        Toast.makeText(this,R.string.touch_saved,Toast.LENGTH_SHORT).show();
    }

    private static final String[] EXTRA_TOUCH_ACTIONS={"Fire","Use","Jump","Crouch","Reload","PrevWeapon","NextWeapon","Flip","SeriousBomb","Computer","Tab","ZoomIn","ZoomOut"};
    public void btnTouchTools(View view) {
        if(!ButtonsMapping)return;
        String[] choices={getString(R.string.touch_add),getString(R.string.touch_remove),getString(R.string.ui_touch_opacity),getString(R.string.touch_cancel_changes)};
        new AlertDialog.Builder(this).setTitle(R.string.touch_tools).setItems(choices,(d,w)->{
            if(w==0)addTouchButton();
            else if(w==1){if(selectedTouchControl instanceof ButtonView){((ViewGroup)selectedTouchControl.getParent()).removeView(selectedTouchControl);selectedTouchControl=null;}}
            else if(w==2) editControlOpacity();
            else cancelTouchEdit();
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void editControlOpacity() {
        View selected = selectedTouchControl;
        if (!(selected instanceof ButtonView) && !(selected instanceof JoystickView)) {
            Toast.makeText(this, R.string.ui_touch_select, Toast.LENGTH_SHORT).show();
            return;
        }
        Integer value = selected instanceof ButtonView ? ((ButtonView)selected).getOpacityOverride()
                : ((JoystickView)selected).getOpacityOverride();
        android.widget.LinearLayout panel = new android.widget.LinearLayout(this);
        panel.setOrientation(android.widget.LinearLayout.VERTICAL);
        int pad = (int)Utils.convertDpToPixel(20, this);
        panel.setPadding(pad, pad, pad, pad);
        android.widget.CheckBox inherit = new android.widget.CheckBox(this);
        inherit.setText(R.string.ui_touch_inherit); inherit.setChecked(value == null);
        panel.addView(inherit);
        android.widget.TextView label = new android.widget.TextView(this);
        panel.addView(label);
        android.widget.SeekBar slider = new android.widget.SeekBar(this);
        slider.setMax(100); slider.setProgress(value == null ? 100-GameRuntime.preferences(this).getInt("input_opacity",50) : value);
        slider.setEnabled(value != null); label.setText(slider.getProgress()+"%"); panel.addView(slider);
        inherit.setOnCheckedChangeListener((v, checked) -> slider.setEnabled(!checked));
        slider.setOnSeekBarChangeListener(new android.widget.SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(android.widget.SeekBar bar,int progress,boolean user) { label.setText(progress+"%"); }
            public void onStartTrackingTouch(android.widget.SeekBar bar) {}
            public void onStopTrackingTouch(android.widget.SeekBar bar) {}
        });
        new AlertDialog.Builder(this).setTitle(R.string.ui_touch_opacity).setView(panel)
                .setPositiveButton(android.R.string.ok,(d,w)->{
                    Integer opacity = inherit.isChecked() ? null : slider.getProgress();
                    if (selected instanceof ButtonView) ((ButtonView)selected).setOpacityOverride(opacity);
                    else ((JoystickView)selected).setOpacityOverride(opacity);
                }).setNegativeButton(android.R.string.cancel,null).show();
    }

    private void addTouchButton() {
        ViewGroup parent=findViewById(R.id.constraint_content);java.util.Set<String> used=new java.util.HashSet<>();
        for(int i=0;i<parent.getChildCount();i++)if(parent.getChildAt(i) instanceof ButtonView)used.add(((ButtonView)parent.getChildAt(i)).getKeycode());
        List<String> actions=new ArrayList<>(),labels=new ArrayList<>();String[] names=getResources().getStringArray(R.array.profile_action_names);
        for(String a:EXTRA_TOUCH_ACTIONS){if(used.contains(a)|| (variant()==GameVariant.TFE&&"SeriousBomb".equals(a)))continue;
            actions.add(a);labels.add(names[java.util.Arrays.asList(com.seriousandroid.input.ControllerProfile.ACTIONS).indexOf(a)]);}
        if(actions.isEmpty())return;
        new AlertDialog.Builder(this).setTitle(R.string.touch_add).setItems(labels.toArray(new String[0]),(d,w)->{
            int size=(int)Utils.convertDpToPixel(64,this);
            ButtonView b=createTouchButton("",parent.getWidth()/2f-size/2f,parent.getHeight()/2f-size/2f,size,size,actions.get(w));
            if(b!=null){selectTouchControl(b);for(int id:new int[]{R.id.buttonApply,R.id.buttonPlus,R.id.buttonMinus,R.id.buttonTouchTools})findViewById(id).bringToFront();}
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private void cancelTouchEdit(){
        if(!ButtonsMapping)return;
        if(selectedTouchControl!=null)selectedTouchControl.setSelected(false);selectedTouchControl=null;
        try{restoreControls();}catch(Exception e){Toast.makeText(this,e.toString(),Toast.LENGTH_LONG).show();}
        ButtonsMapping=false;updateSoftKeyboardVisible();
    }
    private void removeLayoutControls(){
        ViewGroup parent=findViewById(R.id.constraint_content);
        for(int i=parent.getChildCount()-1;i>=0;i--)if(parent.getChildAt(i) instanceof ButtonView)parent.removeViewAt(i);
    }
    private void restoreControls() throws IOException {
        File jsonFile=new File(getHomeDir(),"MobileControls/TouchControls.json");
        ButtonSet[] saved=new Gson().fromJson(new String(new android.util.AtomicFile(jsonFile).readFully(),java.nio.charset.StandardCharsets.UTF_8),ButtonSet[].class);
        if(saved==null||saved.length==0||saved.length>64)throw new IOException("Invalid touch layout");
        int joystickCount=0;
        for(ButtonSet item:saved){
            if(item==null||!Float.isFinite(item.x)||!Float.isFinite(item.y))throw new IOException("Invalid touch position");
            if("Joystick".equals(item.type)){joystickCount++;if(item.w<0||item.h<0||item.w>8192||item.h>8192)throw new IOException("Invalid joystick size");}
            else if("BitmapButton".equals(item.type)){
                if(item.w<=0||item.h<=0||item.w>8192||item.h>8192||item.action==null||item.bitmap==null||(!item.bitmap.isEmpty()&&getResources().getIdentifier(item.bitmap,"drawable",getPackageName())==0))throw new IOException("Invalid touch button");
            }else throw new IOException("Invalid control type");
        }
        if(joystickCount!=1)throw new IOException("Invalid joystick count");
        removeLayoutControls();
        for(ButtonSet item:saved){
            if("BitmapButton".equals(item.type)){
                if(variant()!=GameVariant.TFE||!"SeriousBomb".equals(item.action)) {
                    ButtonView button = createTouchButton(item.bitmap,item.x,item.y,item.h,item.w,item.action);
                    if(button!=null) button.setOpacityOverride(item.opacity);
                }
            }else{
                JoystickView joystick=findViewById(R.id.input_overlay);
                if(item.w>0&&item.h>0){ViewGroup.LayoutParams lp=joystick.getLayoutParams();lp.width=item.w;lp.height=item.h;joystick.setLayoutParams(lp);}
                joystick.setOpacityOverride(item.opacity);
                joystick.setX(item.x);joystick.setY(item.y);joystick.post(()->moveTouchControl(joystick,joystick.getX(),joystick.getY()));
            }
        }
    }

	public List<View> getAllButtons(ViewGroup layout){
			List<View> btn = new ArrayList<>();
			for(int i =0; i< layout.getChildCount(); i++){
				View v =layout.getChildAt(i);
				btn.add((View) v);
			}
			return btn;
	}

    boolean generateTouchControlsJson() {
        ViewGroup parent=findViewById(R.id.constraint_content);
        File folder=new File(getHomeDir(),"MobileControls");
        android.util.AtomicFile file=new android.util.AtomicFile(new File(folder,"TouchControls.json"));
        ArrayList<ButtonSet> buttons=new ArrayList<>();
        FileOutputStream out=null;
        try {
            GamePaths.mkdir(folder);
            for(int i=0;i<parent.getChildCount();i++) {
                View child=parent.getChildAt(i);
                if(child instanceof ButtonView){
                    ButtonView btn=(ButtonView)child;
                    if("SeriousBomb".equals(btn.getKeycode())&&variant()==GameVariant.TFE)continue;
                    String bitmap=btn.getBitmap()>0?getResources().getResourceEntryName(btn.getBitmap()):"";
                    ButtonSet item = new ButtonSet("BitmapButton",btn.getX(),btn.getY(),btn.getLayoutParams().height>0?btn.getLayoutParams().height:btn.getHeight(),btn.getLayoutParams().width>0?btn.getLayoutParams().width:btn.getWidth(),bitmap,btn.getKeycode());
                    item.opacity = btn.getOpacityOverride(); buttons.add(item);
                }else if(child instanceof JoystickView){
                    ButtonSet item = new ButtonSet("Joystick",child.getX(),child.getY(),child.getHeight(),child.getWidth(),"","");
                    item.opacity = ((JoystickView)child).getOpacityOverride(); buttons.add(item);
                }
            }
            out=file.startWrite();out.write(new GsonBuilder().setPrettyPrinting().create().toJson(buttons).getBytes(java.nio.charset.StandardCharsets.UTF_8));file.finishWrite(out);return true;
        }catch(Exception e){if(out!=null)file.failWrite(out);Toast.makeText(this,e.toString(),Toast.LENGTH_LONG).show();return false;}
    }

	void setupTouchControls() {
		File homeDir = getHomeDir();
		File controlsFolder = new File(homeDir + "/MobileControls");
		if (!controlsFolder.exists()) controlsFolder.mkdirs();
		
		String jsonF = controlsFolder  + "/TouchControls.json";
		File jsonFile = new File(jsonF);
		
		if (!jsonFile.exists()) {
			generateTouchControlsJson();
		} else {
            try{restoreControls();}catch(Exception e){Log.e(TAG,"Invalid saved touch layout; retaining defaults",e);}
		}
		ControlsInitialized = true;
		updateSoftKeyboardVisible();
        maybeEditTouch();
	}

	public void createTextButton(String text, float x, float y, String keyCode, int id) {
		ConstraintLayout constraintView = findViewById(R.id.constraint_content);
		Button btn = new Button(this);
		btn.setLayoutParams(new ConstraintLayout.LayoutParams(ConstraintLayout.LayoutParams.WRAP_CONTENT, ConstraintLayout.LayoutParams.WRAP_CONTENT));
		btn.setX(x);
		btn.setY(y);
		btn.setText(text);
		btn.setId(id);
		constraintView.addView(btn);
		btn.setVisibility(View.VISIBLE);
		btn.setOnTouchListener(new MyBtnListener(keyCode));
	}

	public void InitBitmapButton(String bitmap, float x, float y, int h, int w, String keyCode) {createTouchButton(bitmap,x,y,h,w,keyCode);}
    private ButtonView createTouchButton(String bitmap,float x,float y,int h,int w,String keyCode){
		ConstraintLayout constraintView = findViewById(R.id.constraint_content);
		try {
			ButtonView btn = new ButtonView(this);
			btn.setKeycode(keyCode);
			btn.setOnTouchListener(new MyBtnListener(keyCode));
			int bitmapId = bitmap.isEmpty()?0:getResources().getIdentifier(bitmap, "drawable",this.getPackageName());
			ConstraintLayout.LayoutParams layoutParams = new ConstraintLayout.LayoutParams(w, h);
            layoutParams.leftToLeft=0;
            layoutParams.topToTop=0;
			btn.setLayoutParams(layoutParams);
			btn.setX(x);
			btn.setY(y);
			btn.getLayoutParams().height = h;
			btn.getLayoutParams().width = w;
			if (bitmapId > 0) {
				btn.setBitmap(bitmapId);
			}
			btn.getBackground().setAlpha(255 - transparency);
			constraintView.addView(btn);
            btn.post(()->moveTouchControl(btn,x,y));
			btn.setVisibility(View.VISIBLE);return btn;
		} catch (Exception e) {Log.e(TAG,"Cannot create touch button",e);return null;}
	}
	
	public void btnPlus(View view) {
		changeButtonSize("+");
		//ConstraintLayout constraintView = findViewById(R.id.constraint_content);
		//float  centreX=constraintView.getX() + constraintView.getWidth()  / 2;
		//float centreY=constraintView.getY() + constraintView.getHeight() / 2;
		//InitBitmapButton(123, "ic_fire", centreX, centreY, 140, 140, "Tab");
		//createTextButton("Test", centreX, centreY, KeyEvent.KEYCODE_BUTTON_R1);
	}
	
	public void btnMinus(View view) {
		changeButtonSize("-");
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		if (hasFocus && glSurfaceView != null) {
			updateSoftKeyboardVisible();
		}
	}

	private void startGame() {
		if (!homeDir.exists()) homeDir.mkdirs();

		try {
			copyFolderOrFile("Scripts/Menu");
			copyFolderOrFile("Scripts/NetSettings");
			copyFolderOrFile("Classes/AdvancedItemClasses");
			copyFolderOrFile("Classes/AdvancedMonsterClasses");
		} catch (IOException e) {
			Log.e(TAG, "Error while copying resources", e);
		}

		SeriousSamSurface.initializeLibrary(homeDir.getAbsolutePath(), getLibDir(this),
                GamePaths.data(this, variant()).getAbsolutePath());
		isGameStarted = true;
		glSurfaceView.start();
	}

	public void syncOptions() {
		SharedPreferences preferences = GameRuntime.preferences(this);
		useGyroscope = preferences.getBoolean("use_gyroscope", false);
		showTouchController = preferences.getString("showTouchController", "Auto");
		gyroSensibility = preferences.getInt("gyro_sensibility", 50) / 100.f;
		aimViewSensibility = preferences.getInt("aimView_sensibility", 100) / 100.f;
		ctrlAimSensibility = preferences.getInt("ctrl_aimSensibility", 100) / 100.f;
		deadZone = preferences.getInt("ctrl_deadZone", 20) / 100.f;
		din_uiScale = preferences.getString("din_uiScale", "On");
		ui_drawBanner = preferences.getString("ui_drawBanner", "On");
		useAimAssist = preferences.getBoolean("useAimAssist", true);
		autoAimSens = preferences.getInt("autoAimSens", 100) / 100.f;
		useVolumeKeys = preferences.getBoolean("useVolumeKeys", false);
		volumeUpKey = preferences.getString("volumeUpAction", "PrevWeapon");
		volumeDownKey = preferences.getString("volumeDownAction", "NextWeapon");
		transparency = preferences.getInt("input_opacity", 50) * 255 / 100;
		DinamicUI();
		drawBanner();
		executeShell("plr_fAutoAimSensitivity=" + autoAimSens + ";");
		AimAssistState();		
		executeShell("hud_iStats=" + (preferences.getBoolean("hud_iStats", false) ? 2 : 0) + ";");
		executeShell("input_uiScale=" + uiScale + ";");
        int fpsCap = preferences.getInt("port_fps_limit", 0);
        if (fpsCap == 30 || fpsCap == 60 || fpsCap == 90 || fpsCap == 120 || fpsCap == 500)
            executeShell("sam_iMaxFPSActive=" + fpsCap + ";");
        String pendingPreset = preferences.getString("port_pending_preset", "");
        if (!pendingPreset.isEmpty()) {
            try {
                com.seriousandroid.graphics.GraphicsPresets.Preset preset = com.seriousandroid.graphics.GraphicsPresets.find(this,pendingPreset);
                if (preset != null) executeShell(preset.command());
                preferences.edit().remove("port_pending_preset").apply();
            } catch (Exception e) { Log.e(TAG,"Could not apply graphics preset",e); }
        }
		Log.wtf(TAG, "uiScale: " + uiScale);
		updateSoftKeyboardVisible();
	}
	
	@Subscribe(threadMode = ThreadMode.MAIN)
	public void updateUI(UpdateUIEvent event) {
		final MainActivity context = MainActivity.this;
		runOnUiThread(new Runnable() {
			public void run() {				
				if (gameState == GameState.NORMAL && !ControlsInitialized) { 
					ButtonView Fire = findViewById(R.id.input_fire);
					if (Fire!=null && Fire.getWidth()>0 && Fire.getHeight()>0 && !ControlsInitialized) {
						setupTouchControls();
					}
				}
			}
		});
	}
	
	private class MyBtnListener implements View.OnTouchListener {
		float lastX, lastY;
		private String btnToBind;
	
		public MyBtnListener() {
			this.btnToBind = "";
		}

		public MyBtnListener(String btnToBind) {
			this.btnToBind = btnToBind;
		}
		
		float dX, dY;
        boolean tracking;

		@Override
		public boolean onTouch(View v, MotionEvent event) {
            if(ButtonsMapping){
                if(v instanceof ButtonView){
                    if(event.getActionMasked()==MotionEvent.ACTION_DOWN){selectTouchControl(v);dX=v.getX()-event.getRawX();dY=v.getY()-event.getRawY();}
                    else if(event.getActionMasked()==MotionEvent.ACTION_MOVE)moveTouchControl(v,event.getRawX()+dX,event.getRawY()+dY);
                }return true;
            }
            if (!enableTouchController || gameState != GameState.NORMAL) { tracking=false; return true; }
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    getWindow().getDecorView().requestUnbufferedDispatch(event);
                    tracking=true;lastX=event.getX();lastY=event.getY();
                    if(!btnToBind.isEmpty())nTouchKeyEvent(btnToBind,1);return true;
                case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:
                    tracking=false;if(!btnToBind.isEmpty())nTouchKeyEvent(btnToBind,0);return true;
                case MotionEvent.ACTION_MOVE:
                    if(tracking){float x=event.getX(),y=event.getY();
                        shiftAxisValue(AXIS_LOOK_LR,-(x-lastX)*MULT_VIEW_TRACKER*aimViewSensibility);
                        shiftAxisValue(AXIS_LOOK_UD,-(y-lastY)*MULT_VIEW_TRACKER*aimViewSensibility);lastX=x;lastY=y;}
                    return true;
                default:return true;
            }
		}
	}

	public static void executeShell(String command) {
		nShellExecute(command);
	}

	private static native void setAxisValue(int key, float value);
	private static native void shiftAxisValue(int key, float value);
	private static native void nShellExecute(String command);
	private static native void nDispatchKeyEvent(int key, int isPressed);
	private static native void nTouchKeyEvent(String key, int isPressed);
	private static native void nConfirmEditText(String newText);
	private static native void nCancelEditText();
}
