package com.luogen.xingyu;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** 标签总览：卡片式列表，支持切换、关闭、排序、无痕标记。 */
public class TabsActivity extends BaseActivity {

    private LinearLayout root;
    private LinearLayout grid;
    private TextView titleView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        setContentView(root);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.bar(this));
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        paddingStatusBar(bar);
        bar.addView(Ui.iconButton(this, "back", 18, Ui.text(this), v -> finish()));
        titleView = Ui.text(this, "", 16, Ui.text(this), true);
        titleView.setPadding(Ui.dp(this, 6), 0, 0, 0);
        bar.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(Ui.iconButton(this, "plus", 18, Ui.text(this), v -> {
            Tabs.add(this, "", false);
            Tabs.current = Tabs.list.size() - 1;
            finish();
        }));
        bar.addView(Ui.iconButton(this, "incognito", 18, Ui.accent(this), v -> {
            Tabs.add(this, "", true);
            Tabs.current = Tabs.list.size() - 1;
            finish();
        }));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 16));
        sv.addView(grid, new LinearLayout.LayoutParams(-1, -2));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(Ui.bar(this));
        bottom.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 12));
        TextView clear = Ui.textButton(this, T.t(this, "关闭全部"), false, v ->
                Ui.confirm(this, T.t(this, "关闭全部标签？"),
                        T.t(this, "所有标签页都会被关闭，只保留一个空白页。"), () -> {
                            Tabs.closeAll();
                            Tabs.add(this, "", false);
                            Tabs.current = 0;
                            finish();
                        }));
        bottom.addView(clear);
        bottom.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
        bottom.addView(Ui.textButton(this, T.t(this, "新建标签"), true, v -> {
            Tabs.add(this, "", false);
            Tabs.current = Tabs.list.size() - 1;
            finish();
        }));
        root.addView(bottom, new LinearLayout.LayoutParams(-1, -2));

        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        titleView.setText(T.t(this, "标签页") + " " + Tabs.list.size());
        grid.removeAllViews();
        Context c = this;
        if (Tabs.list.isEmpty()) {
            TextView empty = Ui.text(c, T.t(c, "没有打开的标签页"), 12, Ui.sub(c), false);
            empty.setGravity(Gravity.CENTER);
            empty.setPadding(0, Ui.dp(c, 40), 0, 0);
            grid.addView(empty, new LinearLayout.LayoutParams(-1, -2));
            return;
        }
        LinearLayout row = null;
        for (int i = 0; i < Tabs.list.size(); i++) {
            if (i % 2 == 0) {
                row = new LinearLayout(c);
                row.setOrientation(LinearLayout.HORIZONTAL);
                grid.addView(row, new LinearLayout.LayoutParams(-1, -2));
            }
            final int index = i;
            row.addView(card(Tabs.list.get(i), index), new LinearLayout.LayoutParams(0, -2, 1f));
        }
        if (row != null && Tabs.list.size() % 2 == 1) {
            row.addView(new View(c), new LinearLayout.LayoutParams(0, -2, 1f));
        }
    }

    private View card(final Tabs.Tab t, final int index) {
        Context c = this;
        boolean selected = index == Tabs.current;
        LinearLayout card = new LinearLayout(c);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(c, 12), Ui.dp(c, 12), Ui.dp(c, 10), Ui.dp(c, 10));
        card.setBackground(Ui.roundStroke(Ui.card(c),
                selected ? Ui.accent(c) : Color.TRANSPARENT, Ui.dp(c, 1.2f), Ui.dp(c, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(c, 116), 1f);
        lp.setMargins(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        card.setLayoutParams(lp);

        LinearLayout top = new LinearLayout(c);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        FaviconView fav = new FaviconView(c, 18);
        fav.setPage(TextUtils.isEmpty(t.url) ? "" : t.url);
        top.addView(fav);
        TextView kind = Ui.text(c, t.incognito ? T.t(c, "无痕") : (selected ? T.t(c, "当前") : ""),
                9.5f, t.incognito || selected ? Ui.accent(c) : Ui.sub(c), false);
        kind.setPadding(Ui.dp(c, 8), 0, 0, 0);
        top.addView(kind, new LinearLayout.LayoutParams(0, -2, 1f));
        FrameLayout close = Ui.iconButton(c, "close", 12, Ui.sub(c), v -> {
            Tabs.close(t);
            if (Tabs.list.isEmpty()) {
                Tabs.add(TabsActivity.this, "", false);
                Tabs.current = 0;
            }
            render();
        });
        top.addView(close);
        card.addView(top, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(c, TextUtils.isEmpty(t.title)
                ? (TextUtils.isEmpty(t.url) ? T.t(c, "新标签页") : Hosts.pretty(t.url)) : t.title,
                13, Ui.text(c), selected);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, Ui.dp(c, 10), 0, 0);
        card.addView(title, new LinearLayout.LayoutParams(-1, 0, 1f));

        TextView host = Ui.text(c, TextUtils.isEmpty(t.url) ? "" : Hosts.hostOf(t.url),
                9.5f, Ui.sub(c), false);
        host.setSingleLine(true);
        host.setEllipsize(TextUtils.TruncateAt.END);
        host.setPadding(0, Ui.dp(c, 4), 0, 0);
        card.addView(host);

        card.setOnClickListener(v -> {
            Tabs.current = index;
            finish();
        });
        card.setOnLongClickListener(v -> {
            List<Ui.SheetItem> items = new ArrayList<>();
            items.add(new Ui.SheetItem(T.t(c, "关闭"), "trash", () -> {
                Tabs.close(t);
                if (Tabs.list.isEmpty()) {
                    Tabs.add(TabsActivity.this, "", false);
                    Tabs.current = 0;
                }
                render();
            }, Ui.danger(c)));
            items.add(new Ui.SheetItem(T.t(c, "向前移动"), "arrow.up", () -> {
                move(index, -1);
                render();
            }, 0));
            items.add(new Ui.SheetItem(T.t(c, "向后移动"), "arrow.down", () -> {
                move(index, 1);
                render();
            }, 0));
            if (!TextUtils.isEmpty(t.url)) {
                items.add(new Ui.SheetItem(T.t(c, "复制链接"), "copy",
                        () -> Ui.toast(TabsActivity.this, t.url), 0));
            }
            Ui.sheet(TabsActivity.this, null, TextUtils.isEmpty(t.url) ? null : Hosts.pretty(t.url), items);
            return true;
        });
        return card;
    }

    private void move(int from, int delta) {
        int to = from + delta;
        if (to < 0 || to >= Tabs.list.size()) return;
        Tabs.Tab t = Tabs.list.remove(from);
        Tabs.list.add(to, t);
        if (Tabs.current == from) Tabs.current = to;
        else if (Tabs.current == to) Tabs.current = from;
    }
}
