package com.luogen.xingyu;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 下载引擎：Range 断点续传、暂停/继续/取消、完成通知。 */
public final class Downloads {

    public interface Listener {
        void onDownloadsChanged();
    }

    public static final List<Listener> listeners = new ArrayList<>();

    private static final Map<Long, Task> TASKS = new HashMap<>();

    private Downloads() {
    }

    public static final class Task {
        public long id;
        public String url;
        public String name;
        public String mime;
        public String path;
        public long total;
        public long done;
        public volatile boolean paused;
        public volatile boolean canceled;
        public boolean finished;
        public String error;
        public String referer;
    }

    public static Task task(long id) {
        return TASKS.get(id);
    }

    public static boolean hasActive() {
        for (Task t : TASKS.values()) {
            if (!t.finished && !t.canceled) return true;
        }
        return false;
    }

    public static void notifyChanged() {
        for (Listener l : new ArrayList<>(listeners)) {
            try {
                l.onDownloadsChanged();
            } catch (Throwable ignore) {
            }
        }
    }

    public static long start(Context c, String url, String name, String mime, long size, String referer) {
        String safe = Hosts.safeName(name == null ? Hosts.nameFromUrl(url) : name);
        Files.Target target = Files.target(c);
        String finalName = safe;
        // 同名文件自动编号
        finalName = uniqueName(c, target, finalName);
        Task t = new Task();
        t.url = url;
        t.name = finalName;
        t.mime = TextUtils.isEmpty(mime) ? Hosts.guessMime(finalName) : mime;
        t.total = size;
        t.referer = referer;
        long id = Db.get(c).addDownload(url, finalName, t.mime, size, "");
        if (id < 0) return -1;
        t.id = id;
        TASKS.put(id, t);
        try {
            Intent svc = new Intent(c, DownloadService.class);
            c.startService(svc);
        } catch (Throwable ignore) {
        }
        App.io.execute(() -> run(c.getApplicationContext(), t, target));
        notifyChanged();
        return id;
    }

    private static String uniqueName(Context c, Files.Target target, String name) {
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        String candidate = name;
        int i = 1;
        while (exists(target, candidate)) {
            candidate = base + " (" + i + ")" + ext;
            i++;
            if (i > 999) break;
        }
        return candidate;
    }

    private static boolean exists(Files.Target target, String name) {
        String p = target.resolvePath(name);
        if (p == null || p.isEmpty()) return false;
        if (p.startsWith("content://")) return true;
        return new File(p).exists();
    }

    private static void run(Context c, Task t, Files.Target target) {
        HttpURLConnection con = null;
        OutputStream out = null;
        InputStream in = null;
        try {
            String path = target.resolvePath(t.name);
            File local = path != null && !path.startsWith("content://") ? new File(path) : null;
            long existing = local != null && local.exists() ? local.length() : 0;
            con = (HttpURLConnection) new URL(t.url).openConnection();
            con.setConnectTimeout(15000);
            con.setReadTimeout(30000);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", UserAgent.value(c));
            if (!TextUtils.isEmpty(t.referer)) con.setRequestProperty("Referer", t.referer);
            con.setRequestProperty("Accept", "*/*");
            if (existing > 0) con.setRequestProperty("Range", "bytes=" + existing + "-");
            int code = con.getResponseCode();
            if (code == 416) {
                // 已完整
                finish(c, t, existing, existing);
                return;
            }
            if (code != HttpURLConnection.HTTP_OK && code != 206) {
                throw new IOException("HTTP " + code);
            }
            String disposition = con.getHeaderField("Content-Disposition");
            if (!TextUtils.isEmpty(disposition)) {
                String better = Hosts.fileName(t.url, disposition);
                if (!TextUtils.isEmpty(better) && !better.equals(t.name) && existing == 0) {
                    t.name = uniqueName(c, target, better);
                }
            }
            String contentType = con.getContentType();
            if (!TextUtils.isEmpty(contentType) && existing == 0) {
                t.mime = contentType.split(";")[0].trim();
            }
            long len = con.getContentLengthLong();
            if (code == 206 && len > 0) {
                t.total = existing + len;
            } else if (len > 0) {
                t.total = len;
                existing = 0;
            }
            Db.get(c).updateDownload(t.id, Db.DL_RUNNING, existing, t.total, "");
            t.done = existing;
            t.total = Math.max(t.total, existing);

            if (local != null) {
                out = new FileOutputStream(local, existing > 0);
            } else {
                out = target.open(t.name);
            }
            in = con.getInputStream();
            byte[] buf = new byte[8192];
            long lastTick = 0;
            int read;
            while ((read = in.read(buf)) > 0) {
                if (t.canceled) throw new IOException("canceled");
                if (t.paused) {
                    // 暂停：保留已下载部分，标记状态
                    Db.get(c).updateDownload(t.id, Db.DL_PAUSED, t.done, t.total, local != null ? local.getAbsolutePath() : "");
                    Notify.cancel(c, t.id, 8000);
                    t.finished = true;
                    notifyChanged();
                    return;
                }
                out.write(buf, 0, read);
                t.done += read;
                long now = System.currentTimeMillis();
                if (now - lastTick > 600) {
                    lastTick = now;
                    int pct = t.total > 0 ? (int) (t.done * 100 / t.total) : -1;
                    Notify.downloadProgress(c, t.id, t.name, pct);
                    Db.get(c).updateDownload(t.id, Db.DL_RUNNING, t.done, t.total, null);
                    notifyChanged();
                }
            }
            out.flush();
            try {
                out.close();
            } catch (Throwable ignore) {
            }
            out = null;
            finish(c, t, t.done, t.done);
        } catch (Throwable e) {
            if (t.canceled) {
                Db.get(c).updateDownload(t.id, Db.DL_CANCELED, t.done, t.total, null);
                Notify.cancel(c, t.id, 8000);
            } else {
                String msg = e.getMessage();
                t.error = msg == null ? e.getClass().getSimpleName() : msg;
                Db.get(c).updateDownload(t.id, Db.DL_FAILED, t.done, t.total, null);
                Notify.downloadFailed(c, t.id, t.name, t.error);
            }
            t.finished = true;
            Notify.cancel(c, t.id, 8000);
            notifyChanged();
            exitServiceIfIdle(c);
        } finally {
            try {
                if (out != null) out.close();
            } catch (Throwable ignore) {
            }
            try {
                if (in != null) in.close();
            } catch (Throwable ignore) {
            }
            if (con != null) con.disconnect();
        }
    }

    private static void finish(Context c, Task t, long done, long total) {
        String p = Files.target(c).resolvePath(t.name);
        if (p == null) p = "";
        Db.get(c).updateDownload(t.id, Db.DL_DONE, done, total, p);
        t.finished = true;
        t.done = done;
        Notify.cancel(c, t.id, 8000);
        android.graphics.Bitmap thumb = null;
        if (!p.isEmpty() && !p.startsWith("content://")) {
            try {
                thumb = Thumbs.get(c, new File(p), t.mime);
            } catch (Throwable ignore) {
            }
        }
        Notify.downloadDone(c, t.id, t.name, p, t.mime, thumb);
        notifyChanged();
        exitServiceIfIdle(c);
    }

    private static void exitServiceIfIdle(Context c) {
        try {
            if (!hasActive()) {
                c.stopService(new Intent(c, DownloadService.class));
            }
        } catch (Throwable ignore) {
        }
    }

    public static String userAgentOf(Context c) {
        return UserAgent.value(c);
    }

    public static void pause(Context c, long id) {
        Task t = TASKS.get(id);
        if (t != null) {
            t.paused = true;
            Db.get(c).updateDownload(id, Db.DL_PAUSED, t.done, t.total, null);
            notifyChanged();
        } else {
            Db.get(c).updateDownload(id, Db.DL_PAUSED, -1, -1, null);
            notifyChanged();
        }
    }

    public static void resume(Context c, long id) {
        Db.Download d = Db.get(c).download(id);
        if (d == null) return;
        Task t = new Task();
        t.id = id;
        t.url = d.url;
        t.name = d.name;
        t.mime = d.mime;
        t.total = d.size;
        t.done = d.done;
        TASKS.put(id, t);
        Db.get(c).updateDownload(id, Db.DL_RUNNING, d.done, d.size, null);
        try {
            c.startService(new Intent(c, DownloadService.class));
        } catch (Throwable ignore) {
        }
        Files.Target target = Files.target(c);
        App.io.execute(() -> run(c.getApplicationContext(), t, target));
        notifyChanged();
    }

    public static void cancel(Context c, long id) {
        Task t = TASKS.get(id);
        if (t != null) {
            t.canceled = true;
            t.finished = true;
        }
        Db.get(c).updateDownload(id, Db.DL_CANCELED, -1, -1, null);
        Notify.cancel(c, id, 8000);
        notifyChanged();
    }

    public static void remove(Context c, long id, boolean deleteFile) {
        Task t = TASKS.get(id);
        if (t != null) {
            t.canceled = true;
            t.finished = true;
        }
        Db.Download d = Db.get(c).download(id);
        if (deleteFile && d != null && d.path != null && !d.path.isEmpty()) {
            try {
                if (d.path.startsWith("content://")) {
                    android.net.Uri u = android.net.Uri.parse(d.path);
                    android.content.ContentResolver cr = c.getContentResolver();
                    try {
                        android.database.Cursor cur = cr.query(u, null, null, null, null);
                        if (cur != null) cur.close();
                        // SAF 删除需要文档 URI，由保存树目录删除逻辑处理
                    } catch (Throwable ignore) {
                    }
                    try {
                        androidx.documentfile.provider.DocumentFile f =
                                androidx.documentfile.provider.DocumentFile.fromSingleUri(c, u);
                        if (f != null) f.delete();
                    } catch (Throwable ignore) {
                    }
                } else {
                    File f = new File(d.path);
                    if (f.exists()) f.delete();
                }
            } catch (Throwable ignore) {
            }
        }
        Db.get(c).deleteDownload(id);
        Notify.cancel(c, id, 8000);
        notifyChanged();
    }
}
