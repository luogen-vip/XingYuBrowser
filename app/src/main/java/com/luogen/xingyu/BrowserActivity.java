package com.luogen.xingyu;

import android.Manifest;
import android.app.Activity;
import android.app.Dialog;
import android.app.PictureInPictureParams;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.media.AudioManager;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.Rational;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.luogen.xingyu.Ui.IconView;

import org.mozilla.geckoview.AllowOrDeny;
import org.mozilla.geckoview.Autocomplete;
import org.mozilla.geckoview.ContentBlocking;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoSession;
import org.mozilla.geckoview.GeckoSessionSettings;
import org.mozilla.geckoview.GeckoView;
import org.mozilla.geckoview.WebRequestError;
import org.mozilla.geckoview.WebResponse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 主界面：地址栏 / 多标签 / 手势 / 权限 / 下载 / 长按菜单 / 分屏 / 悬浮窗。
 * 所有控件自绘，网页内容由 GeckoView（Gecko 内核）承载，不使用 WebView。
 */
public class BrowserActivity extends BaseActivity {

    private static final int REQ_FILE = 3101;
    private static final int REQ_PERM = 3102;
    private static final int REQ_NOTIFY = 3103;
    private static final int REQ_AVATAR = 3104;

    private LinearLayout root;
    private LinearLayout topBar;
    private LinearLayout bottomBar;
    private FrameLayout addrSlotTop;
    private FrameLayout addrSlotBottom;
    private LinearLayout addrRow;
    private LinearLayout addrPill;
    private FrameLayout secBtn;
    private EditText addr;
    private TextView engineChip;
    private FrameLayout reloadBtn;
    private IconView reloadIcon;
    private FrameLayout shieldBtn;
    private Ui.ProgressLine prog;

    private PullFrame contentBox;
    private FrameLayout pageWrap;
    private GeckoView gv;
    private FrameLayout homeWrap;
    private HomeView home;
    private FrameLayout errWrap;
    private TextView errTitle;
    private TextView errMsg;
    private FrameLayout loadingVeil;

    private LinearLayout suggestPanel;
    private LinearLayout findBar;
    private EditText findInput;
    private TextView findCount;

    private FrameLayout backBtn;
    private FrameLayout fwdBtn;
    private FrameLayout tabsBtn;

    private LinearLayout splitWrap;
    private GeckoView gv2;
    private EditText addr2;
    private GeckoSession splitSession;

    private boolean booted;
    private boolean editing;
    private boolean canBack;
    private boolean canFwd;
    private int pageScrollY;
    private boolean barsHidden;
    private int blockCount;
    private int shownTab = -1;
    private int blockTotal;
    private boolean fullscreen;
    private boolean splitOn;

    private Db db;

    private PendingFile pendingFile;
    private PendingPermissions pendingAndroid;
    private PendingMedia pendingMedia;

    private TextToSpeechHolder tts;
    private boolean speaking;
    private LinearLayout readBar;
    private TextView readLabel;
    private int seenUiEpoch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        db = Db.get(this);
        blockTotal = Prefs.getInt(this, "block_total", 0);
        seenUiEpoch = Prefs.uiEpoch(this);
        tts = new TextToSpeechHolder(this, () -> runOnUiThread(() -> {
            speaking = false;
            hideReadBar();
        }));

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.bg(this));
        setContentView(root);

        buildTopBar();
        buildSuggestPanel();
        buildContent();
        buildFindBar();
        buildBottomBar();
        applyAddrPosition();

        home = new HomeView(this, new HomeView.Callbacks() {
            @Override
            public void onSearch() {
                focusAddress("");
            }

            @Override
            public void onOpen(String url) {
                loadUrl(url, true);
            }

            @Override
            public void onQuickMenu(Db.Quick q) {
                quickMenu(q);
            }

            @Override
            public void onProfile() {
                showProfileSheet();
            }

            @Override
            public void onWeather() {
                showWeatherSheet();
            }
        });
        homeWrap.addView(home, new FrameLayout.LayoutParams(-1, -1));
        homeWrap.setVisibility(View.GONE);

        handleIntent(getIntent());
        contentBox.post(this::boot);
    }

    // ------------------------------------------------------------------ 界面搭建

    private void buildTopBar() {
        topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.VERTICAL);
        topBar.setBackgroundColor(Ui.bar(this));
        paddingStatusBar(topBar);
        prog = new Ui.ProgressLine(this);
        prog.reset();
        topBar.addView(prog);
        addrSlotTop = new FrameLayout(this);
        topBar.addView(addrSlotTop, new LinearLayout.LayoutParams(-1, -2));
        root.addView(topBar, new LinearLayout.LayoutParams(-1, -2));

        addrRow = new LinearLayout(this);
        addrRow.setOrientation(LinearLayout.HORIZONTAL);
        addrRow.setGravity(Gravity.CENTER_VERTICAL);
        addrRow.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 4));

        shieldBtn = Ui.badgeButton(this, "shield", 15, Ui.accent(this), v -> showBlockStats(), null);
        shieldBtn.setVisibility(View.GONE);
        addrRow.addView(shieldBtn);

        addrPill = new LinearLayout(this);
        addrPill.setOrientation(LinearLayout.HORIZONTAL);
        addrPill.setGravity(Gravity.CENTER_VERTICAL);
        addrPill.setBackground(Ui.round(Ui.pill(this), Ui.dp(this, 21)));
        addrPill.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 4), 0);

        secBtn = new FrameLayout(this);
        secBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        secBtn.setBackground(Ui.ripple(this, Color.TRANSPARENT, Ui.dp(this, 17)));
        setSecIcon("globe", Ui.sub(this));
        addrPill.addView(secBtn);

        addr = new EditText(this);
        addr.setSingleLine(true);
        addr.setMaxLines(1);
        addr.setBackground(null);
        addr.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        addr.setImeOptions(EditorInfo.IME_ACTION_GO | EditorInfo.IME_FLAG_NO_EXTRACT_UI);
        addr.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.sp(this, 12.5f));
        addr.setTextColor(Ui.text(this));
        addr.setHintTextColor(Ui.sub(this));
        addr.setHint(T.t(this, "搜索或输入网址"));
        addr.setPadding(Ui.dp(this, 6), 0, 0, 0);
        addr.setTypeface(Ui.typeface(this));
        addr.setSelectAllOnFocus(true);
        addrPill.addView(addr, new LinearLayout.LayoutParams(0, -1, 1f));

        engineChip = Ui.text(this, "", 11, Ui.accent(this), true);
        engineChip.setGravity(Gravity.CENTER);
        engineChip.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4));
        engineChip.setBackground(Ui.round(Ui.accentSoft(this), Ui.dp(this, 11)));
        engineChip.setVisibility(View.GONE);
        addrPill.addView(engineChip);

        reloadBtn = new FrameLayout(this);
        reloadBtn.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(this, 34), Ui.dp(this, 34)));
        reloadIcon = new IconView(this, "refresh", 14, Ui.sub(this));
        reloadBtn.addView(reloadIcon, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        reloadBtn.setBackground(Ui.ripple(this, Color.TRANSPARENT, Ui.dp(this, 17)));
        reloadBtn.setOnClickListener(v -> {
            Tabs.Tab t = Tabs.cur();
            if (t == null || t.session == null) {
                commitInput(addr.getText().toString());
                return;
            }
            if (prog.getVisibility() == View.VISIBLE) {
                t.session.stop();
                reloadIcon.setIconName("refresh");
            } else {
                t.session.reload();
            }
        });
        addrPill.addView(reloadBtn);

        addrRow.addView(addrPill, new LinearLayout.LayoutParams(0, Ui.dp(this, 42), 1f));

        addr.setOnFocusChangeListener((v, has) -> {
            if (has) {
                editing = true;
                engineChip.setVisibility(View.VISIBLE);
                engineChip.setText(currentEngine().name);
                rebuildSuggestions();
            } else {
                editing = false;
                engineChip.setVisibility(View.GONE);
                hideSuggestions();
                Tabs.Tab t = Tabs.cur();
                if (t != null) addr.setText(TextUtils.isEmpty(t.url) ? "" : Hosts.pretty(t.url));
            }
        });
        addr.setOnEditorActionListener((v, actionId, ev) -> {
            if (actionId == EditorInfo.IME_ACTION_GO
                    || (ev != null && ev.getKeyCode() == KeyEvent.KEYCODE_ENTER)) {
                commitInput(addr.getText().toString());
                return true;
            }
            return false;
        });
        addr.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (editing) rebuildSuggestions();
            }
        });

        secBtn.setOnClickListener(v -> showSecurityInfo());
        engineChip.setOnClickListener(v -> chooseEngine());
    }

    private void buildSuggestPanel() {
        suggestPanel = new LinearLayout(this);
        suggestPanel.setOrientation(LinearLayout.VERTICAL);
        suggestPanel.setBackgroundColor(Ui.card(this));
        suggestPanel.setVisibility(View.GONE);
        root.addView(suggestPanel, 1, new LinearLayout.LayoutParams(-1, -2));
    }

    private void buildContent() {
        contentBox = new PullFrame(this);
        contentBox.setBackgroundColor(Ui.bg(this));
        pageWrap = new FrameLayout(this);
        contentBox.addView(pageWrap, new FrameLayout.LayoutParams(-1, -1));
        root.addView(contentBox, new LinearLayout.LayoutParams(-1, 0, 1f));

        gv = new GeckoView(this);
        gv.setBackgroundColor(Ui.bg(this));
        pageWrap.addView(gv, new FrameLayout.LayoutParams(-1, -1));

        homeWrap = new FrameLayout(this);
        homeWrap.setBackgroundColor(Ui.bg(this));
        pageWrap.addView(homeWrap, new FrameLayout.LayoutParams(-1, -1));

        errWrap = new FrameLayout(this);
        errWrap.setBackgroundColor(Ui.bg(this));
        errWrap.setVisibility(View.GONE);
        LinearLayout errCol = new LinearLayout(this);
        errCol.setOrientation(LinearLayout.VERTICAL);
        errCol.setGravity(Gravity.CENTER);
        errCol.setPadding(Ui.dp(this, 32), 0, Ui.dp(this, 32), 0);
        errCol.addView(new IconView(this, "shield", 44, Ui.warn(this)), new LinearLayout.LayoutParams(-2, -2));
        errTitle = Ui.text(this, T.t(this, "网页打不开"), 16, Ui.text(this), true);
        errTitle.setGravity(Gravity.CENTER);
        errTitle.setPadding(0, Ui.dp(this, 16), 0, 0);
        errCol.addView(errTitle);
        errMsg = Ui.text(this, "", 12, Ui.sub(this), false);
        errMsg.setGravity(Gravity.CENTER);
        errMsg.setPadding(0, Ui.dp(this, 8), 0, 0);
        errCol.addView(errMsg);
        LinearLayout errBtns = new LinearLayout(this);
        errBtns.setOrientation(LinearLayout.HORIZONTAL);
        errBtns.setGravity(Gravity.CENTER);
        errBtns.setPadding(0, Ui.dp(this, 22), 0, 0);
        TextView retry = Ui.textButton(this, T.t(this, "重试"), true, v -> {
            errWrap.setVisibility(View.GONE);
            Tabs.Tab t = Tabs.cur();
            if (t == null) return;
            if (t.session == null) {
                GeckoSession fresh = sessionFor(t);
                gv.setSession(fresh);
                fresh.setActive(true);
                fresh.setFocused(true);
                if (!TextUtils.isEmpty(t.url)) fresh.loadUri(t.url);
            } else {
                t.session.reload();
            }
            prog.setFraction(0.05f);
        });
        TextView back = Ui.textButton(this, T.t(this, "返回"), false, v -> {
            errWrap.setVisibility(View.GONE);
            if (canBack) goBack();
            else homeShow();
        });
        errBtns.addView(back);
        errBtns.addView(Ui.hgap(this, 10));
        errBtns.addView(retry);
        errCol.addView(errBtns);
        errWrap.addView(errCol, new FrameLayout.LayoutParams(-1, -2, Gravity.CENTER));
        pageWrap.addView(errWrap, new FrameLayout.LayoutParams(-1, -1));

        loadingVeil = new FrameLayout(this);
        loadingVeil.setBackgroundColor(Ui.bg(this));
        pageWrap.addView(loadingVeil, new FrameLayout.LayoutParams(-1, -1));

        // 朗读状态条：明确显示“正在朗读”，随时可停，避免静音时突然出声还找不到开关
        readBar = new LinearLayout(this);
        readBar.setOrientation(LinearLayout.HORIZONTAL);
        readBar.setGravity(Gravity.CENTER_VERTICAL);
        readBar.setBackground(Ui.round(Ui.card(this), Ui.dp(this, 24)));
        readBar.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        readBar.setVisibility(View.GONE);
        readLabel = Ui.text(this, T.t(this, "正在朗读页面…"), 11.5f, Ui.text(this), false);
        readBar.addView(readLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        readBar.addView(Ui.textButton(this, T.t(this, "停止"), true, v -> stopReading()));
        FrameLayout.LayoutParams rlp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        rlp.bottomMargin = Ui.dp(this, 14);
        pageWrap.addView(readBar, rlp);
    }

    private void buildBottomBar() {
        bottomBar = new LinearLayout(this);
        bottomBar.setOrientation(LinearLayout.VERTICAL);
        bottomBar.setBackgroundColor(Ui.bar(this));
        addrSlotBottom = new FrameLayout(this);
        bottomBar.addView(addrSlotBottom, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        tools.setGravity(Gravity.CENTER_VERTICAL);
        tools.setPadding(Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2));

        backBtn = Ui.iconButton(this, "back", 18, Ui.text(this), v -> goBack());
        fwdBtn = Ui.iconButton(this, "forward", 18, Ui.text(this), v -> goForward());
        FrameLayout homeBtn = Ui.iconButton(this, "home", 18, Ui.text(this), v -> homeShow());
        tabsBtn = Ui.badgeButton(this, "tabs", 18, Ui.text(this), v -> openTabs(), null);
        FrameLayout menuBtn = Ui.iconButton(this, "more", 18, Ui.text(this), v -> showMenu());

        tools.addView(cell(backBtn), new LinearLayout.LayoutParams(0, Ui.dp(this, 54), 1f));
        tools.addView(cell(fwdBtn), new LinearLayout.LayoutParams(0, Ui.dp(this, 54), 1f));
        tools.addView(cell(homeBtn), new LinearLayout.LayoutParams(0, Ui.dp(this, 54), 1f));
        tools.addView(cell(tabsBtn), new LinearLayout.LayoutParams(0, Ui.dp(this, 54), 1f));
        tools.addView(cell(menuBtn), new LinearLayout.LayoutParams(0, Ui.dp(this, 54), 1f));
        bottomBar.addView(tools, new LinearLayout.LayoutParams(-1, -2));

        applyNavPadding(bottomBar);
        root.addView(bottomBar, new LinearLayout.LayoutParams(-1, -2));
        updateNav();
    }

    private FrameLayout cell(View v) {
        FrameLayout f = new FrameLayout(this);
        f.addView(v, new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
        f.setBackground(new android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x12000000), null, null));
        f.setOnClickListener(x -> v.performClick());
        return f;
    }

    private void applyNavPadding(View v) {
        if (Build.VERSION.SDK_INT >= 21) {
            v.setOnApplyWindowInsetsListener((view, insets) -> {
                int bottom = insets.getSystemWindowInsetBottom();
                view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                        view.getPaddingRight(), Math.max(0, bottom));
                return insets;
            });
        }
    }

    private void applyAddrPosition() {
        FrameLayout target = "bottom".equals(Prefs.addrPos(this)) ? addrSlotBottom : addrSlotTop;
        if (addrRow.getParent() == target) return;
        if (addrRow.getParent() != null) ((ViewGroup) addrRow.getParent()).removeView(addrRow);
        target.addView(addrRow, new FrameLayout.LayoutParams(-1, -2));
    }

    private void buildFindBar() {
        findBar = new LinearLayout(this);
        findBar.setOrientation(LinearLayout.HORIZONTAL);
        findBar.setGravity(Gravity.CENTER_VERTICAL);
        findBar.setBackgroundColor(Ui.card(this));
        findBar.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        findBar.setVisibility(View.GONE);

        findInput = new EditText(this);
        findInput.setSingleLine(true);
        findInput.setBackground(Ui.round(Ui.pill(this), Ui.dp(this, 14)));
        findInput.setPadding(Ui.dp(this, 12), Ui.dp(this, 7), Ui.dp(this, 12), Ui.dp(this, 7));
        findInput.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.sp(this, 12.5f));
        findInput.setTextColor(Ui.text(this));
        findInput.setHint(T.t(this, "页内查找"));
        findInput.setHintTextColor(Ui.sub(this));
        findInput.setInputType(InputType.TYPE_CLASS_TEXT);
        findInput.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        findInput.setOnEditorActionListener((v, id, e) -> {
            doFind(true);
            return true;
        });
        findBar.addView(findInput, new LinearLayout.LayoutParams(0, -2, 1f));

        findCount = Ui.text(this, "", 11, Ui.sub(this), false);
        findCount.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        findBar.addView(findCount);

        findBar.addView(Ui.iconButton(this, "arrow.up", 14, Ui.sub(this), v -> doFind(false)));
        findBar.addView(Ui.iconButton(this, "arrow.down", 14, Ui.sub(this), v -> doFind(true)));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.setMargins(Ui.dp(this, 4), 0, 0, 0);
        findBar.addView(Ui.iconButton(this, "close", 14, Ui.sub(this), v -> showFind(false)), clp);

        root.addView(findBar, new LinearLayout.LayoutParams(-1, -2));
    }

    // ------------------------------------------------------------------ 启动

    private void boot() {
        if (booted) return;
        booted = true;
        try {
            App.runtime(this);
        } catch (Throwable t) {
            loadingVeil.setVisibility(View.GONE);
            showError(T.t(this, "内核初始化失败"), String.valueOf(t));
            return;
        }
        if (Tabs.list.isEmpty()) {
            List<Tabs.Tab> saved = Prefs.restoreSession(this) ? Tabs.loadSaved(this) : null;
            if (saved != null && !saved.isEmpty()) {
                for (Tabs.Tab t : saved) {
                    t.session = null;
                    Tabs.list.add(t);
                }
                Tabs.current = Math.max(0, Math.min(Prefs.currentTab(this), Tabs.list.size() - 1));
            } else {
                Tabs.add(this, "", false);
                Tabs.current = Tabs.list.size() - 1;
            }
        }
        for (Tabs.Tab tb : Tabs.list) {
            if (tb.session != null) bind(tb.session);
        }
        selectTab(Tabs.current);
        loadingVeil.setVisibility(View.GONE);
        requestNotificationPermission();
    }

    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        }
    }

    private Tabs.Tab tabOf(GeckoSession session) {
        for (Tabs.Tab t : Tabs.list) if (t.session == session) return t;
        return null;
    }

    private GeckoSession sessionFor(Tabs.Tab t) {
        if (t.session == null) {
            t.session = Tabs.createSession(this, t.incognito);
            bind(t.session);
            if (!TextUtils.isEmpty(t.url)) t.session.loadUri(t.url);
        }
        return t.session;
    }

    private void switchTabBy(int delta) {
        if (Tabs.list.size() < 2) return;
        int n = (Tabs.current + delta + Tabs.list.size()) % Tabs.list.size();
        selectTab(n);
    }

    private void selectTab(int idx) {
        if (Tabs.list.isEmpty()) {
            Tabs.add(this, "", false);
            idx = 0;
        }
        if (idx < 0) idx = 0;
        if (idx >= Tabs.list.size()) idx = Tabs.list.size() - 1;
        Tabs.current = idx;
        Tabs.Tab t = Tabs.list.get(idx);
        GeckoSession s = sessionFor(t);
        GeckoSession old = gv.getSession();
        if (old != s) {
            if (old != null) old.setActive(false);
            gv.setSession(s);
        }
        s.setActive(true);
        s.setFocused(true);
        boolean isHome = TextUtils.isEmpty(t.url);
        homeWrap.setVisibility(isHome ? View.VISIBLE : View.GONE);
        if (isHome) {
            home.refreshGreeting();
            home.refresh();
            home.setIncognito(t.incognito);
        }
        errWrap.setVisibility(View.GONE);
        pageScrollY = 0;
        blockCount = 0;
        updateAddress();
        updateNav();
        updateTabsBadge();
        updateShield();
        shownTab = idx;
    }

    private void updateTabsBadge() {
        Ui.updateBadge(tabsBtn, Tabs.list.size() > 1 ? String.valueOf(Tabs.list.size()) : null, this);
    }

    private void updateNav() {
        backBtn.setAlpha(canBack ? 1f : 0.35f);
        fwdBtn.setAlpha(canFwd ? 1f : 0.35f);
    }

    private void updateAddress() {
        if (editing) return;
        Tabs.Tab t = Tabs.cur();
        String url = t == null ? "" : t.url;
        addr.setText(TextUtils.isEmpty(url) ? "" : Hosts.pretty(url));
        setSecIcon(url);
    }

    private void setSecIcon(String url) {
        if (Hosts.isHttps(url)) setSecIcon("lock", Ui.ok(this));
        else if (url != null && url.startsWith("http://")) setSecIcon("info", Ui.warn(this));
        else setSecIcon("globe", Ui.sub(this));
    }

    private void setSecIcon(String name, int color) {
        secBtn.removeAllViews();
        secBtn.addView(new IconView(this, name, 17, color),
                new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
    }

    private void showSecurityInfo() {
        Tabs.Tab t = Tabs.cur();
        String url = t == null ? "" : t.url;
        if (TextUtils.isEmpty(url)) {
            toast(T.t(this, "当前没有网页"));
            return;
        }
        if (Hosts.isHttps(url)) {
            Ui.alert(this, T.t(this, "连接已加密"),
                    "HTTPS · " + Hosts.hostOf(url) + "\n\n"
                            + T.t(this, "与本网站的通信经过 TLS 加密，证书由网站提供。"),
                    T.t(this, "知道了"), null, null);
        } else {
            Ui.alert(this, T.t(this, "此连接不加密"),
                    T.t(this, "当前使用 HTTP 传输，密码、支付等信息可能被他人读取。建议改用 HTTPS 站点。"),
                    T.t(this, "知道了"), null, null);
        }
    }

    // ------------------------------------------------------------------ 导航

    private String currentUrl() {
        Tabs.Tab t = Tabs.cur();
        return t == null ? "" : t.url;
    }

    private Db.Engine currentEngine() {
        return Db.get(this).defaultEngine(this);
    }

    private void chooseEngine() {
        List<Db.Engine> list = Db.get(this).engines();
        if (list.isEmpty()) return;
        String[] names = new String[list.size()];
        final String[] ids = new String[list.size()];
        int checked = 0;
        String cur = currentEngine().id;
        for (int i = 0; i < list.size(); i++) {
            names[i] = list.get(i).name;
            ids[i] = list.get(i).id;
            if (ids[i].equals(cur)) checked = i;
        }
        final Db.Engine[] engines = list.toArray(new Db.Engine[0]);
        Ui.choice(this, T.t(this, "搜索引擎"), names, checked, idx -> {
            Prefs.setDefaultEngine(this, engines[idx].id);
            engineChip.setText(engines[idx].name);
            if (editing) rebuildSuggestions();
        });
    }

    private void commitInput(String input) {
        String s = input == null ? "" : input.trim();
        if (s.isEmpty()) return;
        String url = Hosts.normalizeInput(s);
        if (url != null) {
            loadUrl(url, true);
        } else {
            Db.get(this).addSearch(s);
            loadUrl(Hosts.searchUrl(currentEngine(), s), true);
        }
        closePanels();
        hideKeyboard();
    }

    private void loadUrl(String url, boolean fromUser) {
        if (TextUtils.isEmpty(url)) return;
        if (fromUser) {
            String reason = Shield.check(url);
            if (reason != null) {
                final String u = url;
                Ui.alert(this, T.t(this, "网站存在风险"), reason + "\n\n" + Hosts.pretty(url),
                        T.t(this, "仍然访问"), () -> loadUrlUnchecked(u), T.t(this, "返回"));
                return;
            }
        }
        loadUrlUnchecked(url);
    }

    private void loadUrlUnchecked(String url) {
        maybeWarnMobile();
        Tabs.Tab t = Tabs.cur();
        if (t == null) {
            t = Tabs.add(this, "", false);
            Tabs.current = Tabs.list.size() - 1;
        }
        t.url = url;
        GeckoSession s = sessionFor(t);
        s.loadUri(url);
        homeWrap.setVisibility(View.GONE);
        errWrap.setVisibility(View.GONE);
        GeckoSession old = gv.getSession();
        if (old != s) {
            if (old != null) old.setActive(false);
            gv.setSession(s);
            s.setActive(true);
            s.setFocused(true);
        }
        updateAddress();
        updateNav();
    }

    private void goBack() {
        Tabs.Tab t = Tabs.cur();
        if (t != null && t.session != null && canBack) t.session.goBack();
    }

    private void goForward() {
        Tabs.Tab t = Tabs.cur();
        if (t != null && t.session != null && canFwd) t.session.goForward();
    }

    private void homeShow() {
        Tabs.Tab t = Tabs.cur();
        if (t == null) return;
        t.url = "";
        if (t.session != null) t.session.loadUri("about:blank");
        homeWrap.setVisibility(View.VISIBLE);
        errWrap.setVisibility(View.GONE);
        home.refreshGreeting();
        home.refresh();
        home.setIncognito(t.incognito);
        addr.setText("");
        setSecIcon("");
    }

    private void openTabs() {
        startActivity(new Intent(this, TabsActivity.class));
    }

    private void newTab(boolean incognito) {
        Tabs.add(this, "", incognito);
        Tabs.current = Tabs.list.size() - 1;
        selectTab(Tabs.current);
        focusAddress("");
    }

    private void closeCurrentTab() {
        Tabs.Tab t = Tabs.cur();
        if (t == null) return;
        Tabs.close(t);
        if (Tabs.list.isEmpty()) {
            Tabs.add(this, "", false);
            Tabs.current = 0;
        } else {
            Tabs.current = Math.min(Tabs.current, Tabs.list.size() - 1);
        }
        selectTab(Tabs.current);
    }

    // ------------------------------------------------------------------ 地址联想

    private void rebuildSuggestions() {
        String q = addr.getText().toString().trim();
        if (!editing || q.isEmpty()) {
            hideSuggestions();
            return;
        }
        suggestPanel.removeAllViews();
        Context c = this;

        LinearLayout chips = new LinearLayout(c);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setPadding(Ui.dp(c, 12), Ui.dp(c, 8), Ui.dp(c, 4), Ui.dp(c, 4));
        String curId = currentEngine().id;
        for (Db.Engine e : Db.get(c).engines()) {
            TextView chip = Ui.text(c, e.name, 10.5f,
                    e.id.equals(curId) ? Ui.accent(c) : Ui.sub(c), false);
            chip.setPadding(Ui.dp(c, 9), Ui.dp(c, 5), Ui.dp(c, 9), Ui.dp(c, 5));
            chip.setBackground(Ui.roundStroke(Color.TRANSPARENT,
                    e.id.equals(curId) ? Ui.accent(c) : Ui.dividerColor(c), Ui.dp(c, 0.8f), Ui.dp(c, 12)));
            chip.setOnClickListener(v -> {
                Prefs.setDefaultEngine(c, e.id);
                engineChip.setText(e.name);
                rebuildSuggestions();
            });
            chips.addView(chip);
            chips.addView(Ui.hgap(c, 6));
        }
        suggestPanel.addView(chips, new LinearLayout.LayoutParams(-1, -2));

        final String query = q;
        suggestPanel.addView(suggestionRow("search", T.t(c, "搜索") + " “" + q + "”",
                currentEngine().name, () -> {
                    Db.get(BrowserActivity.this).addSearch(query);
                    commitInput(Hosts.searchUrl(currentEngine(), query));
                }));

        int added = 0;
        for (Db.Hist h : Db.get(c).history(q, 3)) {
            final String u = h.url;
            suggestPanel.addView(suggestionRow("history", h.title, Hosts.pretty(h.url),
                    () -> commitInput(u)));
            if (++added >= 3) break;
        }
        for (Db.Mark m : Db.get(c).searchMarks(q)) {
            final String u = m.url;
            suggestPanel.addView(suggestionRow("star", m.title, Hosts.pretty(m.url),
                    () -> commitInput(u)));
            if (++added >= 5) break;
        }
        for (String s : Db.get(c).searches(2)) {
            if (!s.contains(q)) continue;
            final String text = s;
            suggestPanel.addView(suggestionRow("search", s, T.t(c, "搜索历史"), () -> commitInput(text)));
        }
        suggestPanel.setVisibility(View.VISIBLE);
    }

    private LinearLayout suggestionRow(String icon, String title, String sub, Runnable action) {
        Context c = this;
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(c, 16), Ui.dp(c, 9), Ui.dp(c, 16), Ui.dp(c, 9));
        row.addView(new IconView(c, icon, 15, Ui.sub(c)));
        LinearLayout col = new LinearLayout(c);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(c, 12), 0, 0, 0);
        TextView t1 = Ui.text(c, TextUtils.isEmpty(title) ? sub : title, 12.5f, Ui.text(c), false);
        t1.setSingleLine(true);
        t1.setEllipsize(TextUtils.TruncateAt.END);
        col.addView(t1);
        if (!TextUtils.isEmpty(title) && !TextUtils.isEmpty(sub)) {
            TextView t2 = Ui.text(c, sub, 10, Ui.sub(c), false);
            t2.setSingleLine(true);
            t2.setEllipsize(TextUtils.TruncateAt.END);
            t2.setPadding(0, Ui.dp(c, 2), 0, 0);
            col.addView(t2);
        }
        row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
        row.setOnClickListener(v -> action.run());
        return row;
    }

    private void hideSuggestions() {
        suggestPanel.setVisibility(View.GONE);
    }

    private void focusAddress(String prefill) {
        addr.requestFocus();
        if (!TextUtils.isEmpty(prefill)) addr.setText(prefill);
        addr.setSelection(addr.getText().length());
        addr.post(() -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(addr, InputMethodManager.SHOW_IMPLICIT);
        });
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(), 0);
    }

    private void closePanels() {
        editing = false;
        hideSuggestions();
        addr.clearFocus();
        hideKeyboard();
        updateAddress();
    }

    // ------------------------------------------------------------------ 会委托

    private void bind(GeckoSession s) {
        // 主题 / 字体重建界面时，旧会话还活着：把委托重新指向新界面，页面内容和历史都不丢
        s.setNavigationDelegate(nav);
        s.setProgressDelegate(progress);
        s.setContentDelegate(content);
        s.setPermissionDelegate(permission);
        s.setPromptDelegate(prompt);
        s.setHistoryDelegate(history);
        s.setScrollDelegate(scroll);
        s.setContentBlockingDelegate(blocking);
        s.setSelectionActionDelegate(selection);
    }

    private final GeckoSession.NavigationDelegate nav = new GeckoSession.NavigationDelegate() {
        @Override
        public void onLocationChange(GeckoSession session, String url,
                                     List<GeckoSession.PermissionDelegate.ContentPermission> perms,
                                     Boolean hasUserGesture) {
            Tabs.Tab t = tabOf(session);
            if (t == null) return;
            boolean blank = TextUtils.isEmpty(url) || "about:blank".equals(url);
            t.url = blank ? "" : url;
            if (session == gv.getSession()) {
                homeWrap.setVisibility(blank ? View.VISIBLE : View.GONE);
                if (blank) home.refresh();
                updateAddress();
            }
        }

        @Override
        public void onCanGoBack(GeckoSession session, boolean value) {
            if (session != gv.getSession()) return;
            canBack = value;
            updateNav();
        }

        @Override
        public void onCanGoForward(GeckoSession session, boolean value) {
            if (session != gv.getSession()) return;
            canFwd = value;
            updateNav();
        }

        @Override
        public GeckoResult<AllowOrDeny> onLoadRequest(GeckoSession session,
                                                      GeckoSession.NavigationDelegate.LoadRequest req) {
            String uri = req.uri;
            if (uri == null) return GeckoResult.allow();
            String scheme = Uri.parse(uri).getScheme();
            if (scheme != null && !"http".equals(scheme) && !"https".equals(scheme)
                    && !"file".equals(scheme) && !"about".equals(scheme)
                    && !"data".equals(scheme) && !"blob".equals(scheme)
                    && !"javascript".equals(scheme)) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uri)));
                } catch (Throwable ignore) {
                    toast(T.t(BrowserActivity.this, "没有可打开该链接的应用"));
                }
                return GeckoResult.deny();
            }
            if (req.hasUserGesture && !req.isRedirect
                    && (uri.startsWith("http://") || uri.startsWith("https://"))) {
                String mm = ViewerActivity.guessMime(uri);
                if (mm.startsWith("image/") || mm.startsWith("video/")
                        || mm.startsWith("audio/")) {
                    openViewer(uri, mm);
                    return GeckoResult.deny();
                }
            }
            String reason = Shield.check(uri);
            if (reason != null) {
                final String u = uri;
                Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "已拦截风险网址"),
                        reason, T.t(BrowserActivity.this, "仍然访问"),
                        () -> loadUrlUnchecked(u), T.t(BrowserActivity.this, "关闭"));
                return GeckoResult.deny();
            }
            return GeckoResult.allow();
        }

        @Override
        public GeckoResult<GeckoSession> onNewSession(GeckoSession session, String uri) {
            String mode = Prefs.newLink(BrowserActivity.this);
            if ("same".equals(mode)) {
                session.loadUri(uri);
                return GeckoResult.fromValue(session);
            }
            Tabs.Tab t = new Tabs.Tab();
            t.url = uri == null ? "" : uri;
            Tabs.Tab parent = tabOf(session);
            t.incognito = parent != null && parent.incognito;
            t.session = Tabs.createSession(BrowserActivity.this, t.incognito);
            bind(t.session);
            if (!TextUtils.isEmpty(t.url)) t.session.loadUri(t.url);
            Tabs.list.add(t);
            if ("foreground".equals(mode)) {
                Tabs.current = Tabs.list.size() - 1;
                selectTab(Tabs.current);
            } else {
                updateTabsBadge();
                toast(T.t(BrowserActivity.this, "已在新标签打开"));
            }
            return GeckoResult.fromValue(t.session);
        }

        @Override
        public GeckoResult<String> onLoadError(GeckoSession session, String uri, WebRequestError error) {
            if (session != gv.getSession()) return null;
            String msg = errorText(error);
            if (error != null && (error.code == WebRequestError.ERROR_SECURITY_BAD_CERT
                    || error.code == WebRequestError.ERROR_SECURITY_SSL
                    || error.code == WebRequestError.ERROR_BAD_HSTS_CERT)) {
                showError(T.t(BrowserActivity.this, "证书错误，已停止连接"), msg);
            } else {
                showError(T.t(BrowserActivity.this, "网页打不开"), msg);
            }
            return null;
        }
    };

    private String errorText(WebRequestError e) {
        if (e == null) return "";
        switch (e.code) {
            case WebRequestError.ERROR_UNKNOWN_HOST:
                return T.t(this, "找不到服务器，请检查网址或网络。");
            case WebRequestError.ERROR_OFFLINE:
                return T.t(this, "当前没有网络连接。");
            case WebRequestError.ERROR_NET_TIMEOUT:
                return T.t(this, "连接超时，请稍后重试。");
            case WebRequestError.ERROR_CONNECTION_REFUSED:
                return T.t(this, "服务器拒绝了连接。");
            case WebRequestError.ERROR_SECURITY_BAD_CERT:
                return T.t(this, "网站的 HTTPS 证书无效，可能被劫持，为了安全已停止加载。");
            case WebRequestError.ERROR_SECURITY_SSL:
                return T.t(this, "与网站的安全连接失败。");
            case WebRequestError.ERROR_REDIRECT_LOOP:
                return T.t(this, "重定向次数过多。");
            case WebRequestError.ERROR_CONTENT_CRASHED:
                return T.t(this, "页面渲染进程崩溃。");
            default:
                return T.t(this, "错误代码 ") + e.code + T.t(this, "，可尝试刷新。");
        }
    }

    private final GeckoSession.ProgressDelegate progress = new GeckoSession.ProgressDelegate() {
        @Override
        public void onPageStart(GeckoSession session, String url) {
            if (session != gv.getSession()) return;
            prog.setFraction(0.08f);
            blockCount = 0;
            updateShield();
        }

        @Override
        public void onProgressChange(GeckoSession session, int percent) {
            if (session != gv.getSession()) return;
            prog.setFraction(percent / 100f);
        }

        @Override
        public void onPageStop(GeckoSession session, boolean success) {
            if (session != gv.getSession()) return;
            prog.reset();
            updateShield();
            Prefs.setInt(BrowserActivity.this, "block_total", blockTotal);
        }

        @Override
        public void onSecurityChange(GeckoSession session, SecurityInformation info) {
            if (session != gv.getSession()) return;
            if (info != null && info.isSecure) setSecIcon("lock", Ui.ok(BrowserActivity.this));
            else if (info != null && info.origin != null && info.origin.startsWith("http://")) {
                setSecIcon("info", Ui.warn(BrowserActivity.this));
            }
        }
    };

    private final GeckoSession.ContentDelegate content = new GeckoSession.ContentDelegate() {
        @Override
        public void onTitleChange(GeckoSession session, String title) {
            Tabs.Tab t = tabOf(session);
            if (t != null) t.title = title == null ? "" : title;
        }

        @Override
        public void onFullScreen(GeckoSession session, boolean full) {
            setFullscreen(full);
        }

        @Override
        public void onExternalResponse(GeckoSession session, WebResponse response) {
            if (response == null) return;
            try {
                if (response.body != null) response.body.close();
            } catch (Throwable ignore) {
            }
            handleDownload(response);
        }

        @Override
        public void onContextMenu(GeckoSession session, int screenX, int screenY,
                                  ContextElement element) {
            showContextMenu(element);
        }

        @Override
        public void onCrash(GeckoSession session) {
            if (session == gv.getSession()) {
                Tabs.Tab tb = tabOf(session);
                if (tb != null) tb.session = null;
                try {
                    session.close();
                } catch (Throwable ignore) {
                }
                showError(T.t(BrowserActivity.this, "页面崩溃了"),
                        T.t(BrowserActivity.this, "渲染进程异常退出，点重试可恢复。"));
            }
        }

        @Override
        public void onKill(GeckoSession session) {
            if (session == gv.getSession()) {
                Tabs.Tab tb = tabOf(session);
                if (tb != null) tb.session = null;
                try {
                    session.close();
                } catch (Throwable ignore) {
                }
                showError(T.t(BrowserActivity.this, "页面被系统回收"),
                        T.t(BrowserActivity.this, "内存不足，点重试可恢复。"));
            }
        }
    };

    private final GeckoSession.PermissionDelegate permission = new GeckoSession.PermissionDelegate() {
        @Override
        public GeckoResult<Integer> onContentPermissionRequest(GeckoSession session,
                                                               ContentPermission perm) {
            if (perm == null) return GeckoResult.fromValue(ContentPermission.VALUE_DENY);
            final String host = Hosts.hostOf(perm.uri);
            final String kind = permKind(perm.permission);
            int stored = Db.get(BrowserActivity.this).perm(host, kind, -2);
            if (stored == ContentPermission.VALUE_ALLOW || stored == ContentPermission.VALUE_DENY) {
                return GeckoResult.fromValue(stored);
            }
            if (perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE
                    || perm.permission == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE
                    || perm.permission == GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE) {
                return GeckoResult.fromValue(ContentPermission.VALUE_ALLOW);
            }
            final GeckoResult<Integer> result = new GeckoResult<>();
            runOnUiThread(() -> {
                String[] opts = {T.t(BrowserActivity.this, "允许一次"),
                        T.t(BrowserActivity.this, "拒绝"),
                        T.t(BrowserActivity.this, "始终允许该网站"),
                        T.t(BrowserActivity.this, "始终拒绝该网站")};
                Ui.choice(BrowserActivity.this, host + " " + permName(perm.permission), opts, -1, idx -> {
                    if (idx == 0) result.complete(ContentPermission.VALUE_ALLOW);
                    else if (idx == 1) result.complete(ContentPermission.VALUE_DENY);
                    else if (idx == 2) {
                        Db.get(BrowserActivity.this).setPerm(host, kind, ContentPermission.VALUE_ALLOW);
                        result.complete(ContentPermission.VALUE_ALLOW);
                    } else {
                        Db.get(BrowserActivity.this).setPerm(host, kind, ContentPermission.VALUE_DENY);
                        result.complete(ContentPermission.VALUE_DENY);
                    }
                });
            });
            return result;
        }

        @Override
        public void onMediaPermissionRequest(GeckoSession session, String uri, MediaSource[] video,
                                             MediaSource[] audio, MediaCallback callback) {
            final String host = Hosts.hostOf(uri);
            final MediaSource v = video != null && video.length > 0 ? video[0] : null;
            final MediaSource a = audio != null && audio.length > 0 ? audio[0] : null;
            if (v == null && a == null) {
                callback.reject();
                return;
            }
            final String kind = (v != null ? "camera" : "") + (a != null ? "mic" : "");
            int stored = Db.get(BrowserActivity.this).perm(host, "media_" + kind, -2);
            if (stored == ContentPermission.VALUE_ALLOW) {
                grantMedia(host, v, a, callback);
                return;
            }
            if (stored == ContentPermission.VALUE_DENY) {
                callback.reject();
                return;
            }
            runOnUiThread(() -> {
                String msg = host + T.t(BrowserActivity.this, " 请求使用")
                        + (v != null ? T.t(BrowserActivity.this, "摄像头 ") : "")
                        + (a != null ? T.t(BrowserActivity.this, "麦克风") : "");
                String[] opts = {T.t(BrowserActivity.this, "允许"), T.t(BrowserActivity.this, "拒绝"),
                        T.t(BrowserActivity.this, "始终允许该网站")};
                Ui.choice(BrowserActivity.this, msg, opts, -1, idx -> {
                    if (idx == 0) grantMedia(host, v, a, callback);
                    else if (idx == 1) callback.reject();
                    else {
                        Db.get(BrowserActivity.this).setPerm(host, "media_" + kind,
                                ContentPermission.VALUE_ALLOW);
                        grantMedia(host, v, a, callback);
                    }
                });
            });
        }

        @Override
        public void onAndroidPermissionsRequest(GeckoSession session, String[] permissions,
                                                Callback callback) {
            List<String> need = new ArrayList<>();
            if (permissions != null) {
                for (String p : permissions) {
                    if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) need.add(p);
                }
            }
            if (need.isEmpty()) {
                callback.grant();
                return;
            }
            pendingAndroid = new PendingPermissions(callback, need.toArray(new String[0]));
            requestPermissions(need.toArray(new String[0]), REQ_PERM);
        }
    };

    private void grantMedia(String host, GeckoSession.PermissionDelegate.MediaSource v,
                            GeckoSession.PermissionDelegate.MediaSource a,
                            GeckoSession.PermissionDelegate.MediaCallback callback) {
        List<String> need = new ArrayList<>();
        if (v != null && checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.CAMERA);
        }
        if (a != null && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            need.add(Manifest.permission.RECORD_AUDIO);
        }
        if (!need.isEmpty()) {
            pendingMedia = new PendingMedia(callback, v, a, need.toArray(new String[0]));
            requestPermissions(need.toArray(new String[0]), REQ_PERM);
            return;
        }
        try {
            callback.grant(v, a);
        } catch (Throwable t) {
            callback.reject();
        }
    }

    private String permKind(int p) {
        switch (p) {
            case GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION:
                return "geo";
            case GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION:
                return "notify";
            case GeckoSession.PermissionDelegate.PERMISSION_XR:
                return "xr";
            case GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS:
                return "media_key";
            case GeckoSession.PermissionDelegate.PERMISSION_TRACKING:
                return "tracking";
            case GeckoSession.PermissionDelegate.PERMISSION_STORAGE_ACCESS:
                return "storage_access";
            case GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE:
                return "autoplay_audio";
            case GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE:
                return "autoplay";
            default:
                return "p" + p;
        }
    }

    private String permName(int p) {
        switch (p) {
            case GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION:
                return T.t(this, "请求获取你的位置");
            case GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION:
                return T.t(this, "请求发送网页通知");
            case GeckoSession.PermissionDelegate.PERMISSION_XR:
                return T.t(this, "请求使用 XR 设备");
            case GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS:
                return T.t(this, "请求访问媒体密钥");
            case GeckoSession.PermissionDelegate.PERMISSION_STORAGE_ACCESS:
                return T.t(this, "请求访问本站存储");
            case GeckoSession.PermissionDelegate.PERMISSION_TRACKING:
                return T.t(this, "请求跨站跟踪");
            default:
                return T.t(this, "请求权限");
        }
    }

    private final GeckoSession.PromptDelegate prompt = new GeckoSession.PromptDelegate() {
        @Override
        public GeckoResult<PromptResponse> onAlertPrompt(GeckoSession session,
                                                         GeckoSession.PromptDelegate.AlertPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "网页提示"),
                    p.message, T.t(BrowserActivity.this, "确定"), () -> r.complete(p.dismiss()), null));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onButtonPrompt(GeckoSession session,
                                                          GeckoSession.PromptDelegate.ButtonPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "网页询问"),
                    p.message, T.t(BrowserActivity.this, "确定"), () -> r.complete(p.confirm(0)),
                    T.t(BrowserActivity.this, "取消")));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onTextPrompt(GeckoSession session,
                                                        GeckoSession.PromptDelegate.TextPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.prompt(BrowserActivity.this, p.message, p.defaultValue, "",
                    text -> r.complete(p.confirm(text))));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onChoicePrompt(GeckoSession session,
                                                          GeckoSession.PromptDelegate.ChoicePrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            final List<String> labels = new ArrayList<>();
            final List<GeckoSession.PromptDelegate.ChoicePrompt.Choice> choices = new ArrayList<>();
            if (p.choices != null) {
                for (GeckoSession.PromptDelegate.ChoicePrompt.Choice ch : p.choices) {
                    if (ch == null || ch.separator) continue;
                    labels.add(ch.label == null ? "" : ch.label);
                    choices.add(ch);
                }
            }
            if (labels.isEmpty()) {
                r.complete(p.dismiss());
                return r;
            }
            runOnUiThread(() -> Ui.choice(BrowserActivity.this, p.message,
                    labels.toArray(new String[0]), -1, idx -> r.complete(p.confirm(choices.get(idx)))));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onAuthPrompt(GeckoSession session,
                                                        GeckoSession.PromptDelegate.AuthPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            String host = p.authOptions == null || p.authOptions.uri == null
                    ? "" : Hosts.hostOf(p.authOptions.uri);
            runOnUiThread(() -> Ui.prompt(BrowserActivity.this,
                    T.t(BrowserActivity.this, "需要登录") + " " + host, "", T.t(BrowserActivity.this, "用户名"),
                    user -> Ui.prompt(BrowserActivity.this, T.t(BrowserActivity.this, "密码"), "",
                            T.t(BrowserActivity.this, "密码"),
                            pass -> r.complete(p.confirm(user, pass)))));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onRepostConfirmPrompt(GeckoSession session,
                                                                 GeckoSession.PromptDelegate.RepostConfirmPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.alert(BrowserActivity.this,
                    T.t(BrowserActivity.this, "重新提交表单？"),
                    T.t(BrowserActivity.this, "此页面需要重新提交数据才能继续。"),
                    T.t(BrowserActivity.this, "继续"), () -> r.complete(p.confirm(AllowOrDeny.ALLOW)),
                    T.t(BrowserActivity.this, "取消")));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onBeforeUnloadPrompt(GeckoSession session,
                                                                GeckoSession.PromptDelegate.BeforeUnloadPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "离开此页面？"),
                    T.t(BrowserActivity.this, "页面上的内容可能不会被保存。"),
                    T.t(BrowserActivity.this, "离开"), () -> r.complete(p.confirm(AllowOrDeny.ALLOW)),
                    T.t(BrowserActivity.this, "留下")));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onPopupPrompt(GeckoSession session,
                                                         GeckoSession.PromptDelegate.PopupPrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            runOnUiThread(() -> Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "打开新窗口？"),
                    p.targetUri == null ? "" : Hosts.pretty(p.targetUri),
                    T.t(BrowserActivity.this, "打开"), () -> r.complete(p.confirm(AllowOrDeny.ALLOW)),
                    T.t(BrowserActivity.this, "取消")));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onLoginSave(GeckoSession session,
                                                       GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSaveOption> req) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            Autocomplete.LoginSaveOption option =
                    req.options == null || req.options.length == 0 ? null : req.options[0];
            if (option == null || option.value == null) {
                r.complete(req.dismiss());
                return r;
            }
            String host = Hosts.hostOf(option.value.origin);
            runOnUiThread(() -> Ui.alert(BrowserActivity.this,
                    T.t(BrowserActivity.this, "保存账号密码？"),
                    host + "\n" + T.t(BrowserActivity.this, "用户名") + "：" + option.value.username,
                    T.t(BrowserActivity.this, "保存"), () -> r.complete(req.confirm(option)),
                    T.t(BrowserActivity.this, "不保存")));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onLoginSelect(GeckoSession session,
                                                         GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSelectOption> req) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            final Autocomplete.LoginSelectOption[] opts = req.options;
            if (opts == null || opts.length == 0) {
                r.complete(req.dismiss());
                return r;
            }
            String[] labels = new String[opts.length];
            for (int i = 0; i < opts.length; i++) {
                labels[i] = opts[i] == null || opts[i].value == null ? "" : opts[i].value.username;
            }
            runOnUiThread(() -> Ui.choice(BrowserActivity.this,
                    T.t(BrowserActivity.this, "选择要填充的账号"), labels, -1,
                    idx -> r.complete(req.confirm(opts[idx]))));
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onFilePrompt(GeckoSession session,
                                                        GeckoSession.PromptDelegate.FilePrompt p) {
            final GeckoResult<PromptResponse> r = new GeckoResult<>();
            pendingFile = new PendingFile(p, r);
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            String type = "*/*";
            if (p.mimeTypes != null && p.mimeTypes.length > 0) type = p.mimeTypes[0];
            i.setType(type);
            try {
                startActivityForResult(Intent.createChooser(i, T.t(BrowserActivity.this, "选择文件")), REQ_FILE);
            } catch (Throwable t) {
                pendingFile = null;
                r.complete(p.dismiss());
            }
            return r;
        }

        @Override
        public GeckoResult<PromptResponse> onSharePrompt(GeckoSession session,
                                                         GeckoSession.PromptDelegate.SharePrompt p) {
            shareText(p.text, p.uri);
            return GeckoResult.fromValue(p.dismiss());
        }
    };

    private final GeckoSession.HistoryDelegate history = new GeckoSession.HistoryDelegate() {
        @Override
        public GeckoResult<Boolean> onVisited(GeckoSession session, String url, String title, int flags) {
            Tabs.Tab t = tabOf(session);
            if (t == null || t.incognito) return GeckoResult.fromValue(false);
            if (url == null || url.startsWith("about:") || url.startsWith("file:")) {
                return GeckoResult.fromValue(false);
            }
            Db.get(BrowserActivity.this).addHistory(url, title);
            return GeckoResult.fromValue(true);
        }
    };

    private final GeckoSession.ScrollDelegate scroll = new GeckoSession.ScrollDelegate() {
        @Override
        public void onScrollChanged(GeckoSession session, int x, int y) {
            if (session != gv.getSession()) return;
            pageScrollY = y;
            // 底栏 / 搜索框常显：不再做“滚动隐藏”。以前隐藏只是位移，布局高度仍占着，
            // 页面底部反而空出一大块，看网页时并没有变清爽。
        }
    };

    private final ContentBlocking.Delegate blocking = new ContentBlocking.Delegate() {
        @Override
        public void onContentBlocked(GeckoSession session, ContentBlocking.BlockEvent event) {
            if (session != gv.getSession()) return;
            blockCount++;
            blockTotal++;
            updateShield();
        }
    };

    private final GeckoSession.SelectionActionDelegate selection =
            new GeckoSession.SelectionActionDelegate() {
                @Override
                public void onShowActionRequest(GeckoSession session, Selection sel) {
                    if (sel == null) return;
                    List<Ui.SheetItem> items = new ArrayList<>();
                    if (sel.isActionAvailable(GeckoSession.SelectionActionDelegate.ACTION_COPY)) {
                        items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "复制"),
                                "copy", sel::copy, 0));
                    }
                    if (sel.isActionAvailable(GeckoSession.SelectionActionDelegate.ACTION_CUT)) {
                        items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "剪切"),
                                "edit", sel::cut, 0));
                    }
                    if (sel.isActionAvailable(GeckoSession.SelectionActionDelegate.ACTION_PASTE)) {
                        items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "粘贴"),
                                "edit", sel::paste, 0));
                    }
                    if (sel.isActionAvailable(GeckoSession.SelectionActionDelegate.ACTION_SELECT_ALL)) {
                        items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "全选"),
                                "check", sel::selectAll, 0));
                    }
                    if (!TextUtils.isEmpty(sel.text)) {
                        items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "分享所选文字"),
                                "share", () -> shareText(sel.text, null), 0));
                    }
                    items.add(new Ui.SheetItem(T.t(BrowserActivity.this, "取消"),
                            "close", sel::hide, 0));
                    Ui.sheet(BrowserActivity.this, null,
                            TextUtils.isEmpty(sel.text) ? null : truncate(sel.text, 60), items);
                }

                @Override
                public GeckoResult<AllowOrDeny> onShowClipboardPermissionRequest(
                        GeckoSession session, ClipboardPermission perm) {
                    return GeckoResult.allow();
                }
            };

    // ------------------------------------------------------------------ 长按菜单

    private void showContextMenu(GeckoSession.ContentDelegate.ContextElement e) {
        if (e == null) return;
        List<Ui.SheetItem> items = new ArrayList<>();
        if (e.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE && e.srcUri != null) {
            items.add(new Ui.SheetItem(T.t(this, "查看图片"), "image",
                    () -> openViewer(e.srcUri, ViewerActivity.guessMime(e.srcUri)), 0));
            items.add(new Ui.SheetItem(T.t(this, "保存图片"), "download",
                    () -> downloadImage(e.srcUri), 0));
            items.add(new Ui.SheetItem(T.t(this, "复制图片地址"), "link", () -> copy(e.srcUri), 0));
            items.add(new Ui.SheetItem(T.t(this, "新标签打开图片"), "plus",
                    () -> openInNewTab(e.srcUri), 0));
        }
        if (e.linkUri != null) {
            items.add(new Ui.SheetItem(T.t(this, "打开链接"), "globe",
                    () -> loadUrl(e.linkUri, true), 0));
            items.add(new Ui.SheetItem(T.t(this, "新标签打开"), "plus",
                    () -> openInNewTab(e.linkUri), 0));
            items.add(new Ui.SheetItem(T.t(this, "后台打开"), "folder",
                    () -> openInBackground(e.linkUri), 0));
            items.add(new Ui.SheetItem(T.t(this, "复制链接"), "copy", () -> copy(e.linkUri), 0));
            items.add(new Ui.SheetItem(T.t(this, "分享链接"), "share",
                    () -> shareText(e.linkUri, null), 0));
            items.add(new Ui.SheetItem(T.t(this, "下载链接"), "download",
                    () -> directDownload(e.linkUri), 0));
        }
        if (!TextUtils.isEmpty(e.textContent)) {
            items.add(new Ui.SheetItem(T.t(this, "复制文字"), "copy",
                    () -> copy(e.textContent), 0));
        }
        if (items.isEmpty()) return;
        String sub = e.linkUri != null ? Hosts.pretty(e.linkUri) : null;
        Ui.sheet(this, null, sub, items);
    }

    private void quickMenu(Db.Quick q) {
        final Context c = this;
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(c, "打开"), "globe", () -> loadUrl(q.url, true), 0));
        items.add(new Ui.SheetItem(T.t(c, "编辑名称"), "edit", () -> Ui.prompt(this,
                T.t(c, "名称"), q.title, "", name -> {
                    if (name.trim().isEmpty()) return;
                    Db.get(c).updateQuick(q.id, name.trim(), q.url);
                    home.refresh();
                }), 0));
        items.add(new Ui.SheetItem(T.t(c, "编辑网址"), "link", () -> Ui.prompt(this,
                T.t(c, "网址"), q.url, "https://", url -> {
                    String u = Hosts.normalizeInput(url);
                    if (TextUtils.isEmpty(u)) return;
                    Db.get(c).updateQuick(q.id, q.title, u);
                    home.refresh();
                }), 0));
        items.add(new Ui.SheetItem(T.t(c, "向前移动"), "arrow.up", () -> {
            Db.get(c).reorderQuick(q.id, -1);
            home.refresh();
        }, 0));
        items.add(new Ui.SheetItem(T.t(c, "向后移动"), "arrow.down", () -> {
            Db.get(c).reorderQuick(q.id, 1);
            home.refresh();
        }, 0));
        items.add(new Ui.SheetItem(T.t(c, "删除"), "trash", () -> {
            Db.get(c).deleteQuick(q.id);
            home.refresh();
        }, Ui.danger(c)));
        Ui.sheet(this, q.title, Hosts.pretty(q.url), items);
    }

    // ------------------------------------------------------------------ 下载

    private void handleDownload(WebResponse resp) {
        final String url = resp.uri;
        String cd = header(resp, "content-disposition");
        String ct = header(resp, "content-type");
        String name = Hosts.fileName(url, cd);
        String mime = ct == null ? Hosts.guessMime(name) : ct.split(";")[0].trim();
        long size = 0;
        String cl = header(resp, "content-length");
        if (cl != null) {
            try {
                size = Long.parseLong(cl.trim());
            } catch (Throwable ignore) {
            }
        }
        boolean attachment = cd != null && cd.toLowerCase().contains("attachment");
        if (!attachment && (mime.startsWith("image/") || mime.startsWith("video/")
                || mime.startsWith("audio/"))) {
            openViewer(url, mime);
            return;
        }
        String sizeText = size > 0 ? Hosts.humanSize(size) : T.t(this, "大小未知");
        boolean apk = Notify.isApk(mime, name);
        final long len = size;
        final String fileName = name;
        final String fileMime = mime;
        Ui.alert(this, T.t(this, "下载文件"),
                name + "\n" + sizeText + (apk ? "\n" + T.t(this, "下载完成后可直接安装") : ""),
                T.t(this, "下载"), () -> {
                    if (url != null && url.startsWith("data:")) saveDataUri(url, fileName);
                    else {
                        Downloads.start(this, url, fileName, fileMime, len, currentUrl());
                        startService(new Intent(this, DownloadService.class));
                    }
                    toast(T.t(this, "已加入下载"));
                }, T.t(this, "取消"));
    }

    private void saveDataUri(String uri, String name) {
        try {
            int comma = uri.indexOf(',');
            String meta = uri.substring(5, comma);
            String data = uri.substring(comma + 1);
            byte[] bytes;
            if (meta.contains("base64")) {
                bytes = android.util.Base64.decode(data, android.util.Base64.DEFAULT);
            } else {
                bytes = Uri.decode(data).getBytes("UTF-8");
            }
            File f = Files.uniqueFile(Files.downloadsDir(this), name);
            FileOutputStream os = new FileOutputStream(f);
            os.write(bytes);
            os.close();
            toast(T.t(this, "已保存到") + " " + f.getAbsolutePath());
            Notify.downloadDone(this, 1, name, f.getAbsolutePath(), Hosts.guessMime(name), null);
        } catch (Throwable t) {
            toast(T.t(this, "保存失败"));
        }
    }

    private void downloadImage(String url) {
        String name = Hosts.nameFromUrl(url);
        if (TextUtils.isEmpty(name)) name = "image_" + System.currentTimeMillis() + ".jpg";
        Downloads.start(this, url, name, Hosts.guessMime(name), 0, currentUrl());
        startService(new Intent(this, DownloadService.class));
        toast(T.t(this, "正在下载图片"));
    }

    private void directDownload(String url) {
        String name = Hosts.nameFromUrl(url);
        if (TextUtils.isEmpty(name)) name = "download_" + System.currentTimeMillis();
        Downloads.start(this, url, name, Hosts.guessMime(name), 0, currentUrl());
        startService(new Intent(this, DownloadService.class));
        toast(T.t(this, "已加入下载"));
    }

    private String header(WebResponse r, String name) {
        if (r.headers == null) return null;
        for (Map.Entry<String, String> e : r.headers.entrySet()) {
            if (e.getKey() != null && e.getKey().equalsIgnoreCase(name)) return e.getValue();
        }
        return null;
    }

    // ------------------------------------------------------------------ 分屏 / 悬浮窗

    private void toggleSplit() {
        if (splitOn) disableSplit();
        else enableSplit();
    }

    private void enableSplit() {
        if (splitOn || gv == null) return;
        splitOn = true;
        homeWrap.setVisibility(View.GONE);
        ((ViewGroup) gv.getParent()).removeView(gv);
        splitWrap = new LinearLayout(this);
        splitWrap.setOrientation(LinearLayout.VERTICAL);
        splitWrap.setBackgroundColor(Ui.bg(this));

        FrameLayout p1 = new FrameLayout(this);
        p1.setBackgroundColor(Ui.bg(this));
        p1.addView(gv, new FrameLayout.LayoutParams(-1, -1));
        splitWrap.addView(p1, new LinearLayout.LayoutParams(-1, 0, 1f));

        LinearLayout p2 = new LinearLayout(this);
        p2.setOrientation(LinearLayout.VERTICAL);
        p2.setBackgroundColor(Ui.bg(this));
        LinearLayout bar2 = new LinearLayout(this);
        bar2.setOrientation(LinearLayout.HORIZONTAL);
        bar2.setGravity(Gravity.CENTER_VERTICAL);
        bar2.setBackgroundColor(Ui.bar(this));
        bar2.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6));
        addr2 = new EditText(this);
        addr2.setSingleLine(true);
        addr2.setBackground(Ui.round(Ui.pill(this), Ui.dp(this, 14)));
        addr2.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
        addr2.setTextSize(TypedValue.COMPLEX_UNIT_PX, Ui.sp(this, 11.5f));
        addr2.setTextColor(Ui.text(this));
        addr2.setHint(T.t(this, "下半屏地址"));
        addr2.setHintTextColor(Ui.sub(this));
        addr2.setImeOptions(EditorInfo.IME_ACTION_GO);
        addr2.setOnEditorActionListener((v, id, e) -> {
            String u = Hosts.normalizeInput(addr2.getText().toString());
            if (u == null) u = Hosts.searchUrl(currentEngine(), addr2.getText().toString());
            if (splitSession != null) splitSession.loadUri(u);
            return true;
        });
        bar2.addView(addr2, new LinearLayout.LayoutParams(0, -2, 1f));
        bar2.addView(Ui.iconButton(this, "close", 13, Ui.sub(this), v -> disableSplit()));
        p2.addView(bar2, new LinearLayout.LayoutParams(-1, -2));

        gv2 = new GeckoView(this);
        splitSession = Tabs.createSession(this, false);
        bind(splitSession);
        gv2.setSession(splitSession);
        splitSession.setActive(true);
        splitSession.loadUri("about:blank");
        p2.addView(gv2, new LinearLayout.LayoutParams(-1, 0, 1f));
        splitWrap.addView(p2, new LinearLayout.LayoutParams(-1, 0, 1f));
        pageWrap.addView(splitWrap, new FrameLayout.LayoutParams(-1, -1));
        toast(T.t(this, "已开启分屏"));
    }

    private void disableSplit() {
        if (!splitOn) return;
        splitOn = false;
        if (splitWrap != null) {
            FrameLayout p1 = (FrameLayout) splitWrap.getChildAt(0);
            p1.removeView(gv);
            splitWrap.removeAllViews();
            pageWrap.removeView(splitWrap);
            splitWrap = null;
            pageWrap.addView(gv, new FrameLayout.LayoutParams(-1, -1));
            homeWrap.bringToFront();
            errWrap.bringToFront();
            loadingVeil.bringToFront();
        }
        if (splitSession != null) {
            splitSession.close();
            splitSession = null;
        }
        gv2 = null;
        Tabs.Tab t = Tabs.cur();
        if (t != null && TextUtils.isEmpty(t.url)) homeWrap.setVisibility(View.VISIBLE);
    }

    private void enterPip() {
        if (Build.VERSION.SDK_INT < 26) {
            toast(T.t(this, "系统不支持悬浮窗"));
            return;
        }
        try {
            PictureInPictureParams.Builder b = new PictureInPictureParams.Builder();
            b.setAspectRatio(new Rational(16, 9));
            enterPictureInPictureMode(b.build());
        } catch (Throwable t) {
            toast(T.t(this, "无法进入悬浮窗"));
        }
    }

    private void setFullscreen(boolean on) {
        fullscreen = on;
        if (on) {
            topBar.setVisibility(View.GONE);
            bottomBar.setVisibility(View.GONE);
            findBar.setVisibility(View.GONE);
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                            | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        } else {
            topBar.setVisibility(View.VISIBLE);
            bottomBar.setVisibility(View.VISIBLE);
            Ui.applySystemBars(this);
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (fullscreen) enterPip();
    }

    // ------------------------------------------------------------------ 菜单

    private void showMenu() {
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(this, "新建标签"), "plus", () -> newTab(false)));
        items.add(new Ui.SheetItem(T.t(this, "无痕标签"), "incognito", () -> newTab(true)));
        items.add(new Ui.SheetItem(T.t(this, "书签"), "bookmark", () -> openLists(ListsActivity.MODE_MARKS)));
        items.add(new Ui.SheetItem(T.t(this, "历史"), "history", () -> openLists(ListsActivity.MODE_HISTORY)));
        items.add(new Ui.SheetItem(T.t(this, "下载"), "download", () -> openLists(ListsActivity.MODE_DOWNLOADS)));
        items.add(new Ui.SheetItem(T.t(this, "分享"), "share", this::sharePage));
        items.add(new Ui.SheetItem(T.t(this, "设置"), "settings", () -> startActivity(new Intent(this, SettingsActivity.class))));
        items.add(new Ui.SheetItem(T.t(this, "更多工具"), "more", this::showMoreMenu));
        Ui.sheet(this, null, null, items);
    }

    private void showMoreMenu() {
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(this, "复制链接"), "copy", () -> copy(currentUrl())));
        items.add(new Ui.SheetItem(T.t(this, "保存 PDF"), "file", this::savePdf));
        items.add(new Ui.SheetItem(T.t(this, "查看源码"), "code", this::viewSource));
        items.add(new Ui.SheetItem(T.t(this, speaking ? "停止朗读" : "朗读页面"), "speak",
                this::toggleRead));
        items.add(new Ui.SheetItem(T.t(this, "回到顶部"), "arrow.up", this::scrollToTop));
        items.add(new Ui.SheetItem(T.t(this, "页内查找"), "search", () -> showFind(true)));
        items.add(new Ui.SheetItem(T.t(this, "分屏"), "split", this::toggleSplit));
        items.add(new Ui.SheetItem(T.t(this, "悬浮窗"), "pip", this::enterPip));
        items.add(new Ui.SheetItem(T.t(this, "拦截统计"), "shield", this::showBlockStats));
        items.add(new Ui.SheetItem(T.t(this, "网页通知"), "globe", this::showWebNotifications));
        items.add(new Ui.SheetItem(T.t(this, "密码库"), "user", () -> openLists(ListsActivity.MODE_LOGINS)));
        items.add(new Ui.SheetItem(T.t(this, isDesktopUa() ? "手机模式" : "电脑模式"), "globe",
                this::toggleUaMode));
        items.add(new Ui.SheetItem(T.t(this, "返回主菜单"), "back", this::showMenu));
        // 系统返回键回到主菜单，不再整层关掉
        Ui.sheet(this, T.t(this, "更多工具"), T.t(this, "页面工具都在这里"), items, this::showMenu);
    }

    /** 首页头像点开即是个人资料面板，改完立刻回显，不用进设置、也不用杀进程。 */
    private void showProfileSheet() {
        String name = Prefs.profileName(this);
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(this, "修改昵称"), "user",
                () -> Ui.prompt(this, T.t(this, "昵称"), name, "",
                        v -> {
                            Prefs.setProfileName(this, v == null ? "" : v.trim());
                            if (home != null) home.refreshProfile();
                            toast(T.t(this, "昵称已更新"));
                        })));
        items.add(new Ui.SheetItem(T.t(this, "更换头像"), "image", this::pickAvatar));
        items.add(new Ui.SheetItem(T.t(this, "打开设置"), "settings",
                () -> startActivity(new Intent(this, SettingsActivity.class))));
        Ui.sheet(this, T.t(this, "个人资料"), T.t(this, "头像昵称实时生效，无需重启"), items);
    }

    private void pickAvatar() {
        try {
            Intent i = new Intent(Intent.ACTION_GET_CONTENT);
            i.setType("image/*");
            i.addCategory(Intent.CATEGORY_OPENABLE);
            startActivityForResult(Intent.createChooser(i, T.t(this, "选择头像")), REQ_AVATAR);
        } catch (Throwable t) {
            toast(T.t(this, "无法打开图片选择器"));
        }
    }

    /** 首页天气点开：改城市 / 自动定位 / 立即刷新，天气入口不再只藏在设置里。 */
    private void showWeatherSheet() {
        String city = Prefs.weatherCity(this);
        String now = home == null ? "" : home.weatherSummary();
        List<Ui.SheetItem> items = new ArrayList<>();
        items.add(new Ui.SheetItem(T.t(this, "设置城市"), "edit",
                () -> Ui.prompt(this, T.t(this, "天气城市"), city, T.t(this, "例如：保山"),
                        v -> {
                            Prefs.setWeatherCity(this, v == null ? "" : v.trim());
                            Prefs.setBool(this, "weather_on", true);
                            if (home != null) home.refreshWeather(true);
                        })));
        items.add(new Ui.SheetItem(T.t(this, "自动定位"), "globe", () -> {
            Prefs.setWeatherCity(this, "");
            Prefs.setBool(this, "weather_on", true);
            if (home != null) home.refreshWeather(true);
        }));
        items.add(new Ui.SheetItem(T.t(this, "立即刷新"), "refresh",
                () -> {
                    if (home != null) home.refreshWeather(true);
                }));
        Ui.sheet(this, T.t(this, "首页天气"),
                T.t(this, "当前：") + (TextUtils.isEmpty(now) ? T.t(this, "未获取") : now), items);
    }

    private boolean isDesktopUa() {
        return "desktop".equals(Prefs.uaMode(this));
    }

    /** 页内直接切换手机 / 电脑 UA，当前标签立即按新模式重载。 */
    private void toggleUaMode() {
        boolean toDesktop = !isDesktopUa();
        Prefs.setUaMode(this, toDesktop ? "desktop" : "mobile");
        Tabs.Tab t = Tabs.cur();
        if (t != null && t.session != null) {
            GeckoSessionSettings s = t.session.getSettings();
            if (!TextUtils.isEmpty(s.getUserAgentOverride())) s.setUserAgentOverride(null);
            s.setUserAgentMode(toDesktop
                    ? GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
                    : GeckoSessionSettings.USER_AGENT_MODE_MOBILE);
            s.setViewportMode(toDesktop
                    ? GeckoSessionSettings.VIEWPORT_MODE_DESKTOP
                    : GeckoSessionSettings.VIEWPORT_MODE_MOBILE);
            t.session.reload();
        }
        toast(T.t(this, toDesktop ? "已切换到电脑模式" : "已切换到手机模式"));
    }

    /** 一键回到页面顶部：向 GeckoView 派发几次下滑手势，等价于用户自己快速上滑到顶。 */
    private void scrollToTop() {
        if (isHomeVisible() || gv == null || gv.getSession() == null) return;
        final int w = gv.getWidth();
        final int h = gv.getHeight();
        if (w <= 0 || h <= 0) return;
        for (int pass = 0; pass < 3; pass++) {
            final int p = pass;
            gv.postDelayed(() -> {
                long down = SystemClock.uptimeMillis();
                float x = w / 2f;
                float y0 = h * 0.18f;
                float y1 = h * 0.88f;
                MotionEvent d = MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, x, y0, 0);
                gv.dispatchTouchEvent(d);
                d.recycle();
                int steps = 14;
                for (int i = 1; i <= steps; i++) {
                    long at = down + i * 11L;
                    MotionEvent m = MotionEvent.obtain(down, at, MotionEvent.ACTION_MOVE,
                            x, y0 + (y1 - y0) * i / steps, 0);
                    gv.dispatchTouchEvent(m);
                    m.recycle();
                }
                long up = down + 180;
                MotionEvent u = MotionEvent.obtain(down, up, MotionEvent.ACTION_UP, x, y1, 0);
                gv.dispatchTouchEvent(u);
                u.recycle();
            }, p * 260L);
        }
        toast(T.t(this, "正在回到顶部"));
    }

    private void openLists(int mode) {
        startActivity(new Intent(this, ListsActivity.class).putExtra("mode", mode));
    }

    private void showBlockStats() {
        Ui.alert(this, T.t(this, "广告与追踪拦截"),
                T.t(this, "本页已拦截 ") + blockCount + T.t(this, " 项") + "\n"
                        + T.t(this, "累计拦截 ") + blockTotal + T.t(this, " 项") + "\n\n"
                        + T.t(this, "由内核追踪保护与自建拦截清单共同生效。"),
                T.t(this, "清零"), () -> {
                    blockTotal = 0;
                    blockCount = 0;
                    Prefs.setInt(this, "block_total", 0);
                    updateShield();
                }, T.t(this, "关闭"));
    }

    private void updateShield() {
        if (Prefs.adblock(this)) {
            shieldBtn.setVisibility(View.VISIBLE);
            Ui.updateBadge(shieldBtn, blockCount > 0 ? String.valueOf(blockCount) : null, this);
        } else {
            shieldBtn.setVisibility(View.GONE);
        }
    }

    private void showWebNotifications() {
        List<WebNotify.Item> list;
        synchronized (WebNotify.RECENT) {
            list = new ArrayList<>(WebNotify.RECENT);
        }
        if (list.isEmpty()) {
            toast(T.t(this, "还没有收到网页通知"));
            return;
        }
        final List<WebNotify.Item> data = list;
        String[] labels = new String[data.size()];
        java.text.SimpleDateFormat fmt = new java.text.SimpleDateFormat("HH:mm", Locale.getDefault());
        for (int i = 0; i < data.size(); i++) {
            WebNotify.Item it = data.get(i);
            String when = fmt.format(new java.util.Date(it.ts));
            labels[i] = (TextUtils.isEmpty(it.title) ? it.source : it.title) + " · " + when;
        }
        Ui.choice(this, T.t(this, "最近网页通知"), labels, -1, idx -> {
            WebNotify.Item it = data.get(idx);
            if (Hosts.looksLikeUrl(it.source)) loadUrl(it.source, true);
        });
    }

    private void sharePage() {
        String url = currentUrl();
        if (TextUtils.isEmpty(url)) {
            toast(T.t(this, "当前没有可分享的网页"));
            return;
        }
        Tabs.Tab t = Tabs.cur();
        shareText(t == null || TextUtils.isEmpty(t.title) ? url : t.title + "\n" + url, null);
    }

    private void shareText(String text, String url) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            String body = text == null ? "" : text;
            if (!TextUtils.isEmpty(url) && !body.contains(url)) body = body + "\n" + url;
            i.putExtra(Intent.EXTRA_TEXT, body);
            startActivity(Intent.createChooser(i, T.t(this, "分享")));
        } catch (Throwable t) {
            toast(T.t(this, "分享失败"));
        }
    }

    private void copy(String text) {
        if (TextUtils.isEmpty(text)) return;
        ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("星宇浏览器", text));
            toast(T.t(this, "已复制"));
        }
    }

    private void openInNewTab(String url) {
        Tabs.add(this, url, false);
        Tabs.current = Tabs.list.size() - 1;
        selectTab(Tabs.current);
    }

    private void openInBackground(String url) {
        Tabs.add(this, url, false);
        updateTabsBadge();
        toast(T.t(this, "已在后台打开"));
    }

    private void openViewer(String url, String mime) {
        Intent i = new Intent(this, ViewerActivity.class);
        i.putExtra(ViewerActivity.EXTRA_URL, url);
        i.putExtra(ViewerActivity.EXTRA_MIME, mime);
        i.putExtra("referer", currentUrl());
        i.addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(i);
        } catch (Throwable t) {
            toast(T.t(this, "无法打开预览"));
        }
    }

    private void savePdf() {
        final Tabs.Tab t = Tabs.cur();
        if (t == null || t.session == null) {
            toast(T.t(this, "当前没有可保存的网页"));
            return;
        }
        final String name = Hosts.safeName(TextUtils.isEmpty(t.title) ? "页面" : t.title) + ".pdf";
        toast(T.t(this, "正在生成 PDF…"));
        t.session.saveAsPdf().accept(in -> {
            if (in == null) {
                runOnUiThread(() -> toast(T.t(BrowserActivity.this, "保存失败")));
                return;
            }
            App.io.execute(() -> {
                try {
                    File f = Files.uniqueFile(Files.downloadsDir(BrowserActivity.this), name);
                    OutputStream os = new FileOutputStream(f);
                    byte[] buf = new byte[8192];
                    int r;
                    while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
                    os.close();
                    in.close();
                    runOnUiThread(() -> {
                        Notify.downloadDone(BrowserActivity.this, 2, name, f.getAbsolutePath(),
                                "application/pdf", null);
                        Ui.alert(BrowserActivity.this, T.t(BrowserActivity.this, "PDF 已保存"),
                                T.t(BrowserActivity.this, "已保存到下载目录：") + "\n" + f.getAbsolutePath(),
                                T.t(BrowserActivity.this, "打开查看"), () -> {
                                    try {
                                        Intent open = Files.openIntent(BrowserActivity.this,
                                                f.getAbsolutePath(), "application/pdf");
                                        if (open != null) startActivity(open);
                                        else toast(T.t(BrowserActivity.this, "没有可打开 PDF 的应用"));
                                    } catch (Throwable e) {
                                        toast(T.t(BrowserActivity.this, "没有可打开 PDF 的应用"));
                                    }
                                }, T.t(BrowserActivity.this, "关闭"));
                    });
                } catch (Throwable e) {
                    runOnUiThread(() -> toast(T.t(BrowserActivity.this, "保存失败：") + e));
                }
            });
        });
    }

    private void viewSource() {
        final String url = currentUrl();
        if (TextUtils.isEmpty(url)) return;
        toast(T.t(this, "正在抓取源码"));
        App.io.execute(() -> {
            String src;
            try {
                src = Net.get(BrowserActivity.this, url);
            } catch (Throwable t) {
                src = "// " + t;
            }
            final String text = src;
            runOnUiThread(() -> showSource(text));
        });
    }

    private void showSource(String src) {
        Dialog d = new Dialog(this);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.round(Ui.card(this), Ui.dp(this, 20)));
        box.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 10));
        box.addView(Ui.text(this, T.t(this, "页面源码"), 15, Ui.text(this), true));
        ScrollView sv = new ScrollView(this);
        TextView code = Ui.text(this, truncate(src, 20000), 10, Ui.sub(this), false);
        code.setTypeface(Typeface.MONOSPACE);
        code.setTextIsSelectable(true);
        // 手机屏窄：源码按屏幕宽度自动换行，不再横向拖来拖去
        code.setHorizontallyScrolling(false);
        code.setSingleLine(false);
        code.setBreakStrategy(android.text.Layout.BREAK_STRATEGY_SIMPLE);
        code.setHyphenationFrequency(android.text.Layout.HYPHENATION_FREQUENCY_NONE);
        code.setPadding(Ui.dp(this, 2), Ui.dp(this, 6), Ui.dp(this, 2), Ui.dp(this, 6));
        sv.addView(code, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        box.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));
        LinearLayout btns = new LinearLayout(this);
        btns.setGravity(Gravity.END);
        btns.addView(Ui.textButton(this, T.t(this, "复制"), false, v -> copy(src)));
        btns.addView(Ui.hgap(this, 8));
        btns.addView(Ui.textButton(this, T.t(this, "关闭"), true, v -> d.dismiss()));
        box.addView(btns);
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
            w.setDimAmount(0.4f);
            w.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        }
        d.show();
    }

    private void toggleRead() {
        if (speaking) {
            stopReading();
            return;
        }
        final String url = currentUrl();
        if (TextUtils.isEmpty(url)) {
            toast(T.t(this, "当前没有可朗读的网页"));
            return;
        }
        toast(T.t(this, "正在提取正文"));
        App.io.execute(() -> {
            String text;
            try {
                text = Net.textOfHtml(Net.get(BrowserActivity.this, url));
            } catch (Throwable t) {
                text = "";
            }
            final String body = text;
            runOnUiThread(() -> {
                if (TextUtils.isEmpty(body)) {
                    toast(T.t(BrowserActivity.this, "没有找到可朗读的文字"));
                    return;
                }
                AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
                int vol = am == null ? 1 : am.getStreamVolume(AudioManager.STREAM_MUSIC);
                if (vol <= 0) {
                    Ui.alert(this, T.t(this, "媒体音量是静音/0"),
                            T.t(this, "现在开始朗读不会有声音，可能之后突然出声。建议先调高媒体音量。"),
                            T.t(this, "仍然朗读"), () -> startReading(body),
                            T.t(this, "取消"));
                } else {
                    startReading(body);
                }
            });
        });
    }

    private void startReading(String body) {
        speaking = true;
        if (readBar != null) {
            readLabel.setText(T.t(this, "正在朗读页面…"));
            readBar.setVisibility(View.VISIBLE);
        }
        tts.speak(truncate(body, 12000));
        toast(T.t(this, "开始朗读，可用音量键调节"));
    }

    private void stopReading() {
        tts.stop();
        speaking = false;
        hideReadBar();
        toast(T.t(this, "已停止朗读"));
    }

    private void hideReadBar() {
        if (readBar != null) readBar.setVisibility(View.GONE);
    }

    private void showFind(boolean on) {
        findBar.setVisibility(on ? View.VISIBLE : View.GONE);
        if (on) {
            findInput.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(findInput, InputMethodManager.SHOW_IMPLICIT);
        } else {
            findInput.setText("");
            findCount.setText("");
            Tabs.Tab t = Tabs.cur();
            if (t != null && t.session != null) t.session.getFinder().clear();
            hideKeyboard();
        }
    }

    private void doFind(boolean forward) {
        Tabs.Tab t = Tabs.cur();
        if (t == null || t.session == null) return;
        String q = findInput.getText().toString();
        if (TextUtils.isEmpty(q)) return;
        int flags = forward ? GeckoSession.FINDER_FIND_FORWARD : GeckoSession.FINDER_FIND_BACKWARDS;
        t.session.getFinder().find(q, flags).accept(r -> {
            if (r == null) return;
            findCount.setText(r.found ? r.current + "/" + r.total
                    : T.t(BrowserActivity.this, "无结果"));
        });
    }

    // ------------------------------------------------------------------ 错误 / 提示

    private void showError(String title, String msg) {
        errTitle.setText(title);
        errMsg.setText(msg);
        errWrap.setVisibility(View.VISIBLE);
        prog.reset();
    }

    private void maybeWarnMobile() {
        if (Prefs.mobileWarned(this)) return;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            Network n = cm == null ? null : cm.getActiveNetwork();
            NetworkCapabilities caps = n == null ? null : cm.getNetworkCapabilities(n);
            boolean mobile = caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
            if (!mobile) return;
            Prefs.setBool(this, "mobile_warned", true);
            Ui.alert(this, T.t(this, "正在使用移动数据"),
                    T.t(this, "浏览网页会消耗流量，建议连接 Wi-Fi。"),
                    T.t(this, "知道了"), null, null);
        } catch (Throwable ignore) {
        }
    }

    // ------------------------------------------------------------------ 生命周期

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (intent == null) return;
        String action = intent.getAction();
        if (Intent.ACTION_VIEW.equals(action) && intent.getData() != null) {
            String url = intent.getData().toString();
            if (!TextUtils.isEmpty(url)) loadUrl(url, true);
        } else if (Intent.ACTION_SEND.equals(action)) {
            String text = intent.getStringExtra(Intent.EXTRA_TEXT);
            if (!TextUtils.isEmpty(text)) {
                String url = Hosts.normalizeInput(text);
                if (url != null) loadUrl(url, true);
                else commitInput(text);
            }
        }
        intent.setAction(null);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FILE && pendingFile != null) {
            PendingFile pf = pendingFile;
            pendingFile = null;
            if (resultCode == Activity.RESULT_OK && data != null && data.getData() != null) {
                pf.result.complete(pf.prompt.confirm(this, data.getData()));
            } else {
                pf.result.complete(pf.prompt.dismiss());
            }
        } else if (requestCode == REQ_AVATAR) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) return;
            copyAvatar(data.getData());
        }
    }

    private void copyAvatar(Uri uri) {
        App.io.execute(() -> {
            try {
                File out = new File(getFilesDir(), "avatar.img");
                InputStream in = getContentResolver().openInputStream(uri);
                OutputStream os = new FileOutputStream(out);
                byte[] buf = new byte[8192];
                int r;
                while ((r = in.read(buf)) > 0) os.write(buf, 0, r);
                os.close();
                in.close();
                String path = out.getAbsolutePath();
                runOnUiThread(() -> {
                    Prefs.setAvatarPath(this, path);
                    if (home != null) home.refreshProfile();
                    toast(T.t(this, "头像已更新"));
                });
            } catch (Throwable t) {
                runOnUiThread(() -> toast(T.t(this, "头像保存失败")));
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_PERM) {
            boolean all = grantResults.length > 0;
            for (int g : grantResults) if (g != PackageManager.PERMISSION_GRANTED) all = false;
            if (pendingAndroid != null) {
                if (all) pendingAndroid.callback.grant();
                else pendingAndroid.callback.reject();
                pendingAndroid = null;
            }
            if (pendingMedia != null) {
                if (all) {
                    try {
                        pendingMedia.callback.grant(pendingMedia.video, pendingMedia.audio);
                    } catch (Throwable t) {
                        pendingMedia.callback.reject();
                    }
                } else {
                    pendingMedia.callback.reject();
                }
                pendingMedia = null;
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (editing) {
            closePanels();
            return;
        }
        if (suggestPanel.getVisibility() == View.VISIBLE) {
            hideSuggestions();
            return;
        }
        if (findBar.getVisibility() == View.VISIBLE) {
            showFind(false);
            return;
        }
        if (fullscreen) {
            Tabs.Tab t = Tabs.cur();
            if (t != null && t.session != null) t.session.exitFullScreen();
            setFullscreen(false);
            return;
        }
        if (splitOn) {
            disableSplit();
            return;
        }
        if (isHomeVisible()) {
            exitApp();
            return;
        }
        if (canBack) {
            goBack();
            return;
        }
        // 已是当前标签的第一页：先回首页，再按一次才退出
        homeShow();
    }

    private boolean isHomeVisible() {
        return homeWrap != null && homeWrap.getVisibility() == View.VISIBLE;
    }

    private void exitApp() {
        if ("ask".equals(Prefs.exitMode(this))) {
            Ui.confirm(this, T.t(this, "退出浏览器？"), T.t(this, "已回到首页，再次返回将关闭应用。"),
                    this::finish);
        } else {
            finish();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        Tabs.save(this);
        Prefs.setInt(this, "block_total", blockTotal);
    }

    @Override
    protected void onStop() {
        super.onStop();
        Tabs.save(this);
    }

    @Override
    protected void onResume() {
        // 主题 / 语言 / 字体 / 字号改完立即重建界面，保留内核会话与标签，不用杀进程
        if (seenUiEpoch != Prefs.uiEpoch(this)) {
            seenUiEpoch = Prefs.uiEpoch(this);
            recreate();
            return;
        }
        super.onResume();
        applyAddrPosition();
        if (home != null) {
            home.refreshProfile();
            home.refreshWeather(false);
        }
        if (!Tabs.list.isEmpty() && shownTab != Tabs.current) {
            selectTab(Tabs.current);
        }
        updateTabsBadge();
        updateShield();
    }

    @Override
    protected void onDestroy() {
        Tabs.save(this);
        if (isFinishing() && Prefs.clearHistoryOnExit(this)) {
            Db.get(this).clearHistory();
        }
        if (tts != null) tts.release();
        if (isFinishing()) {
            Tabs.closeAll();
        } else {
            // 主题重建 / 系统回收时保留会话，重建后重新挂到新的 GeckoView 上
            try {
                if (gv != null) gv.releaseSession();
                if (gv2 != null) gv2.releaseSession();
            } catch (Throwable ignore) {
            }
        }
        super.onDestroy();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "…";
    }

    // ------------------------------------------------------------------ 内部类

    private static final class PendingFile {
        final GeckoSession.PromptDelegate.FilePrompt prompt;
        final GeckoResult<GeckoSession.PromptDelegate.PromptResponse> result;

        PendingFile(GeckoSession.PromptDelegate.FilePrompt p,
                    GeckoResult<GeckoSession.PromptDelegate.PromptResponse> r) {
            prompt = p;
            result = r;
        }
    }

    private static final class PendingPermissions {
        final GeckoSession.PermissionDelegate.Callback callback;
        final String[] perms;

        PendingPermissions(GeckoSession.PermissionDelegate.Callback c, String[] p) {
            callback = c;
            perms = p;
        }
    }

    private static final class PendingMedia {
        final GeckoSession.PermissionDelegate.MediaCallback callback;
        final GeckoSession.PermissionDelegate.MediaSource video;
        final GeckoSession.PermissionDelegate.MediaSource audio;
        final String[] perms;

        PendingMedia(GeckoSession.PermissionDelegate.MediaCallback c,
                     GeckoSession.PermissionDelegate.MediaSource v,
                     GeckoSession.PermissionDelegate.MediaSource a, String[] p) {
            callback = c;
            video = v;
            audio = a;
            perms = p;
        }
    }

    /** 下拉刷新容器：页面在顶部时下拉触发重载，不影响页面正常滚动。 */
    private class PullFrame extends FrameLayout {
        private boolean tracking;
        private boolean dragging;
        private boolean swipeCandidate;
        private float startX;
        private float startY;
        private float pull;
        private final FrameLayout hint;
        private final int trigger;

        PullFrame(Context c) {
            super(c);
            trigger = Ui.dp(c, 64);
            hint = new FrameLayout(c);
            int s = Ui.dp(c, 30);
            hint.addView(new IconView(c, "arrow.down", 14, Ui.sub(c)),
                    new FrameLayout.LayoutParams(-2, -2, Gravity.CENTER));
            hint.setBackground(Ui.round(Ui.pill(c), s / 2f));
            hint.setAlpha(0f);
            hint.setTranslationY(-s);
            addView(hint, new FrameLayout.LayoutParams(s, s, Gravity.TOP | Gravity.CENTER_HORIZONTAL));
        }

        private boolean canPull() {
            return Prefs.pullRefresh(getContext()) && pageScrollY <= 0
                    && homeWrap.getVisibility() != View.VISIBLE;
        }

        @Override
        public boolean onInterceptTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    tracking = canPull();
                    swipeCandidate = Prefs.swipeTabs(getContext()) && Tabs.list.size() > 1;
                    startX = ev.getX();
                    startY = ev.getY();
                    dragging = false;
                    return false;
                case MotionEvent.ACTION_MOVE:
                    if (swipeCandidate && !dragging) {
                        float dx = ev.getX() - startX;
                        float dy = ev.getY() - startY;
                        if (Math.abs(dx) > Ui.dp(getContext(), 64)
                                && Math.abs(dx) > Math.abs(dy) * 1.6f) {
                            swipeCandidate = false;
                            switchTabBy(dx < 0 ? 1 : -1);
                            return true;
                        }
                    }
                    if (tracking && !dragging && ev.getY() - startY > Ui.dp(getContext(), 14)) {
                        dragging = true;
                        swipeCandidate = false;
                        return true;
                    }
                    return false;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    tracking = false;
                    swipeCandidate = false;
                    return false;
                default:
                    return false;
            }
        }

        @Override
        public boolean onTouchEvent(MotionEvent ev) {
            switch (ev.getActionMasked()) {
                case MotionEvent.ACTION_MOVE:
                    pull = Math.max(0, ev.getY() - startY);
                    float show = Math.min(1f, pull / trigger);
                    hint.setAlpha(show);
                    hint.setTranslationY(-hint.getHeight() + pull * 0.5f);
                    hint.setRotation(pull > trigger ? 180f : pull * 2f);
                    return true;
                case MotionEvent.ACTION_UP:
                    hint.animate().alpha(0f).translationY(-hint.getHeight())
                            .rotation(0f).setDuration(160).start();
                    if (pull > trigger) {
                        Tabs.Tab t = Tabs.cur();
                        if (t != null && t.session != null) t.session.reload();
                    }
                    pull = 0;
                    dragging = false;
                    tracking = false;
                    swipeCandidate = false;
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    hint.animate().alpha(0f).translationY(-hint.getHeight()).setDuration(160).start();
                    pull = 0;
                    dragging = false;
                    tracking = false;
                    return true;
                default:
                    return true;
            }
        }
    }

    /** 朗读：延迟初始化 TTS 引擎，避免空转。 */
    private static final class TextToSpeechHolder {
        private android.speech.tts.TextToSpeech engine;
        private boolean ready;
        private String pending;
        private final Context ctx;
        private final Context ui;
        private final Runnable onDone;

        TextToSpeechHolder(Context c, Runnable done) {
            ui = c;
            ctx = c.getApplicationContext();
            onDone = done;
        }

        void speak(String text) {
            pending = text;
            if (ready && engine != null) {
                startSpeak();
                return;
            }
            if (engine == null) {
                final android.speech.tts.TextToSpeech[] ref = new android.speech.tts.TextToSpeech[1];
                ref[0] = new android.speech.tts.TextToSpeech(ctx, status -> {
                    engine = ref[0];
                    ready = status == android.speech.tts.TextToSpeech.SUCCESS && engine != null;
                    if (ready) {
                        int r = engine.setLanguage(Locale.CHINA);
                        if (r == android.speech.tts.TextToSpeech.LANG_MISSING_DATA
                                || r == android.speech.tts.TextToSpeech.LANG_NOT_SUPPORTED) {
                            engine.setLanguage(Locale.getDefault());
                        }
                        engine.setOnUtteranceProgressListener(
                                new android.speech.tts.UtteranceProgressListener() {
                                    @Override
                                    public void onStart(String utteranceId) {
                                    }

                                    @Override
                                    public void onDone(String utteranceId) {
                                        if (onDone != null) onDone.run();
                                    }

                                    @Override
                                    public void onError(String utteranceId) {
                                        if (onDone != null) onDone.run();
                                    }
                                });
                        startSpeak();
                    } else {
                        if (onDone != null) onDone.run();
                        Ui.toast(ui, T.t(ui, "系统缺少语音引擎"));
                    }
                });
                engine = ref[0];
            } else {
                startSpeak();
            }
        }

        private void startSpeak() {
            if (engine == null || TextUtils.isEmpty(pending)) return;
            try {
                engine.speak(pending, android.speech.tts.TextToSpeech.QUEUE_FLUSH, null, "xy");
            } catch (Throwable ignore) {
            }
        }

        void stop() {
            if (engine != null) engine.stop();
        }

        void release() {
            if (engine != null) {
                engine.stop();
                engine.shutdown();
                engine = null;
            }
            ready = false;
        }
    }

}
