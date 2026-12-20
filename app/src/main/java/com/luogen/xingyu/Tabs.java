package com.luogen.xingyu;

import android.content.Context;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 标签内存模型 + 会话创建 + 会话恢复（进程被杀也能还原）。 */
public final class Tabs {

    public static final class Tab {
        public String id = UUID.randomUUID().toString();
        public GeckoSession session;
        public String url = "";
        public String title = "";
        public boolean incognito;
        public long created = System.currentTimeMillis();
    }

    public static final List<Tab> list = new ArrayList<>();
    public static int current = 0;

    private Tabs() {
    }

    public static Tab cur() {
        if (list.isEmpty()) return null;
        if (current < 0) current = 0;
        if (current >= list.size()) current = list.size() - 1;
        return list.get(current);
    }

    public static GeckoSession createSession(Context c, boolean incognito) {
        GeckoSessionSettings.Builder b = new GeckoSessionSettings.Builder()
                .usePrivateMode(incognito)
                .useTrackingProtection(Prefs.adblock(c))
                .allowJavascript(Prefs.jsEnabled(c))
                .displayMode(GeckoSessionSettings.DISPLAY_MODE_FULLSCREEN)
                .suspendMediaWhenInactive(true)
                .viewportMode(GeckoSessionSettings.VIEWPORT_MODE_MOBILE);
        String uaMode = Prefs.uaMode(c);
        b.userAgentMode("desktop".equals(uaMode)
                ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
        String custom = Prefs.uaCustom(c);
        if ("custom".equals(uaMode) && !TextUtils.isEmpty(custom)) {
            b.userAgentOverride(custom);
        }
        GeckoSession session = new GeckoSession(b.build());
        session.open(App.runtime(c));
        return session;
    }

    public static Tab add(Context c, String url, boolean incognito) {
        Tab t = new Tab();
        t.incognito = incognito;
        t.url = url == null ? "" : url;
        t.session = createSession(c, incognito);
        list.add(t);
        if (!TextUtils.isEmpty(url)) t.session.loadUri(url);
        return t;
    }

    public static void close(Tab t) {
        if (t == null) return;
        list.remove(t);
        try {
            t.session.close();
        } catch (Throwable ignore) {
        }
        if (current >= list.size()) current = Math.max(0, list.size() - 1);
    }

    public static boolean hasIncognito() {
        for (Tab t : list) if (t.incognito) return true;
        return false;
    }

    public static int incognitoCount() {
        int n = 0;
        for (Tab t : list) if (t.incognito) n++;
        return n;
    }

    public static void save(Context c) {
        try {
            JSONArray arr = new JSONArray();
            for (Tab t : list) {
                JSONObject o = new JSONObject();
                o.put("u", t.url == null ? "" : t.url);
                o.put("t", t.title == null ? "" : t.title);
                o.put("p", t.incognito);
                arr.put(o);
            }
            Prefs.setSessionJson(c, arr.toString());
            Prefs.setCurrentTab(c, current);
        } catch (Throwable ignore) {
        }
    }

    /** 只解析存储的地址，真正建会话由界面发起。 */
    public static List<Tab> loadSaved(Context c) {
        List<Tab> out = new ArrayList<>();
        String json = Prefs.sessionJson(c);
        if (TextUtils.isEmpty(json)) return out;
        try {
            JSONArray arr = new JSONArray(json);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                Tab t = new Tab();
                t.url = o.optString("u", "");
                t.title = o.optString("t", "");
                t.incognito = o.optBoolean("p", false);
                out.add(t);
            }
        } catch (Throwable ignore) {
        }
        return out;
    }

    public static void closeAll() {
        for (Tab t : new ArrayList<>(list)) {
            try {
                t.session.close();
            } catch (Throwable ignore) {
            }
        }
        list.clear();
        current = 0;
    }
}
