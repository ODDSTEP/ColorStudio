package com.example.colorstudio;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

/**
 * 长按控件显示名称 / 说明气泡，借鉴 SmartisanMusic-Revived 的 IconNameHint：
 * 深色圆角气泡（#F2333333、圆角 6dp、12sp 白字），出现在控件下方 6dp，
 * 水平居中于控件并钳制在屏幕内，2.2 秒后自动消失。
 */
public final class IconHint {
    private static final long DURATION_MS = 2200L;
    private static TextView current;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final Runnable HIDE = new Runnable() {
        @Override public void run() { hide(); }
    };

    private IconHint() {}

    /** 在 touch 控件上挂长按提示，气泡锚定在 anchor 控件下方。 */
    public static void attach(View touch, View anchor, String text) {
        touch.setOnLongClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
            show(anchor, text);
            return true;
        });
    }

    public static void attach(View v, String text) {
        attach(v, v, text);
    }

    private static void hide() {
        if (current != null) {
            ViewGroup parent = (ViewGroup) current.getParent();
            if (parent != null) parent.removeView(current);
            current = null;
        }
    }

    private static void show(View anchor, String text) {
        if (!(anchor.getContext() instanceof Activity)) return;
        Activity act = (Activity) anchor.getContext();
        ViewGroup root = act.findViewById(android.R.id.content);
        if (root == null) return;
        HANDLER.removeCallbacks(HIDE);
        hide();

        float d = anchor.getResources().getDisplayMetrics().density;
        TextView bubble = new TextView(act);
        bubble.setText(text);
        bubble.setTextColor(Color.WHITE);
        bubble.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        bubble.setIncludeFontPadding(true);
        bubble.setGravity(Gravity.CENTER);
        bubble.setPadding(Math.round(10 * d), Math.round(5 * d), Math.round(10 * d), Math.round(5 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF2333333);
        bg.setCornerRadius(6 * d);
        bubble.setBackground(bg);
        int screenW = act.getResources().getDisplayMetrics().widthPixels;
        bubble.setMaxWidth(screenW - Math.round(16 * d));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        root.addView(bubble, lp);
        current = bubble;

        bubble.measure(View.MeasureSpec.makeMeasureSpec(screenW, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        int bw = bubble.getMeasuredWidth();

        int[] anchorLoc = new int[2];
        int[] rootLoc = new int[2];
        anchor.getLocationInWindow(anchorLoc);
        root.getLocationInWindow(rootLoc);
        int ax = anchorLoc[0] - rootLoc[0];
        int ay = anchorLoc[1] - rootLoc[1];
        int x = ax + (anchor.getWidth() - bw) / 2;
        int edge = Math.round(8 * d);
        int maxX = Math.max(edge, screenW - bw - edge);
        if (x < edge) x = edge;
        if (x > maxX) x = maxX;
        int y = ay + anchor.getHeight() + Math.round(6 * d);
        bubble.setX(x);
        bubble.setY(y);
        bubble.setAlpha(0f);
        bubble.animate().alpha(1f).setDuration(120).start();
        bubble.setElevation(12 * d);
        root.bringChildToFront(bubble);
        HANDLER.postDelayed(HIDE, DURATION_MS);
    }
}
