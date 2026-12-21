package com.example.colorstudio;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Color;

/**
 * 视觉令牌：参考 SmartisanMusic-Revived 的日/夜色板。
 * 日间：白底 + #E9E9E9 分割线 + 品牌蓝 #5C89F2。
 * 夜间：炭灰基线 page #25282D / 标题栏 #292C31 / 卡片 #34373C / 抬升 #41464D。
 */
public final class Theme {
    public final boolean dark;

    public final int page, titleBar, bar, card, raised, raisedPressed, divider, border;
    public final int textPrimary, textEmphasis, textSecondary, textTertiary, textDisabled, sectionText;
    public final int accent, accentPressed, accentSoft, red, onAccent;
    public final int shadow;

    private Theme(boolean dark) {
        this.dark = dark;
        if (dark) {
            page = 0xFF25282D;
            titleBar = 0xFF292C31;
            bar = 0xFF292C31;
            card = 0xFF34373C;
            raised = 0xFF41464D;
            raisedPressed = 0xFF484D54;
            divider = 0xFF3A3D42;
            border = 0xFF404348;
            textPrimary = 0xFFF2F2F2;
            textEmphasis = 0xFFF2F2F2;
            textSecondary = 0xFFD2D3D5;
            textTertiary = 0xFF9FA1A4;
            sectionText = 0xFFA0A2A5;
            textDisabled = 0xFF717377;
            accent = 0xFF5C89F2;
            accentPressed = 0xFF7AA0FF;
            accentSoft = 0x335C89F2;
            red = 0xFFFF6B6B;
            onAccent = 0xFFFFFFFF;
            shadow = 0x55000000;
        } else {
            page = 0xFFF4F4F6;
            titleBar = 0xFFFFFFFF;
            bar = 0xFFFFFFFF;
            card = 0xFFFFFFFF;
            raised = 0xFFF7F8F9;
            raisedPressed = 0xFFEFEFF1;
            divider = 0xFFE9E9E9;
            border = 0xFFE2E2E2;
            textPrimary = 0xCC000000;
            textEmphasis = 0xFF000000;
            textSecondary = 0x99000000;
            textTertiary = 0x66000000;
            sectionText = 0xFF787878;
            textDisabled = 0xFFC8C8C8;
            accent = 0xFF5C89F2;
            accentPressed = 0xFF3D70EF;
            accentSoft = 0x1F5C89F2;
            red = 0xFFE64040;
            onAccent = 0xFFFFFFFF;
            shadow = 0x14000000;
        }
    }

    private static final String PREFS = "color_studio_ui";
    private static final String KEY_MODE = "theme_mode"; // -1 跟随系统, 0 日间, 1 夜间

    private static int savedMode(Context c) {
        SharedPreferences sp = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return sp.getInt(KEY_MODE, -1);
    }

    public static boolean isDark(Context c) {
        int mode = savedMode(c);
        if (mode >= 0) return mode == 1;
        int uiMode = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return uiMode == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Theme of(Context c) { return new Theme(isDark(c)); }

    public static void toggle(Context c) {
        boolean dark = isDark(c);
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_MODE, dark ? 0 : 1).apply();
    }

    public static void followSystem(Context c) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putInt(KEY_MODE, -1).apply();
    }

    /** 感知亮度（0..1），用于决定色块上叠加文字用深色还是浅色。 */
    public static double luminance(int color) {
        return (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0;
    }

    public static int onColor(int color) {
        return luminance(color) > 0.62 ? 0xE6000000 : 0xFFFFFFFF;
    }
}
