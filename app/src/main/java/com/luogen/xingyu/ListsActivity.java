package com.luogen.xingyu;

import com.luogen.xingyu.Ui.IconView;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 书签 / 历史 / 下载 / 密码 四类列表页。 */
public class ListsActivity extends BaseActivity {

    public static final int MODE_MARKS = 1;
    public static final int MODE_HISTORY = 2;
    public static final int MODE_DOWNLOADS = 3;
    public static final int MODE_LOGINS = 4;

    private static final int REQ_IMPORT = 4101;
    private static final int REQ_EXPORT = 4102;

    private int mode;
    private LinearLayout root;
    private TextView titleView;
    private LinearLayout listBox;
    private LinearLayout bar;
    private final List<Long> folderStack = new ArrayList<>();

    private final Downloads.Listener dlListener = () -> runOnUiThread(() -> {
        if (mode == MODE_DOWNLOADS) render();
    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mode = getIntent().getIntExtra("mode", MODE_HISTORY);
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        setContentView(root);

        bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.bar(this));
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        paddingStatusBar(bar);
        bar.addView(Ui.iconButton(this, "back", 18, Ui.text(this), v -> {
            if (mode == MODE_MARKS && !folderStack.isEmpty()) {
                folderStack.remove(folderStack.size() - 1);
                render();
            } else {
                finish();
            }
        }));
        titleView = Ui.text(this, "", 16, Ui.text(this), true);
        titleView.setPadding(Ui.dp(this, 6), 0, 0, 0);
        bar.addView(titleView, new LinearLayout.LayoutParams(0, -2, 1f));
        bar.addView(Ui.iconButton(this, "more", 18, Ui.text(this), v -> showActions()));
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        listBox.setPadding(Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 20));
        sv.addView(listBox, new LinearLayout.LayoutParams(-1, -2));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        if (mode == MODE_DOWNLOADS) Downloads.listeners.add(dlListener);
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        render();
    }

    @Override
    protected void onDestroy() {
        Downloads.listeners.remove(dlListener);
        super.onDestroy();
    }

    private void render() {
        listBox.removeAllViews();
        switch (mode) {
            case MODE_MARKS:
                renderMarks();
                break;
            case MODE_HISTORY:
                renderHistory();
                break;
            case MODE_DOWNLOADS:
                renderDownloads();
                break;
            default:
                renderLogins();
                break;
        }
    }

    private void showActions() {
        List<Ui.SheetItem> items = new ArrayList<>();
        if (mode == MODE_MARKS) {
            items.add(new Ui.SheetItem(T.t(this, "新建书签"), "plus", this::addMark, Ui.accent(this)));
            items.add(new Ui.SheetItem(T.t(this, "新建文件夹"), "folder", this::addFolder, Ui.accent(this)));
            items.add(new Ui.SheetItem(T.t(this, "从 HTML 导入"), "backup", this::importMarks, 0));
            items.add(new Ui.SheetItem(T.t(this, "导出为 HTML"), "restore", this::exportMarks, 0));
        } else if (mode == MODE_HISTORY) {
            items.add(new Ui.SheetItem(T.t(this, "清空历史"), "trash", () ->
                    Ui.confirm(this, T.t(this, "清空浏览历史？"), T.t(this, "此操作不可撤销。"), () -> {
                        Db.get(this).clearHistory();
                        render();
                    }), Ui.danger(this)));
            items.add(new Ui.SheetItem(T.t(this, "清空搜索历史"), "trash", () -> {
                Db.get(this).clearSearches();
                toast(T.t(this, "已清空搜索历史"));
            }, 0));
        } else if (mode == MODE_DOWNLOADS) {
            items.add(new Ui.SheetItem(T.t(this, "清理已结束任务"), "trash", () -> {
                for (Db.Download d : Db.get(this).downloads(-1)) {
                    if (d.status == Db.DL_DONE || d.status == Db.DL_FAILED
                            || d.status == Db.DL_CANCELED) {
                        Db.get(this).deleteDownload(d.id);
                    }
                }
                render();
            }, Ui.danger(this)));
        } else {
            items.add(new Ui.SheetItem(T.t(this, "添加账号"), "plus", this::addLogin, Ui.accent(this)));
            items.add(new Ui.SheetItem(T.t(this, "清空密码库"), "trash", () ->
                    Ui.confirm(this, T.t(this, "清空全部保存的密码？"),
                            T.t(this, "此操作不可撤销。"), () -> {
                                Db.get(this).clearLogins();
                                render();
                            }), Ui.danger(this)));
        }
        if (items.isEmpty()) return;
        Ui.sheet(this, null, null, items);
    }

    // ------------------------------------------------------------------ 书签

    private long currentFolder() {
        return folderStack.isEmpty() ? 0 : folderStack.get(folderStack.size() - 1);
    }

    private void renderMarks() {
        long parent = currentFolder();
        String folderName = parent == 0 ? T.t(this, "全部书签") : Db.get(this).folderName(parent);
        titleView.setText(folderName);
        if (parent != 0) {
            TextView up = Ui.textButton(this, T.t(this, "返回上级"), false, v -> {
                folderStack.remove(folderStack.size() - 1);
                render();
            });
            listBox.addView(up);
            listBox.addView(Ui.gap(this, 8));
        }
        List<Db.Mark> marks = Db.get(this).marks(parent);
        if (marks.isEmpty()) {
            listBox.addView(empty(T.t(this, "这里还没有书签，点右上角新增")));
            return;
        }
        for (Db.Mark m : marks) {
            View row;
            if (m.folder) {
                row = Ui.listRow(this, new IconView(this, "folder", 18, Ui.accent(this)),
                        m.title, T.t(this, "文件夹"), v -> {
                            folderStack.add(m.id);
                            render();
                        }, null);
            } else {
                FaviconView fav = new FaviconView(this, 22);
                fav.setPage(m.url);
                row = Ui.listRow(this, fav, m.title, Hosts.pretty(m.url),
                        v -> openUrl(m.url), null);
            }
            row.setOnLongClickListener(v -> {
                markMenu(m);
                return true;
            });
            listBox.addView(row);
        }
    }

    private void markMenu(Db.Mark m) {
        List<Ui.SheetItem> items = new ArrayList<>();
        if (!m.folder) {
            items.add(new Ui.SheetItem(T.t(this, "打开"), "globe", () -> openUrl(m.url), 0));
            items.add(new Ui.SheetItem(T.t(this, "复制链接"), "copy",
                    () -> toast(m.url), 0));
        }
        items.add(new Ui.SheetItem(T.t(this, "重命名"), "edit", () -> Ui.prompt(this,
                T.t(this, "名称"), m.title, "", name -> {
                    if (name.trim().isEmpty()) return;
                    Db.get(this).updateMark(m.id, name.trim(), m.url);
                    render();
                }), 0));
        if (!m.folder) {
            items.add(new Ui.SheetItem(T.t(this, "修改网址"), "link", () -> Ui.prompt(this,
                    T.t(this, "网址"), m.url, "https://", url -> {
                        String u = Hosts.normalizeInput(url);
                        if (TextUtils.isEmpty(u)) return;
                        Db.get(this).updateMark(m.id, m.title, u);
                        render();
                    }), 0));
            items.add(new Ui.SheetItem(T.t(this, "移动到文件夹"), "folder", () -> chooseFolder(m), 0));
        }
        items.add(new Ui.SheetItem(T.t(this, "删除"), "trash", () ->
                Ui.confirm(this, T.t(this, "删除“") + m.title + "”？", T.t(this, "此操作不可撤销。"), () -> {
                    Db.get(this).deleteMark(m.id);
                    render();
                }), Ui.danger(this)));
        Ui.sheet(this, m.title, m.folder ? null : Hosts.pretty(m.url), items);
    }

    private void chooseFolder(Db.Mark m) {
        final List<Db.Mark> folders = new ArrayList<>();
        folders.add(null);
        for (Db.Mark f : Db.get(this).marks(0)) {
            if (f.folder) folders.add(f);
        }
        String[] labels = new String[folders.size()];
        labels[0] = T.t(this, "根目录");
        for (int i = 1; i < folders.size(); i++) labels[i] = folders.get(i).title;
        Ui.choice(this, T.t(this, "移动到"), labels, -1, idx -> {
            long target = idx == 0 ? 0 : folders.get(idx).id;
            Db.get(this).moveMark(m.id, target);
            render();
        });
    }

    private void addMark() {
        Ui.prompt(this, T.t(this, "书签名称"), "", "", name -> {
            if (name.trim().isEmpty()) return;
            Ui.prompt(this, T.t(this, "网址"), "", "https://", url -> {
                String u = Hosts.normalizeInput(url);
                if (TextUtils.isEmpty(u)) return;
                Db.get(this).addMark(currentFolder(), false, name.trim(), u);
                render();
            });
        });
    }

    private void addFolder() {
        Ui.prompt(this, T.t(this, "文件夹名称"), "", "", name -> {
            if (name.trim().isEmpty()) return;
            Db.get(this).addMark(currentFolder(), true, name.trim(), "");
            render();
        });
    }

    private void importMarks() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        try {
            startActivityForResult(i, REQ_IMPORT);
        } catch (Throwable t) {
            toast(T.t(this, "无法打开文件选择器"));
        }
    }

    private void exportMarks() {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("text/html");
        i.putExtra(Intent.EXTRA_TITLE, "xingyu-bookmarks.html");
        try {
            startActivityForResult(i, REQ_EXPORT);
        } catch (Throwable t) {
            toast(T.t(this, "无法创建文件"));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_IMPORT) {
            importFrom(uri);
        } else if (requestCode == REQ_EXPORT) {
            exportTo(uri);
        }
    }

    private void importFrom(Uri uri) {
        App.io.execute(() -> {
            int count = 0;
            try {
                InputStream in = getContentResolver().openInputStream(uri);
                BufferedReader br = new BufferedReader(new InputStreamReader(in, "UTF-8"));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line).append('\n');
                br.close();
                Pattern p = Pattern.compile("<a\\s+[^>]*href=\"([^\"]+)\"[^>]*>(.*?)</a>",
                        Pattern.CASE_INSENSITIVE | Pattern.DOTALL);
                Matcher m = p.matcher(sb.toString());
                long parent = currentFolder();
                while (m.find()) {
                    String url = m.group(1);
                    String title = m.group(2).replaceAll("<[^>]+>", "").trim();
                    if (url == null || url.startsWith("javascript:")) continue;
                    Db.get(this).addMark(parent, false,
                            TextUtils.isEmpty(title) ? Hosts.pretty(url) : title, url);
                    count++;
                }
            } catch (Throwable t) {
                count = -1;
            }
            final int n = count;
            runOnUiThread(() -> {
                if (n < 0) toast(T.t(this, "导入失败"));
                else {
                    toast(T.t(this, "已导入 ") + n + T.t(this, " 个书签"));
                    render();
                }
            });
        });
    }

    private void exportTo(Uri uri) {
        App.io.execute(() -> {
            boolean ok = true;
            try {
                OutputStream out = getContentResolver().openOutputStream(uri);
                StringBuilder sb = new StringBuilder();
                sb.append("<!DOCTYPE NETSCAPE-Bookmark-file-1>\n<META HTTP-EQUIV=\"Content-Type\" ")
                        .append("CONTENT=\"text/html; charset=UTF-8\">\n<TITLE>Bookmarks</TITLE>\n<H1>Bookmarks</H1>\n<DL><p>\n");
                for (Db.Mark m : Db.get(this).allMarks()) {
                    if (m.folder) continue;
                    sb.append("<DT><A HREF=\"").append(escape(m.url)).append("\">")
                            .append(escape(TextUtils.isEmpty(m.title) ? m.url : m.title))
                            .append("</A>\n");
                }
                sb.append("</DL><p>\n");
                out.write(sb.toString().getBytes("UTF-8"));
                out.close();
            } catch (Throwable t) {
                ok = false;
            }
            final boolean done = ok;
            runOnUiThread(() -> toast(done ? T.t(this, "书签已导出") : T.t(this, "导出失败")));
        });
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    // ------------------------------------------------------------------ 历史

    private void renderHistory() {
        titleView.setText(T.t(this, "浏览历史"));
        List<Db.Hist> list = Db.get(this).history(null, 800);
        if (list.isEmpty()) {
            listBox.addView(empty(T.t(this, "还没有浏览记录")));
            return;
        }
        SimpleDateFormat hm = new SimpleDateFormat("HH:mm", Locale.getDefault());
        String lastDay = "";
        for (Db.Hist h : list) {
            String day = dayLabel(h.ts);
            if (!day.equals(lastDay)) {
                lastDay = day;
                TextView header = Ui.sectionTitle(this, day);
                listBox.addView(header);
            }
            FaviconView fav = new FaviconView(this, 22);
            fav.setPage(h.url);
            View row = Ui.listRow(this, fav,
                    TextUtils.isEmpty(h.title) ? Hosts.pretty(h.url) : h.title,
                    hm.format(new Date(h.ts)) + " · " + Hosts.hostOf(h.url),
                    v -> openUrl(h.url), null);
            row.setOnLongClickListener(v -> {
                List<Ui.SheetItem> items = new ArrayList<>();
                items.add(new Ui.SheetItem(T.t(this, "打开"), "globe", () -> openUrl(h.url), 0));
                items.add(new Ui.SheetItem(T.t(this, "复制链接"), "copy", () -> toast(h.url), 0));
                items.add(new Ui.SheetItem(T.t(this, "删除此条"), "trash", () -> {
                    Db.get(this).deleteHistory(h.id);
                    render();
                }, Ui.danger(this)));
                Ui.sheet(this, null, Hosts.pretty(h.url), items);
                return true;
            });
            listBox.addView(row);
        }
    }

    private String dayLabel(long ts) {
        java.util.Calendar now = java.util.Calendar.getInstance();
        java.util.Calendar then = java.util.Calendar.getInstance();
        then.setTimeInMillis(ts);
        if (now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR)
                && now.get(java.util.Calendar.DAY_OF_YEAR) == then.get(java.util.Calendar.DAY_OF_YEAR)) {
            return T.t(this, "今天");
        }
        now.add(java.util.Calendar.DAY_OF_YEAR, -1);
        if (now.get(java.util.Calendar.YEAR) == then.get(java.util.Calendar.YEAR)
                && now.get(java.util.Calendar.DAY_OF_YEAR) == then.get(java.util.Calendar.DAY_OF_YEAR)) {
            return T.t(this, "昨天");
        }
        return new SimpleDateFormat("M月d日", Locale.getDefault()).format(new Date(ts));
    }

    // ------------------------------------------------------------------ 下载

    private void renderDownloads() {
        titleView.setText(T.t(this, "下载管理"));
        List<Db.Download> list = Db.get(this).downloads(-1);
        if (list.isEmpty()) {
            listBox.addView(empty(T.t(this, "还没有下载任务")));
            return;
        }
        for (Db.Download d : list) {
            View leading;
            if (d.status == Db.DL_DONE && !TextUtils.isEmpty(d.path)
                    && !d.path.startsWith("content://")) {
                FaviconView fav = new FaviconView(this, 34);
                fav.setLocalFile(d.path, d.mime);
                leading = fav;
            } else {
                leading = Ui.fileBadge(this, Ui.extOf(d.name), Ui.extColor(Ui.extOf(d.name)));
            }
            View row = Ui.listRow(this, leading, d.name, downloadSub(d), v -> openDownload(d), null);
            row.setOnLongClickListener(v -> {
                downloadMenu(d);
                return true;
            });
            listBox.addView(row);
        }
    }

    private String downloadSub(Db.Download d) {
        switch (d.status) {
            case Db.DL_RUNNING: {
                int pct = d.size > 0 ? (int) (d.done * 100 / d.size) : 0;
                return T.t(this, "下载中 ") + pct + "% · " + Hosts.humanSize(d.done)
                        + "/" + (d.size > 0 ? Hosts.humanSize(d.size) : T.t(this, "未知"));
            }
            case Db.DL_DONE:
                return T.t(this, "已完成") + " · " + Hosts.humanSize(d.done
                        + (d.size > d.done ? 0 : 0)) + " · " + Hosts.guessMime(d.name);
            case Db.DL_FAILED:
                return T.t(this, "下载失败") + (TextUtils.isEmpty(d.path) ? "" : " · " + d.path);
            case Db.DL_PAUSED:
                return T.t(this, "已暂停") + " · " + Hosts.humanSize(d.done);
            case Db.DL_CANCELED:
                return T.t(this, "已取消");
            default:
                return Hosts.humanSize(d.done);
        }
    }

    private void openDownload(Db.Download d) {
        if (d.status != Db.DL_DONE || TextUtils.isEmpty(d.path)) {
            toast(T.t(this, "文件还没下载完成"));
            return;
        }
        if (Notify.isApk(d.mime, d.name)) {
            Files.installApk(this, d.path);
        } else {
            Files.start(this, Files.openIntent(this, d.path, d.mime));
        }
    }

    private void downloadMenu(Db.Download d) {
        List<Ui.SheetItem> items = new ArrayList<>();
        if (d.status == Db.DL_RUNNING || d.status == Db.DL_PAUSED) {
            Downloads.Task task = Downloads.task(d.id);
            if (task != null && !task.paused) {
                items.add(new Ui.SheetItem(T.t(this, "暂停"), "close", () -> {
                    Downloads.pause(this, d.id);
                    render();
                }, 0));
            } else {
                items.add(new Ui.SheetItem(T.t(this, "继续"), "arrow.down", () -> {
                    Downloads.resume(this, d.id);
                    render();
                }, 0));
            }
            items.add(new Ui.SheetItem(T.t(this, "取消"), "trash", () -> {
                Downloads.cancel(this, d.id);
                render();
            }, 0));
        }
        if (d.status == Db.DL_DONE) {
            items.add(new Ui.SheetItem(T.t(this, "打开"), "file", () -> openDownload(d), 0));
            items.add(new Ui.SheetItem(T.t(this, "分享"), "share", () ->
                    Files.start(this, Files.shareIntent(this, d.path, d.mime)), 0));
        }
        if (d.status == Db.DL_FAILED || d.status == Db.DL_CANCELED) {
            items.add(new Ui.SheetItem(T.t(this, "重新下载"), "refresh", () -> {
                Downloads.start(this, d.url, d.name, d.mime, d.size, null);
                startService(new Intent(this, DownloadService.class));
                render();
            }, 0));
        }
        items.add(new Ui.SheetItem(T.t(this, "复制链接"), "copy", () -> toast(d.url), 0));
        items.add(new Ui.SheetItem(T.t(this, "删除任务"), "trash", () ->
                Ui.confirm(this, T.t(this, "删除任务？"),
                        T.t(this, "已下载的文件也会一并删除。"), () -> {
                            Downloads.remove(this, d.id, true);
                            render();
                        }), Ui.danger(this)));
        Ui.sheet(this, d.name, d.url, items);
    }

    // ------------------------------------------------------------------ 密码

    private void renderLogins() {
        titleView.setText(T.t(this, "密码库"));
        List<Db.Login> list = Db.get(this).logins(null);
        if (list.isEmpty()) {
            listBox.addView(empty(T.t(this, "还没有保存的账号密码")));
            return;
        }
        for (Db.Login l : list) {
            View row = Ui.listRow(this, Ui.avatar(this, TextUtils.isEmpty(l.username)
                            ? "?" : l.username.substring(0, 1), 32),
                    Hosts.hostOf(l.origin) + " · " + l.username,
                    l.origin + " · " + T.t(this, "密码已加密保存"),
                    v -> loginMenu(l), null);
            listBox.addView(row);
        }
    }

    private void loginMenu(Db.Login l) {
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(this, "复制用户名"), "user", () -> {
            copyToClip(l.username);
        }, 0));
        items.add(new Ui.SheetItem(T.t(this, "复制密码"), "copy", () -> copyToClip(l.password), 0));
        items.add(new Ui.SheetItem(T.t(this, "打开网站"), "globe", () -> openUrl(l.origin), 0));
        items.add(new Ui.SheetItem(T.t(this, "修改密码"), "edit", () -> Ui.prompt(this,
                T.t(this, "新密码"), l.password, "", pass -> {
                    if (TextUtils.isEmpty(pass)) return;
                    Db.get(this).saveLogin(l.origin, l.username, pass, l.note);
                    render();
                }), 0));
        items.add(new Ui.SheetItem(T.t(this, "删除"), "trash", () -> {
            Db.get(this).deleteLogin(l.id);
            Notify.refreshLoginBadge();
            render();
        }, Ui.danger(this)));
        Ui.sheet(this, Hosts.hostOf(l.origin), l.username, items);
    }

    private void addLogin() {
        Ui.prompt(this, T.t(this, "网站地址"), "", "https://", url -> {
            String u = Hosts.normalizeInput(url);
            if (TextUtils.isEmpty(u)) return;
            Ui.prompt(this, T.t(this, "用户名"), "", "", user ->
                    Ui.prompt(this, T.t(this, "密码"), "", "", pass -> {
                        if (TextUtils.isEmpty(pass)) return;
                        Db.get(this).saveLogin(u, user, pass, "");
                        Notify.refreshLoginBadge();
                        render();
                    }));
        });
    }

    private void copyToClip(String text) {
        android.content.ClipboardManager cm =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(android.content.ClipData.newPlainText("xingyu", text));
            toast(T.t(this, "已复制"));
        }
    }

    // ------------------------------------------------------------------ 公共

    private void openUrl(String url) {
        if (TextUtils.isEmpty(url)) return;
        Intent i = new Intent(this, BrowserActivity.class);
        i.setAction(Intent.ACTION_VIEW);
        i.setData(Uri.parse(url));
        i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }

    private View empty(String text) {
        TextView tv = Ui.text(this, text, 12, Ui.sub(this), false);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, Ui.dp(this, 48), 0, 0);
        return tv;
    }
}
