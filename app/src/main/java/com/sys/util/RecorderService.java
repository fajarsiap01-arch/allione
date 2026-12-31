package com.sys.util;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.projection.MediaProjection;
import android.media.projection.MediaProjectionManager;
import android.os.Build;
import android.os.IBinder;

public class RecorderService extends Service {

    private RecorderEngine engine;

    @Override
    public void onCreate() {
        super.onCreate();
        Notification n = notif();
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(3, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION);
        } else {
            startForeground(3, n);
        }
        engine = new RecorderEngine(this);
    }

    @Override
    public int onStartCommand(Intent i, int f, int id) {
        if (i != null) {
            int res = i.getIntExtra("resultCode", 0);
            Intent data = i.getParcelableExtra("data");
            if (data != null) {
                MediaProjection mp = ((MediaProjectionManager)
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE))
                        .getMediaProjection(res, data);
                Prefs p = new Prefs(this);
                engine.start(mp, p.resolution(), p.fps(), p.bitrate());
            }
        }
        return START_STICKY;
    }

    private Notification notif() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel("rec", "Recorder",
                    NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(ch);
        }
        return new Notification.Builder(this, "rec")
                .setContentTitle("Recorder")
                .setContentText("Recording")
                .setSmallIcon(android.R.drawable.ic_menu_camera)
                .build();
    }

    @Override
    public void onDestroy() {
        if (engine != null) engine.stop();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent i) { return null; }
}