package com.sys.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

public class CrosshairOverlay extends View {

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Prefs prefs;

    public CrosshairOverlay(Context c) {
        super(c);
        prefs = new Prefs(c);
        p.setColor(Color.parseColor("#FF0033"));
        p.setStrokeWidth(3f);
        p.setStyle(Paint.Style.STROKE);
        p.setShadowLayer(6f, 0f, 0f, Color.parseColor("#66FF0033"));
        setLayerType(LAYER_TYPE_SOFTWARE, null);
    }

    @Override
    protected void onDraw(Canvas c) {
        int w = getWidth(), h = getHeight();
        float cx = w / 2f, cy = h / 2f;
        int style = prefs.crosshairStyle();

        // outer thin ring
        p.setStrokeWidth(1.5f);
        c.drawCircle(cx, cy, 44, p);
        p.setStrokeWidth(3f);
        c.drawCircle(cx, cy, 30, p);

        // dot center
        p.setStyle(Paint.Style.FILL);
        c.drawCircle(cx, cy, 3, p);

        // 4 ticks
        p.setStyle(Paint.Style.STROKE);
        float gap = 10, len = 22;
        c.drawLine(cx - gap - len, cy, cx - gap, cy, p);
        c.drawLine(cx + gap, cy, cx + gap + len, cy, p);
        c.drawLine(cx, cy - gap - len, cx, cy - gap, p);
        c.drawLine(cx, cy + gap, cx, cy + gap + len, p);

        if (style == 1) {
            c.drawRect(cx - 60, cy - 60, cx + 60, cy + 60, p);
        } else if (style == 2) {
            Path path = new Path();
            path.moveTo(cx, cy - 70);
            path.lineTo(cx + 70, cy);
            path.lineTo(cx, cy + 70);
            path.lineTo(cx - 70, cy);
            path.close();
            c.drawPath(path, p);
        }
    }
}