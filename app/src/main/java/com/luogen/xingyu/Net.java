package com.luogen.xingyu;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/** 应用自身发起的轻量 HTTP（天气、站点图标、网页源码、朗读文本、更新检查）。 */
public final class Net {

    private Net() {
    }

    public static String get(Context c, String url) throws IOException {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(12000);
            con.setReadTimeout(20000);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", UserAgent.value(c));
            con.setRequestProperty("Accept", "*/*");
            int code = con.getResponseCode();
            if (code < 200 || code >= 300) throw new IOException("HTTP " + code);
            return read(con.getInputStream());
        } finally {
            if (con != null) con.disconnect();
        }
    }

    /** 下载二进制到文件（内置图片/视频查看器用）。 */
    public static boolean downloadTo(Context c, String url, java.io.File out, String referer) {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(15000);
            con.setReadTimeout(30000);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", UserAgent.value(c));
            con.setRequestProperty("Accept", "*/*");
            if (referer != null) con.setRequestProperty("Referer", referer);
            int code = con.getResponseCode();
            if (code < 200 || code >= 300) return false;
            java.io.File dir = out.getParentFile();
            if (dir != null && !dir.exists()) dir.mkdirs();
            InputStream in = con.getInputStream();
            java.io.FileOutputStream os = new java.io.FileOutputStream(out);
            byte[] buf = new byte[16384];
            int r;
            while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
            os.close();
            in.close();
            return out.length() > 0;
        } catch (Throwable t) {
            return false;
        } finally {
            if (con != null) con.disconnect();
        }
    }

    public static Bitmap bitmap(Context c, String url, int maxPx) {
        java.io.File tmp = new java.io.File(c.getCacheDir(), "bm-" + Integer.toHexString(url.hashCode()) + ".img");
        if (!tmp.exists() || tmp.length() == 0) {
            if (!downloadTo(c, url, tmp, null)) return null;
        }
        try {
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(tmp.getAbsolutePath(), o);
            int sample = 1;
            int max = Math.max(o.outWidth, o.outHeight);
            while (max / sample > maxPx) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeFile(tmp.getAbsolutePath(), o2);
        } catch (Throwable t) {
            return null;
        }
    }

    public static Bitmap bitmap(Context c, String url) {
        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(6000);
            con.setReadTimeout(6000);
            con.setInstanceFollowRedirects(true);
            con.setRequestProperty("User-Agent", UserAgent.value(c));
            if (con.getResponseCode() != 200) return null;
            InputStream in = con.getInputStream();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            int r;
            int total = 0;
            while ((r = in.read(buf)) > 0) {
                total += r;
                if (total > 512 * 1024) break;
                out.write(buf, 0, r);
            }
            in.close();
            byte[] data = out.toByteArray();
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, o);
            int sample = 1;
            int max = Math.max(o.outWidth, o.outHeight);
            while (max / sample > 96) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeByteArray(data, 0, data.length, o2);
        } catch (Throwable t) {
            return null;
        } finally {
            if (con != null) con.disconnect();
        }
    }

    /** 天气一句话：城市|天气|温度，拿不到返回 null。 */
    public static String weather(Context c) {
        String city = Prefs.weatherCity(c);
        try {
            String url;
            if (TextUtils.isEmpty(city)) {
                url = "https://wttr.in/?format=%l|%c|%t&lang=zh";
            } else {
                url = "https://wttr.in/" + URLEncoder.encode(city, "UTF-8") + "?format=%l|%c|%t&lang=zh";
            }
            String raw = get(c, url).trim();
            if (TextUtils.isEmpty(raw) || raw.startsWith("<")) return null;
            String[] parts = raw.split("\\|");
            if (parts.length < 3) return raw;
            String where = parts[0].trim();
            String cond = parts[1].trim();
            String temp = parts[2].trim().replace("+", "");
            return where + " " + cond + " " + temp;
        } catch (Throwable t) {
            return null;
        }
    }

    public static String textOfHtml(String html) {
        if (html == null) return "";
        String s = html.replaceAll("(?is)<(script|style|noscript|svg)[^>]*>.*?</\\1>", " ");
        s = s.replaceAll("(?s)<!--.*?-->", " ");
        s = s.replaceAll("(?i)<br\\s*/?>", "\n");
        s = s.replaceAll("(?i)</p>", "\n");
        s = s.replaceAll("<[^>]+>", " ");
        s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<")
                .replace("&gt;", ">").replace("&quot;", "\"").replace("&#39;", "'");
        s = s.replaceAll("[ \\t\\x0B\\f\\r]+", " ");
        s = s.replaceAll("\\n\\s*\\n+", "\n\n");
        return s.trim();
    }

    /** GitHub 最新发行版：tag|apk 下载地址|null */
    public static String latestRelease(String ownerRepo) {
        try {
            String json = get(App.ctx, "https://api.github.com/repos/" + ownerRepo + "/releases/latest");
            JSONObject o = new JSONObject(json);
            String tag = o.optString("tag_name", "");
            String apk = null;
            org.json.JSONArray arr = o.optJSONArray("assets");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject a = arr.getJSONObject(i);
                    String name = a.optString("name", "");
                    if (name.toLowerCase().endsWith(".apk")) {
                        apk = a.optString("browser_download_url", null);
                        break;
                    }
                }
            }
            return tag + "|" + (apk == null ? "" : apk);
        } catch (Throwable t) {
            return null;
        }
    }

    private static String read(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int r;
        while ((r = in.read(buf)) > 0) out.write(buf, 0, r);
        in.close();
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }
}
