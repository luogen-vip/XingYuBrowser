package com.luogen.xingyu;

import android.content.Context;

import org.mozilla.geckoview.ContentBlocking;
import org.mozilla.geckoview.GeckoRuntime;
import org.mozilla.geckoview.GeckoRuntimeSettings;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 应用入口：内核运行时、线程池、通知通道。 */
public class App extends android.app.Application {

    public static Context ctx;
    public static ExecutorService io;
    private static GeckoRuntime runtime;

    @Override
    public void onCreate() {
        super.onCreate();
        ctx = this;
        io = Executors.newFixedThreadPool(4);
        Notify.init(this);
    }

    public static synchronized GeckoRuntime runtime(Context c) {
        if (runtime != null) return runtime;
        Context app = c.getApplicationContext();
        boolean dark = Ui.isDark(app);
        ContentBlocking.Settings cb = new ContentBlocking.Settings.Builder()
                .enhancedTrackingProtectionLevel(Prefs.adblock(app)
                        ? ContentBlocking.EtpLevel.STRICT : ContentBlocking.EtpLevel.NONE)
                .cookieBehavior(Prefs.thirdPartyCookies(app)
                        ? ContentBlocking.CookieBehavior.ACCEPT_ALL
                        : ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS)
                .cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_NONE)
                .build();
        String lang = Prefs.lang(app);
        String localeTag = "en".equals(lang) ? "en-US" : ("zh-TW".equals(lang) ? "zh-TW" : ("ja".equals(lang) ? "ja-JP" : "zh-CN"));
        GeckoRuntimeSettings.Builder b = new GeckoRuntimeSettings.Builder()
                .javaScriptEnabled(Prefs.jsEnabled(app))
                .fontSizeFactor(Prefs.textZoom(app) / 100f)
                .loginAutofillEnabled(true)
                .aboutConfigEnabled(true)
                .consoleOutput(false)
                .remoteDebuggingEnabled(Prefs.getBool(app, "remote_debug", false))
                .allowInsecureConnections(GeckoRuntimeSettings.ALLOW_ALL)
                .contentBlocking(cb)
                .preferredColorScheme(dark ? GeckoRuntimeSettings.COLOR_SCHEME_DARK
                        : GeckoRuntimeSettings.COLOR_SCHEME_LIGHT)
                .webFontsEnabled(true)
                .extensionsProcessEnabled(true)
                .locales(new String[]{localeTag});
        GeckoRuntimeSettings settings = b.build();
        runtime = GeckoRuntime.create(app, settings);
        Logins.wire(runtime);
        WebNotify.wire(runtime);
        return runtime;
    }

    public static boolean runtimeReady() {
        return runtime != null;
    }

    /** 主题 / 网页字号改完立即作用到已启动的内核，不用重启应用。 */
    public static void refreshAppearance(Context c) {
        if (runtime == null) return;
        try {
            runtime.getSettings().setPreferredColorScheme(Ui.isDark(c)
                    ? GeckoRuntimeSettings.COLOR_SCHEME_DARK : GeckoRuntimeSettings.COLOR_SCHEME_LIGHT);
            runtime.getSettings().setFontSizeFactor(Prefs.textZoom(c) / 100f);
            runtime.getSettings().setJavaScriptEnabled(Prefs.jsEnabled(c));
            ContentBlocking.Settings cb = runtime.getSettings().getContentBlocking();
            cb.setEnhancedTrackingProtectionLevel(Prefs.adblock(c)
                    ? ContentBlocking.EtpLevel.STRICT : ContentBlocking.EtpLevel.NONE);
            cb.setCookieBehavior(Prefs.thirdPartyCookies(c)
                    ? ContentBlocking.CookieBehavior.ACCEPT_ALL
                    : ContentBlocking.CookieBehavior.ACCEPT_NON_TRACKERS);
        } catch (Throwable ignore) {
        }
    }
}
