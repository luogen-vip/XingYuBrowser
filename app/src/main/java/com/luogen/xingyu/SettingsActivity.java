package com.luogen.xingyu;

import com.luogen.xingyu.Ui.IconView;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Process;
import android.provider.Settings;
import android.text.TextUtils;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.mozilla.geckoview.StorageController;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;

/** 设置页：外观、浏览、隐私、下载、个人资料、数据与关于。 */
public class SettingsActivity extends BaseActivity {

    private static final int REQ_FONT = 5001;
    private static final int REQ_AVATAR = 5002;
    private static final int REQ_TREE = 5003;
    private static final int REQ_RESTORE = 5004;

    public static final String VERSION = "1.0.4";
    public static final String REPO = "https://github.com/luogen-vip/XingYuBrowser";

    private LinearLayout content;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        setContentView(root);

        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Ui.bar(this));
        bar.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        paddingStatusBar(bar);
        bar.addView(Ui.iconButton(this, "back", 18, Ui.text(this), v -> finish()));
        TextView title = Ui.text(this, T.t(this, "设置"), 16, Ui.text(this), true);
        title.setPadding(Ui.dp(this, 6), 0, 0, 0);
        bar.addView(title);
        root.addView(bar, new LinearLayout.LayoutParams(-1, -2));

        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0, 0, 0, Ui.dp(this, 24));
        sv.addView(content, new LinearLayout.LayoutParams(-1, -2));
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        build();
    }

    private void build() {
        content.removeAllViews();

        // 外观
        section(T.t(this, "外观"));
        valueRow("sun", T.t(this, "主题"), themeName(), null,
                () -> Ui.choice(this, T.t(this, "主题"),
                        new String[]{T.t(this, "跟随系统"), T.t(this, "浅色"), T.t(this, "深色")},
                        themeIndex(), idx -> {
                            Prefs.setTheme(this, idx == 0 ? "system" : (idx == 1 ? "light" : "dark"));
                            Prefs.bumpUiEpoch(this);
                            recreate();
                        }));
        valueRow("globe", T.t(this, "语言"), langName(), null,
                () -> Ui.choice(this, T.t(this, "语言"),
                        new String[]{"简体中文", "繁體中文", "English", "日本語"}, langIndex(), idx -> {
                            Prefs.setLang(this, idx == 0 ? "zh" : (idx == 1 ? "zh-TW"
                                    : (idx == 2 ? "en" : "ja")));
                            Prefs.bumpUiEpoch(this);
                            recreate();
                        }));
        valueRow("text", T.t(this, "界面字号"), Prefs.appFontScale(this) + "%", null,
                () -> Ui.choice(this, T.t(this, "界面字号"),
                        new String[]{"90%", "100%", "110%", "120%"}, scaleIndex(), idx -> {
                            Prefs.setAppFontScale(this, new int[]{90, 100, 110, 120}[idx]);
                            Prefs.bumpUiEpoch(this);
                            recreate();
                        }));
        valueRow("code", T.t(this, "字体"), fontName(), null,
                () -> Ui.choice(this, T.t(this, "字体"),
                        new String[]{T.t(this, "系统默认"), T.t(this, "衬线"), T.t(this, "等宽"),
                                T.t(this, "导入字体文件"), T.t(this, "恢复默认")},
                        fontIndex(), idx -> {
                            if (idx == 3) {
                                pickFile("font/*", REQ_FONT);
                            } else if (idx == 4) {
                                Prefs.setFontPath(this, "");
                                Prefs.setFontPreset(this, "system");
                                Prefs.bumpUiEpoch(this);
                                recreate();
                            } else {
                                Prefs.setFontPreset(this, new String[]{"system", "serif", "mono"}[idx]);
                                Prefs.bumpUiEpoch(this);
                                recreate();
                            }
                        }));
        valueRow("arrow.up", T.t(this, "地址栏位置"), addrPosName(), null,
                () -> Ui.choice(this, T.t(this, "地址栏位置"),
                        new String[]{T.t(this, "顶部"), T.t(this, "底部")},
                        "bottom".equals(Prefs.addrPos(this)) ? 1 : 0, idx -> {
                            Prefs.setAddrPos(this, idx == 0 ? "top" : "bottom");
                            build();
                        }));
        switchRow("split", T.t(this, "滑动切换标签"), T.t(this, "在底部区域左右滑动切换标签"),
                Prefs.swipeTabs(this), (sw, v) -> Prefs.setBool(this, "swipe_tabs", v));

        // 浏览
        section(T.t(this, "浏览"));
        valueRow("search", T.t(this, "搜索引擎"), Db.get(this).defaultEngine(this).name, null,
                () -> {
                    List<Db.Engine> engines = Db.get(this).engines();
                    String[] names = new String[engines.size()];
                    int checked = 0;
                    for (int i = 0; i < engines.size(); i++) {
                        names[i] = engines.get(i).name;
                        if (engines.get(i).id.equals(Db.get(this).defaultEngine(this).id)) checked = i;
                    }
                    final List<Db.Engine> list = engines;
                    Ui.choice(this, T.t(this, "搜索引擎"), names, checked, idx -> {
                        Prefs.setDefaultEngine(this, list.get(idx).id);
                        build();
                    });
                });
        valueRow("plus", T.t(this, "打开新链接"), newLinkName(), null,
                () -> Ui.choice(this, T.t(this, "打开新链接"),
                        new String[]{T.t(this, "当前页面"), T.t(this, "新标签并切换"), T.t(this, "后台新标签")},
                        newLinkIndex(), idx -> {
                            Prefs.setNewLink(this,
                                    new String[]{"same", "foreground", "background"}[idx]);
                            build();
                        }));
        valueRow("home", T.t(this, "首页样式"), Prefs.homeMode(this), null,
                () -> Ui.choice(this, T.t(this, "首页样式"),
                        new String[]{T.t(this, "快捷网站"), T.t(this, "极简")},
                        "simple".equals(Prefs.homeMode(this)) ? 1 : 0, idx -> {
                            Prefs.setHomeMode(this, idx == 0 ? "grid" : "simple");
                            build();
                        }));
        switchRow("incognito", T.t(this, "启动恢复标签"), T.t(this, "关闭后每次启动只打开一个空白页"),
                Prefs.restoreSession(this), (sw, v) -> Prefs.setBool(this, "restore_session", v));
        switchRow("arrow.down", T.t(this, "下拉刷新"), T.t(this, "在页面顶部下拉重新加载"),
                Prefs.pullRefresh(this), (sw, v) -> Prefs.setBool(this, "pull_refresh", v));
        switchRow("code", T.t(this, "启用 JavaScript"), T.t(this, "关闭后部分网页无法正常显示"),
                Prefs.jsEnabled(this), (sw, v) -> {
                    Prefs.setJsEnabled(this, v);
                    toast(T.t(this, "重启应用后生效"));
                });
        switchRow("image", T.t(this, "屏蔽网页图片"), T.t(this, "内核暂不支持，开关仅记录偏好"),
                !Prefs.imagesEnabled(this), (sw, v) -> {
                    Prefs.setImagesEnabled(this, !v);
                    if (v) toast(T.t(this, "当前内核不支持屏蔽图片"));
                });
        valueRow("text", T.t(this, "页面缩放"), Prefs.textZoom(this) + "%", null,
                () -> Ui.choice(this, T.t(this, "页面缩放"),
                        new String[]{"80%", "100%", "120%", "150%"}, zoomIndex(), idx -> {
                            Prefs.setTextZoom(this, new int[]{80, 100, 120, 150}[idx]);
                            toast(T.t(this, "重启应用后生效"));
                        }));
        valueRow("globe", T.t(this, "浏览器标识"), uaName(), null,
                () -> Ui.choice(this, T.t(this, "浏览器标识"),
                        new String[]{T.t(this, "手机版"), T.t(this, "电脑版"), T.t(this, "自定义")},
                        uaIndex(), idx -> {
                            if (idx == 2) {
                                Ui.prompt(this, T.t(this, "自定义 User-Agent"),
                                        Prefs.uaCustom(this), "Mozilla/5.0 ...", ua -> {
                                            Prefs.setUaCustom(this, ua);
                                            Prefs.setUaMode(this, "custom");
                                            build();
                                        });
                            } else {
                                Prefs.setUaMode(this, idx == 0 ? "mobile" : "desktop");
                                build();
                            }
                        }));
        valueRow("home", T.t(this, "退出方式"), exitName(), null,
                () -> Ui.choice(this, T.t(this, "退出方式"),
                        new String[]{T.t(this, "直接退出"), T.t(this, "每次询问")},
                        "ask".equals(Prefs.exitMode(this)) ? 1 : 0, idx -> {
                            Prefs.setExitMode(this, idx == 1 ? "ask" : "back");
                            build();
                        }));

        // 隐私与安全
        section(T.t(this, "隐私与安全"));
        switchRow("shield", T.t(this, "广告与追踪拦截"), T.t(this, "启用内核追踪保护与风险网址拦截"),
                Prefs.adblock(this), (sw, v) -> {
                    Prefs.setAdblock(this, v);
                    toast(T.t(this, "重启应用后完全生效"));
                });
        switchRow("cookie", T.t(this, "允许第三方 Cookie"), null,
                Prefs.thirdPartyCookies(this), (sw, v) -> {
                    Prefs.setThirdPartyCookies(this, v);
                    toast(T.t(this, "重启应用后生效"));
                });
        switchRow("lock", T.t(this, "HTTPS 证书错误警告"), T.t(this, "证书无效时始终阻止连接"),
                Prefs.certWarn(this), (sw, v) -> Prefs.setBool(this, "cert_warn", v));
        switchRow("trash", T.t(this, "退出时清除历史"), null,
                Prefs.clearHistoryOnExit(this), (sw, v) -> Prefs.setClearHistoryOnExit(this, v));
        actionRow("trash", T.t(this, "清除浏览数据"),
                T.t(this, "Cookie、缓存、站点数据、历史与搜索记录"), () ->
                        Ui.confirm(this, T.t(this, "清除浏览数据？"),
                                T.t(this, "书签与保存的密码不会受影响。"), () -> {
                                    try {
                                        App.runtime(this).getStorageController()
                                                .clearData(StorageController.ClearFlags.ALL);
                                    } catch (Throwable ignore) {
                                    }
                                    Db.get(this).clearHistory();
                                    Db.get(this).clearSearches();
                                    toast(T.t(this, "已清除浏览数据"));
                                }));
        actionRow("shield", T.t(this, "站点权限管理"),
                T.t(this, "查看并清除各网站被授予的权限"), this::managePermissions);
        valueRow("user", T.t(this, "密码库"), Db.get(this).logins(null).size() + T.t(this, " 个账号"), null,
                () -> startActivity(new Intent(this, ListsActivity.class)
                        .putExtra("mode", ListsActivity.MODE_LOGINS)));

        // 下载
        section(T.t(this, "下载"));
        valueRow("folder", T.t(this, "下载目录"), downloadDirName(), null, this::pickDownloadDir);
        switchRow("download", T.t(this, "下载前询问"), null,
                Prefs.askDownloadPath(this), (sw, v) ->
                        Prefs.setBool(this, "ask_download_path", v));
        actionRow("download", T.t(this, "下载管理"),
                T.t(this, "查看进度，暂停、继续或删除任务"),
                () -> startActivity(new Intent(this, ListsActivity.class)
                        .putExtra("mode", ListsActivity.MODE_DOWNLOADS)));
        actionRow("globe", T.t(this, "通知权限"),
                Notify.canNotify(this) ? T.t(this, "已允许") : T.t(this, "未允许，网页通知只能应用内查看"),
                () -> {
                    if (Build.VERSION.SDK_INT >= 33) {
                        requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 5009);
                    } else {
                        toast(T.t(this, "系统版本无需单独授权"));
                    }
                });

        // 个人资料
        section(T.t(this, "个人资料"));
        valueRow("user", T.t(this, "昵称"), TextUtils.isEmpty(Prefs.profileName(this))
                ? T.t(this, "未设置") : Prefs.profileName(this), null,
                () -> Ui.prompt(this, T.t(this, "昵称"), Prefs.profileName(this), "", name -> {
                    Prefs.setProfileName(this, name.trim());
                    build();
                }));
        valueRow("image", T.t(this, "头像"), TextUtils.isEmpty(Prefs.avatarPath(this))
                ? T.t(this, "未设置") : T.t(this, "已设置"), null, () -> pickFile("image/*", REQ_AVATAR));
        valueRow("weather", T.t(this, "天气城市"), TextUtils.isEmpty(Prefs.weatherCity(this))
                ? T.t(this, "自动定位") : Prefs.weatherCity(this), null,
                () -> Ui.prompt(this, T.t(this, "天气城市"), Prefs.weatherCity(this),
                        T.t(this, "留空则自动"), city -> {
                            Prefs.setWeatherCity(this, city.trim());
                            build();
                        }));
        switchRow("weather", T.t(this, "首页显示天气"), null,
                Prefs.weatherOn(this), (sw, v) -> Prefs.setBool(this, "weather_on", v));

        // 数据
        section(T.t(this, "数据"));
        actionRow("backup", T.t(this, "备份数据"),
                T.t(this, "把书签、历史、密码、设置打包为 zip"), () ->
                        Ui.confirm(this, T.t(this, "备份数据？"),
                                T.t(this, "将生成备份文件并调起分享，可保存到任意位置。"), () -> {
                                    try {
                                        File zip = Backup.export(this);
                                        toast(T.t(this, "备份完成"));
                                        Files.start(this, Files.shareIntent(this,
                                                zip.getAbsolutePath(), "application/zip"));
                                    } catch (Throwable t) {
                                        toast(T.t(this, "备份失败：") + t);
                                    }
                                }));
        actionRow("restore", T.t(this, "恢复数据"),
                T.t(this, "从备份 zip 还原，重启后生效"), () ->
                Ui.confirm(this, T.t(this, "恢复数据？"),
                        T.t(this, "当前的数据会被备份内容覆盖，应用随后会重启。"), () ->
                        pickFile("application/zip", REQ_RESTORE)));

        // MCP
        section("MCP");
        switchRow("code", T.t(this, "本地 MCP 接口"),
                T.t(this, "在 127.0.0.1:9377 暴露标签与打开网页能力"),
                Prefs.mcpEnabled(this), (sw, v) -> {
                    Prefs.setMcpEnabled(this, v);
                    if (v) {
                        if (TextUtils.isEmpty(Prefs.mcpToken(this))) {
                            Prefs.setMcpToken(this, Mcp.newToken());
                        }
                        Mcp.start(this);
                        toast(T.t(this, "MCP 已开启，端口 9377"));
                    } else {
                        Mcp.stop();
                    }
                });
        valueRow("lock", T.t(this, "MCP 访问令牌"),
                TextUtils.isEmpty(Prefs.mcpToken(this)) ? T.t(this, "未生成") : T.t(this, "已生成"), null,
                () -> {
                    if (TextUtils.isEmpty(Prefs.mcpToken(this))) Prefs.setMcpToken(this, Mcp.newToken());
                    Ui.alert(this, T.t(this, "MCP 访问令牌"),
                            Prefs.mcpToken(this) + "\n\n" + T.t(this, "请求时带上 header：Authorization: Bearer <令牌>"),
                            T.t(this, "复制"), () -> {
                                android.content.ClipboardManager cm =
                                        (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                                if (cm != null) cm.setPrimaryClip(android.content.ClipData.newPlainText(
                                        "mcp", Prefs.mcpToken(this)));
                            }, T.t(this, "关闭"));
                    build();
                });

        // 关于
        section(T.t(this, "关于"));
        valueRow("info", T.t(this, "版本"), VERSION, "Gecko 140 内核 · 全自绘界面", null);
        actionRow("refresh", T.t(this, "检查更新"), T.t(this, "与 GitHub 发行版比对"),
                () -> Update.check(this, true));
        actionRow("globe", T.t(this, "开源仓库"), REPO, () -> openUrl(REPO));
        actionRow("share", T.t(this, "反馈问题"), T.t(this, "在 GitHub 提交 Issue"),
                () -> openUrl(REPO + "/issues/new"));
        actionRow("file", T.t(this, "用户协议"), null, () -> showDoc(T.t(this, "用户协议"), AGREEMENT));
        actionRow("shield", T.t(this, "隐私政策"), null, () -> showDoc(T.t(this, "隐私政策"), PRIVACY));
        valueRow("home", T.t(this, "设为默认浏览器"),
                T.t(this, "在系统设置中把本应用设为默认"), null, this::setDefaultBrowser);
        switchRow("code", T.t(this, "远程调试"), T.t(this, "开启后可用桌面 Firefox 调试"),
                Prefs.getBool(this, "remote_debug", false), (sw, v) ->
                        Prefs.setBool(this, "remote_debug", v));
        actionRow("settings", T.t(this, "恢复默认设置"),
                T.t(this, "只重置设置项，不删除书签与密码"), () ->
                Ui.confirm(this, T.t(this, "恢复默认设置？"),
                        T.t(this, "所有开关和偏好会回到初始状态。"), () -> {
                            Prefs.resetAll(this);
                            new android.os.Handler().postDelayed(this::recreate, 200);
                        }));

        TextView foot = Ui.text(this, "星宇浏览器 · " + VERSION + "\n"
                + T.t(this, "界面完全自绘，网页由 Gecko 内核渲染"), 10, Ui.sub(this), false);
        foot.setPadding(Ui.dp(this, 20), Ui.dp(this, 26), Ui.dp(this, 20), 0);
        foot.setAlpha(0.7f);
        content.addView(foot);
    }

    // ------------------------------------------------------------------ 行构建

    private void section(String title) {
        content.addView(Ui.sectionTitle(this, title));
        LinearLayout card = Ui.col(this);
        card.setBackground(Ui.round(Ui.card(this), Ui.dp(this, 16)));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(Ui.dp(this, 14), 0, Ui.dp(this, 14), 0);
        card.setLayoutParams(lp);
        content.addView(card);
        content.setTag(card);
    }

    private LinearLayout currentCard() {
        Object tag = content.getTag();
        return tag instanceof LinearLayout ? (LinearLayout) tag : null;
    }

    private void switchRow(String icon, String title, String sub, boolean checked,
                           Ui.OnChanged changed) {
        Ui.XySwitch sw = new Ui.XySwitch(this, checked);
        sw.setOnChanged(changed);
        LinearLayout card = currentCard();
        if (card != null) {
            if (card.getChildCount() > 0) card.addView(Ui.divider(this));
            card.addView(Ui.settingRow(this, icon, title, sub, sw, null));
        }
    }

    private void valueRow(String icon, String title, String value, String sub, Runnable click) {
        TextView right = Ui.text(this, value == null ? "" : value, 12, Ui.sub(this), false);
        right.setSingleLine(true);
        right.setEllipsize(TextUtils.TruncateAt.END);
        right.setMaxWidth(Ui.dp(this, 150));
        LinearLayout card = currentCard();
        if (card == null) return;
        if (card.getChildCount() > 0) card.addView(Ui.divider(this));
        card.addView(Ui.settingRow(this, icon, title, sub, right,
                click == null ? null : v -> click.run()));
    }

    private void actionRow(String icon, String title, String sub, Runnable click) {
        LinearLayout card = currentCard();
        if (card == null) return;
        if (card.getChildCount() > 0) card.addView(Ui.divider(this));
        card.addView(Ui.settingRow(this, icon, title, sub,
                new IconView(this, "chevron.right", 14, Ui.sub(this)),
                v -> click.run()));
    }

    // ------------------------------------------------------------------ 文案

    private String themeName() {
        String t = Prefs.theme(this);
        return "dark".equals(t) ? T.t(this, "深色") : ("light".equals(t) ? T.t(this, "浅色") : T.t(this, "跟随系统"));
    }

    private int themeIndex() {
        String t = Prefs.theme(this);
        return "dark".equals(t) ? 2 : ("light".equals(t) ? 1 : 0);
    }

    private String langName() {
        String l = Prefs.lang(this);
        return "en".equals(l) ? "English" : ("zh-TW".equals(l) ? "繁體中文"
                : ("ja".equals(l) ? "日本語" : "简体中文"));
    }

    private int langIndex() {
        String l = Prefs.lang(this);
        return "en".equals(l) ? 2 : ("zh-TW".equals(l) ? 1 : ("ja".equals(l) ? 3 : 0));
    }

    private int scaleIndex() {
        int v = Prefs.appFontScale(this);
        return v == 90 ? 0 : (v == 110 ? 2 : (v == 120 ? 3 : 1));
    }

    private String fontName() {
        if (!TextUtils.isEmpty(Prefs.fontPath(this))) return T.t(this, "自定义字体");
        String p = Prefs.fontPreset(this);
        return "serif".equals(p) ? T.t(this, "衬线") : ("mono".equals(p) ? T.t(this, "等宽") : T.t(this, "系统默认"));
    }

    private int fontIndex() {
        String p = Prefs.fontPreset(this);
        return "serif".equals(p) ? 1 : ("mono".equals(p) ? 2 : 0);
    }

    private String addrPosName() {
        return "bottom".equals(Prefs.addrPos(this)) ? T.t(this, "底部") : T.t(this, "顶部");
    }

    private String newLinkName() {
        String m = Prefs.newLink(this);
        return "same".equals(m) ? T.t(this, "当前页面") : ("background".equals(m)
                ? T.t(this, "后台新标签") : T.t(this, "新标签并切换"));
    }

    private int newLinkIndex() {
        String m = Prefs.newLink(this);
        return "same".equals(m) ? 0 : ("background".equals(m) ? 2 : 1);
    }

    private int zoomIndex() {
        int v = Prefs.textZoom(this);
        return v == 80 ? 0 : (v == 120 ? 2 : (v == 150 ? 3 : 1));
    }

    private String uaName() {
        String m = Prefs.uaMode(this);
        return "desktop".equals(m) ? T.t(this, "电脑版") : ("custom".equals(m) ? T.t(this, "自定义") : T.t(this, "手机版"));
    }

    private int uaIndex() {
        String m = Prefs.uaMode(this);
        return "desktop".equals(m) ? 1 : ("custom".equals(m) ? 2 : 0);
    }

    private String exitName() {
        return "ask".equals(Prefs.exitMode(this)) ? T.t(this, "每次询问") : T.t(this, "直接退出");
    }

    private String downloadDirName() {
        String tree = Prefs.saveTreeUri(this);
        return TextUtils.isEmpty(tree) ? T.t(this, "应用私有目录") : T.t(this, "已选择系统目录");
    }

    // ------------------------------------------------------------------ 动作

    private void pickFile(String type, int req) {
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(type);
        try {
            startActivityForResult(i, req);
        } catch (Throwable t) {
            toast(T.t(this, "无法打开文件选择器"));
        }
    }

    private void pickDownloadDir() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try {
            startActivityForResult(i, REQ_TREE);
        } catch (Throwable t) {
            toast(T.t(this, "无法选择目录"));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_TREE) {
            try {
                getContentResolver().takePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                Prefs.setSaveTreeUri(this, uri.toString());
                toast(T.t(this, "下载目录已更新"));
                build();
            } catch (Throwable t) {
                toast(T.t(this, "无法保存目录权限"));
            }
        } else if (requestCode == REQ_FONT) {
            copyTo(uri, "custom_font.ttf", path -> {
                Prefs.setFontPath(this, path);
                Prefs.bumpUiEpoch(this);
                recreate();
            });
        } else if (requestCode == REQ_AVATAR) {
            copyTo(uri, "avatar.img", path -> {
                Prefs.setAvatarPath(this, path);
                toast(T.t(this, "头像已更新"));
                build();
            });
        } else if (requestCode == REQ_RESTORE) {
            try {
                Backup.restore(this, uri);
                Ui.alert(this, T.t(this, "恢复完成"),
                        T.t(this, "数据已还原，应用需要重启才能读取新数据。"),
                        T.t(this, "立即重启"), () -> Process.killProcess(Process.myPid()), null);
            } catch (Throwable t) {
                toast(T.t(this, "恢复失败：") + t);
            }
        }
    }

    private void copyTo(Uri uri, String name, java.util.function.Consumer<String> done) {
        App.io.execute(() -> {
            try {
                File out = new File(getFilesDir(), name);
                InputStream in = getContentResolver().openInputStream(uri);
                OutputStream os = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int r;
                while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
                os.close();
                in.close();
                final String path = out.getAbsolutePath();
                runOnUiThread(() -> done.accept(path));
            } catch (Throwable t) {
                runOnUiThread(() -> toast(T.t(this, "复制文件失败")));
            }
        });
    }

    private void managePermissions() {
        List<String> hosts = Db.get(this).permHosts();
        if (hosts.isEmpty()) {
            toast(T.t(this, "还没有网站权限记录"));
            return;
        }
        Ui.choice(this, T.t(this, "站点权限"), hosts.toArray(new String[0]), -1, idx -> {
            String host = hosts.get(idx);
            Ui.confirm(this, host, T.t(this, "清除该网站的全部权限记录？"), () -> {
                Db.get(this).deletePermHost(host);
                managePermissions();
            });
        });
    }

    private void showDoc(String title, String body) {
        Ui.alert(this, title, body, T.t(this, "知道了"), null, null);
    }

    private void openUrl(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (Throwable t) {
            toast(T.t(this, "无法打开链接"));
        }
    }

    private void setDefaultBrowser() {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
            startActivity(i);
        } catch (Throwable t) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Throwable t2) {
                toast(T.t(this, "请在系统设置中设置默认浏览器"));
            }
        }
    }

    private static final String AGREEMENT =
            "1. 本应用是开源浏览器，按“现状”提供，不对第三方网页内容负责。\n\n"
                    + "2. 请遵守当地法律法规，不利用本应用访问或传播违法内容。\n\n"
                    + "3. 网页的账号、支付等操作风险由用户自行判断，建议确认站点证书与域名。\n\n"
                    + "4. 本应用不收集你的浏览内容；书签、历史、密码仅保存在本机。";

    private static final String PRIVACY =
            "1. 浏览历史、书签、下载记录、保存的密码全部存储在本机数据库，不上传服务器。\n\n"
                    + "2. 密码使用 Android Keystore 生成的 AES-GCM 密钥加密后落库，卸载应用即失效。\n\n"
                    + "3. 天气组件会向 wttr.in 发送你填写的城市名；除此之外应用自身不向第三方上报数据。\n\n"
                    + "4. 网页通知、定位、摄像头、麦克风等权限由你逐项授权，可随时在系统设置中撤销。\n\n"
                    + "5. 清理数据：设置 → 隐私与安全 → 清除浏览数据。";
}
