package com.sys.util;

import android.content.pm.PackageManager;
import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.InputStreamReader;

import rikka.shizuku.Shizuku;

public class ShizukuBridge {
    private static final Handler UI = new Handler(Looper.getMainLooper());

    public interface Cb { void onResult(String out, String err, int code); }

    public static boolean alive() {
        try { return Shizuku.pingBinder(); } catch (Throwable t) { return false; }
    }

    public static boolean granted() {
        try {
            return alive() && (Shizuku.isPreV11()
                    || Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED);
        } catch (Throwable t) { return false; }
    }

    public static boolean ready() { return alive() && granted(); }

    public static void shell(String cmd, Cb cb) {
        if (!ready()) { if (cb != null) cb.onResult("", "not ready", -1); return; }
        new Thread(() -> {
            try {
                Process p = Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
                String out = readAll(p.getInputStream());
                String err = readAll(p.getErrorStream());
                int code = p.waitFor();
                if (cb != null) UI.post(() -> cb.onResult(out, err, code));
            } catch (Throwable t) {
                if (cb != null) UI.post(() -> cb.onResult("", String.valueOf(t.getMessage()), -2));
            }
        }).start();
    }

    public static String shellSync(String cmd) {
        if (!ready()) return "";
        try {
            Process p = Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
            String out = readAll(p.getInputStream());
            p.waitFor();
            return out;
        } catch (Throwable t) { return ""; }
    }

    private static String readAll(java.io.InputStream is) {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
        } catch (Throwable ignored) {}
        return sb.toString();
    }
}