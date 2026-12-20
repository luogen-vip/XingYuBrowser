package com.luogen.xingyu;

import com.luogen.xingyu.Ui.IconView;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.File;
import java.util.Calendar;
import java.util.List;

/** 首页：问候 / 天气 / 搜索框 / 快捷网站 / 最近访问。全部控件自绘。 */
public final class HomeView extends LinearLayout {

    public interface Callbacks {
        void onSearch();

        void onOpen(String url);

        void onQuickMenu(Db.Quick q);

        /** 点击头像 / 问候语：直接改昵称、换头像，不用进设置页。 */
        void onProfile();

        /** 点击天气：设置城市 / 刷新 / 关闭首页天气。 */
        void onWeather();
    }

    private final Callbacks cb;
    private final LinearLayout grid;
    private final LinearLayout recentBox;
    private final FrameLayout weatherChip;
    private final TextView weatherText;
    private final TextView greet;
    private final LinearLayout incognitoBar;
    private final FrameLayout avatarWrap;
    private final TextView avatarInitial;
    private final ImageView avatarPhoto;
    private boolean weatherLoading;
    private long weatherAt;
    private String weatherCache;
    private String weatherCity;

    public HomeView(Context c, Callbacks cb) {
        super(c);
        this.cb = cb;
        setOrientation(VERTICAL);
        setBackgroundColor(Ui.bg(c));
        setPadding(Ui.dp(c, 18), Ui.dp(c, 10), Ui.dp(c, 18), Ui.dp(c, 16));

        // 顶部：头像 + 问候 + 天气
        LinearLayout top = new LinearLayout(c);
        top.setOrientation(HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        avatarWrap = new FrameLayout(c);
        int av = Ui.dp(c, 38);
        avatarWrap.setLayoutParams(new LinearLayout.LayoutParams(av, av));
        avatarWrap.setBackground(Ui.round(0xFF3B6FE0, av / 2f));
        avatarInitial = Ui.text(c, "", 15, Color.WHITE, true);
        avatarInitial.setGravity(Gravity.CENTER);
        avatarWrap.addView(avatarInitial, new FrameLayout.LayoutParams(-1, -1));
        avatarPhoto = new ImageView(c);
        avatarPhoto.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatarWrap.addView(avatarPhoto, new FrameLayout.LayoutParams(-1, -1));
        avatarWrap.setOnClickListener(v -> cb.onProfile());
        top.addView(avatarWrap);

        LinearLayout hello = new LinearLayout(c);
        hello.setOrientation(VERTICAL);
        hello.setPadding(Ui.dp(c, 10), 0, 0, 0);
        greet = Ui.text(c, "", 15, Ui.text(c), true);
        TextView sub = Ui.text(c, T.t(c, "干净、快速的浏览体验"), 11, Ui.sub(c), false);
        sub.setPadding(0, Ui.dp(c, 2), 0, 0);
        hello.addView(greet);
        hello.addView(sub);
        hello.setOnClickListener(v -> cb.onProfile());
        top.addView(hello, new LinearLayout.LayoutParams(0, -2, 1f));

        weatherChip = new FrameLayout(c);
        weatherChip.setBackground(Ui.round(Ui.pill(c), Ui.dp(c, 14)));
        weatherChip.setPadding(Ui.dp(c, 10), Ui.dp(c, 6), Ui.dp(c, 10), Ui.dp(c, 6));
        weatherText = Ui.text(c, "", 11f, Ui.sub(c), false);
        weatherText.setSingleLine(true);
        weatherText.setEllipsize(TextUtils.TruncateAt.END);
        weatherText.setMaxWidth(Ui.dp(c, 132));
        weatherChip.addView(weatherText, new FrameLayout.LayoutParams(-2, -2));
        weatherChip.setOnClickListener(v -> cb.onWeather());
        top.addView(weatherChip);
        addView(top, new LinearLayout.LayoutParams(-1, -2));

        // 品牌
        TextView brand = Ui.text(c, "星宇", 27, Ui.text(c), true);
        brand.setLetterSpacing(0.08f);
        brand.setPadding(0, Ui.dp(c, 26), 0, 0);
        addView(brand);
        TextView tagline = Ui.text(c, T.t(c, "把复杂留给引擎，把简单留给你"), 11.5f, Ui.sub(c), false);
        tagline.setPadding(0, Ui.dp(c, 3), 0, 0);
        addView(tagline);

        // 搜索框
        LinearLayout search = new LinearLayout(c);
        search.setOrientation(HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setBackground(Ui.round(Ui.pill(c), Ui.dp(c, 24)));
        search.setPadding(Ui.dp(c, 16), 0, Ui.dp(c, 14), 0);
        IconView mag = new IconView(c, "search", 18, Ui.sub(c));
        search.addView(mag);
        TextView hint = Ui.text(c, T.t(c, "搜索或输入网址"), 13, Ui.sub(c), false);
        hint.setPadding(Ui.dp(c, 10), 0, 0, 0);
        search.addView(hint, new LinearLayout.LayoutParams(0, -2, 1f));
        search.setOnClickListener(v -> cb.onSearch());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-1, Ui.dp(c, 48));
        slp.topMargin = Ui.dp(c, 20);
        addView(search, slp);

        // 无痕提示
        incognitoBar = new LinearLayout(c);
        incognitoBar.setOrientation(HORIZONTAL);
        incognitoBar.setGravity(Gravity.CENTER_VERTICAL);
        incognitoBar.setBackground(Ui.round(Ui.accentSoft(c), Ui.dp(c, 12)));
        incognitoBar.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 12), Ui.dp(c, 8));
        incognitoBar.addView(new IconView(c, "incognito", 16, Ui.accent(c)));
        TextView inc = Ui.text(c, T.t(c, "无痕模式：不记录历史、Cookie 独立、关闭即销毁"), 10.5f, Ui.accent(c), false);
        inc.setPadding(Ui.dp(c, 8), 0, 0, 0);
        incognitoBar.addView(inc);
        incognitoBar.setVisibility(GONE);
        LinearLayout.LayoutParams ilp = new LinearLayout.LayoutParams(-1, -2);
        ilp.topMargin = Ui.dp(c, 12);
        addView(incognitoBar, ilp);

        // 快捷网站
        TextView qTitle = Ui.text(c, T.t(c, "常用网站"), 12, Ui.sub(c), false);
        qTitle.setPadding(0, Ui.dp(c, 26), 0, Ui.dp(c, 10));
        addView(qTitle);
        grid = new LinearLayout(c);
        grid.setOrientation(VERTICAL);
        addView(grid, new LinearLayout.LayoutParams(-1, -2));

        // 最近访问
        TextView rTitle = Ui.text(c, T.t(c, "最近访问"), 12, Ui.sub(c), false);
        rTitle.setPadding(0, Ui.dp(c, 26), 0, Ui.dp(c, 6));
        addView(rTitle);
        recentBox = new LinearLayout(c);
        recentBox.setOrientation(VERTICAL);
        addView(recentBox, new LinearLayout.LayoutParams(-1, -2));

        TextView foot = Ui.text(c, "星宇浏览器 1.0.4 · Gecko 140", 9.5f, Ui.sub(c), false);
        foot.setPadding(0, Ui.dp(c, 30), 0, 0);
        foot.setAlpha(0.6f);
        addView(foot);

        refreshProfile();
        refresh();
    }

    public void setIncognito(boolean yes) {
        incognitoBar.setVisibility(yes ? VISIBLE : GONE);
    }

    /** 昵称 / 头像改动后立即刷新首页，不需要重启应用。 */
    public void refreshProfile() {
        Context c = getContext();
        String name = Prefs.profileName(c);
        avatarInitial.setText(TextUtils.isEmpty(name) ? "星"
                : name.substring(0, Math.min(1, name.length())));
        String avatarPath = Prefs.avatarPath(c);
        Bitmap bm = TextUtils.isEmpty(avatarPath) ? null : decode(avatarPath);
        if (bm != null) {
            avatarPhoto.setImageBitmap(bm);
            avatarPhoto.setVisibility(VISIBLE);
            avatarInitial.setVisibility(GONE);
        } else {
            avatarPhoto.setImageDrawable(null);
            avatarPhoto.setVisibility(GONE);
            avatarInitial.setVisibility(VISIBLE);
        }
        refreshGreeting();
    }

    public void refreshGreeting() {
        Calendar cal = Calendar.getInstance();
        int h = cal.get(Calendar.HOUR_OF_DAY);
        String when = h < 6 ? "凌晨好" : (h < 11 ? "早上好" : (h < 14 ? "中午好" : (h < 18 ? "下午好" : "晚上好")));
        String name = Prefs.profileName(getContext());
        greet.setText(when + (TextUtils.isEmpty(name) ? "" : "，" + name));
    }

    /** 首页天气：始终占位可见，加载失败也能点进去重试，不再是一片空白。 */
    public void refreshWeather(boolean force) {
        Context c = getContext();
        if (!Prefs.weatherOn(c)) {
            weatherChip.setVisibility(GONE);
            return;
        }
        weatherChip.setVisibility(VISIBLE);
        String city = Prefs.weatherCity(c);
        if (!TextUtils.equals(city, weatherCity)) {
            // 城市改了：旧天气立即作废，强制重新抓取
            weatherCity = city;
            weatherCache = null;
            weatherAt = 0;
            force = true;
        }
        if (!TextUtils.isEmpty(weatherCache)) {
            weatherText.setText(weatherCache);
        } else {
            weatherText.setText(T.t(c, "天气加载中…"));
        }
        long now = System.currentTimeMillis();
        if (weatherLoading) return;
        if (!force && !TextUtils.isEmpty(weatherCache) && now - weatherAt < 10 * 60 * 1000L) return;
        weatherLoading = true;
        App.io.execute(() -> {
            String w = Net.weather(getContext());
            post(() -> {
                weatherLoading = false;
                if (w != null) {
                    weatherCache = w;
                    weatherAt = System.currentTimeMillis();
                    weatherText.setText(w);
                } else if (TextUtils.isEmpty(weatherCache)) {
                    weatherText.setText(T.t(getContext(), "天气获取失败 · 点此重试"));
                }
                weatherChip.setVisibility(VISIBLE);
            });
        });
    }

    public String weatherSummary() {
        String s = weatherText == null ? "" : weatherText.getText().toString();
        return s;
    }

    public void refresh() {
        Context c = getContext();
        Db db = Db.get(c);

        List<Db.Quick> quicks = db.quicks();
        grid.removeAllViews();
        int cols = 4;
        LinearLayout row = null;
        for (int i = 0; i < quicks.size() + 1; i++) {
            if (i % cols == 0) {
                row = new LinearLayout(c);
                row.setOrientation(HORIZONTAL);
                row.setPadding(0, Ui.dp(c, 2), 0, Ui.dp(c, 8));
                grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            View cell = i < quicks.size() ? quickCell(quicks.get(i)) : addCell();
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
            row.addView(cell, lp);
        }

        recentBox.removeAllViews();
        List<Db.Hist> recent = db.history(null, 4);
        if (recent.isEmpty()) {
            TextView empty = Ui.text(c, T.t(c, "还没有访问记录"), 11.5f, Ui.sub(c), false);
            empty.setPadding(Ui.dp(c, 2), Ui.dp(c, 8), 0, 0);
            recentBox.addView(empty);
        } else {
            for (Db.Hist h : recent) {
                LinearLayout r = new LinearLayout(c);
                r.setOrientation(HORIZONTAL);
                r.setGravity(Gravity.CENTER_VERTICAL);
                r.setPadding(Ui.dp(c, 2), Ui.dp(c, 7), Ui.dp(c, 2), Ui.dp(c, 7));
                FaviconView fav = new FaviconView(c, 20);
                fav.setPage(h.url);
                r.addView(fav);
                LinearLayout tc = new LinearLayout(c);
                tc.setOrientation(VERTICAL);
                tc.setPadding(Ui.dp(c, 10), 0, 0, 0);
                TextView title = Ui.text(c, TextUtils.isEmpty(h.title) ? Hosts.pretty(h.url) : h.title,
                        12.5f, Ui.text(c), false);
                title.setSingleLine(true);
                title.setEllipsize(TextUtils.TruncateAt.END);
                TextView host = Ui.text(c, Hosts.hostOf(h.url), 10, Ui.sub(c), false);
                tc.addView(title);
                tc.addView(host);
                r.addView(tc, new LinearLayout.LayoutParams(0, -2, 1f));
                r.setOnClickListener(v -> cb.onOpen(h.url));
                recentBox.addView(r, new LinearLayout.LayoutParams(-1, -2));
            }
        }

        refreshWeather(false);
    }

    private View quickCell(Db.Quick q) {
        Context c = getContext();
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout box = new FrameLayout(c);
        int sz = Ui.dp(c, 46);
        box.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        box.setBackground(Ui.round(Ui.pill(c), Ui.dp(c, 14)));
        FaviconView fav = new FaviconView(c, 27);
        box.addView(fav, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        fav.setPage(q.url);
        cell.addView(box);
        TextView tv = Ui.text(c, q.title, 10.5f, Ui.text(c), false);
        tv.setSingleLine(true);
        tv.setEllipsize(TextUtils.TruncateAt.END);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, Ui.dp(c, 6), 0, 0);
        cell.addView(tv, new LinearLayout.LayoutParams(-1, -2));
        cell.setOnClickListener(v -> cb.onOpen(q.url));
        cell.setOnLongClickListener(v -> {
            cb.onQuickMenu(q);
            return true;
        });
        return cell;
    }

    private View addCell() {
        final Context c = getContext();
        LinearLayout cell = new LinearLayout(c);
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        FrameLayout box = new FrameLayout(c);
        int sz = Ui.dp(c, 46);
        box.setLayoutParams(new LinearLayout.LayoutParams(sz, sz));
        box.setBackground(Ui.round(Ui.pill(c), Ui.dp(c, 14)));
        IconView plus = new IconView(c, "plus", 16, Ui.sub(c));
        box.addView(plus, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        cell.addView(box);
        TextView tv = Ui.text(c, T.t(c, "添加"), 10.5f, Ui.sub(c), false);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, Ui.dp(c, 6), 0, 0);
        cell.addView(tv, new LinearLayout.LayoutParams(-1, -2));
        cell.setOnClickListener(v -> Ui.prompt((BaseActivity) c, T.t(c, "添加快捷网站"),
                "", "https://", url -> {
                    String u = Hosts.normalizeInput(url);
                    if (TextUtils.isEmpty(u)) {
                        Ui.toast(c, T.t(c, "地址无效"));
                        return;
                    }
                    Db.get(c).addQuick(Hosts.hostOf(u), u);
                    refresh();
                }));
        return cell;
    }

    private static Bitmap decode(String path) {
        try {
            File f = new File(path);
            if (!f.exists()) return null;
            BitmapFactory.Options o = new BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            BitmapFactory.decodeFile(path, o);
            int sample = 1;
            int max = Math.max(o.outWidth, o.outHeight);
            while (max / sample > 128) sample *= 2;
            BitmapFactory.Options o2 = new BitmapFactory.Options();
            o2.inSampleSize = sample;
            return BitmapFactory.decodeFile(path, o2);
        } catch (Throwable t) {
            return null;
        }
    }
}
