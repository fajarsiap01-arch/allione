package com.sys.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.IBinder;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class StealthService extends Service {

    private WindowManager wm;
    private FrameLayout touchLayer;
    private ScrollView panel;
    private MonitorOverlay monitor;
    private CrosshairOverlay crosshair;
    private DragEngine drag;
    private Prefs prefs;
    private TextView status;
    private float downX, downY;
    private volatile boolean armed = false;

    @Override
    public void onCreate() {
        super.onCreate();
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        drag = new DragEngine(this);
        prefs = new Prefs(this);
        startForeground(1, notif());
        buildTouchLayer();
        buildPanel();
        if (prefs.monitorOn()) attachMonitor();
        if (prefs.crosshairOn()) attachCrosshair();
        refresh();
    }

    private Notification notif() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("sys", "Game Space",
                    NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(ch);
        }
        return new Notification.Builder(this, "sys")
                .setContentTitle("Game Space")
                .setContentText("Running")
                .setSmallIcon(android.R.drawable.ic_menu_manage)
                .build();
    }

    private void buildTouchLayer() {
        touchLayer = new FrameLayout(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        touchLayer.setOnTouchListener((v, ev) -> {
            if (!armed) return false;
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    downX = ev.getRawX();
                    downY = ev.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    return true;
                case MotionEvent.ACTION_UP:
                    float dx = ev.getRawX() - downX;
                    float dy = ev.getRawY() - downY;
                    drag.drag(downX, downY, dx, dy, (out, err, code) -> {
                        if (prefs.autoTap() && code == 0) {
                            drag.tap(ev.getRawX(), ev.getRawY(), null);
                        }
                    });
                    return true;
            }
            return false;
        });
        wm.addView(touchLayer, lp);
    }

    private Button styledBtn(String text, int bg, boolean bold, int textColor) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTextSize(12f);
        b.setAllCaps(false);
        if (bold) b.setTypeface(null, Typeface.BOLD);
        GradientDrawable gd = new GradientDrawable();
        gd.setColor(bg);
        gd.setCornerRadius(20f);
        gd.setStroke(2, 0x33FFFFFF);
        b.setBackground(gd);
        b.setPadding(20, 10, 20, 10);
        return b;
    }

    private void buildPanel() {
        panel = new ScrollView(this);
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setBackgroundColor(0xF00A0A0C);
        ll.setPadding(24, 24, 24, 24);
        panel.addView(ll);

        // Header
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View bar = new View(this);
        bar.setLayoutParams(new LinearLayout.LayoutParams(6, 42));
        bar.setBackgroundColor(0xFFFF0033);
        header.addView(bar);
        TextView title = new TextView(this);
        title.setText("  GAME SPACE");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(18f);
        title.setTypeface(null, Typeface.BOLD);
        header.addView(title);
        ll.addView(header);

        status = new TextView(this);
        status.setTextColor(0xFF8A8A93);
        status.setTextSize(11f);
        status.setPadding(0, 12, 0, 12);
        ll.addView(status);

        // ARM toggle
        Button arm = styledBtn("ARM", 0xFFFF0033, true, 0xFFFFFFFF);
        arm.setOnClickListener(v -> {
            armed = !armed;
            arm.setText(armed ? "ARMED" : "ARM");
            GradientDrawable gd = new GradientDrawable();
            gd.setColor(armed ? 0xFFB30024 : 0xFFFF0033);
            gd.setCornerRadius(20f);
            gd.setStroke(2, 0x33FFFFFF);
            arm.setBackground(gd);
        });
        ll.addView(arm);

        // 3 mode drag
        String[] modes = {"LOW", "MEDIUM", "HIGH"};
        int[] accent = {0xFF8A8A93, 0xFFFF0033, 0xFF00E5FF};
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            Button b = styledBtn("DRAG · " + modes[i], 0xFF1A1A20, false, accent[i]);
            b.setOnClickListener(v -> { drag.mode(idx); refresh(); });
            ll.addView(b);
        }

        // Toggle pair 1
        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        Button jit = styledBtn("JITTER", 0xFF1A1A20, false, 0xFFFFFFFF);
        jit.setLayoutParams(new LinearLayout.LayoutParams(0, 48, 1));
        jit.setOnClickListener(v -> { prefs.jitter(!prefs.jitter()); refresh(); });
        Button at = styledBtn("AUTO TAP", 0xFF1A1A20, false, 0xFFFFFFFF);
        at.setLayoutParams(new LinearLayout.LayoutParams(0, 48, 1));
        at.setOnClickListener(v -> { prefs.autoTap(!prefs.autoTap()); refresh(); });
        row1.addView(jit);
        row1.addView(at);
        ll.addView(row1);

        // Toggle pair 2
        LinearLayout row2 = new LinearLayout(this);
        row2.setOrientation(LinearLayout.HORIZONTAL);
        Button mon = styledBtn("MONITOR", 0xFF1A1A20, false, 0xFFFFFFFF);
        mon.setLayoutParams(new LinearLayout.LayoutParams(0, 48, 1));
        mon.setOnClickListener(v -> {
            if (prefs.monitorOn()) { detachMonitor(); prefs.monitorOn(false); }
            else { attachMonitor(); prefs.monitorOn(true); }
            refresh();
        });
        Button ch = styledBtn("CROSSHAIR", 0xFF1A1A20, false, 0xFFFFFFFF);
        ch.setLayoutParams(new LinearLayout.LayoutParams(0, 48, 1));
        ch.setOnClickListener(v -> {
            if (prefs.crosshairOn()) { detachCrosshair(); prefs.crosshairOn(false); }
            else { attachCrosshair(); prefs.crosshairOn(true); }
            refresh();
        });
        row2.addView(mon);
        row2.addView(ch);
        ll.addView(row2);

        Button style = styledBtn("CROSSHAIR STYLE", 0xFF1A1A20, false, 0xFFFFFFFF);
        style.setOnClickListener(v -> {
            prefs.crosshairStyle((prefs.crosshairStyle() + 1) % 3);
            refresh();
        });
        ll.addView(style);

        Button kill = styledBtn("KILL SWITCH", 0xFFB30024, true, 0xFFFFFFFF);
        kill.setOnClickListener(v -> {
            drag.killSwitch();
            armed = false;
            detachMonitor();
            detachCrosshair();
            prefs.monitorOn(false);
            prefs.crosshairOn(false);
            stopSelf();
        });
        ll.addView(kill);

        Button hide = styledBtn("HIDE PANEL", 0xFF1A1A20, false, 0xFFFFFFFF);
        hide.setOnClickListener(v -> panel.setVisibility(View.GONE));
        ll.addView(hide);

        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                680,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        lp.x = 40;
        lp.y = 100;
        wm.addView(panel, lp);
    }

    private void attachMonitor() {
        if (monitor != null) return;
        monitor = new MonitorOverlay(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                360, 480,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        lp.x = 40;
        lp.y = 100;
        wm.addView(monitor, lp);
    }

    private void detachMonitor() {
        if (monitor != null) {
            monitor.stop();
            try { wm.removeView(monitor); } catch (Exception ignored) {}
            monitor = null;
        }
    }

    private void attachCrosshair() {
        if (crosshair != null) return;
        crosshair = new CrosshairOverlay(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                200, 200,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.CENTER;
        wm.addView(crosshair, lp);
    }

    private void detachCrosshair() {
        if (crosshair != null) {
            try { wm.removeView(crosshair); } catch (Exception ignored) {}
            crosshair = null;
        }
    }

    private void refresh() {
        if (status == null) return;
        status.setText(String.format("Shizuku=%s | mode=%d | jit=%s | at=%s | mon=%s | ch=%s",
                ShizukuBridge.ready() ? "OK" : "NO",
                drag.mode(),
                prefs.jitter(), prefs.autoTap(),
                prefs.monitorOn(), prefs.crosshairOn()));
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) { return START_STICKY; }

    @Override
    public void onDestroy() {
        detachMonitor();
        detachCrosshair();
        if (wm != null) {
            try { if (touchLayer != null) wm.removeView(touchLayer); } catch (Exception ignored) {}
            try { if (panel != null) wm.removeView(panel); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}