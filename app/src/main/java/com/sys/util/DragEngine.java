package com.sys.util;

import android.content.Context;

import java.util.Random;

public class DragEngine {

    public static final int MODE_LOW = 0;
    public static final int MODE_MEDIUM = 1;
    public static final int MODE_HIGH = 2;

    private final Prefs prefs;
    private final Random rnd = new Random();

    public DragEngine(Context c) { prefs = new Prefs(c); }

    public int mode() { return prefs.dragMode(); }
    public void mode(int m) { prefs.dragMode(m); }

    public void drag(float sx, float sy, float dx, float dy, ShizukuBridge.Cb cb) {
        int m = mode();
        float gain;
        int dur;
        switch (m) {
            case MODE_LOW: gain = 0.7f; dur = 140; break;
            case MODE_HIGH: gain = 3.0f; dur = 60; break;
            default: gain = 1.8f; dur = 90;
        }

        // gain curve non-linear
        float mag = (float) Math.hypot(dx, dy);
        float nmag = Math.min(mag * gain, 900f);
        float scale = mag == 0 ? 0 : nmag / mag;
        dx *= scale; dy *= scale;

        // jitter anti-behavioral (optional)
        if (prefs.jitter()) {
            dur += rnd.nextInt(30) - 15;
            if (dur < 30) dur = 30;
        }

        int x1 = Math.round(sx), y1 = Math.round(sy);
        int x2 = Math.round(sx + dx), y2 = Math.round(sy + dy);

        // Mix command: normal swipe + slight variant durasi
        String cmd = String.format("input swipe %d %d %d %d %d", x1, y1, x2, y2, dur);
        ShizukuBridge.shell(cmd, cb);
    }

    public void tap(float x, float y, ShizukuBridge.Cb cb) {
        ShizukuBridge.shell(String.format("input tap %d %d",
                Math.round(x), Math.round(y)), cb);
    }

    public void killSwitch() {
        // stop semua service + kill Shizuku child
        ShizukuBridge.shell("pkill -f 'input swipe' 2>/dev/null; true", null);
    }
}