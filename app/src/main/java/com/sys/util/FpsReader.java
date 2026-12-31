package com.sys.util;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;

import rikka.shizuku.Shizuku;

/**
 * Baca FPS game asli via Shizuku:
 *   dumpsys SurfaceFlinger --list   -> cari layer game
 *   dumpsys SurfaceFlinger --latency <layer> -> timestamps frame
 *
 * Auto-detect layer berdasarkan package game yang sedang foreground.
 */
public class FpsReader {

    private static volatile String cachedLayer = null;
    private static volatile String cachedPkg = null;
    private static volatile long lastDetect = 0;

    /**
     * @return FPS game asli, atau -1 kalau gagal.
     */
    public static float readGameFps(String pkgHint) {
        if (!ShizukuBridge.ready()) return -1f;
        try {
            String pkg = pkgHint != null && !pkgHint.isEmpty()
                    ? pkgHint
                    : detectForegroundGamePkg();
            if (pkg == null) return -1f;

            String layer = findLayer(pkg);
            if (layer == null) return -1f;

            String out = runDumpsys("dumpsys SurfaceFlinger --latency \"" + layer + "\"");
            if (out == null || out.isEmpty()) return -1f;
            return parseLatency(out);
        } catch (Throwable t) {
            return -1f;
        }
    }

    /** Cari layer milik package; cache 5 detik biar hemat. */
    private static String findLayer(String pkg) {
        long now = System.currentTimeMillis();
        if (cachedLayer != null && pkg.equals(cachedPkg) && now - lastDetect < 5000) {
            return cachedLayer;
        }
        String out = runDumpsys("dumpsys SurfaceFlinger --list");
        if (out == null) return null;

        String best = null;
        for (String line : out.split("\n")) {
            String l = line.trim();
            if (l.isEmpty()) continue;
            if (!l.contains(pkg)) continue;
            // prioritas SurfaceView karena itu surface game utama
            if (l.contains("SurfaceView")) { best = l; break; }
            if (best == null) best = l;
        }
        if (best != null) {
            cachedLayer = best;
            cachedPkg = pkg;
            lastDetect = now;
        }
        return best;
    }

    /** Parse output --latency jadi FPS. */
    private static float parseLatency(String out) {
        String[] lines = out.split("\n");
        if (lines.length < 4) return -1f;

        // baris 0 = refresh period (ns), skip
        ArrayList<Long> present = new ArrayList<>();
        for (int i = 1; i < lines.length; i++) {
            String[] cols = lines[i].trim().split("\\s+");
            if (cols.length < 3) continue;
            try {
                long t1 = Long.parseLong(cols[1]); // actual present
                if (t1 > 0) present.add(t1);
            } catch (NumberFormatException ignored) {}
            if (present.size() >= 90) break; // batasi 90 sample
        }
        if (present.size() < 2) return -1f;

        long first = present.get(0);
        long last = present.get(present.size() - 1);
        long deltaNs = last - first;
        if (deltaNs <= 0) return -1f;

        float fps = (present.size() - 1) * 1_000_000_000f / deltaNs;
        if (fps < 1f || fps > 240f) return -1f;
        return fps;
    }

    /** Deteksi package game foreground via dumpsys activity. */
    private static String detectForegroundGamePkg() {
        String out = runDumpsys("dumpsys activity activities | grep -E 'ResumedActivity|mFocusedApp' | head -2");
        if (out == null) return null;
        for (String line : out.split("\n")) {
            String l = line.trim();
            if (l.isEmpty()) continue;
            int idx = l.indexOf("u0 ");
            if (idx < 0) continue;
            String rest = l.substring(idx + 3).trim();
            int slash = rest.indexOf('/');
            if (slash > 0) return rest.substring(0, slash);
        }
        return null;
    }

    private static String runDumpsys(String cmd) {
        try {
            Process p = Shizuku.newProcess(new String[]{"sh", "-c", cmd}, null, null);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(p.getInputStream()))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
            }
            p.waitFor();
            return sb.toString();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Utility: cek apakah layer game ada (debug). */
    public static String debugListLayers() {
        return runDumpsys("dumpsys SurfaceFlinger --list");
    }
}