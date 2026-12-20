package com.luogen.xingyu;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;

/** 通知通道与各类通知的投放。 */
public final class Notify {

    public static final String CH_WEB = "xy_web";
    public static final String CH_DL = "xy_dl";
    public static final String CH_SVC = "xy_svc";

    private Notify() {
    }

    public static void init(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm == null) return;
            NotificationChannel web = new NotificationChannel(CH_WEB, "网页通知", NotificationManager.IMPORTANCE_HIGH);
            web.setDescription("网站通过浏览器发出的通知");
            web.enableVibration(true);
            nm.createNotificationChannel(web);
            NotificationChannel dl = new NotificationChannel(CH_DL, "下载", NotificationManager.IMPORTANCE_DEFAULT);
            dl.setDescription("下载完成与失败提醒");
            nm.createNotificationChannel(dl);
            NotificationChannel svc = new NotificationChannel(CH_SVC, "后台任务", NotificationManager.IMPORTANCE_LOW);
            svc.setDescription("下载进行中的常驻通知");
            svc.setShowBadge(false);
            nm.createNotificationChannel(svc);
        }
    }

    public static boolean canNotify(Context c) {
        if (Build.VERSION.SDK_INT >= 33) {
            return c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private static NotificationManager nm(Context c) {
        return (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
    }

    public static Notification.Builder base(Context c, String channel) {
        return new Notification.Builder(c, channel)
                .setSmallIcon(R.drawable.ic_stat)
                .setAutoCancel(true);
    }

    public static void web(Context c, String title, String body, Bitmap large, String url, int id) {
        if (!canNotify(c)) return;
        try {
            Intent i = new Intent(c, BrowserActivity.class);
            i.setAction(Intent.ACTION_VIEW);
            i.setData(Uri.parse(url == null ? "https://" : url));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pi = PendingIntent.getActivity(c, id, i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = base(c, CH_WEB)
                    .setContentTitle(title == null ? "网页通知" : title)
                    .setContentText(body == null ? "" : body)
                    .setStyle(new Notification.BigTextStyle().bigText(body == null ? "" : body))
                    .setContentIntent(pi)
                    .setWhen(System.currentTimeMillis());
            if (large != null) b.setLargeIcon(large);
            nm(c).notify(id, b.build());
        } catch (Throwable ignore) {
        }
    }

    public static void downloadDone(Context c, long id, String name, String path, String mime, Bitmap thumb) {
        if (!canNotify(c)) return;
        try {
            Intent open = Files.openIntent(c, path, mime);
            PendingIntent pi;
            if (open != null) {
                pi = PendingIntent.getActivity(c, (int) (id + 9000), open,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            } else {
                Intent i = new Intent(c, ListsActivity.class);
                i.putExtra("mode", ListsActivity.MODE_DOWNLOADS);
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                pi = PendingIntent.getActivity(c, (int) (id + 9000), i,
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            }
            Notification.Builder b = base(c, CH_DL)
                    .setContentTitle(name)
                    .setContentText(isApk(mime, name) ? "下载完成，点击立即安装" : "下载完成，点击打开")
                    .setContentIntent(pi)
                    .setWhen(System.currentTimeMillis());
            if (thumb != null) b.setLargeIcon(thumb);
            if (isApk(mime, name)) b.addAction(new Notification.Action.Builder(0, "立即安装", pi).build());
            nm(c).notify((int) (id + 9000), b.build());
        } catch (Throwable ignore) {
        }
    }

    public static void downloadFailed(Context c, long id, String name, String reason) {
        if (!canNotify(c)) return;
        try {
            Intent i = new Intent(c, ListsActivity.class);
            i.putExtra("mode", ListsActivity.MODE_DOWNLOADS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            PendingIntent pi = PendingIntent.getActivity(c, (int) (id + 9500), i,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            Notification.Builder b = base(c, CH_DL)
                    .setContentTitle(name)
                    .setContentText("下载失败：" + (reason == null ? "" : reason))
                    .setContentIntent(pi);
            nm(c).notify((int) (id + 9500), b.build());
        } catch (Throwable ignore) {
        }
    }

    public static void downloadProgress(Context c, long id, String name, int percent) {
        try {
            Notification.Builder b = new Notification.Builder(c, CH_SVC)
                    .setSmallIcon(R.drawable.ic_stat)
                    .setContentTitle(name)
                    .setContentText(percent < 0 ? "正在下载…" : percent + "%")
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setProgress(100, Math.max(0, percent), percent < 0);
            nm(c).notify((int) (id + 8000), b.build());
        } catch (Throwable ignore) {
        }
    }

    public static void cancel(Context c, long id, long offset) {
        try {
            nm(c).cancel((int) (id + offset));
        } catch (Throwable ignore) {
        }
    }

    public static boolean isApk(String mime, String name) {
        return "application/vnd.android.package-archive".equals(mime) || "apk".equals(Ui.extOf(name));
    }

    /** 由界面刷新登录角标（保留入口，具体显示在设置页）。 */
    public static void refreshLoginBadge() {
    }
}
