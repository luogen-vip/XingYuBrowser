package com.luogen.xingyu;

import android.content.Context;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/** 数据备份与恢复：数据库 + 偏好 + 头像/字体。 */
public class Backup {

    public static File export(Context c) throws Exception {
        File dir = Files.exportsDir(c);
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(new Date());
        File zip = new File(dir, "xingyu-backup-" + stamp + ".zip");
        File db = c.getDatabasePath("xingyu.db");
        File prefs = new File(c.getFilesDir().getParentFile(), "shared_prefs/xy_prefs.xml");
        File font = new File(c.getFilesDir(), "custom_font.ttf");
        File avatar = new File(c.getFilesDir(), "avatar.img");

        ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip));
        put(out, "xingyu.db", db);
        put(out, "xingyu.db-wal", new File(db.getAbsolutePath() + "-wal"));
        put(out, "xingyu.db-shm", new File(db.getAbsolutePath() + "-shm"));
        put(out, "xy_prefs.xml", prefs);
        put(out, "custom_font.ttf", font);
        put(out, "avatar.img", avatar);
        out.putNextEntry(new ZipEntry("meta.txt"));
        out.write(("version=" + SettingsActivity.VERSION + "\ntime=" + System.currentTimeMillis()
                + "\napp=星宇浏览器\n").getBytes("UTF-8"));
        out.closeEntry();
        out.close();
        return zip;
    }

    private static void put(ZipOutputStream out, String name, File f) throws Exception {
        if (f == null || !f.exists()) return;
        out.putNextEntry(new ZipEntry(name));
        InputStream in = new java.io.FileInputStream(f);
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        in.close();
        out.closeEntry();
    }

    /** 覆盖式恢复，调用后应尽快重启应用。 */
    public static void restore(Context c, Uri uri) throws Exception {
        Db.reset();
        File db = c.getDatabasePath("xingyu.db");
        File prefsDir = new File(c.getFilesDir().getParentFile(), "shared_prefs");
        if (!prefsDir.exists()) prefsDir.mkdirs();
        InputStream raw = c.getContentResolver().openInputStream(uri);
        ZipInputStream in = new ZipInputStream(raw);
        ZipEntry e;
        byte[] buf = new byte[8192];
        while ((e = in.getNextEntry()) != null) {
            String name = e.getName();
            File target;
            if ("xingyu.db".equals(name) || "xingyu.db-wal".equals(name) || "xingyu.db-shm".equals(name)) {
                target = new File(db.getAbsolutePath() + name.substring("xingyu.db".length()));
            } else if ("xy_prefs.xml".equals(name)) {
                target = new File(prefsDir, "xy_prefs.xml");
            } else if ("custom_font.ttf".equals(name) || "avatar.img".equals(name)) {
                target = new File(c.getFilesDir(), name);
            } else {
                continue;
            }
            File tmp = new File(target.getAbsolutePath() + ".restore");
            OutputStream os = new FileOutputStream(tmp);
            int r;
            while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
            os.close();
            if (target.exists()) target.delete();
            tmp.renameTo(target);
        }
        in.close();
        raw.close();
    }
}
