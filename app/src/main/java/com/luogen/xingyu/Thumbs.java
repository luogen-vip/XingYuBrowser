package com.luogen.xingyu;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaMetadataRetriever;
import android.text.TextUtils;

import java.io.File;
import java.io.FileOutputStream;

/** 文件缩略图：图片封面、视频帧、音频内嵌封面、APK 图标；取不到返回 null 由界面给默认图标。 */
public final class Thumbs {

    private Thumbs() {
    }

    private static File cacheDir(Context c) {
        File dir = new File(c.getCacheDir(), "thumbs");
        if (!dir.exists()) dir.mkdirs();
        return dir;
    }

    public static Bitmap get(Context c, File f, String mime) {
        if (f == null || !f.exists()) return null;
        String ext = Ui.extOf(f.getName());
        String type = mime == null ? "" : mime;
        try {
            if (type.startsWith("image/")) return image(f);
            if (type.startsWith("video/") || isExt(ext, "mp4", "mkv", "mov", "webm", "avi", "flv", "3gp")) {
                return video(f);
            }
            if (type.startsWith("audio/") || isExt(ext, "mp3", "wav", "flac", "m4a", "aac", "ogg", "opus", "amr")) {
                return audio(f);
            }
            if ("apk".equals(ext) || type.contains("package-archive")) return apkIcon(c, f);
        } catch (Throwable ignore) {
        }
        return null;
    }

    public static Bitmap cached(Context c, File f) {
        try {
            File out = new File(cacheDir(c), f.getName() + "_" + f.length() + ".png");
            if (out.exists()) {
                return BitmapFactory.decodeFile(out.getAbsolutePath());
            }
            Bitmap bm = get(c, f, Hosts.guessMime(f.getName()));
            if (bm != null) {
                FileOutputStream os = new FileOutputStream(out);
                bm.compress(Bitmap.CompressFormat.PNG, 90, os);
                os.close();
            }
            return bm;
        } catch (Throwable t) {
            return null;
        }
    }

    private static boolean isExt(String ext, String... list) {
        for (String s : list) if (s.equals(ext)) return true;
        return false;
    }

    private static Bitmap image(File f) {
        BitmapFactory.Options o = new BitmapFactory.Options();
        o.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(f.getAbsolutePath(), o);
        int sample = 1;
        int max = Math.max(o.outWidth, o.outHeight);
        while (max / sample > 320) sample *= 2;
        BitmapFactory.Options o2 = new BitmapFactory.Options();
        o2.inSampleSize = sample;
        return BitmapFactory.decodeFile(f.getAbsolutePath(), o2);
    }

    private static Bitmap video(File f) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            Bitmap bm = r.getFrameAtTime(1_000_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC);
            if (bm == null) bm = r.getFrameAtTime();
            return scale(bm);
        } finally {
            try {
                r.release();
            } catch (Throwable ignore) {
            }
        }
    }

    private static Bitmap audio(File f) {
        MediaMetadataRetriever r = new MediaMetadataRetriever();
        try {
            r.setDataSource(f.getAbsolutePath());
            byte[] pic = r.getEmbeddedPicture();
            if (pic != null) {
                Bitmap bm = BitmapFactory.decodeByteArray(pic, 0, pic.length);
                if (bm != null) return scale(bm);
            }
        } catch (Throwable ignore) {
        } finally {
            try {
                r.release();
            } catch (Throwable ignore) {
            }
        }
        return null;
    }

    private static Bitmap apkIcon(Context c, File f) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo info = pm.getPackageArchiveInfo(f.getAbsolutePath(), 0);
            if (info == null) return null;
            ApplicationInfo ai = info.applicationInfo;
            if (ai == null) return null;
            ai.sourceDir = f.getAbsolutePath();
            ai.publicSourceDir = f.getAbsolutePath();
            android.graphics.drawable.Drawable d = pm.getApplicationIcon(ai);
            return drawableToBitmap(d, 96);
        } catch (Throwable t) {
            return null;
        }
    }

    public static String apkLabel(Context c, File f) {
        try {
            PackageManager pm = c.getPackageManager();
            PackageInfo info = pm.getPackageArchiveInfo(f.getAbsolutePath(), 0);
            if (info == null) return null;
            ApplicationInfo ai = info.applicationInfo;
            String label = ai == null ? null : String.valueOf(pm.getApplicationLabel(ai));
            String ver = info.versionName;
            if (TextUtils.isEmpty(ver)) return label;
            return (label == null ? f.getName() : label) + " · v" + ver;
        } catch (Throwable t) {
            return null;
        }
    }

    private static Bitmap scale(Bitmap bm) {
        if (bm == null) return null;
        int max = Math.max(bm.getWidth(), bm.getHeight());
        if (max <= 320) return bm;
        float s = 320f / max;
        return Bitmap.createScaledBitmap(bm, Math.max(1, (int) (bm.getWidth() * s)),
                Math.max(1, (int) (bm.getHeight() * s)), true);
    }

    public static Bitmap drawableToBitmap(android.graphics.drawable.Drawable d, int size) {
        try {
            if (d instanceof android.graphics.drawable.BitmapDrawable) {
                return scale(((android.graphics.drawable.BitmapDrawable) d).getBitmap());
            }
            Bitmap bm = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            android.graphics.Canvas cv = new android.graphics.Canvas(bm);
            d.setBounds(0, 0, size, size);
            d.draw(cv);
            return bm;
        } catch (Throwable t) {
            return null;
        }
    }
}
