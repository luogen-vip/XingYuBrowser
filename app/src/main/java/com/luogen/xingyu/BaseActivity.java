package com.luogen.xingyu;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;

import java.util.Locale;

/** 所有页面的基类：统一主题、语言、弹窗管理。 */
public class BaseActivity extends Activity {

    private Dialog dialog;

    @Override
    protected void attachBaseContext(Context newBase) {
        String lang = Prefs.lang(newBase);
        Locale locale;
        if ("en".equals(lang)) locale = Locale.ENGLISH;
        else if ("zh-TW".equals(lang)) locale = Locale.TRADITIONAL_CHINESE;
        else if ("ja".equals(lang)) locale = Locale.JAPANESE;
        else locale = Locale.SIMPLIFIED_CHINESE;
        Locale.setDefault(locale);
        Configuration cfg = new Configuration(newBase.getResources().getConfiguration());
        cfg.setLocale(locale);
        cfg.setLayoutDirection(locale);
        super.attachBaseContext(newBase.createConfigurationContext(cfg));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Ui.applySystemBars(this);
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    public String t(String zh) {
        return T.t(this, zh);
    }

    public void showCustomDialog(Dialog d) {
        dismissSheet();
        dialog = d;
        try {
            d.show();
        } catch (Throwable ignore) {
        }
    }

    public void dismissSheet() {
        if (dialog != null) {
            try {
                if (dialog.isShowing()) dialog.dismiss();
            } catch (Throwable ignore) {
            }
            dialog = null;
        }
    }

    public void toast(String msg) {
        Ui.toast(this, msg);
    }

    @Override
    protected void onDestroy() {
        dismissSheet();
        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.applySystemBars(this);
    }

    protected void paddingStatusBar(View v) {
        v.setPadding(v.getPaddingLeft(), Ui.statusBarHeight(this) + v.getPaddingTop(),
                v.getPaddingRight(), v.getPaddingBottom());
    }
}
