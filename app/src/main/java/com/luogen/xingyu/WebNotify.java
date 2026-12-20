package com.luogen.xingyu;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.WebNotification;
import org.mozilla.geckoview.WebNotificationDelegate;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/** 网页通知：把站点的通知转成系统通知，图标尽量取站点图片。 */
public final class WebNotify implements WebNotificationDelegate {

    /** 通知被系统权限挡住时，仍可在应用内查看。 */
    public static final class Item {
        public String title;
        public String text;
        public String source;
        public long ts;
    }

    public static final List<Item> RECENT = new ArrayList<>();

    private WebNotify() {
    }

    public static void wire(GeckoRuntime runtime) {
        try {
            runtime.setWebNotificationDelegate(new WebNotify());
        } catch (Throwable ignore) {
        }
    }

    @Override
    public void onShowNotification(WebNotification n) {
        if (n == null) return;
        int id = notifId(n);
        Item item = new Item();
        item.title = n.title;
        item.text = n.text;
        item.source = n.source;
        item.ts = System.currentTimeMillis();
        synchronized (RECENT) {
            RECENT.add(0, item);
            while (RECENT.size() > 60) RECENT.remove(RECENT.size() - 1);
        }
        final String iconUrl = n.imageUrl != null ? n.imageUrl : Hosts.faviconUrl(n.source);
        final String title = n.title;
        final String text = n.text;
        final String source = n.source;
        App.io.execute(() -> {
            Bitmap bm = loadIcon(iconUrl);
            Notify.web(App.ctx, title, text, bm, source, id);
        });
    }

    @Override
    public void onCloseNotification(WebNotification n) {
        if (n == null) return;
        Notify.cancel(App.ctx, notifId(n), 0);
    }

    private static int notifId(WebNotification n) {
        int a = n.tag == null ? 0 : n.tag.hashCode();
        int b = n.source == null ? 0 : n.source.hashCode();
        return (a ^ b) & 0x7FFFFFF;
    }

    private static Bitmap loadIcon(String url) {
        if (url == null) return null;
        try {
            HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
            con.setConnectTimeout(5000);
            con.setReadTimeout(5000);
            con.setInstanceFollowRedirects(true);
            InputStream in = con.getInputStream();
            Bitmap bm = BitmapFactory.decodeStream(in);
            in.close();
            if (bm == null) return null;
            int size = Math.max(bm.getWidth(), bm.getHeight());
            if (size > 256) {
                float scale = 256f / size;
                bm = Bitmap.createScaledBitmap(bm, Math.max(1, (int) (bm.getWidth() * scale)),
                        Math.max(1, (int) (bm.getHeight() * scale)), true);
            }
            return bm;
        } catch (Throwable t) {
            return null;
        }
    }
}
