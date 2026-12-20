package com.luogen.xingyu;

import android.content.Context;
import android.content.SharedPreferences;

/** 设置存取，所有改动立即落盘，进程被清理后仍然保留。 */
public final class Prefs {

    private static final String FILE = "xy_prefs";

    private Prefs() {
    }

    public static SharedPreferences sp(Context c) {
        return c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public static String lang(Context c) {
        return sp(c).getString("lang", "zh");
    }

    public static void setLang(Context c, String v) {
        sp(c).edit().putString("lang", v).apply();
    }

    /** system / light / dark */
    public static String theme(Context c) {
        return sp(c).getString("theme", "system");
    }

    public static void setTheme(Context c, String v) {
        sp(c).edit().putString("theme", v).apply();
    }

    /**
     * 界面外观版本号：主题 / 语言 / 字体 / 字号发生变化时自增。
     * 所有已打开的页面在 onResume 发现版本变化后立即重建界面，
     * 不需要杀进程，也不会丢失正在浏览的标签（浏览器会保留内核会话）。
     */
    public static int uiEpoch(Context c) {
        return sp(c).getInt("ui_epoch", 0);
    }

    public static void bumpUiEpoch(Context c) {
        sp(c).edit().putInt("ui_epoch", uiEpoch(c) + 1).apply();
    }

    /** top / bottom */
    public static String addrPos(Context c) {
        return sp(c).getString("addr_pos", "top");
    }

    public static void setAddrPos(Context c, String v) {
        sp(c).edit().putString("addr_pos", v).apply();
    }

    /** blank / grid */
    public static String homeMode(Context c) {
        return sp(c).getString("home_mode", "grid");
    }

    public static void setHomeMode(Context c, String v) {
        sp(c).edit().putString("home_mode", v).apply();
    }

    /** keep / close */
    public static String exitMode(Context c) {
        return sp(c).getString("exit_mode", "keep");
    }

    public static void setExitMode(Context c, String v) {
        sp(c).edit().putString("exit_mode", v).apply();
    }

    /** current / front / background */
    public static String newLink(Context c) {
        return sp(c).getString("new_link", "front");
    }

    public static void setNewLink(Context c, String v) {
        sp(c).edit().putString("new_link", v).apply();
    }

    public static boolean restoreSession(Context c) {
        return sp(c).getBoolean("restore_session", true);
    }

    public static boolean pullRefresh(Context c) {
        return sp(c).getBoolean("pull_refresh", true);
    }

    public static boolean hideToolbarOnScroll(Context c) {
        return sp(c).getBoolean("hide_toolbar", true);
    }

    public static boolean swipeTabs(Context c) {
        return sp(c).getBoolean("swipe_tabs", true);
    }

    public static boolean jsEnabled(Context c) {
        return sp(c).getBoolean("js", true);
    }

    public static void setJsEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("js", v).apply();
    }

    public static boolean imagesEnabled(Context c) {
        return sp(c).getBoolean("images", true);
    }

    public static void setImagesEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("images", v).apply();
    }

    /** 百分比，100 为默认 */
    public static int textZoom(Context c) {
        return sp(c).getInt("text_zoom", 100);
    }

    public static void setTextZoom(Context c, int v) {
        sp(c).edit().putInt("text_zoom", v).apply();
    }

    public static boolean forceZoom(Context c) {
        return sp(c).getBoolean("force_zoom", true);
    }

    public static boolean adblock(Context c) {
        return sp(c).getBoolean("adblock", true);
    }

    public static void setAdblock(Context c, boolean v) {
        sp(c).edit().putBoolean("adblock", v).apply();
    }

    public static boolean thirdPartyCookies(Context c) {
        return sp(c).getBoolean("third_party", true);
    }

    public static void setThirdPartyCookies(Context c, boolean v) {
        sp(c).edit().putBoolean("third_party", v).apply();
    }

    /** mobile / desktop / custom */
    public static String uaMode(Context c) {
        return sp(c).getString("ua_mode", "mobile");
    }

    public static void setUaMode(Context c, String v) {
        sp(c).edit().putString("ua_mode", v).apply();
    }

    public static String uaCustom(Context c) {
        return sp(c).getString("ua_custom", "");
    }

    public static void setUaCustom(Context c, String v) {
        sp(c).edit().putString("ua_custom", v).apply();
    }

    public static boolean certWarn(Context c) {
        return sp(c).getBoolean("cert_warn", true);
    }

    public static boolean clearHistoryOnExit(Context c) {
        return sp(c).getBoolean("clear_history_exit", false);
    }

    public static void setClearHistoryOnExit(Context c, boolean v) {
        sp(c).edit().putBoolean("clear_history_exit", v).apply();
    }

    public static boolean askDownloadPath(Context c) {
        return sp(c).getBoolean("ask_download_path", false);
    }

    public static String saveTreeUri(Context c) {
        return sp(c).getString("save_tree", "");
    }

    public static void setSaveTreeUri(Context c, String v) {
        sp(c).edit().putString("save_tree", v).apply();
    }

    public static String weatherCity(Context c) {
        return sp(c).getString("weather_city", "北京");
    }

    public static void setWeatherCity(Context c, String v) {
        sp(c).edit().putString("weather_city", v).apply();
    }

    public static boolean weatherOn(Context c) {
        return sp(c).getBoolean("weather_on", true);
    }

    public static String profileName(Context c) {
        String v = sp(c).getString("profile_name", "");
        if (v == null) return "";
        return v.equals(T.t(c, "未登录")) ? "" : v;
    }

    public static void setProfileName(Context c, String v) {
        sp(c).edit().putString("profile_name", v).apply();
    }

    public static String avatarPath(Context c) {
        return sp(c).getString("avatar", "");
    }

    public static void setAvatarPath(Context c, String v) {
        sp(c).edit().putString("avatar", v).apply();
    }

    public static String fontPath(Context c) {
        return sp(c).getString("font_path", "");
    }

    public static void setFontPath(Context c, String v) {
        sp(c).edit().putString("font_path", v).apply();
    }

    public static String fontPreset(Context c) {
        return sp(c).getString("font_preset", "system");
    }

    public static void setFontPreset(Context c, String v) {
        sp(c).edit().putString("font_preset", v).apply();
    }

    public static int appFontScale(Context c) {
        return sp(c).getInt("app_font_scale", 100);
    }

    public static void setAppFontScale(Context c, int v) {
        sp(c).edit().putInt("app_font_scale", v).apply();
    }

    public static String defaultEngine(Context c) {
        return sp(c).getString("engine", "baidu");
    }

    public static void setDefaultEngine(Context c, String v) {
        sp(c).edit().putString("engine", v).apply();
    }

    public static boolean adblockCountVisible(Context c) {
        return sp(c).getBoolean("adblock_count", true);
    }

    public static boolean autoUpdateCheck(Context c) {
        return sp(c).getBoolean("auto_update", true);
    }

    public static void setAutoUpdateCheck(Context c, boolean v) {
        sp(c).edit().putBoolean("auto_update", v).apply();
    }

    public static boolean silentUpdate(Context c) {
        return sp(c).getBoolean("silent_update", false);
    }

    public static boolean mcpEnabled(Context c) {
        return sp(c).getBoolean("mcp", false);
    }

    public static void setMcpEnabled(Context c, boolean v) {
        sp(c).edit().putBoolean("mcp", v).apply();
    }

    public static String mcpToken(Context c) {
        return sp(c).getString("mcp_token", "");
    }

    public static void setMcpToken(Context c, String v) {
        sp(c).edit().putString("mcp_token", v).apply();
    }

    public static boolean mobileWarned(Context c) {
        return sp(c).getBoolean("mobile_warned", false);
    }

    public static void setMobileWarned(Context c, boolean v) {
        sp(c).edit().putBoolean("mobile_warned", v).apply();
    }

    public static String sessionJson(Context c) {
        return sp(c).getString("session", "");
    }

    public static void setSessionJson(Context c, String v) {
        sp(c).edit().putString("session", v).apply();
    }

    public static int currentTab(Context c) {
        return sp(c).getInt("cur_tab", 0);
    }

    public static void setCurrentTab(Context c, int v) {
        sp(c).edit().putInt("cur_tab", v).apply();
    }

    public static void setString(Context c, String k, String v) {
        sp(c).edit().putString(k, v).apply();
    }

    public static void setBool(Context c, String k, boolean v) {
        sp(c).edit().putBoolean(k, v).apply();
    }

    public static void setInt(Context c, String k, int v) {
        sp(c).edit().putInt(k, v).apply();
    }

    public static boolean getBool(Context c, String k, boolean def) {
        return sp(c).getBoolean(k, def);
    }

    public static int getInt(Context c, String k, int def) {
        return sp(c).getInt(k, def);
    }

    public static String getString(Context c, String k, String def) {
        return sp(c).getString(k, def);
    }

    /** 重置全部个性化设置（不动数据库） */
    public static void resetAll(Context c) {
        sp(c).edit().clear().commit();
    }
}
