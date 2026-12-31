package com.sys.util;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.projection.MediaProjectionManager;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import rikka.shizuku.Shizuku;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_SHIZUKU = 1001;
    private static final int REQ_MP = 5001;
    private Prefs prefs;
    private TextView statusPill;
    private TextView bitrateLabel;
    private Button btnStartRec;

    private final Shizuku.OnRequestPermissionResultListener permL =
            (req, res) -> { if (res == PackageManager.PERMISSION_GRANTED) refresh(); };
    private final Shizuku.OnBinderReceivedListener bindL = this::refresh;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = new Prefs(this);
        Shizuku.addRequestPermissionResultListener(permL);
        Shizuku.addBinderReceivedListener(bindL);

        setContentView(R.layout.activity_main);

        statusPill = findViewById(R.id.statusPill);
        bitrateLabel = findViewById(R.id.bitrateLabel);
        btnStartRec = findViewById(R.id.btnStartRec);

        findViewById(R.id.btnShizuku).setOnClickListener(v -> {
            if (!ShizukuBridge.alive()) {
                Toast.makeText(this, "Buka app Shizuku dulu", Toast.LENGTH_LONG).show();
                return;
            }
            if (!ShizukuBridge.granted()) Shizuku.requestPermission(REQ_SHIZUKU);
            else Toast.makeText(this, "Shizuku sudah granted", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnOverlay).setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this))
                startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
            else Toast.makeText(this, "Overlay sudah diizinkan", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnStartAll).setOnClickListener(v -> {
            if (!ShizukuBridge.ready()) {
                Toast.makeText(this, "Shizuku belum READY", Toast.LENGTH_SHORT).show();
                return;
            }
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Overlay belum diizinkan", Toast.LENGTH_SHORT).show();
                return;
            }
            startForegroundService(new Intent(this, StealthService.class));
            Toast.makeText(this, "Game Space aktif", Toast.LENGTH_SHORT).show();
        });

        LinearLayout resRow = findViewById(R.id.resRow);
        int[] ress = {144, 240, 360, 720, 1080};
        for (int r : ress) {
            TextView chip = makeChip(r + "p");
            chip.setOnClickListener(v -> {
                prefs.resolution(r);
                styleChips(resRow, r, ress);
                refresh();
            });
            resRow.addView(chip);
        }
        styleChips(resRow, prefs.resolution(), ress);

        LinearLayout fpsRow = findViewById(R.id.fpsRow);
        int[] fpss = {15, 20, 30, 60, 120};
        for (int f : fpss) {
            TextView chip = makeChip(String.valueOf(f));
            chip.setOnClickListener(v -> {
                prefs.fps(f);
                styleChips(fpsRow, f, fpss);
                refresh();
            });
            fpsRow.addView(chip);
        }
        styleChips(fpsRow, prefs.fps(), fpss);

        SeekBar br = findViewById(R.id.bitrateBar);
        br.setProgress((prefs.bitrate() / 1_000_000) - 1);
        br.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar s, int p, boolean u) {
                prefs.bitrate((p + 1) * 1_000_000);
                bitrateLabel.setText("BITRATE · " + (p + 1) + " Mbps");
            }
            public void onStartTrackingTouch(SeekBar s) {}
            public void onStopTrackingTouch(SeekBar s) {}
        });
        bitrateLabel.setText("BITRATE · " + (prefs.bitrate() / 1_000_000) + " Mbps");

        btnStartRec.setOnClickListener(v -> {
            MediaProjectionManager mpm = (MediaProjectionManager)
                    getSystemService(MEDIA_PROJECTION_SERVICE);
            startActivityForResult(mpm.createScreenCaptureIntent(), REQ_MP);
        });

        findViewById(R.id.btnStopRec).setOnClickListener(v ->
                stopService(new Intent(this, RecorderService.class)));

        refresh();
    }

    private TextView makeChip(String label) {
        TextView t = (TextView) LayoutInflater.from(this)
                .inflate(R.layout.item_chip, null, false);
        t.setText(label);
        return t;
    }

    private void styleChips(LinearLayout row, int selected, int[] values) {
        for (int i = 0; i < row.getChildCount(); i++) {
            TextView c = (TextView) row.getChildAt(i);
            boolean active = values[i] == selected;
            c.setBackgroundResource(active
                    ? R.drawable.bg_card_active
                    : R.drawable.bg_card);
            c.setTextColor(active
                    ? getColor(R.color.rog_red)
                    : getColor(R.color.rog_white));
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_MP && res == RESULT_OK && data != null) {
            Intent i = new Intent(this, RecorderService.class);
            i.putExtra("resultCode", res);
            i.putExtra("data", data);
            startForegroundService(i);
            btnStartRec.setText("RECORDING...");
        }
    }

    private void refresh() {
        runOnUiThread(() -> {
            boolean ready = ShizukuBridge.ready();
            boolean overlay = Settings.canDrawOverlays(this);
            if (ready && overlay) {
                statusPill.setText("● READY");
                statusPill.setTextColor(getColor(R.color.rog_cyan));
            } else if (ready) {
                statusPill.setText("● SHIZUKU OK");
                statusPill.setTextColor(getColor(R.color.rog_gray));
            } else {
                statusPill.setText("● OFFLINE");
                statusPill.setTextColor(getColor(R.color.rog_gray));
            }
        });
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeRequestPermissionResultListener(permL);
        Shizuku.removeBinderReceivedListener(bindL);
        super.onDestroy();
    }
}