package com.luogen.xingyu;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;

import androidx.core.content.FileProvider;
import androidx.documentfile.provider.DocumentFile;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/** 文件落盘、打开、分享、安装。 */
public final class Files {

    private Files() {
    }

    public static File downloadsDir(Context c) {
        File dir = c.getExternalFilesDir("downloads");
        if (dir == null) dir = new File(c.getFilesDir(), "downloads");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File exportsDir(Context c) {
        File dir = c.getExternalFilesDir("exports");
        if (dir == null) dir = new File(c.getFilesDir(), "exports");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static File uniqueFile(File dir, String name) {
        File f = new File(dir, name);
        if (!f.exists()) return f;
        String base = name;
        String ext = "";
        int dot = name.lastIndexOf('.');
        if (dot > 0) {
            base = name.substring(0, dot);
            ext = name.substring(dot);
        }
        int i = 1;
        while (f.exists()) {
            f = new File(dir, base + " (" + i + ")" + ext);
            i++;
        }
        return f;
    }

    public static Uri uriFor(Context c, File f) {
        return FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", f);
    }

    public static Intent openIntent(Context c, String path, String mime) {
        if (TextUtils.isEmpty(path)) return null;
        File f = new File(path);
        if (!f.exists()) return null;
        String type = TextUtils.isEmpty(mime) ? Hosts.guessMime(f.getName()) : mime;
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uriFor(c, f), type);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        if (type.startsWith("application/vnd.android.package-archive")) {
            i.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        }
        return i;
    }

    public static Intent shareIntent(Context c, String path, String mime) {
        File f = new File(path);
        if (!f.exists()) return null;
        String type = TextUtils.isEmpty(mime) ? Hosts.guessMime(f.getName()) : mime;
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType(type);
        i.putExtra(Intent.EXTRA_STREAM, uriFor(c, f));
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        return i;
    }

    public static boolean start(Context c, Intent i) {
        if (i == null) return false;
        try {
            c.startActivity(i);
            return true;
        } catch (Throwable t) {
            Ui.toast(c, "没有可以处理该文件的应用");
            return false;
        }
    }

    public static void installApk(Context c, String path) {
        File f = new File(path);
        if (!f.exists()) {
            Ui.toast(c, "安装包不存在");
            return;
        }
        if (Build.VERSION.SDK_INT >= 26 && !c.getPackageManager().canRequestPackageInstalls()) {
            try {
                Intent i = new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + c.getPackageName()));
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                c.startActivity(i);
                Ui.toast(c, "请允许本应用安装应用，返回后可继续安装");
            } catch (Throwable t) {
                Ui.toast(c, "请到系统设置中允许安装未知来源应用");
            }
            return;
        }
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uriFor(c, f), "application/vnd.android.package-archive");
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
        start(c, i);
    }

    // ------------------------------------------------------------ 保存目标（本地目录 / SAF）

    public interface Target {
        OutputStream open(String name) throws IOException;

        String resolvePath(String name);

        String describe();
    }

    public static Target target(Context c) {
        String tree = Prefs.saveTreeUri(c);
        if (!TextUtils.isEmpty(tree)) {
            DocumentFile dir = DocumentFile.fromTreeUri(c, Uri.parse(tree));
            if (dir != null && dir.canWrite()) {
                return new SafTarget(c, dir);
            }
        }
        return new LocalTarget(downloadsDir(c));
    }

    private static final class LocalTarget implements Target {
        private final File dir;

        LocalTarget(File dir) {
            this.dir = dir;
        }

        @Override
        public OutputStream open(String name) throws IOException {
            return new FileOutputStream(uniqueFile(dir, name));
        }

        @Override
        public String resolvePath(String name) {
            return new File(dir, name).getAbsolutePath();
        }

        @Override
        public String describe() {
            return dir.getAbsolutePath();
        }
    }

    private static final class SafTarget implements Target {
        private final Context c;
        private final DocumentFile dir;

        SafTarget(Context c, DocumentFile dir) {
            this.c = c;
            this.dir = dir;
        }

        @Override
        public OutputStream open(String name) throws IOException {
            String safe = Hosts.safeName(name);
            DocumentFile f = dir.findFile(safe);
            if (f == null) f = dir.createFile(Hosts.guessMime(safe), safe);
            if (f == null) throw new IOException("无法创建文件");
            OutputStream os = c.getContentResolver().openOutputStream(f.getUri());
            if (os == null) throw new IOException("无法写入");
            return os;
        }

        @Override
        public String resolvePath(String name) {
            DocumentFile f = dir.findFile(Hosts.safeName(name));
            return f == null ? "" : f.getUri().toString();
        }

        @Override
        public String describe() {
            return dir.getUri().toString();
        }
    }
}
