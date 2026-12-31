package com.sys.util;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private final SharedPreferences sp;
    public Prefs(Context c) {
        sp = c.getApplicationContext().getSharedPreferences("sysu", Context.MODE_PRIVATE);
    }

    // Drag
    public int dragMode() { return sp.getInt("dm", 1); }
    public void dragMode(int v) { sp.edit().putInt("dm", v).apply(); }
    public boolean armed() { return sp.getBoolean("arm", false); }
    public void armed(boolean v) { sp.edit().putBoolean("arm", v).apply(); }
    public boolean jitter() { return sp.getBoolean("jit", true); }
    public void jitter(boolean v) { sp.edit().putBoolean("jit", v).apply(); }
    public boolean autoTap() { return sp.getBoolean("at", false); }
    public void autoTap(boolean v) { sp.edit().putBoolean("at", v).apply(); }

    // Monitor
    public boolean monitorOn() { return sp.getBoolean("mon", false); }
    public void monitorOn(boolean v) { sp.edit().putBoolean("mon", v).apply(); }

    // Crosshair
    public boolean crosshairOn() { return sp.getBoolean("cho", false); }
    public void crosshairOn(boolean v) { sp.edit().putBoolean("cho", v).apply(); }
    public int crosshairStyle() { return sp.getInt("chs", 0); }
    public void crosshairStyle(int v) { sp.edit().putInt("chs", v).apply(); }

    // Recorder
    public int resolution() { return sp.getInt("res", 720); }
    public void resolution(int v) { sp.edit().putInt("res", v).apply(); }
    public int fps() { return sp.getInt("fps", 60); }
    public void fps(int v) { sp.edit().putInt("fps", v).apply(); }
    public int bitrate() { return sp.getInt("br", 4000000); }
    public void bitrate(int v) { sp.edit().putInt("br", v).apply(); }
}