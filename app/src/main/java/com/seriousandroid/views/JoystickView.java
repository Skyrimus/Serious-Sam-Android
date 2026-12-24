package com.seriousandroid.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import com.seriousandroid.GameRuntime;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import com.seriousandroid.Utils;

public class JoystickView extends View {
	private float sizePad;
	private float sizePadBg2;

	public static final int COLOR_PAD = 0xEEEEEEEE;
	public static final int COLOR_PAD2 = 0xEEEEEEEE;
	public static final int COLOR_BG = 0xFF1b1b1b;
	public static final int COLOR_BG2 = 0xFF343434;
	private Paint paintBgStroke = new Paint();
	private Paint paintPadFill = new Paint();
	private Paint paintPadStroke = new Paint();
	public float padPosX, padPosY, radius;
	public boolean ButtonsMapping = false;
	private float deltaX;
	private float deltaY;
	private Listener listener;
	private RadialGradient padShader;

	private final SharedPreferences preferences;
	private int transparency;
    private String skin;

	private SharedPreferences.OnSharedPreferenceChangeListener preferenceListener = new SharedPreferences.OnSharedPreferenceChangeListener() {
		@Override
		public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
			readPreferences();
		}
	};

	// La opacidad se compone en el lienzo de la vista, sin conservar un bitmap auxiliar.
    private Integer opacityOverride;
    public Integer getOpacityOverride() { return opacityOverride; }
    public void setOpacityOverride(Integer value) {
        opacityOverride = value == null ? null : Math.max(0, Math.min(100, value));
        invalidate();
    }
    private int drawAlpha() {
        return isSelected() ? 255 : opacityOverride == null ? 255 - transparency
                : Math.round(opacityOverride * 255f / 100f);
    }

	public JoystickView(Context context) {
		this(context, null);
	}

	public JoystickView(Context context, AttributeSet attrs) {
		super(context, attrs);

		preferences = GameRuntime.preferences(getContext());
		readPreferences();
	}

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        preferences.registerOnSharedPreferenceChangeListener(preferenceListener);
        readPreferences();
    }
    @Override protected void onDetachedFromWindow() {
        preferences.unregisterOnSharedPreferenceChangeListener(preferenceListener);
        super.onDetachedFromWindow();
    }

    private void readPreferences() {
		transparency = Math.max(0, Math.min(100, preferences.getInt("input_opacity", 50))) * 255 / 100;
        skin=preferences.getString("touch_skin","serious");invalidate();
	}

	@Override
	protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
		super.onMeasure(widthMeasureSpec, heightMeasureSpec);
		float width = MeasureSpec.getSize(widthMeasureSpec);
		float height = MeasureSpec.getSize(heightMeasureSpec);
		padPosX = width / 2;
		padPosY = height / 2;

		sizePadBg2 = Math.max(6,Math.min(width,height)*0.30f);
		sizePad = Math.max(3,sizePadBg2*.55f);

		paintPadFill.setStyle(Paint.Style.FILL);
		paintPadFill.setAntiAlias(true);
		paintPadFill.setFilterBitmap(true);
		paintPadFill.setColor(COLOR_PAD);

		paintBgStroke.setStyle(Paint.Style.STROKE);
		paintBgStroke.setAntiAlias(true);
		paintBgStroke.setFilterBitmap(true);
		paintBgStroke.setColor(Color.BLACK);
		paintBgStroke.setStrokeWidth(Utils.convertDpToPixel(3, getContext()));

		paintPadStroke.setStyle(Paint.Style.STROKE);
		paintPadStroke.setAntiAlias(true);
		paintPadStroke.setFilterBitmap(true);
		paintPadStroke.setColor(Color.BLACK);
		paintPadStroke.setStrokeWidth(Utils.convertDpToPixel(4, getContext()));
		paintPadStroke.setShadowLayer(Utils.convertDpToPixel(4, getContext()), 0, 0, Color.BLACK);

		radius = sizePad;
		padShader = new RadialGradient(0, 0, radius, new int[]{COLOR_PAD, COLOR_PAD2, COLOR_PAD}, new float[]{0, 0.7f, 1}, Shader.TileMode.MIRROR);
	}

	@Override
	@SuppressLint("CanvasSize")
	protected void onDraw(Canvas canvas) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        int alpha = drawAlpha();
        if (alpha == 0) return;
        int layer = alpha == 255 ? canvas.save()
                : canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), alpha);

		// Fondo del control.
		canvas.translate(padPosX, padPosY);

		// Stick.
		if (!ButtonsMapping) {
		canvas.translate(deltaX, deltaY);
		}
		paintPadFill.setShader("classic".equals(skin)?padShader:null);
        paintPadFill.setColor("minimal".equals(skin)?0x88666666:"classic".equals(skin)?COLOR_PAD:0xFFDFB600);
        paintPadStroke.setColor(isSelected()?Color.WHITE:"classic".equals(skin)?Color.BLACK:0xFFFFD000);
        if(!"classic".equals(skin)){
            paintBgStroke.setColor(isSelected()?Color.WHITE:"minimal".equals(skin)?0x88AAAAAA:0x88FFD000);
            canvas.save();canvas.translate(-deltaX,-deltaY);canvas.drawCircle(0,0,sizePadBg2,paintBgStroke);canvas.restore();
        }
		canvas.drawCircle(0, 0, sizePad, paintPadStroke);
		canvas.drawCircle(0, 0, sizePad, paintPadFill);

        canvas.restoreToCount(layer);
	}

	@Override
	@SuppressLint("ClickableViewAccessibility")
	public boolean onTouchEvent(MotionEvent event) {
		float sizePx = Math.max(1f, sizePad);
		float posX = event.getX();
		float posY = event.getY();
		int action = event.getAction();

		switch (action) {
			case MotionEvent.ACTION_DOWN:
			case MotionEvent.ACTION_MOVE:

				float deltaX = posX - padPosX;
				float deltaY = posY - padPosY;
				float distance = (float) Math.sqrt(deltaX * deltaX + deltaY * deltaY);

				if (action == MotionEvent.ACTION_DOWN && distance > sizePadBg2) {
					return false;
				}

				if (distance > sizePx) {
					deltaX = deltaX * sizePx / distance;
					deltaY = deltaY * sizePx / distance;
				}

				this.deltaX = deltaX;
				this.deltaY = deltaY;
				if(listener!=null)listener.onMove(-deltaX / sizePx, -deltaY / sizePx, event);

				invalidate();
				return true;

			case MotionEvent.ACTION_UP:
			case MotionEvent.ACTION_CANCEL:
				this.deltaX = 0;
				this.deltaY = 0;
				invalidate();
				if(listener!=null)listener.onMove(0, 0, event);
				return true;
		}
		return false;
	}

	public void setListener(Listener listener) {
		this.listener = listener;
	}

	public interface Listener {
		void onMove(float deltaX, float deltaY, MotionEvent ev);
	}
}
