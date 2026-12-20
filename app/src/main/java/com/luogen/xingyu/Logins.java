package com.luogen.xingyu;

import android.text.TextUtils;

import org.mozilla.geckoview.Autocomplete;
import org.mozilla.geckoview.GeckoResult;
import org.mozilla.geckoview.GeckoRuntime;

import java.util.ArrayList;
import java.util.List;

/** 把内核的自动填充请求接到本地登录库上。密码在库里是 Keystore 加密存储。 */
public final class Logins implements Autocomplete.StorageDelegate {

    private Logins() {
    }

    public static void wire(GeckoRuntime runtime) {
        try {
            runtime.setAutocompleteStorageDelegate(new Logins());
        } catch (Throwable ignore) {
        }
    }

    @Override
    public GeckoResult<Autocomplete.LoginEntry[]> onLoginFetch(String domain) {
        GeckoResult<Autocomplete.LoginEntry[]> res = new GeckoResult<>();
        try {
            res.complete(entriesFor(domain));
        } catch (Throwable t) {
            res.completeExceptionally(t);
        }
        return res;
    }

    @Override
    public GeckoResult<Autocomplete.LoginEntry[]> onLoginFetch() {
        GeckoResult<Autocomplete.LoginEntry[]> res = new GeckoResult<>();
        try {
            List<Db.Login> all = Db.get(App.ctx).logins(null);
            List<Autocomplete.LoginEntry> out = new ArrayList<>();
            for (Db.Login l : all) out.add(entry(l));
            res.complete(out.toArray(new Autocomplete.LoginEntry[0]));
        } catch (Throwable t) {
            res.completeExceptionally(t);
        }
        return res;
    }

    @Override
    public void onLoginSave(Autocomplete.LoginEntry entry) {
        try {
            if (entry == null) return;
            Db.get(App.ctx).saveLogin(entry.origin, entry.username, entry.password, "");
            Ui.toast(App.ctx, "已保存登录信息");
            Notify.refreshLoginBadge();
        } catch (Throwable ignore) {
        }
    }

    @Override
    public void onLoginUsed(Autocomplete.LoginEntry entry, int field) {
        try {
            if (entry != null) Notify.refreshLoginBadge();
        } catch (Throwable ignore) {
        }
    }

    public static Autocomplete.LoginEntry[] entriesFor(String domain) {
        List<Autocomplete.LoginEntry> out = new ArrayList<>();
        try {
            String d = domain == null ? "" : domain.trim();
            String url = d.contains("://") ? d : "https://" + d;
            for (Db.Login l : Db.get(App.ctx).loginsForOrigin(url)) {
                if (TextUtils.isEmpty(l.username)) continue;
                out.add(entry(l));
            }
        } catch (Throwable ignore) {
        }
        return out.toArray(new Autocomplete.LoginEntry[0]);
    }

    private static Autocomplete.LoginEntry entry(Db.Login l) {
        return new Autocomplete.LoginEntry.Builder()
                .guid("xy" + l.id)
                .origin(l.origin)
                .formActionOrigin(l.origin)
                .username(l.username)
                .password(l.password)
                .build();
    }
}
