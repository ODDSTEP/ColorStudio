package com.example.colorstudio;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;

/**
 * 卡片背景：原厂九宫格阴影（下方略重、四周柔和渐隐）+ 圆角 10dp 卡面 + 1px 边框。
 * 阴影与卡面都绘制在 View 的 bounds 之内：bounds 四周留出阴影外扩量，
 * 卡面为 bounds 内缩后的矩形（由 CardView 的内容容器尺寸对应）。
 */
public class ShadowCardDrawable extends Drawable implements Drawable.Callback {
    private final Drawable shadow;
    private final GradientDrawable surface;
    private final int[] insets;

    public ShadowCardDrawable(Context c, Theme th) {
        float d = c.getResources().getDisplayMetrics().density;
        // 原图 122x158 中阴影外扩：左右 24/25px、上下 42/43px（xxhdpi）
        insets = new int[]{
                Math.round(8f * d), Math.round(12f * d),
                Math.round(8.33f * d), Math.round(14.33f * d)
        };

        shadow = c.getResources().getDrawable(R.drawable.card_shadow).mutate();
        shadow.setCallback(this);
        shadow.setAlpha(255);

        surface = new GradientDrawable();
        surface.setShape(GradientDrawable.RECTANGLE);
        surface.setColor(th.card);
        surface.setCornerRadius(Ui.dp(c, 10));
        int stroke = Math.max(1, Math.round(d * 0.5f));
        surface.setStroke(stroke, th.dark ? 0x14FFFFFF : 0x14000000);
        surface.setCallback(this);
    }

    public int[] getInsets() { return insets; }

    @Override
    public void draw(Canvas canvas) {
        shadow.draw(canvas);
        surface.draw(canvas);
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        shadow.setBounds(bounds);
        surface.setBounds(bounds.left + insets[0], bounds.top + insets[1],
                bounds.right - insets[2], bounds.bottom - insets[3]);
    }

    @Override public boolean getPadding(Rect padding) {
        padding.set(0, 0, 0, 0);
        return false;
    }

    @Override public void setAlpha(int alpha) {
        shadow.setAlpha(alpha);
        surface.setAlpha(alpha);
    }

    @Override public void setColorFilter(ColorFilter cf) {
        shadow.setColorFilter(cf);
        surface.setColorFilter(cf);
    }

    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    @Override public void invalidateDrawable(Drawable who) { invalidateSelf(); }

    @Override public void scheduleDrawable(Drawable who, Runnable what, long when) {
        scheduleSelf(what, when);
    }

    @Override public void unscheduleDrawable(Drawable who, Runnable what) { unscheduleSelf(what); }
}
