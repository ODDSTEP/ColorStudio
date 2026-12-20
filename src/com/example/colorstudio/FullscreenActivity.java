package com.example.colorstudio;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** 全屏预览：纯色或图片，点击任意处关闭 */
public class FullscreenActivity extends Activity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        Window win = getWindow();
        win.setStatusBarColor(Color.BLACK);
        win.setNavigationBarColor(Color.BLACK);
        int flags = win.getDecorView().getSystemUiVisibility();
        if (Build.VERSION.SDK_INT >= 23) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        win.getDecorView().setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ImageView iv = new ImageView(this);
        iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(iv, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        ImageView close = new ImageView(this);
        close.setImageResource(R.drawable.ic_close);
        close.setColorFilter(Color.WHITE);
        close.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        int cp = Ui.dp(this, 8);
        close.setPadding(cp, cp, cp, cp);
        close.setBackground(Ui.pressBg(this, 0x33000000, 0x55000000, 20, 0));
        FrameLayout.LayoutParams clp = new FrameLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40));
        clp.gravity = Gravity.END | Gravity.TOP;
        clp.topMargin = Ui.dp(this, 14);
        clp.rightMargin = Ui.dp(this, 14);
        root.addView(close, clp);
        close.setOnClickListener(v -> finish());

        boolean isColor = "color".equals(getIntent().getStringExtra("type"));
        int color = getIntent().getIntExtra("color", Color.BLACK);
        if (isColor) {
            iv.setBackgroundColor(color);
            // 状态栏/导航栏跟随预览色，图标按底色明暗自适应，让色彩铺满整屏
            win.setStatusBarColor(color);
            win.setNavigationBarColor(color);
            int f = win.getDecorView().getSystemUiVisibility();
            boolean lightBg = Theme.luminance(color) > 0.62;
            if (Build.VERSION.SDK_INT >= 23) {
                if (lightBg) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                else f &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= 26) {
                if (lightBg) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                else f &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            win.getDecorView().setSystemUiVisibility(f);
        } else {
            String path = getIntent().getStringExtra("path");
            Bitmap bm = BitmapFactory.decodeFile(path);
            if (bm != null) iv.setImageBitmap(bm);
        }

        TextView info = Ui.text(this, "", 13, 0xB3FFFFFF);
        info.setGravity(Gravity.CENTER);
        FrameLayout.LayoutParams ilp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        ilp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        ilp.bottomMargin = Ui.dp(this, 34);
        root.addView(info, ilp);
        if (isColor) {
            String hex = ColorUtils.colorToHex(color) + "  ·  点击任意处关闭";
            info.setText(hex);
            info.setTextColor(Theme.onColor(color) == 0xFFFFFFFF ? 0xCCFFFFFF : 0xCC000000);
        } else {
            info.setText("点击任意处关闭");
        }

        root.setOnClickListener(v -> finish());
        setContentView(root);
    }
}
