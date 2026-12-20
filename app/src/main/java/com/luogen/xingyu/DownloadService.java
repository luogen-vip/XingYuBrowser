package com.luogen.xingyu;

import android.app.Notification;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

/** 常驻前台服务：保证退到后台后下载线程继续跑，结束自动退出。 */
public class DownloadService extends Service {

    private static final int FG_ID = 7000;

    @Override
    public void onCreate() {
        super.onCreate();
        Notify.init(this);
        Notification.Builder b = new Notification.Builder(this, Notify.CH_SVC)
                .setSmallIcon(R.drawable.ic_stat)
                .setContentTitle("下载任务进行中")
                .setContentText("正在后台下载文件")
                .setOngoing(true);
        Intent i = new Intent(this, BrowserActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pi = PendingIntent.getActivity(this, 7001, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        b.setContentIntent(pi);
        startForeground(FG_ID, b.build());
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!Downloads.hasActive()) {
            stopSelf();
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        try {
            stopForeground(true);
        } catch (Throwable ignore) {
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}
