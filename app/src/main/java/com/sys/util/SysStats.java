package com.sys.util;

import android.app.ActivityManager;
import android.content.Context;
import android.os.BatteryManager;

import java.io.BufferedReader;
import java.io.FileReader;

public class SysStats {

    public static long totalMem(Context c) {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        return mi.totalMem;
    }

    public static long availMem(Context c) {
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        ((ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(mi);
        return mi.availMem;
    }

    public static float batteryTemp(Context c) {
        android.content.Intent i = c.registerReceiver(null,
                new android.content.IntentFilter(android.content.Intent.ACTION_BATTERY_CHANGED));
        if (i == null) return 0f;
        return i.getIntExtra("temperature", 0) / 10f;
    }

    public static void snapshotCpu(long[] out) {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = br.readLine();
            if (line == null) return;
            String[] parts = line.trim().split("\\s+");
            out[0] = Long.parseLong(parts[4]);
            long total = 0;
            for (int i = 1; i < parts.length; i++) total += Long.parseLong(parts[i]);
            out[1] = total;
        } catch (Throwable ignored) {}
    }

    public static float cpuUsagePercent(long[] prev) {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/stat"))) {
            String line = br.readLine();
            if (line == null) return 0f;
            String[] parts = line.trim().split("\\s+");
            long idle = Long.parseLong(parts[4]);
            long total = 0;
            for (int i = 1; i < parts.length; i++) total += Long.parseLong(parts[i]);
            long dIdle = idle - prev[0], dTotal = total - prev[1];
            if (dTotal <= 0) return 0f;
            return (1f - (float) dIdle / dTotal) * 100f;
        } catch (Throwable t) { return 0f; }
    }

    public static float thermalTemp() {
        try (BufferedReader br = new BufferedReader(
                new FileReader("/sys/class/thermal/thermal_zone0/temp"))) {
            String s = br.readLine();
            if (s == null) return -1f;
            float v = Float.parseFloat(s.trim());
            return v > 1000 ? v / 1000f : v;
        } catch (Throwable t) { return -1f; }
    }
}