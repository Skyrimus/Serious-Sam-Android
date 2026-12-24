package com.seriousandroid.views;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import com.seriousandroid.GameRuntime;
import android.util.AttributeSet;
import android.widget.Button;

import com.seriousandroid.R;
import com.seriousandroid.Utils;

@SuppressLint("AppCompatCustomView")
public class ButtonView extends Button {
	public static final int COLOR_PAD = 0xEEEEEEEE;
	private Bitmap buttonBitmap;
	private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final android.graphics.RectF iconBounds = new android.graphics.RectF();
    private Paint paintPadFill = new Paint();
	private Paint paintPadStroke = new Paint();
	public float centerX, centerY, radius;
	public int bitmapId;
	public String keycode;
	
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

	private final SharedPreferences preferences;
	private int transparency;
    private String skin;

	private SharedPreferences.OnSharedPreferenceChangeListener preferenceListener = new SharedPreferences.OnSharedPreferenceChangeListener() {
		@Override
		public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
			readPreferences();
		}
	};

	public ButtonView(Context context) {
		this(context, null);
	}

	public void setBitmap(int id) {
		bitmapId = id;
		buttonBitmap = BitmapFactory.decodeResource(getResources(), id);
        invalidate();
	}
	
	public int getBitmap() {
		return bitmapId;
	}
	
	public void setKeycode(String id) {
		keycode = id;
        setContentDescription(id);invalidate();
	}
	
	public String getKeycode() {
		return keycode;
	}
	
	public ButtonView(Context context, AttributeSet attrs) {
		super(context, attrs);

		setBackgroundColor(Color.TRANSPARENT);

		if (attrs != null) {
			TypedArray typedArray = context.obtainStyledAttributes(attrs, R.styleable.ButtonView);
			if (typedArray != null) {
				int buttonResId = typedArray.getResourceId(R.styleable.ButtonView_btnBitmap, -1);
				if (buttonResId > 0) {
					bitmapId = buttonResId;
					buttonBitmap = BitmapFactory.decodeResource(getResources(), buttonResId);
				}

				typedArray.recycle();
			}
		}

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
		centerX = width / 2;
		centerY = height / 2;
		radius = Math.min(width, height) / 2 - Utils.convertDpToPixel(4, getContext());

		paintPadFill.setStyle(Paint.Style.FILL);
		paintPadFill.setAntiAlias(true);
		paintPadFill.setFilterBitmap(true);
		paintPadFill.setColor(COLOR_PAD);

		paintPadStroke.setStyle(Paint.Style.STROKE);
		paintPadStroke.setAntiAlias(true);
		paintPadStroke.setFilterBitmap(true);
		paintPadStroke.setColor(Color.BLACK);
		paintPadStroke.setStrokeWidth(Utils.convertDpToPixel(4, getContext()));
	}

	@Override
	@SuppressLint("CanvasSize")
	protected void onDraw(Canvas canvas) {
        if (getWidth() <= 0 || getHeight() <= 0) return;
        int alpha = drawAlpha();
        if (alpha == 0) return;
        int layer = alpha == 255 ? canvas.save()
                : canvas.saveLayerAlpha(0, 0, getWidth(), getHeight(), alpha);

		// Dibuja el botón.
		canvas.translate(centerX, centerY);

		paintPadStroke.setShadowLayer(0, 0, 0, Color.BLACK);
		float r=Math.max(1,radius-Utils.convertDpToPixel(3,getContext()));
        paintPadStroke.setColor(isSelected()?Color.WHITE:"classic".equals(skin)?Color.BLACK:"minimal".equals(skin)?0xFFB0B0B0:0xFFFFD000);
        paintPadStroke.setStrokeWidth(Utils.convertDpToPixel(isSelected()?4:2,getContext()));
        paintPadFill.setColor("classic".equals(skin)?COLOR_PAD:"minimal".equals(skin)?0x33555555:0xFFDFB600);
        canvas.drawCircle(0,0,r,paintPadFill);canvas.drawCircle(0,0,r,paintPadStroke);

		if (buttonBitmap != null) {
			float scale=Math.min(r*1.35f/buttonBitmap.getWidth(),r*1.35f/buttonBitmap.getHeight());
            float w=buttonBitmap.getWidth()*scale/2,h=buttonBitmap.getHeight()*scale/2;
            iconBounds.set(-w, -h, w, h);
            canvas.drawBitmap(buttonBitmap, null, iconBounds, iconPaint);
        }else{
            String text="?";
            if(keycode!=null)switch(keycode){
                case "Fire":text="F";break;case "Use":text="U";break;case "Jump":text="↑";break;case "Crouch":text="↓";break;
                case "Reload":text="R";break;case "PrevWeapon":text="‹";break;case "NextWeapon":text="›";break;
                case "Flip":text="↔";break;case "SeriousBomb":text="!";break;case "Computer":text="N";break;
                case "Tab":text="≡";break;case "ZoomIn":text="+";break;case "ZoomOut":text="−";break;
            }
            glyph.setColor("minimal".equals(skin)?Color.WHITE:Color.BLACK);
            glyph.setTextSize(r);glyph.setTextAlign(Paint.Align.CENTER);glyph.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            canvas.drawText(text,0,-(glyph.ascent()+glyph.descent())/2,glyph);
        }

        canvas.restoreToCount(layer);
	}
}
