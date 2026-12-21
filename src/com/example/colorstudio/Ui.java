package com.example.colorstudio;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** 通用 UI 构件：卡片、分组标题、按下变色的列表行、按钮、滑块、图标按钮 */
public final class Ui {
    private Ui() {}

    public static int dp(Context c, float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v,
                c.getResources().getDisplayMetrics()));
    }

    public static GradientDrawable round(int color, float radiusDp, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(c, radiusDp));
        return g;
    }

    public static GradientDrawable roundStroke(int color, int strokeColor, float radiusDp, Context c) {
        GradientDrawable g = round(color, radiusDp, c);
        g.setStroke(Math.max(1, dp(c, 0.8f)), strokeColor);
        return g;
    }

    public static StateListDrawable pressBg(Context c, int normal, int pressed, float radiusDp, int stroke) {
        StateListDrawable sd = new StateListDrawable();
        GradientDrawable p = round(pressed, radiusDp, c);
        GradientDrawable n = stroke == 0 ? round(normal, radiusDp, c) : roundStroke(normal, stroke, radiusDp, c);
        sd.addState(new int[]{android.R.attr.state_pressed}, p);
        sd.addState(new int[]{}, n);
        return sd;
    }

    /** 按下态背景：四角可分别指定圆角（用于卡片顶部/底部行） */
    public static StateListDrawable pressBgCorners(Context c, int normal, int pressed,
                                                  float tl, float tr, float br, float bl) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, roundCorners(pressed, tl, tr, br, bl, c));
        sd.addState(new int[]{}, roundCorners(normal, tl, tr, br, bl, c));
        return sd;
    }

    public static GradientDrawable roundCorners(int color, float tl, float tr, float br, float bl, Context c) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadii(new float[]{dp(c, tl), dp(c, tl), dp(c, tr), dp(c, tr),
                dp(c, br), dp(c, br), dp(c, bl), dp(c, bl)});
        return g;
    }

    public static ColorStateList states(int normal, int pressed) {
        return new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{}},
                new int[]{pressed, normal});
    }

    public static ColorStateList states(int normal, int selected, int pressed) {
        return new ColorStateList(
                new int[][]{new int[]{android.R.attr.state_pressed}, new int[]{android.R.attr.state_selected}, new int[]{}},
                new int[]{pressed, selected, normal});
    }

    public static TextView text(Context c, CharSequence s, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(color);
        t.setIncludeFontPadding(false);
        return t;
    }

    /** 卡片：圆角 10dp + 1px 描边 + 原厂九宫格阴影（阴影在 View 边界内留白，白卡本体左右 12dp） */
    public static LinearLayout card(Activity a, Theme th) {
        return new CardView(a, th);
    }

    /**
     * 卡片容器：自身绘制阴影 + 卡面，内容放在内缩后的子容器中。
     * 对 CardView 调用 addView / setPadding 都作用于白色卡面内部。
     */
    public static final class CardView extends LinearLayout {
        private final LinearLayout content;
        private final int[] insets;

        CardView(Activity a, Theme th) {
            super(a);
            setOrientation(LinearLayout.VERTICAL);
            ShadowCardDrawable bg = new ShadowCardDrawable(a, th);
            setBackground(bg);
            insets = bg.getInsets();

            content = new LinearLayout(a);
            content.setOrientation(LinearLayout.VERTICAL);
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(insets[0], insets[1], insets[2], insets[3]);
            super.addView(content, -1, clp);

            // 白卡本体距屏幕边 12dp：阴影左侧外扩 8dp，故视图外边距 4dp
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dp(a, 4), 0, dp(a, 4), 0);
            setLayoutParams(lp);
        }

        @Override
        public void addView(View child, int index, ViewGroup.LayoutParams params) {
            content.addView(child, index, params);
        }

        @Override
        public void setPadding(int l, int t, int r, int b) {
            content.setPadding(l, t, r, b);
        }
    }

    /** 分组标题（13.5sp 灰字，与卡片左内边距对齐） */
    public static TextView section(Activity a, Theme th, String s) {
        TextView t = text(a, s, 13.5f, th.textTertiary);
        t.setPadding(dp(a, 22), dp(a, 10), dp(a, 22), dp(a, 2));
        t.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return t;
    }

    public static View divider(Activity a, Theme th, float insetLeftDp) {
        View v = new View(a);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(a, 0.67f)));
        lp.leftMargin = dp(a, insetLeftDp);
        v.setLayoutParams(lp);
        v.setBackgroundColor(th.divider);
        return v;
    }

    public static View hDivider(Activity a, Theme th) {
        View v = new View(a);
        v.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(a, 0.67f))));
        v.setBackgroundColor(th.divider);
        return v;
    }

    public static void margins(View v, int l, int t, int r, int b) {
        ViewGroup.LayoutParams p = v.getLayoutParams();
        if (p instanceof ViewGroup.MarginLayoutParams) {
            ((ViewGroup.MarginLayoutParams) p).setMargins(l, t, r, b);
        }
    }

    /** 图标按钮：36dp 热区，按下轻微放大 + 主题色浅底 */
    public static ImageView iconButton(Activity a, Theme th, int iconRes, int tint, Runnable onClick) {
        ImageView iv = new ImageView(a);
        iv.setImageResource(iconRes);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int pad = dp(a, 6);
        iv.setPadding(pad, pad, pad, pad);
        iv.setBackground(pressBg(a, Color.TRANSPARENT, th.accentSoft, 18, 0));
        iv.setLayoutParams(new FrameLayout.LayoutParams(dp(a, 36), dp(a, 36)));
        iv.setOnClickListener(v -> onClick.run());
        if (android.os.Build.VERSION.SDK_INT >= 26) iv.setDefaultFocusHighlightEnabled(false);
        pressScale(iv, 1.12f);
        return iv;
    }

    public static void pressScale(View v, float scale) {
        v.setOnTouchListener((view, ev) -> {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    view.animate().scaleX(scale).scaleY(scale).setDuration(90).start();
                    break;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    view.animate().scaleX(1f).scaleY(1f).setDuration(120).start();
                    break;
            }
            return false;
        });
    }

    public static Button button(Activity a, Theme th, String label, int style) {
        Button b = new Button(a);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setMinimumHeight(0);
        b.setMinimumWidth(0);
        b.setIncludeFontPadding(false);
        b.setGravity(Gravity.CENTER);
        b.setLetterSpacing(0f);
        b.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        if (style == 0) { // primary
            b.setBackground(pressBg(a, th.accent, th.accentPressed, 8, 0));
            b.setTextColor(th.onAccent);
        } else if (style == 1) { // secondary
            b.setBackground(pressBg(a, th.raised, th.accent, 8, th.border));
            b.setTextColor(states(th.textPrimary, 0xFFFFFFFF));
        } else { // text
            b.setBackground(pressBg(a, Color.TRANSPARENT, th.accentSoft, 8, 0));
            b.setTextColor(states(th.accent, th.accentPressed));
            b.setTypeface(Typeface.DEFAULT);
        }
        return b;
    }

    /** 内部透明背景的输入框（右对齐，用于“标题—值”式列表行） */
    public static EditText edit(Context c, Theme th, String hint, int gravity) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(th.textDisabled);
        e.setTextColor(th.textPrimary);
        e.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        e.setBackground(null);
        e.setPadding(0, 0, 0, 0);
        e.setSingleLine(true);
        e.setGravity(gravity | Gravity.CENTER_VERTICAL);
        e.setIncludeFontPadding(false);
        return e;
    }

    /** 值文本（HEX/RGB 等），等宽数字 */
    public static TextView valueText(Context c, int color, float sp) {
        TextView t = text(c, "", sp, color);
        t.setTypeface(Typeface.MONOSPACE);
        t.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        return t;
    }

    /* ---------------- 渐变轨道滑块 ---------------- */
    public static final class Slider {
        public final FrameLayout root;
        public final SeekBar bar;
        Slider(FrameLayout root, SeekBar bar) { this.root = root; this.bar = bar; }
    }

    public static Slider slider(Activity a, Theme th, int[] colors, int max, int progress) {
        FrameLayout root = new FrameLayout(a);
        root.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(a, 32)));

        View track = new View(a);
        GradientDrawable gd = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, colors);
        gd.setCornerRadius(dp(a, 4));
        track.setBackground(gd);
        FrameLayout.LayoutParams tlp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, dp(a, 8));
        tlp.gravity = Gravity.CENTER_VERTICAL;
        tlp.setMargins(dp(a, 12), 0, dp(a, 12), 0);
        root.addView(track, tlp);

        SeekBar sb = new SeekBar(a);
        sb.setMax(max);
        sb.setProgress(progress);
        sb.setProgressDrawable(new ColorDrawable(Color.TRANSPARENT));
        sb.setBackground(null);
        GradientDrawable thumb = new GradientDrawable();
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setColor(Color.WHITE);
        thumb.setStroke(dp(a, 2), th.accent);
        thumb.setSize(dp(a, 20), dp(a, 20));
        sb.setThumb(thumb);
        sb.setThumbOffset(dp(a, 10));
        sb.setSplitTrack(false);
        sb.setPadding(dp(a, 12), 0, dp(a, 12), 0);
        root.addView(sb, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
        return new Slider(root, sb);
    }
}
