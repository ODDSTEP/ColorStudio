package com.example.colorstudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

/** HSV 色盘：方形 SV 区域 + 光标，色相由外部滑块控制 */
public class ColorWheelView extends View {
    public interface Listener { void onColorChanged(float h, float s, float v); }
    private Listener listener;
    private Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float hue = 210, sat = 0.86f, val = 0.96f;

    public ColorWheelView(Context c, AttributeSet a) { super(c, a); setWillNotDraw(false); }
    public void setListener(Listener l) { listener = l; }
    public void setColor(float h, float s, float v) { hue=h; sat=s; val=v; invalidate(); }
    public float[] getColor() { return new float[]{hue, sat, val}; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        int pad = 8;
        float left=pad, top=pad, right=w-pad, bottom=h-pad;
        if (right<=left || bottom<=top) return;
        ColorUtils.RGB bc = ColorUtils.hsvToRgb(hue,1,1);
        int base = ColorUtils.rgbToInt(bc.r,bc.g,bc.b);

        paint.setShader(null);
        paint.setColor(base);
        canvas.drawRect(left, top, right, bottom, paint);

        paint.setShader(new LinearGradient(left,0,right,0, Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        canvas.drawRect(left, top, right, bottom, paint);

        paint.setShader(new LinearGradient(0,top,0,bottom, Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP));
        canvas.drawRect(left, top, right, bottom, paint);
        paint.setShader(null);

        float cx = left + sat*(right-left);
        float cy = top + (1-val)*(bottom-top);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        paint.setColor(Color.WHITE);
        canvas.drawCircle(cx, cy, 13, paint);
        paint.setStrokeWidth(1);
        paint.setColor(Color.BLACK);
        canvas.drawCircle(cx, cy, 14, paint);
        paint.setStyle(Paint.Style.FILL);
    }

    private boolean tracking = false;
    private float downSat, downVal;

    @Override public boolean onTouchEvent(MotionEvent e) {
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            tracking = true;
            downSat = sat;
            downVal = val;
        } else if (action == MotionEvent.ACTION_CANCEL) {
            // 父容器（ScrollView）接管了手势开始滚动：恢复按下前的颜色
            if (tracking) {
                tracking = false;
                sat = downSat;
                val = downVal;
                if (listener != null) listener.onColorChanged(hue, sat, val);
                invalidate();
            }
            return true;
        } else if (action == MotionEvent.ACTION_UP) {
            tracking = false;
            return true;
        }
        int w=getWidth(), h=getHeight();
        float x=Math.max(8, Math.min(w-8, e.getX()));
        float y=Math.max(8, Math.min(h-8, e.getY()));
        float usableW=w-16, usableH=h-16;
        sat = Math.max(0, Math.min(1, (x-8)/usableW));
        val = Math.max(0, Math.min(1, 1-(y-8)/usableH));
        if (listener != null) listener.onColorChanged(hue, sat, val);
        invalidate();
        return true;
    }
}
