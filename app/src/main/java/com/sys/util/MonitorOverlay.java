package com.sys.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

public class MonitorOverlay extends View {

    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fg = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ac = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tx = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint accentBar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float fps = 0, cpu = 0, ramPct = 0, temp = 0;
    private boolean fpsIsGame = false;
    private final long[] prevCpu = new long[2];
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Context ctx;

    public MonitorOverlay(Context c) {
        super(c);
        ctx = c;
        bg.setColor(0xEE0A0A0C);
        fg.setColor(0xFF00E5FF);
        ac.setColor(0xFFFF0033);
        tx.setColor(0xFFFFFFFF);
        tx.setTextSize(20f);
        tx.setFakeBoldText(true);
        accentBar.setColor(0xFFFF0033);
        setLayerType(LAYER_TYPE_HARDWARE, null);
        h.post(gameFpsLoop);
        h.post(statsLoop);
    }

    private final Runnable gameFpsLoop = new Runnable() {
        @Override public void run() {
            float gfps = FpsReader.readGameFps(null);
            if (gfps > 0) {
                fps = gfps;
                fpsIsGame = true;
            } else {
                fpsIsGame = false;
            }
            invalidate();
            h.postDelayed(this, 500);
        }
    };

    private final Runnable statsLoop = new Runnable() {
        @Override public void run() {
            cpu = SysStats.cpuUsagePercent(prevCpu);
            SysStats.snapshotCpu(prevCpu);
            long t = SysStats.totalMem(ctx), a = SysStats.availMem(ctx);
            ramPct = t > 0 ? (1f - (float) a / t) * 100f : 0f;
            float tt = SysStats.thermalTemp();
            temp = tt < 0 ? SysStats.batteryTemp(ctx) : tt;
            h.postDelayed(this, 500);
        }
    };

    public void stop() {
        h.removeCallbacksAndMessages(null);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), ht = getHeight(), pad = 16;
        c.drawRoundRect(new RectF(0, 0, w, ht), 18, 18, bg);
        c.drawRect(pad, pad, w - pad, pad + 3, accentBar);

        float barW = w - pad * 2, barH = 18;
        float y = pad + 14;

        // FPS
        c.drawText("GAME FPS", pad, y + 10, tx);
        y += 16;
        c.drawRect(pad, y, pad + barW, y + barH, bg);
        c.drawRect(pad, y, pad + barW * Math.min(fps / 120f, 1f), y + barH, fg);
        y += barH + 14;

        // CPU
        c.drawText(String.format("CPU  %.0f%%", cpu), pad, y + 10, tx);
        y += 16;
        c.drawRect(pad, y, pad + barW, y + barH, bg);
        c.drawRect(pad, y, pad + barW * (cpu / 100f), y + barH, ac);
        y += barH + 14;

        // RAM
        c.drawText(String.format("RAM  %.0f%%", ramPct), pad, y + 10, tx);
        y += 16;
        c.drawRect(pad, y, pad + barW, y + barH, bg);
        c.drawRect(pad, y, pad + barW * (ramPct / 100f), y + barH, fg);
        y += barH + 14;

        // TEMP
        c.drawText(String.format("TEMP %.1f°C", temp), pad, y + 10, tx);
    }
}