package com.luogen.xingyu;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;

import java.util.Locale;

/** 所有页面的基类：统一主题、语言、弹窗管理。 */
public class BaseActivity extends Activity {

    private Dialog dialog;
    private Runnable sheetBack;
    private int seenUiEpoch;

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
        seenUiEpoch = Prefs.uiEpoch(this);
        Ui.applySystemBars(this);
        getWindow().setBackgroundDrawableResource(android.R.color.transparent);
    }

    public String t(String zh) {
        return T.t(this, zh);
    }

    public void showCustomDialog(Dialog d) {
        dismissSheet();
        dialog = d;
        d.setOnKeyListener((dlg, keyCode, event) -> {
            if (keyCode == KeyEvent.KEYCODE_BACK && event.getAction() == KeyEvent.ACTION_UP
                    && sheetBack != null) {
                Runnable r = sheetBack;
                sheetBack = null;
                dismissSheet();
                if (r != null) r.run();
                return true;
            }
            return false;
        });
        try {
            d.show();
        } catch (Throwable ignore) {
        }
    }

    /** 二级弹窗的系统返回键行为：设置后按返回会先回到上一级，而不是整层关闭。 */
    public void setSheetBack(Runnable r) {
        sheetBack = r;
    }

    public void dismissSheet() {
        sheetBack = null;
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
        App.refreshAppearance(this);
        if (seenUiEpoch != Prefs.uiEpoch(this)) {
            seenUiEpoch = Prefs.uiEpoch(this);
            recreate();
        }
    }

    protected void paddingStatusBar(View v) {
        v.setPadding(v.getPaddingLeft(), Ui.statusBarHeight(this) + v.getPaddingTop(),
                v.getPaddingRight(), v.getPaddingBottom());
    }
}
