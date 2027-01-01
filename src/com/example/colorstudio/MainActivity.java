package com.example.colorstudio;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
    private static final int REQ_PICK = 1001, REQ_PERM = 1002;
    private static final int MP = LinearLayout.LayoutParams.MATCH_PARENT;
    private static final int WC = LinearLayout.LayoutParams.WRAP_CONTENT;

    private Theme th;

    /* ---------- 取色状态 ---------- */
    private float h = 210, s = 0.86f, v = 0.96f;
    private boolean syncing = false;
    private ColorWheelView wheel;
    private View swatch;
    private TextView swatchHex;
    private TextView valHex, valRgb, valHsl;
    private EditText hexEdit, rEdit, gEdit, bEdit;
    private SeekBar hueBar, rBar, gBar, bBar;
    private TextView hueValue;

    /* ---------- 图片工作台 ---------- */
    private ImageEditorView editor;
    private LinearLayout uploadCard, editorCard;
    private TextView canvasTip;
    private ColorWheelView targetWheel;
    private EditText targetHexEdit;
    private TextView targetHexText, targetHueValue, tolValue, brushValue, strengthValue;
    private SeekBar targetHueBar, tolBar, brushBar, strengthBar;
    private View pickedSwatch;
    private TextView pickedHex, pickedCount;
    private Button modeTintBtn, modeFillBtn;
    private int recolorMode = 0;
    private int currentTool = ImageEditorView.TOOL_MAGIC;
    private float strength = 1f;
    private float thue = 339.6f, tsat = 0.8712f, tval = 0.9137f;

    private final ImageView[] toolIcons = new ImageView[4];
    private final ImageView[] toolChecks = new ImageView[4];
    private final TextView[] toolTitles = new TextView[4];

    /* ---------- 导航 ---------- */
    private ScrollView pickerScroll, imageScroll;
    private View pickerPage, imagePage;
    private TextView navPicker, navImage;
    private ImageView navPickerIcon, navImageIcon;

    private int r, g, b;

    private static final int[] HUE_COLORS = {
            0xFFFF0000, 0xFFFFFF00, 0xFF00FF00, 0xFF00FFFF, 0xFF0000FF, 0xFFFF00FF, 0xFFFF0000};

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        th = Theme.of(this);
        applyWindow();
        buildUi();
        switchTab(true);
        setMode(0);
        applyColor();
        applyTargetColor();
        selectTool(ImageEditorView.TOOL_MAGIC);
        requestStoragePermissionIfNeeded();
        // 上次崩溃过：开屏提示崩溃日志
        getWindow().getDecorView().post(this::showCrashDialogIfNeeded);
    }

    private void applyWindow() {
        Window win = getWindow();
        win.setBackgroundDrawable(new ColorDrawable(th.page));
        win.setStatusBarColor(th.titleBar);
        win.setNavigationBarColor(th.bar);
        int flags = win.getDecorView().getSystemUiVisibility();
        if (Build.VERSION.SDK_INT >= 23) {
            if (th.dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        if (Build.VERSION.SDK_INT >= 26) {
            if (th.dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            else flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        win.getDecorView().setSystemUiVisibility(flags);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        // 页面空白区：竖纹底纹（原厂纹理周期，浅灰/炭灰两套）
        root.setBackground(new StripeDrawable(this, th));
        root.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        root.addView(buildHeader());

        FrameLayout content = new FrameLayout(this);
        content.setLayoutParams(new LinearLayout.LayoutParams(MP, 0, 1f));
        pickerPage = buildPickerPage();
        imagePage = buildImagePage();
        imagePage.setVisibility(View.GONE);
        content.addView(pickerPage);
        content.addView(imagePage);

        // 顶栏下方投影（向下渐隐）与底栏上方投影（向上渐隐），覆盖在滚动内容之上
        View topShadow = new View(this);
        topShadow.setBackgroundResource(R.drawable.title_bar_shadow);
        FrameLayout.LayoutParams tsp = new FrameLayout.LayoutParams(MP, Ui.dp(this, 14), Gravity.TOP);
        content.addView(topShadow, tsp);

        View bottomShadow = new View(this);
        bottomShadow.setBackgroundResource(R.drawable.nav_bar_shadow);
        FrameLayout.LayoutParams bsp = new FrameLayout.LayoutParams(MP, Ui.dp(this, 14), Gravity.BOTTOM);
        content.addView(bottomShadow, bsp);
        root.addView(content);

        root.addView(buildNav());
        setContentView(root);
    }

    /* ======================= 顶栏 ======================= */
    private View buildHeader() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(th.titleBar);

        FrameLayout bar = new FrameLayout(this);
        bar.setLayoutParams(new LinearLayout.LayoutParams(MP, Ui.dp(this, 50)));

        TextView title = Ui.text(this, "色彩工坊", 20, th.textEmphasis);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        bar.addView(title, new FrameLayout.LayoutParams(WC, WC, Gravity.CENTER));

        ImageView themeBtn = Ui.iconButton(this, th,
                th.dark ? R.drawable.ic_sun : R.drawable.ic_moon, th.textPrimary, this::toggleTheme);
        FrameLayout.LayoutParams llp = new FrameLayout.LayoutParams(
                Ui.dp(this, 36), Ui.dp(this, 36), Gravity.START | Gravity.CENTER_VERTICAL);
        llp.leftMargin = Ui.dp(this, 6);
        bar.addView(themeBtn, llp);
        IconHint.attach(themeBtn, "切换日间 / 夜间模式");

        ImageView helpBtn = Ui.iconButton(this, th, R.drawable.ic_help, th.textPrimary, this::showHelp);
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(
                Ui.dp(this, 36), Ui.dp(this, 36), Gravity.END | Gravity.CENTER_VERTICAL);
        rlp.rightMargin = Ui.dp(this, 6);
        bar.addView(helpBtn, rlp);
        IconHint.attach(helpBtn, "查看使用说明");

        wrap.addView(bar);
        return wrap;
    }

    private void toggleTheme() {
        // 记录当前界面状态，重建 UI 后原样恢复，不再回到初始页面
        boolean onPicker = pickerPage != null && pickerPage.getVisibility() == View.VISIBLE;
        int pickerY = pickerScroll != null ? pickerScroll.getScrollY() : 0;
        int imageY = imageScroll != null ? imageScroll.getScrollY() : 0;
        int savedTol = tolBar != null ? tolBar.getProgress() : 28;
        int savedBrush = brushBar != null ? brushBar.getProgress() : 14;
        int savedStrength = strengthBar != null ? strengthBar.getProgress() : 100;
        boolean hasImage = editor != null && editor.hasImage();

        Theme.toggle(this);
        th = Theme.of(this);
        applyWindow();
        buildUi();

        switchTab(onPicker);
        applyColor();
        applyTargetColor();
        setMode(recolorMode);
        selectTool(currentTool);

        strength = savedStrength / 100f;
        strengthBar.setProgress(savedStrength);
        strengthValue.setText(savedStrength + "%");
        tolBar.setProgress(savedTol);
        tolValue.setText(String.valueOf(savedTol + 4));
        editor.setTolerance(savedTol + 4);
        brushBar.setProgress(savedBrush);
        brushValue.setText(String.valueOf(savedBrush + 4));
        editor.setBrushSize(savedBrush + 4);

        if (hasImage) {
            uploadCard.setVisibility(View.GONE);
            editorCard.setVisibility(View.VISIBLE);
            editor.refreshSelection();
        }

        pickerScroll.post(() -> pickerScroll.scrollTo(0, pickerY));
        imageScroll.post(() -> imageScroll.scrollTo(0, imageY));
    }

    /* ======================= 底栏 ======================= */
    private View buildNav() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setBackgroundColor(th.bar);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutParams(new LinearLayout.LayoutParams(MP, Ui.dp(this, 61)));

        LinearLayout picker = navItem(R.drawable.ic_palette, "取色");
        navPickerIcon = (ImageView) picker.getChildAt(0);
        navPicker = (TextView) picker.getChildAt(1);
        picker.setOnClickListener(x -> switchTab(true));
        IconHint.attach(picker, navPickerIcon, "取色 · 输入色值并全屏预览");
        row.addView(picker);

        LinearLayout image = navItem(R.drawable.ic_image, "图片工作台");
        navImageIcon = (ImageView) image.getChildAt(0);
        navImage = (TextView) image.getChildAt(1);
        image.setOnClickListener(x -> switchTab(false));
        IconHint.attach(image, navImageIcon, "图片工作台 · 抠图与换色");
        row.addView(image);

        wrap.addView(row);
        return wrap;
    }

    private LinearLayout navItem(int iconRes, String label) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setLayoutParams(new LinearLayout.LayoutParams(0, MP, 1f));
        item.setClickable(true);
        item.setBackground(Ui.pressBg(this, Color.TRANSPARENT, th.accentSoft, 0, 0));

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        item.addView(icon);

        TextView tv = Ui.text(this, label, 11, th.textTertiary);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(WC, WC);
        lp.topMargin = Ui.dp(this, 4);
        item.addView(tv, lp);
        Ui.pressScale(item, 0.94f);
        return item;
    }

    private void switchTab(boolean picker) {
        pickerPage.setVisibility(picker ? View.VISIBLE : View.GONE);
        imagePage.setVisibility(picker ? View.GONE : View.VISIBLE);
        navPicker.setTextColor(picker ? th.accent : th.textTertiary);
        navPickerIcon.setColorFilter(picker ? th.accent : th.textTertiary);
        navImage.setTextColor(!picker ? th.accent : th.textTertiary);
        navImageIcon.setColorFilter(!picker ? th.accent : th.textTertiary);
        hideKeyboard();
        if (picker) pickerScroll.scrollTo(0, 0);
        else imageScroll.scrollTo(0, 0);
    }

    /**
     * 分组标题（对齐锤子音乐设置页 SettingsSection 实测）：
     * 13.5sp 加粗、#787878 / 夜间 #A0A2A5、文字左 30dp；纯静态标题，没有展开三角、不提供折叠交互。
     */
    private View addSection(LinearLayout parent, String title, View card) {
        return addSection(parent, title, card, 3);
    }

    /**
     * @param topDp 标题行上边距：中间标题用 3dp 使其与上下卡片等距；页面首个标题单独放宽，
     *              避免被顶栏投影压住、与顶栏的间距明显小于标题到卡片的间距。
     */
    private View addSection(LinearLayout parent, String title, View card, int topDp) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 30), Ui.dp(this, topDp), Ui.dp(this, 30), 0);

        TextView tv = Ui.text(this, title, 13.5f, th.sectionText);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        row.addView(tv);

        parent.addView(row);
        parent.addView(card);
        return row;
    }

    /* ======================= 取色页 ======================= */
    private View buildPickerPage() {
        pickerScroll = new ScrollView(this);
        pickerScroll.setFillViewport(true);
        pickerScroll.setClipToPadding(false);
        pickerScroll.setPadding(0, 0, 0, Ui.dp(this, 18));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        pickerScroll.addView(box, new ScrollView.LayoutParams(MP, WC));

        /* —— 当前颜色 —— */
        LinearLayout c1 = Ui.card(this, th);
        c1.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16));

        FrameLayout sw = new FrameLayout(this);
        c1.addView(sw, new LinearLayout.LayoutParams(MP, Ui.dp(this, 150)));
        swatch = new View(this);
        swatch.setLayoutParams(new FrameLayout.LayoutParams(MP, MP));
        sw.addView(swatch);
        swatchHex = Ui.text(this, "#000000", 26, Color.WHITE);
        swatchHex.setTypeface(Typeface.MONOSPACE);
        FrameLayout.LayoutParams shlp = new FrameLayout.LayoutParams(WC, WC, Gravity.BOTTOM | Gravity.START);
        shlp.setMargins(Ui.dp(this, 14), 0, 0, Ui.dp(this, 12));
        sw.addView(swatchHex, shlp);

        LinearLayout vals = new LinearLayout(this);
        vals.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams vlp = new LinearLayout.LayoutParams(MP, WC);
        vlp.topMargin = Ui.dp(this, 10);
        c1.addView(vals, vlp);
        valHex = valueCell(vals, "HEX");
        valRgb = valueCell(vals, "RGB");
        valHsl = valueCell(vals, "HSL");

        LinearLayout btns = new LinearLayout(this);
        btns.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(MP, WC);
        blp.topMargin = Ui.dp(this, 12);
        c1.addView(btns, blp);

        Button copy = Ui.button(this, th, "复制 HEX", 1);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        clp.rightMargin = Ui.dp(this, 4);
        copy.setOnClickListener(x -> {
            String hex = valHex.getText().toString();
            copyToClipboard(hex);
            toast("已复制 " + hex);
        });
        btns.addView(copy, clp);
        IconHint.attach(copy, "复制当前 HEX 色值到剪贴板");

        Button full = Ui.button(this, th, "全屏预览", 0);
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        flp.leftMargin = Ui.dp(this, 4);
        full.setOnClickListener(x -> openColorFullscreen());
        btns.addView(full, flp);
        IconHint.attach(full, "全屏预览当前颜色");
        addSection(box, "当前颜色", c1, 8);

        /* —— 色盘 —— */
        LinearLayout c2 = Ui.card(this, th);
        c2.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 12));

        wheel = new ColorWheelView(this, null);
        wheel.setBackground(Ui.round(th.card, 10, this));
        wheel.setClipToOutline(true);
        c2.addView(wheel, new LinearLayout.LayoutParams(MP, Ui.dp(this, 230)));
        wheel.setListener((hh, ss, vv) -> { h = hh; s = ss; v = vv; applyColor(); });

        LinearLayout hueHead = new LinearLayout(this);
        hueHead.setOrientation(LinearLayout.HORIZONTAL);
        hueHead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hhl = new LinearLayout.LayoutParams(MP, WC);
        hhl.topMargin = Ui.dp(this, 12);
        hueHead.addView(Ui.text(this, "色相 H", 15, th.textPrimary),
                new LinearLayout.LayoutParams(0, WC, 1f));
        hueValue = Ui.text(this, "210°", 13, th.textTertiary);
        hueValue.setTypeface(Typeface.MONOSPACE);
        hueHead.addView(hueValue);
        c2.addView(hueHead, hhl);

        Ui.Slider hueS = Ui.slider(this, th, HUE_COLORS, 360, 210);
        hueBar = hueS.bar;
        c2.addView(hueS.root);
        hueBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) { h = p; applyColor(); }
        });
        addSection(box, "色盘", c2);

        /* —— 精确输入 —— */
        LinearLayout c3 = Ui.card(this, th);

        LinearLayout hexRow = new LinearLayout(this);
        hexRow.setOrientation(LinearLayout.HORIZONTAL);
        hexRow.setGravity(Gravity.CENTER_VERTICAL);
        hexRow.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        hexRow.addView(Ui.text(this, "HEX 色值", 16, th.textPrimary));
        hexEdit = Ui.edit(this, th, "RRGGBB", Gravity.END);
        hexEdit.setTypeface(Typeface.MONOSPACE);
        hexEdit.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        LinearLayout.LayoutParams help = new LinearLayout.LayoutParams(0, WC, 1f);
        help.leftMargin = Ui.dp(this, 12);
        hexRow.addView(hexEdit, help);
        c3.addView(hexRow, new LinearLayout.LayoutParams(MP, Ui.dp(this, 54)));
        c3.addView(Ui.divider(this, th, 18));
        hexEdit.addTextChangedListener(simpleWatcher(() -> {
            if (syncing) return;
            String raw = hexEdit.getText().toString();
            String filtered = raw.replaceAll("[^0-9a-fA-F]", "").toUpperCase();
            if (filtered.length() > 6) filtered = filtered.substring(0, 6);
            if (!filtered.equals(raw)) {
                hexEdit.setText(filtered);
                hexEdit.setSelection(filtered.length());
                return;
            }
            ColorUtils.RGB c = ColorUtils.hexToRgb(filtered);
            if (c != null) {
                ColorUtils.HSV x = ColorUtils.rgbToHsv(c.r, c.g, c.b);
                h = x.h; s = x.s; v = x.v;
                applyColor();
            }
        }));

        SliderRow rr = rgbSliderRow("红 R", new int[]{0xFF000000, 0xFFFF0000}, 255, 0);
        rBar = rr.bar;
        rEdit = (EditText) rr.value;
        c3.addView(rr.root);
        rBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) { r = p; rgbSlidersChanged(); }
        });
        c3.addView(Ui.divider(this, th, 18));

        SliderRow rg = rgbSliderRow("绿 G", new int[]{0xFF000000, 0xFF00FF00}, 255, 0);
        gBar = rg.bar;
        gEdit = (EditText) rg.value;
        c3.addView(rg.root);
        gBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) { g = p; rgbSlidersChanged(); }
        });
        c3.addView(Ui.divider(this, th, 18));

        SliderRow rb = rgbSliderRow("蓝 B", new int[]{0xFF000000, 0xFF0000FF}, 255, 0);
        bBar = rb.bar;
        bEdit = (EditText) rb.value;
        c3.addView(rb.root);
        bBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) { b = p; rgbSlidersChanged(); }
        });
        addSection(box, "精确输入", c3);

        /* —— 预设色板 —— */
        LinearLayout c4 = Ui.card(this, th);
        c4.setPadding(Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 15), Ui.dp(this, 12));
        String[] presets = {
                "F44336", "E91E63", "9C27B0", "673AB7", "3F51B5", "2196F3", "03A9F4", "00BCD4",
                "009688", "4CAF50", "8BC34A", "CDDC39", "FFEB3B", "FFC107", "FF9800", "FF5722",
                "795548", "9E9E9E", "607D8B", "000000", "FFFFFF", "5B8CFF", "E64040", "C14352"};
        for (int row = 0; row < 3; row++) {
            LinearLayout rl = new LinearLayout(this);
            rl.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 8; col++) {
                final String hex = presets[row * 8 + col];
                View cell = new View(this);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 32), 1f);
                lp.setMargins(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
                cell.setLayoutParams(lp);
                int presetColor = Color.parseColor("#" + hex);
                cell.setBackground(Theme.luminance(presetColor) > 0.85
                        ? Ui.roundStroke(presetColor, th.divider, 8, this)
                        : Ui.round(presetColor, 8, this));
                cell.setOnClickListener(x -> {
                    ColorUtils.RGB c = ColorUtils.hexToRgb(hex);
                    if (c == null) return;
                    ColorUtils.HSV hsv = ColorUtils.rgbToHsv(c.r, c.g, c.b);
                    h = hsv.h; s = hsv.s; v = hsv.v;
                    applyColor();
                    toast("已选择 #" + hex);
                });
                Ui.pressScale(cell, 0.86f);
                IconHint.attach(cell, "预设颜色 #" + hex);
                rl.addView(cell);
            }
            c4.addView(rl);
        }
        addSection(box, "预设色板", c4);

        return pickerScroll;
    }

    private TextView valueCell(LinearLayout parent, String label) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(Ui.round(th.raised, 8, this));
        cell.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WC, 1f);
        lp.setMargins(Ui.dp(this, 3), 0, Ui.dp(this, 3), 0);
        parent.addView(cell, lp);

        TextView l = Ui.text(this, label, 10, th.textTertiary);
        l.setGravity(Gravity.CENTER);
        cell.addView(l);

        TextView vt = Ui.text(this, "—", 11.5f, th.textEmphasis);
        vt.setTypeface(Typeface.MONOSPACE);
        vt.setGravity(Gravity.CENTER);
        vt.setSingleLine(true);
        LinearLayout.LayoutParams vl = new LinearLayout.LayoutParams(WC, WC);
        vl.topMargin = Ui.dp(this, 3);
        cell.addView(vt, vl);
        return vt;
    }

    private static class SliderRow {
        LinearLayout root;
        SeekBar bar;
        TextView value;
    }

    private SliderRow sliderRow(String title, int[] colors, int max, int progress) {
        SliderRow sr = new SliderRow();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 2));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, title, 15, th.textPrimary),
                new LinearLayout.LayoutParams(0, WC, 1f));
        TextView val = Ui.text(this, "", 13, th.textTertiary);
        val.setTypeface(Typeface.MONOSPACE);
        head.addView(val);
        root.addView(head);

        Ui.Slider sl = Ui.slider(this, th, colors, max, progress);
        root.addView(sl.root);
        sr.root = root;
        sr.bar = sl.bar;
        sr.value = val;
        return sr;
    }

    /** RGB 行：右侧为可输入的数字框 */
    private SliderRow rgbSliderRow(String title, int[] colors, int max, int progress) {
        SliderRow sr = new SliderRow();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), Ui.dp(this, 2));

        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, title, 15, th.textPrimary),
                new LinearLayout.LayoutParams(0, WC, 1f));
        EditText ed = Ui.edit(this, th, "0", Gravity.END);
        ed.setInputType(InputType.TYPE_CLASS_NUMBER);
        ed.setTypeface(Typeface.MONOSPACE);
        ed.setTextSize(13);
        ed.setMaxWidth(Ui.dp(this, 64));
        ed.addTextChangedListener(simpleWatcher(() -> {
            if (syncing) return;
            int val;
            try { val = Integer.parseInt(ed.getText().toString().trim()); }
            catch (Exception ex) { return; }
            val = Math.max(0, Math.min(255, val));
            if (ed == rEdit) r = val;
            else if (ed == gEdit) g = val;
            else if (ed == bEdit) b = val;
            else return;
            rgbSlidersChanged();
        }));
        head.addView(ed);
        root.addView(head);

        Ui.Slider sl = Ui.slider(this, th, colors, max, progress);
        root.addView(sl.root);
        sr.root = root;
        sr.bar = sl.bar;
        sr.value = ed;
        return sr;
    }

    /* ======================= 取色逻辑 ======================= */
    private void rgbSlidersChanged() {
        ColorUtils.HSV x = ColorUtils.rgbToHsv(r, g, b);
        h = x.h; s = x.s; v = x.v;
        applyColor();
    }

    private void applyColor() {
        syncing = true;
        ColorUtils.RGB c = ColorUtils.hsvToRgb(h, s, v);
        int color = ColorUtils.rgbToInt(c.r, c.g, c.b);
        swatch.setBackground(Ui.round(color, 10, this));
        String hex = ColorUtils.rgbToHex(c.r, c.g, c.b);
        swatchHex.setText(hex);
        swatchHex.setTextColor(Theme.onColor(color));
        valHex.setText(hex);
        valRgb.setText(c.r + "," + c.g + "," + c.b);
        ColorUtils.HSL hsl = ColorUtils.rgbToHsl(c.r, c.g, c.b);
        valHsl.setText(Math.round(hsl.h) + "° " + Math.round(hsl.s) + "% " + Math.round(hsl.l) + "%");

        if (!hexEdit.isFocused()) hexEdit.setText(hex.substring(1));
        if (!rEdit.isFocused()) rEdit.setText(String.valueOf(c.r));
        if (!gEdit.isFocused()) gEdit.setText(String.valueOf(c.g));
        if (!bEdit.isFocused()) bEdit.setText(String.valueOf(c.b));

        hueBar.setProgress(Math.round(h));
        hueValue.setText(Math.round(h) + "°");
        r = c.r; g = c.g; b = c.b;
        rBar.setProgress(c.r); gBar.setProgress(c.g); bBar.setProgress(c.b);
        wheel.setColor(h, s, v);
        syncing = false;
    }

    private TextWatcher simpleWatcher(Runnable cb) {
        return new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void afterTextChanged(Editable e) { cb.run(); }
        };
    }

    /* ======================= 图片页 ======================= */
    private View buildImagePage() {
        imageScroll = new ScrollView(this);
        imageScroll.setFillViewport(true);
        imageScroll.setClipToPadding(false);
        imageScroll.setPadding(0, 0, 0, Ui.dp(this, 18));

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        imageScroll.addView(box, new ScrollView.LayoutParams(MP, WC));

        /* —— 上传卡片 —— */
        uploadCard = Ui.card(this, th);
        // 无标题卡片：顶部到顶栏的间距 = 左右到屏幕边缘的间距（三边等宽）
        Ui.margins(uploadCard, Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 12));
        LinearLayout up = new LinearLayout(this);
        up.setOrientation(LinearLayout.VERTICAL);
        up.setGravity(Gravity.CENTER_HORIZONTAL);
        up.setPadding(Ui.dp(this, 16), Ui.dp(this, 28), Ui.dp(this, 16), Ui.dp(this, 28));

        ImageView upIcon = new ImageView(this);
        upIcon.setImageResource(R.drawable.ic_add_image);
        upIcon.setColorFilter(th.accent);
        up.addView(upIcon, new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56)));

        TextView upTitle = Ui.text(this, "选择一张图片", 17, th.textEmphasis);
        upTitle.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        LinearLayout.LayoutParams utl = new LinearLayout.LayoutParams(WC, WC);
        utl.topMargin = Ui.dp(this, 12);
        up.addView(upTitle, utl);

        TextView upSub = Ui.text(this, "从相册选取 · 支持 JPG / PNG / WEBP", 13, th.textTertiary);
        LinearLayout.LayoutParams usl = new LinearLayout.LayoutParams(WC, WC);
        usl.topMargin = Ui.dp(this, 6);
        up.addView(upSub, usl);

        Button choose = Ui.button(this, th, "从相册选择", 0);
        LinearLayout.LayoutParams cbl = new LinearLayout.LayoutParams(Ui.dp(this, 170), Ui.dp(this, 44));
        cbl.topMargin = Ui.dp(this, 18);
        choose.setOnClickListener(x -> pickImage());
        up.addView(choose, cbl);
        IconHint.attach(choose, "从相册选择一张图片");
        uploadCard.addView(up);
        box.addView(uploadCard);

        /* —— 编辑器容器 —— */
        editorCard = new LinearLayout(this);
        editorCard.setOrientation(LinearLayout.VERTICAL);
        editorCard.setVisibility(View.GONE);
        box.addView(editorCard, new LinearLayout.LayoutParams(MP, WC));

        /* 图片画布 */
        LinearLayout canvasCard = Ui.card(this, th);
        canvasCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 12));

        if (editor == null) {
            editor = new ImageEditorView(this, null);
        } else if (editor.getParent() instanceof ViewGroup) {
            // 主题切换重建界面时复用同一份画布，保留图片/选区/撤销栈
            ((ViewGroup) editor.getParent()).removeView(editor);
        }
        canvasCard.addView(editor, new LinearLayout.LayoutParams(MP, Ui.dp(this, 300)));
        canvasTip = Ui.text(this, "点击图片中想要抠出的元素区域开始选择", 12, th.textTertiary);
        canvasTip.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(MP, WC);
        tlp.topMargin = Ui.dp(this, 8);
        tlp.bottomMargin = Ui.dp(this, 4);
        canvasCard.addView(canvasTip, tlp);
        addSection(editorCard, "图片画布", canvasCard);

        editor.setListener(new ImageEditorView.Listener() {
            @Override public void onSelectionChanged(int color, int count) {
                if (count == 0) {
                    pickedSwatch.setBackground(Ui.round(0xFFCCCCCC, 8, MainActivity.this));
                    pickedHex.setText("#000000");
                    pickedCount.setText("尚未选择区域");
                    return;
                }
                pickedSwatch.setBackground(Ui.round(color, 8, MainActivity.this));
                pickedHex.setText(ColorUtils.colorToHex(color));
                pickedCount.setText("已选 " + count + " 个像素");
            }
            @Override public void onEyedropper(int color) {
                ColorUtils.HSV x = ColorUtils.rgbToHsv(Color.red(color), Color.green(color), Color.blue(color));
                h = x.h; s = x.s; v = x.v;
                applyColor();
                toast("已吸取 " + ColorUtils.colorToHex(color));
                switchTab(true);
            }
            @Override public void onTip(String tip) {
                if (canvasTip != null) canvasTip.setText(tip);
            }
        });

        /* 抠图工具 */
        LinearLayout toolsCard = Ui.card(this, th);
        int[] tIcons = {R.drawable.ic_magic, R.drawable.ic_brush, R.drawable.ic_eraser, R.drawable.ic_eyedrop};
        String[] tNames = {"智能选区", "画笔", "橡皮擦", "吸管"};
        String[] tSubs = {"点击元素，按颜色相似度自动选中", "按住涂抹，补选区域", "按住涂抹，擦除多余选区", "点击图片任意位置取色"};
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            addToolRow(toolsCard, idx, tIcons[i], tNames[i], tSubs[i], () -> selectTool(idx));
            if (i < 3) toolsCard.addView(Ui.divider(this, th, 60));
        }
        addSection(editorCard, "抠图工具", toolsCard);

        /* 选区调整 */
        LinearLayout adjCard = Ui.card(this, th);

        LinearLayout miniRow = new LinearLayout(this);
        miniRow.setOrientation(LinearLayout.HORIZONTAL);
        miniRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 6));
        String[] minis = {"反选", "清除选区", "全选", "柔化边缘"};
        String[] miniHints = {"反选当前选区", "清除全部选区", "全选整张图片", "柔化选区边缘"};
        Runnable[] acts = {
                () -> editor.invert(),
                () -> editor.clearMask(),
                () -> editor.selectAll(),
                () -> editor.feather()
        };
        for (int i = 0; i < 4; i++) {
            final Runnable act = acts[i];
            Button mb = Ui.button(this, th, minis[i], 1);
            mb.setTextSize(13);
            mb.setTypeface(Typeface.DEFAULT);
            mb.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), 0);
            LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, Ui.dp(this, 38), 1f);
            mlp.setMargins(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
            mb.setOnClickListener(x -> act.run());
            IconHint.attach(mb, miniHints[i]);
            miniRow.addView(mb, mlp);
        }
        adjCard.addView(miniRow);
        adjCard.addView(Ui.divider(this, th, 18));

        int[] soft = {th.dark ? 0xFF3B4C6E : 0xFFDCE5FB, th.accent};

        SliderRow tol = sliderRow("颜色容差", soft, 116, 28);
        tolBar = tol.bar; tolValue = tol.value;
        tolValue.setText("32");
        adjCard.addView(tol.root);
        tolBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) {
                int v2 = p + 4;
                tolValue.setText(String.valueOf(v2));
                editor.setTolerance(v2);
            }
        });
        adjCard.addView(Ui.divider(this, th, 18));

        SliderRow brush = sliderRow("笔刷大小", soft, 76, 14);
        brushBar = brush.bar; brushValue = brush.value;
        brushValue.setText("18");
        adjCard.addView(brush.root);
        brushBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) {
                int v2 = p + 4;
                brushValue.setText(String.valueOf(v2));
                editor.setBrushSize(v2);
            }
        });
        addSection(editorCard, "选区调整", adjCard);

        /* 选区取色 */
        LinearLayout pickCard = Ui.card(this, th);
        pickCard.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 14));

        LinearLayout pr = new LinearLayout(this);
        pr.setOrientation(LinearLayout.HORIZONTAL);
        pr.setGravity(Gravity.CENTER_VERTICAL);

        pickedSwatch = new View(this);
        pickedSwatch.setBackground(Ui.round(0xFFCCCCCC, 8, this));
        pr.addView(pickedSwatch, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));

        LinearLayout pi = new LinearLayout(this);
        pi.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams pil = new LinearLayout.LayoutParams(0, WC, 1f);
        pil.leftMargin = Ui.dp(this, 12);
        pickedHex = Ui.text(this, "#000000", 16, th.textEmphasis);
        pickedHex.setTypeface(Typeface.MONOSPACE);
        pickedCount = Ui.text(this, "尚未选择区域", 12, th.textTertiary);
        LinearLayout.LayoutParams pcl = new LinearLayout.LayoutParams(WC, WC);
        pcl.topMargin = Ui.dp(this, 3);
        pi.addView(pickedHex);
        pi.addView(pickedCount, pcl);
        pr.addView(pi, pil);

        Button usePicked = Ui.button(this, th, "设为目标色", 2);
        usePicked.setTextSize(14);
        usePicked.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        usePicked.setOnClickListener(x -> {
            if (pickedCount.getText().toString().equals("尚未选择区域")) { toast("请先选择区域"); return; }
            applyTargetFromHex(pickedHex.getText().toString().replace("#", ""));
            toast("已将选区颜色设为目标色");
        });
        IconHint.attach(usePicked, "把选区平均色设为目标色");
        pr.addView(usePicked, new LinearLayout.LayoutParams(WC, Ui.dp(this, 40)));
        pickCard.addView(pr);
        addSection(editorCard, "选区取色", pickCard);

        /* 换色处理 */
        LinearLayout rec = Ui.card(this, th);

        LinearLayout rh = new LinearLayout(this);
        rh.setOrientation(LinearLayout.HORIZONTAL);
        rh.setGravity(Gravity.CENTER_VERTICAL);
        rh.setPadding(Ui.dp(this, 18), Ui.dp(this, 14), Ui.dp(this, 18), Ui.dp(this, 4));
        rh.addView(Ui.text(this, "目标颜色", 16, th.textPrimary), new LinearLayout.LayoutParams(0, WC, 1f));
        targetHexText = Ui.text(this, "#E91E63", 13, th.textTertiary);
        targetHexText.setTypeface(Typeface.MONOSPACE);
        rh.addView(targetHexText);
        rec.addView(rh);

        targetWheel = new ColorWheelView(this, null);
        targetWheel.setBackground(Ui.round(th.card, 10, this));
        targetWheel.setClipToOutline(true);
        LinearLayout.LayoutParams twl = new LinearLayout.LayoutParams(MP, Ui.dp(this, 150));
        twl.setMargins(Ui.dp(this, 18), Ui.dp(this, 6), Ui.dp(this, 18), Ui.dp(this, 2));
        rec.addView(targetWheel, twl);
        targetWheel.setListener((hh, ss, vv) -> { thue = hh; tsat = ss; tval = vv; applyTargetColor(); });

        SliderRow thueRow = sliderRow("色相 H", HUE_COLORS, 360, 340);
        targetHueBar = thueRow.bar; targetHueValue = thueRow.value;
        rec.addView(thueRow.root);
        targetHueBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) { thue = p; applyTargetColor(); }
        });

        rec.addView(Ui.divider(this, th, 18));
        LinearLayout thRow = new LinearLayout(this);
        thRow.setOrientation(LinearLayout.HORIZONTAL);
        thRow.setGravity(Gravity.CENTER_VERTICAL);
        thRow.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        thRow.addView(Ui.text(this, "HEX 色值", 16, th.textPrimary));
        targetHexEdit = Ui.edit(this, th, "RRGGBB", Gravity.END);
        targetHexEdit.setTypeface(Typeface.MONOSPACE);
        targetHexEdit.setInputType(InputType.TYPE_CLASS_TEXT
                | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS);
        LinearLayout.LayoutParams thelp = new LinearLayout.LayoutParams(0, WC, 1f);
        thelp.leftMargin = Ui.dp(this, 12);
        targetHexEdit.setLayoutParams(thelp);
        thRow.addView(targetHexEdit);
        rec.addView(thRow, new LinearLayout.LayoutParams(MP, Ui.dp(this, 52)));
        targetHexEdit.addTextChangedListener(simpleWatcher(() -> {
            if (syncing) return;
            String raw = targetHexEdit.getText().toString();
            String filtered = raw.replaceAll("[^0-9a-fA-F]", "").toUpperCase();
            if (filtered.length() > 6) filtered = filtered.substring(0, 6);
            if (!filtered.equals(raw)) {
                targetHexEdit.setText(filtered);
                targetHexEdit.setSelection(filtered.length());
                return;
            }
            ColorUtils.RGB c = ColorUtils.hexToRgb(filtered);
            if (c != null) {
                ColorUtils.HSV x = ColorUtils.rgbToHsv(c.r, c.g, c.b);
                thue = x.h; tsat = x.s; tval = x.v;
                applyTargetColor();
            }
        }));

        LinearLayout segWrap = new LinearLayout(this);
        segWrap.setPadding(Ui.dp(this, 18), Ui.dp(this, 12), Ui.dp(this, 18), Ui.dp(this, 2));
        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setBackground(Ui.round(th.raised, 8, this));
        track.setPadding(Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3), Ui.dp(this, 3));
        modeTintBtn = segButton("保留明暗");
        modeFillBtn = segButton("纯色填充");
        track.addView(modeTintBtn, new LinearLayout.LayoutParams(0, Ui.dp(this, 36), 1f));
        LinearLayout.LayoutParams mfl = new LinearLayout.LayoutParams(0, Ui.dp(this, 36), 1f);
        mfl.leftMargin = Ui.dp(this, 3);
        track.addView(modeFillBtn, mfl);
        segWrap.addView(track, new LinearLayout.LayoutParams(MP, WC));
        rec.addView(segWrap);
        modeTintBtn.setOnClickListener(x -> setMode(0));
        modeFillBtn.setOnClickListener(x -> setMode(1));
        IconHint.attach(modeTintBtn, "保留明暗 · 只替换色相与饱和度，保留阴影高光");
        IconHint.attach(modeFillBtn, "纯色填充 · 把选区直接填成目标色");

        SliderRow st = sliderRow("换色强度", soft, 100, 100);
        strengthBar = st.bar; strengthValue = st.value;
        strengthValue.setText("100%");
        rec.addView(st.root);
        strengthBar.setOnSeekBarChangeListener(new SimpleSeekBarListener() {
            @Override public void onChanged(int p) {
                strength = p / 100f;
                strengthValue.setText(p + "%");
            }
        });

        Button apply = Ui.button(this, th, "应用换色", 0);
        LinearLayout.LayoutParams apl = new LinearLayout.LayoutParams(MP, Ui.dp(this, 48));
        apl.setMargins(Ui.dp(this, 18), Ui.dp(this, 8), Ui.dp(this, 18), Ui.dp(this, 12));
        apply.setOnClickListener(x -> {
            if (!editor.hasImage()) { toast("请先选择图片"); return; }
            ColorUtils.RGB c = ColorUtils.hsvToRgb(thue, tsat, tval);
            editor.applyRecolor(c.r, c.g, c.b, recolorMode, strength);
            toast("换色完成，可全屏预览或保存");
        });
        rec.addView(apply, apl);
        IconHint.attach(apply, "将目标色应用到当前选区");

        TextView hint = Ui.text(this,
                "保留明暗：换成目标色，同时保留原有阴影与高光细节。\n纯色填充：将选区统一填为目标色。",
                12, th.textTertiary);
        hint.setLineSpacing(Ui.dp(this, 3), 1f);
        LinearLayout.LayoutParams hlp2 = new LinearLayout.LayoutParams(MP, WC);
        hlp2.setMargins(Ui.dp(this, 18), 0, Ui.dp(this, 18), Ui.dp(this, 14));
        rec.addView(hint, hlp2);
        addSection(editorCard, "换色处理", rec);

        /* 输出 */
        LinearLayout out = Ui.card(this, th);
        out.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));

        LinearLayout outRow1 = new LinearLayout(this);
        outRow1.setOrientation(LinearLayout.HORIZONTAL);
        Button undo = outButton("撤销", 1);
        undo.setOnClickListener(x -> editor.undo());
        outRow1.addView(undo, outBtnLp());
        IconHint.attach(undo, "撤销上一次换色");
        Button reset = outButton("重置", 1);
        reset.setOnClickListener(x -> editor.reset());
        outRow1.addView(reset, outBtnLp());
        IconHint.attach(reset, "重置图片为初始状态");
        out.addView(outRow1);

        LinearLayout outRow2 = new LinearLayout(this);
        outRow2.setOrientation(LinearLayout.HORIZONTAL);
        Button preview = outButton("全屏预览", 1);
        preview.setOnClickListener(x -> previewImage());
        outRow2.addView(preview, outBtnLp());
        IconHint.attach(preview, "全屏预览当前结果");
        Button save = outButton("保存 PNG", 0);
        save.setOnClickListener(x -> savePng());
        outRow2.addView(save, outBtnLp());
        IconHint.attach(save, "保存 PNG 到相册 Pictures/ColorStudio");
        out.addView(outRow2);

        Button change = Ui.button(this, th, "换一张图片", 2);
        change.setOnClickListener(x -> pickImage());
        LinearLayout.LayoutParams chl = new LinearLayout.LayoutParams(MP, Ui.dp(this, 40));
        chl.topMargin = Ui.dp(this, 4);
        out.addView(change, chl);
        IconHint.attach(change, "重新选择图片");
        addSection(editorCard, "输出", out);

        return imageScroll;
    }

    private Button outButton(String label, int style) {
        Button b = Ui.button(this, th, label, style);
        b.setTextSize(14);
        return b;
    }

    private LinearLayout.LayoutParams outBtnLp() {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(this, 42), 1f);
        lp.setMargins(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        return lp;
    }

    private Button segButton(String label) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        b.setStateListAnimator(null);
        b.setMinHeight(0);
        b.setMinWidth(0);
        b.setMinimumHeight(0);
        b.setMinimumWidth(0);
        b.setPadding(0, 0, 0, 0);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        return b;
    }

    private void styleSeg(Button b, boolean active) {
        b.setBackground(Ui.round(active ? th.accent : Color.TRANSPARENT, 6, this));
        b.setTextColor(active ? th.onAccent : th.textSecondary);
    }

    private void setMode(int m) {
        recolorMode = m;
        styleSeg(modeTintBtn, m == 0);
        styleSeg(modeFillBtn, m == 1);
    }

    private void addToolRow(LinearLayout parent, int index, int iconRes, String title, String sub, Runnable onClick) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, 62));
        float top = index == 0 ? 10 : 0, bottom = index == 3 ? 10 : 0;
        row.setBackground(Ui.pressBgCorners(this, th.card, th.accent, top, top, bottom, bottom));
        row.setClickable(true);
        row.setOnClickListener(v -> onClick.run());

        ImageView icon = new ImageView(this);
        icon.setImageResource(iconRes);
        icon.setPadding(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 18));
        icon.setImageTintList(Ui.states(th.textSecondary, 0xFFFFFFFF));
        row.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 60)));

        LinearLayout texts = new LinearLayout(this);
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView tv = Ui.text(this, title, 16, th.textPrimary);
        tv.setTextColor(Ui.states(th.textPrimary, 0xFFFFFFFF));
        TextView sv = Ui.text(this, sub, 12, th.textTertiary);
        sv.setTextColor(Ui.states(th.textTertiary, 0xE6FFFFFF));
        texts.addView(tv);
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(WC, WC);
        slp.topMargin = Ui.dp(this, 3);
        texts.addView(sv, slp);
        row.addView(texts, new LinearLayout.LayoutParams(0, WC, 1f));

        ImageView check = new ImageView(this);
        check.setImageResource(R.drawable.ic_check);
        check.setImageTintList(Ui.states(th.accent, 0xFFFFFFFF));
        check.setVisibility(View.INVISIBLE);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20));
        clp.leftMargin = Ui.dp(this, 8);
        clp.rightMargin = Ui.dp(this, 16);
        row.addView(check, clp);

        IconHint.attach(row, title + " · " + sub);
        parent.addView(row, new LinearLayout.LayoutParams(MP, WC));
        toolIcons[index] = icon;
        toolChecks[index] = check;
        toolTitles[index] = tv;
    }

    private void selectTool(int t) {
        currentTool = t;
        editor.setTool(t);
        for (int i = 0; i < 4; i++) {
            boolean sel = i == t;
            toolTitles[i].setTextColor(Ui.states(sel ? th.accent : th.textPrimary, 0xFFFFFFFF));
            toolIcons[i].setImageTintList(Ui.states(sel ? th.accent : th.textSecondary, 0xFFFFFFFF));
            toolChecks[i].setVisibility(sel ? View.VISIBLE : View.INVISIBLE);
        }
        String[] tips = {
                "点击图片中想要抠出的元素区域开始选择",
                "按住并拖动，涂抹以增加选区",
                "按住并拖动，擦除不需要的选区",
                "点击图片任意位置，吸取该处颜色"
        };
        if (canvasTip != null) canvasTip.setText(tips[t]);
    }

    /* ======================= 目标色逻辑 ======================= */
    private void applyTargetFromHex(String hex) {
        ColorUtils.RGB c = ColorUtils.hexToRgb(hex);
        if (c == null) return;
        ColorUtils.HSV x = ColorUtils.rgbToHsv(c.r, c.g, c.b);
        thue = x.h; tsat = x.s; tval = x.v;
        applyTargetColor();
    }

    private void applyTargetColor() {
        syncing = true;
        ColorUtils.RGB c = ColorUtils.hsvToRgb(thue, tsat, tval);
        String hex = ColorUtils.rgbToHex(c.r, c.g, c.b);
        targetHexText.setText(hex);
        if (!targetHexEdit.isFocused()) targetHexEdit.setText(hex.substring(1));
        targetWheel.setColor(thue, tsat, tval);
        targetHueBar.setProgress(Math.round(thue));
        targetHueValue.setText(Math.round(thue) + "°");
        syncing = false;
    }

    /* ======================= 系统交互 ======================= */
    private void pickImage() {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.setType("image/*");
        i.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(i, "选择图片"), REQ_PICK);
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_PICK && res == RESULT_OK && data != null && data.getData() != null) {
            try {
                InputStream in = getContentResolver().openInputStream(data.getData());
                Bitmap bm = BitmapFactory.decodeStream(in);
                if (in != null) in.close();
                if (bm != null) {
                    editor.loadBitmap(bm);
                    bm.recycle(); // loadBitmap 内已生成缩放副本，全尺寸原图及时归还内存
                    uploadCard.setVisibility(View.GONE);
                    editorCard.setVisibility(View.VISIBLE);
                    selectTool(ImageEditorView.TOOL_MAGIC);
                    toast("图片已载入");
                } else {
                    toast("图片读取失败");
                }
            } catch (Exception e) {
                toast("图片读取失败：" + e.getMessage());
            }
        }
    }

    private void requestStoragePermissionIfNeeded() {
        if (Build.VERSION.SDK_INT <= 28
                && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE}, REQ_PERM);
        }
    }

    private void openColorFullscreen() {
        ColorUtils.RGB c = ColorUtils.hsvToRgb(h, s, v);
        Intent i = new Intent(this, FullscreenActivity.class);
        i.putExtra("type", "color");
        i.putExtra("color", ColorUtils.rgbToInt(c.r, c.g, c.b));
        startActivity(i);
    }

    private void previewImage() {
        if (!editor.hasImage()) { toast("请先选择图片"); return; }
        try {
            File f = new File(getCacheDir(), "preview.png");
            OutputStream os = new FileOutputStream(f);
            editor.getBitmap().compress(Bitmap.CompressFormat.PNG, 100, os);
            os.close();
            Intent i = new Intent(this, FullscreenActivity.class);
            i.putExtra("type", "image");
            i.putExtra("path", f.getAbsolutePath());
            startActivity(i);
        } catch (Exception e) {
            toast("预览失败：" + e.getMessage());
        }
    }

    private void savePng() {
        if (!editor.hasImage()) { toast("请先选择图片"); return; }
        Bitmap bm = editor.getBitmap();
        String name = "色彩工坊-" + System.currentTimeMillis() + ".png";
        try {
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            if (Build.VERSION.SDK_INT >= 29) {
                values.put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/ColorStudio");
                values.put(MediaStore.Images.Media.IS_PENDING, 1);
            }
            Uri uri = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) throw new Exception("无法创建媒体记录");
            OutputStream os = getContentResolver().openOutputStream(uri);
            bm.compress(Bitmap.CompressFormat.PNG, 100, os);
            if (os != null) os.close();
            if (Build.VERSION.SDK_INT >= 29) {
                values.clear();
                values.put(MediaStore.Images.Media.IS_PENDING, 0);
                getContentResolver().update(uri, values, null, null);
            }
            toast("已保存到相册：Pictures/ColorStudio");
        } catch (Exception e) {
            try {
                File dir = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "ColorStudio");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                OutputStream os = new FileOutputStream(f);
                bm.compress(Bitmap.CompressFormat.PNG, 100, os);
                os.close();
                toast("已保存：" + f.getAbsolutePath());
            } catch (Exception ex) {
                toast("保存失败：" + ex.getMessage());
            }
        }
    }

    /* ======================= 崩溃日志开屏提示 ======================= */
    private void showCrashDialogIfNeeded() {
        if (isFinishing() || !App.hasCrash(this)) return;
        final String log = App.readCrash(this);
        if (log == null || log.trim().isEmpty()) {
            App.clearCrash(this);
            return;
        }
        final Dialog d = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.round(th.card, 14, this));
        box.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 16));

        TextView title = Ui.text(this, "上次运行发生崩溃", 17, th.textEmphasis);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        box.addView(title);

        TextView hint = Ui.text(this, "可复制日志、导出为文件，或直接进入软件。", 12.5f, th.textSecondary);
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(MP, WC);
        hlp.topMargin = Ui.dp(this, 6);
        box.addView(hint, hlp);

        TextView logView = Ui.text(this, log, 12f, th.textSecondary);
        logView.setTypeface(Typeface.MONOSPACE);
        logView.setTextIsSelectable(true);
        logView.setLineSpacing(Ui.dp(this, 2), 1f);
        ScrollView sv = new ScrollView(this);
        sv.setBackground(Ui.round(th.raised, 10, this));
        sv.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        sv.setVerticalScrollBarEnabled(true);
        sv.addView(logView, new ScrollView.LayoutParams(MP, WC));
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(MP, Ui.dp(this, 230));
        slp.topMargin = Ui.dp(this, 12);
        box.addView(sv, slp);

        LinearLayout btnRow = new LinearLayout(this);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams brlp = new LinearLayout.LayoutParams(MP, WC);
        brlp.topMargin = Ui.dp(this, 14);
        box.addView(btnRow, brlp);

        Button copy = Ui.button(this, th, "复制日志", 1);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        clp.rightMargin = Ui.dp(this, 4);
        copy.setOnClickListener(v -> {
            copyToClipboard(log);
            toast("崩溃日志已复制");
        });
        btnRow.addView(copy, clp);

        Button export = Ui.button(this, th, "导出日志文件", 1);
        LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(0, Ui.dp(this, 44), 1f);
        elp.leftMargin = Ui.dp(this, 4);
        export.setOnClickListener(v -> exportCrashLog(log));
        btnRow.addView(export, elp);

        Button enter = Ui.button(this, th, "直接进入软件", 0);
        LinearLayout.LayoutParams enlp = new LinearLayout.LayoutParams(MP, Ui.dp(this, 44));
        enlp.topMargin = Ui.dp(this, 10);
        enter.setOnClickListener(v -> {
            App.clearCrash(this);
            d.dismiss();
        });
        box.addView(enter, enlp);

        d.setContentView(box);
        d.setCancelable(false);
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 40), Ui.dp(this, 400));
            w.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void exportCrashLog(String log) {
        String stamp = new java.text.SimpleDateFormat("yyyyMMdd-HHmmss", java.util.Locale.getDefault())
                .format(new java.util.Date());
        String name = "色彩工坊-崩溃日志-" + stamp + ".txt";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Downloads.DISPLAY_NAME, name);
                v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
                v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ColorStudio");
                v.put(MediaStore.Downloads.IS_PENDING, 1);
                Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                if (uri == null) throw new java.io.IOException("无法创建下载文件");
                OutputStream os = getContentResolver().openOutputStream(uri);
                if (os == null) throw new java.io.IOException("无法写入日志文件");
                os.write(log.getBytes("UTF-8"));
                os.close();
                v.clear();
                v.put(MediaStore.Downloads.IS_PENDING, 0);
                getContentResolver().update(uri, v, null, null);
                toast("日志已导出到 Download/ColorStudio/" + name);
            } else {
                File dir = new File(Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS), "ColorStudio");
                if (!dir.exists()) dir.mkdirs();
                File f = new File(dir, name);
                OutputStream os = new FileOutputStream(f);
                os.write(log.getBytes("UTF-8"));
                os.close();
                toast("日志已导出：" + f.getAbsolutePath());
            }
        } catch (Exception ex) {
            toast("导出失败：" + ex.getMessage());
        }
    }

    private void showHelp() {
        final Dialog d = new Dialog(this);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.round(th.card, 14, this));
        box.setPadding(Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 18));

        TextView title = Ui.text(this, "使用说明", 18, th.textEmphasis);
        title.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        box.addView(title);

        String[] lines = {
                "取色：输入 HEX / RGB，或拖动色盘与色相条；可复制 HEX、全屏预览。",
                "抠图：选择本地图片，默认「智能选区」——点元素即按颜色相似度选中；复杂边缘用画笔补选、橡皮擦修正。",
                "取元素颜色：吸管可点图取色；选区下方显示平均色，可一键设为目标色。",
                "换色：设定目标色，选「保留明暗」或「纯色填充」，调节强度后应用。",
                "保存：全屏预览确认效果后，点「保存 PNG」存入相册。"
        };
        for (String line : lines) {
            TextView tv = Ui.text(this, line, 13.5f, th.textSecondary);
            tv.setLineSpacing(Ui.dp(this, 3), 1f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(MP, WC);
            lp.topMargin = Ui.dp(this, 10);
            box.addView(tv, lp);
        }

        Button ok = Ui.button(this, th, "知道了", 0);
        LinearLayout.LayoutParams olp = new LinearLayout.LayoutParams(MP, Ui.dp(this, 44));
        olp.topMargin = Ui.dp(this, 18);
        ok.setOnClickListener(v -> d.dismiss());
        box.addView(ok, olp);

        d.setContentView(box);
        d.show();
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int width = Math.min(getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 48), Ui.dp(this, 380));
            w.setLayout(width, WindowManager.LayoutParams.WRAP_CONTENT);
        }
    }

    private void copyToClipboard(String txt) {
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("color", txt));
    }

    private void hideKeyboard() {
        View v = getCurrentFocus();
        if (v != null) {
            InputMethodManager im = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (im != null) im.hideSoftInputFromWindow(v.getWindowToken(), 0);
        }
    }

    private void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }
}
