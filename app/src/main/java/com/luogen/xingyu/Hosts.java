package com.luogen.xingyu;

import android.net.Uri;
import android.text.TextUtils;
import android.webkit.MimeTypeMap;

import java.net.URLDecoder;
import java.util.Locale;

/** 网址、主机、文件类型等零散工具。 */
public final class Hosts {

    private Hosts() {
    }

    public static boolean isHttp(String url) {
        return url != null && (url.startsWith("http://") || url.startsWith("https://"));
    }

    public static boolean isHttps(String url) {
        return url != null && url.startsWith("https://");
    }

    public static String hostOf(String url) {
        if (TextUtils.isEmpty(url)) return "";
        try {
            String h = Uri.parse(url).getHost();
            if (h != null) return h.toLowerCase(Locale.ROOT);
            if (url.contains("://")) {
                String rest = url.substring(url.indexOf("://") + 3);
                int slash = rest.indexOf('/');
                if (slash > 0) rest = rest.substring(0, slash);
                int colon = rest.indexOf(':');
                if (colon > 0) rest = rest.substring(0, colon);
                return rest.toLowerCase(Locale.ROOT);
            }
        } catch (Throwable ignore) {
        }
        return "";
    }

    public static String originOf(String url) {
        if (TextUtils.isEmpty(url)) return "";
        try {
            Uri u = Uri.parse(url);
            String scheme = u.getScheme();
            String host = u.getHost();
            if (scheme != null && host != null) {
                return scheme + "://" + host;
            }
        } catch (Throwable ignore) {
        }
        return url;
    }

    public static String faviconUrl(String pageUrl) {
        if (!isHttp(pageUrl)) return null;
        String host = hostOf(pageUrl);
        if (TextUtils.isEmpty(host)) return null;
        String scheme = isHttps(pageUrl) ? "https" : "http";
        return scheme + "://" + host + "/favicon.ico";
    }

    /** 输入框内容判定：看起来像网址则补全协议，否则走搜索。 */
    public static boolean looksLikeUrl(String input) {
        if (TextUtils.isEmpty(input)) return false;
        String s = input.trim();
        if (s.startsWith("http://") || s.startsWith("https://") || s.startsWith("file:")) return true;
        if (s.startsWith("about:") || s.startsWith("data:")) return true;
        if (s.contains(" ")) return false;
        if (s.startsWith("localhost") || s.matches("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?(/.*)?$")) return true;
        int slash = s.indexOf('/');
        String hostPart = slash > 0 ? s.substring(0, slash) : s;
        if (!hostPart.contains(".")) return false;
        return hostPart.matches("^[A-Za-z0-9\\-_.]+(:\\d+)?$");
    }

    public static String normalizeInput(String input) {
        String s = input == null ? "" : input.trim();
        if (s.isEmpty()) return "";
        if (s.startsWith("http://") || s.startsWith("https://") || s.startsWith("file:")
                || s.startsWith("about:") || s.startsWith("data:")) return s;
        if (looksLikeUrl(s)) {
            if (s.startsWith("localhost") || s.matches("^\\d{1,3}(\\.\\d{1,3}){3}.*")) {
                return "http://" + s;
            }
            return "https://" + s;
        }
        return null;
    }

    public static String searchUrl(Db.Engine engine, String query) {
        String tpl = engine == null ? "https://m.baidu.com/s?word=%s" : engine.template;
        String q = Uri.encode(query);
        if (tpl.contains("%s")) return tpl.replace("%s", q);
        return tpl + q;
    }

    public static String pretty(String url) {
        if (url == null) return "";
        String s = url;
        if (s.startsWith("https://")) s = s.substring(8);
        else if (s.startsWith("http://")) s = s.substring(7);
        if (s.startsWith("www.")) s = s.substring(4);
        if (s.endsWith("/") && s.length() > 1) s = s.substring(0, s.length() - 1);
        return s;
    }

    public static String decode(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Throwable t) {
            return s;
        }
    }

    public static String humanSize(long bytes) {
        if (bytes <= 0) return "0 B";
        double kb = bytes / 1024.0;
        if (kb < 1) return bytes + " B";
        if (kb < 1024) return String.format(Locale.US, "%.0f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    public static String guessMime(String name) {
        String ext = Ui.extOf(name);
        String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
        if (mime != null) return mime;
        switch (ext) {
            case "apk":
                return "application/vnd.android.package-archive";
            case "m3u8":
                return "application/vnd.apple.mpegurl";
            case "flac":
                return "audio/flac";
            case "mkv":
                return "video/x-matroska";
            case "epub":
                return "application/epub+zip";
            default:
                return "application/octet-stream";
        }
    }

    public static String safeName(String name) {
        if (TextUtils.isEmpty(name)) return "download";
        String n = name.replace('/', '_').replace('\\', '_').replace(":", "_");
        n = n.replaceAll("[\\p{Cntrl}]", "");
        if (n.length() > 120) {
            String ext = Ui.extOf(n);
            String base = ext.isEmpty() ? n : n.substring(0, n.length() - ext.length() - 1);
            n = base.substring(0, Math.min(base.length(), 100)) + (ext.isEmpty() ? "" : "." + ext);
        }
        if (n.trim().isEmpty() || n.equals(".") || n.equals("..")) return "download";
        return n;
    }

    public static String nameFromUrl(String url) {
        try {
            Uri u = Uri.parse(url);
            String last = u.getLastPathSegment();
            if (!TextUtils.isEmpty(last)) {
                String n = decode(last);
                return n;
            }
            String host = u.getHost();
            if (!TextUtils.isEmpty(host)) return host.replace('.', '_') + ".html";
        } catch (Throwable ignore) {
        }
        return "download";
    }

    public static String fileName(String url, String contentDisposition) {
        String fromHeader = null;
        if (contentDisposition != null) {
            int idx = contentDisposition.toLowerCase(Locale.ROOT).indexOf("filename=");
            if (idx >= 0) {
                String v = contentDisposition.substring(idx + 9).trim();
                if (v.startsWith("\"")) {
                    int end = v.indexOf('"', 1);
                    if (end > 1) v = v.substring(1, end);
                } else {
                    int semi = v.indexOf(';');
                    if (semi > 0) v = v.substring(0, semi);
                }
                fromHeader = decode(v.trim());
            }
        }
        String name = fromHeader != null ? fromHeader : nameFromUrl(url);
        return safeName(name);
    }

    public static String searchEngineHost(String template) {
        return hostOf(template);
    }
}
