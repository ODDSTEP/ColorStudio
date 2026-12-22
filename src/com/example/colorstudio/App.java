package com.example.colorstudio;

import android.app.Application;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.Build;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 应用入口：注册全局崩溃捕获，崩溃时把日志写入私有目录 last_crash.txt。
 * 下次启动由 MainActivity 检测到该文件后弹出崩溃日志提示（可复制 / 导出 / 直接进入）。
 */
public class App extends Application {
    private static final String CRASH_FILE = "last_crash.txt";

    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                saveCrash(this, t, e);
            } catch (Throwable ignored) {
                // 写日志失败不能阻碍系统默认崩溃流程
            }
            if (prev != null) prev.uncaughtException(t, e);
        });
    }

    private static void saveCrash(Context c, Thread t, Throwable e) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        pw.println("色彩工坊 · 崩溃日志");
        pw.println("时间：" + fmt.format(new Date()));
        String ver = "未知";
        try {
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            ver = pi.versionName + "（versionCode " + pi.versionCode + "）";
        } catch (Exception ignored) { }
        pw.println("版本：" + ver);
        pw.println("设备：" + Build.MANUFACTURER + " " + Build.MODEL
                + " / Android " + Build.VERSION.RELEASE + "（API " + Build.VERSION.SDK_INT + "）");
        pw.println("线程：" + (t != null ? t.getName() : "未知"));
        pw.println("----------------------------------------");
        e.printStackTrace(pw);
        pw.flush();

        File f = crashFile(c);
        File tmp = new File(c.getFilesDir(), CRASH_FILE + ".tmp");
        try (FileOutputStream os = new FileOutputStream(tmp);
             OutputStreamWriter w = new OutputStreamWriter(os, StandardCharsets.UTF_8)) {
            w.write(sw.toString());
            w.flush();
        } catch (IOException ex) {
            return;
        }
        if (!tmp.renameTo(f)) {
            // 个别机型 rename 覆盖可能失败，退化为直接覆盖写
            try (FileOutputStream os = new FileOutputStream(f);
                 OutputStreamWriter w = new OutputStreamWriter(os, StandardCharsets.UTF_8)) {
                w.write(sw.toString());
            } catch (IOException ignored) { }
        }
    }

    public static File crashFile(Context c) {
        return new File(c.getFilesDir(), CRASH_FILE);
    }

    public static boolean hasCrash(Context c) {
        File f = crashFile(c);
        return f.exists() && f.length() > 0;
    }

    public static String readCrash(Context c) {
        File f = crashFile(c);
        if (!f.exists()) return "";
        try (FileInputStream in = new FileInputStream(f)) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return new String(bos.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    public static void clearCrash(Context c) {
        //noinspection ResultOfMethodCallIgnored
        crashFile(c).delete();
    }
}
