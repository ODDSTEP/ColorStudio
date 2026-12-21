package com.example.colorstudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/**
 * 页面空白区竖纹背景。
 * 取自 SmartisanMusic-Revived 原厂底纹 common_bg.png 的列周期
 * （7px 浅 + 1px 过渡 + 7px 深 + 1px 过渡，xxhdpi 下 16px 一周期 = 5.33dp），
 * 用代码按屏幕密度重绘，夜间使用同色系深色低对比竖纹。
 */
public class StripeDrawable extends Drawable {
    private static final int[] WIDTHS = {7, 1, 7, 1};
    private static final int[] DAY = {0xFFF2F2F2, 0xFFF1F1F1, 0xFFF0F0F0, 0xFFF1F1F1};
    private static final int[] NIGHT = {0xFF272A2F, 0xFF26292E, 0xFF24272C, 0xFF26292E};
    private static final float PERIOD_DP = 16f / 3f;

    private final int[] colors;
    private final float periodPx;
    private final Paint paint = new Paint();

    public StripeDrawable(Context c, Theme th) {
        colors = th.dark ? NIGHT : DAY;
        periodPx = Math.max(8f, PERIOD_DP * c.getResources().getDisplayMetrics().density);
        paint.setAntiAlias(false);
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect b = getBounds();
        if (b.isEmpty()) return;
        float unit = periodPx / 16f;
        float x = b.left;
        while (x < b.right) {
            for (int i = 0; i < 4 && x < b.right; i++) {
                float nx = x + WIDTHS[i] * unit;
                paint.setColor(colors[i]);
                canvas.drawRect(x, b.top, Math.min(nx, b.right), b.bottom, paint);
                x = nx;
            }
        }
    }

    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
    @Override public void setColorFilter(ColorFilter cf) { paint.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.OPAQUE; }
}
