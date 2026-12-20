package com.luogen.xingyu;

import android.content.Context;
import android.text.TextUtils;

/** 自用网络请求的 UA，与内核会话的可切换 UA 保持一致。 */
public final class UserAgent {

    public static final String MOBILE =
            "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/128.0.0.0 Mobile Safari/537.36 XingYuBrowser/1.0.3";
    public static final String DESKTOP =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/128.0.0.0 Safari/537.36 XingYuBrowser/1.0.3";

    private UserAgent() {
    }

    public static String value(Context c) {
        String mode = Prefs.uaMode(c);
        if ("custom".equals(mode)) {
            String custom = Prefs.uaCustom(c);
            if (!TextUtils.isEmpty(custom)) return custom;
        }
        return "desktop".equals(mode) ? DESKTOP : MOBILE;
    }
}
