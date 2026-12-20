package com.luogen.xingyu;

import android.app.Activity;
import com.luogen.xingyu.BaseActivity;

import java.util.Locale;

/** 检查 GitHub 发行版并下载安装包。 */
public class Update {

    private static final String REPO = "luogen-vip/XingYuBrowser";

    public static void check(BaseActivity a, boolean manual) {
        if (a == null) return;
        if (manual) Ui.toast(a, T.t(a, "正在检查更新…"));
        App.io.execute(() -> {
            String res = Net.latestRelease(REPO);
            a.runOnUiThread(() -> {
                if (res == null) {
                    if (manual) Ui.toast(a, T.t(a, "检查失败，请稍后再试"));
                    return;
                }
                String[] parts = res.split("\\|", -1);
                String tag = parts.length > 0 ? parts[0] : "";
                String apk = parts.length > 1 ? parts[1] : "";
                if (!isNewer(tag, SettingsActivity.VERSION)) {
                    if (manual) Ui.toast(a, T.t(a, "已是最新版本 ") + SettingsActivity.VERSION);
                    return;
                }
                String shown = tag == null || tag.isEmpty() ? T.t(a, "新版本") : tag;
                if (apk == null || apk.isEmpty()) {
                    Ui.alert(a, T.t(a, "发现新版本 ") + shown,
                            T.t(a, "该发行版没有附带安装包，是否打开下载页？"),
                            T.t(a, "打开"), () -> Files.start(a, new android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse(SettingsActivity.REPO + "/releases"))),
                            T.t(a, "取消"));
                    return;
                }
                final String url = apk;
                Ui.confirm(a, T.t(a, "发现新版本 ") + shown,
                        T.t(a, "下载完成后可直接在通知栏安装。"), () -> {
                            Downloads.start(a, url, "xingyu-" + shown + ".apk",
                                    "application/vnd.android.package-archive", 0, null);
                            Ui.toast(a, T.t(a, "已加入下载队列"));
                        });
            });
        });
    }

    /** tag 形如 v1.2.0，与当前版本比较。 */
    public static boolean isNewer(String tag, String current) {
        if (tag == null) return false;
        String t = tag.trim().toLowerCase(Locale.US);
        if (t.startsWith("v")) t = t.substring(1);
        int[] a = nums(t);
        int[] b = nums(current);
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int x = i < a.length ? a[i] : 0;
            int y = i < b.length ? b[i] : 0;
            if (x > y) return true;
            if (x < y) return false;
        }
        return false;
    }

    private static int[] nums(String s) {
        String[] p = s.replaceAll("[^0-9.]", "").split("\\.");
        int n = 0;
        for (String x : p) if (!x.isEmpty()) n++;
        int[] out = new int[n];
        int k = 0;
        for (String x : p) {
            if (x.isEmpty()) continue;
            try {
                out[k++] = Integer.parseInt(x);
            } catch (Throwable e) {
                out[k++] = 0;
            }
        }
        return out;
    }
}
