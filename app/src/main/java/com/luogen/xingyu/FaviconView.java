package com.luogen.xingyu;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.LruCache;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/** 站点图标：先显示首字母色块，网络图标回来后再替换；失败静默保留首字母。 */
public final class FaviconView extends FrameLayout {

    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(240);
    private static final Handler UI = new Handler(Looper.getMainLooper());

    private final ImageView icon;
    private final TextView letter;
    private String pending;

    public FaviconView(Context c, float sizeDp) {
        super(c);
        int size = (int) Ui.px(c, sizeDp);
        setLayoutParams(new FrameLayout.LayoutParams(size, size));
        letter = Ui.text(c, "", sizeDp * 0.44f, Color.WHITE, true);
        letter.setGravity(Gravity.CENTER);
        letter.setSingleLine(true);
        addView(letter, new FrameLayout.LayoutParams(-1, -1));
        icon = new ImageView(c);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setPadding(Ui.dp(c, 1.5f), Ui.dp(c, 1.5f), Ui.dp(c, 1.5f), Ui.dp(c, 1.5f));
        icon.setVisibility(INVISIBLE);
        addView(icon, new FrameLayout.LayoutParams(-1, -1));
        setBackground(Ui.round(0xFF3B6FE0, Ui.dp(c, 6)));
    }

    public void clear() {
        pending = null;
        icon.setImageDrawable(null);
        icon.setVisibility(INVISIBLE);
        letter.setText("");
        setBackground(Ui.round(0xFF3B6FE0, Ui.dp(getContext(), 6)));
    }

    public void setBitmap(Bitmap bm) {
        if (bm == null) return;
        icon.setImageBitmap(bm);
        icon.setVisibility(VISIBLE);
    }

    public void setPage(String pageUrl) {
        if (TextUtils.isEmpty(pageUrl)) {
            clear();
            return;
        }
        String host = Hosts.hostOf(pageUrl);
        String label = TextUtils.isEmpty(host) ? "?" : host.substring(0, 1).toUpperCase();
        letter.setText(label);
        int color = 0xFF3B6FE0;
        if (!TextUtils.isEmpty(host)) {
            int[] palette = {0xFF3B6FE0, 0xFFE0563B, 0xFF1F9E73, 0xFF8C5BE4, 0xFFD29118,
                    0xFF2A9BC4, 0xFFC23B7A, 0xFF4A5B6E};
            color = palette[Math.abs(host.hashCode()) % palette.length];
        }
        setBackground(Ui.round(color, Ui.dp(getContext(), 6)));
        String iconUrl = Hosts.faviconUrl(pageUrl);
        if (TextUtils.isEmpty(iconUrl)) return;
        Bitmap cached = CACHE.get(iconUrl);
        if (cached != null) {
            setBitmap(cached);
            return;
        }
        icon.setVisibility(INVISIBLE);
        if (iconUrl.equals(pending)) return;
        pending = iconUrl;
        final String key = iconUrl;
        App.io.execute(() -> {
            Bitmap bm = Net.bitmap(getContext(), key);
            if (bm != null) CACHE.put(key, bm);
            UI.post(() -> {
                if (!key.equals(pending)) return;
                if (bm != null) setBitmap(bm);
            });
        });
    }

    public void setLocalFile(String path, String mime) {
        if (TextUtils.isEmpty(path)) return;
        letter.setText("");
        final java.io.File f = new java.io.File(path);
        App.io.execute(() -> {
            Bitmap bm = Thumbs.cached(getContext(), f);
            if (bm != null) UI.post(() -> setBitmap(bm));
        });
    }
}
