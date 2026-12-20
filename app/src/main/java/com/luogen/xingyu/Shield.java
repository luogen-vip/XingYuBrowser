package com.luogen.xingyu;

import android.text.TextUtils;

import java.util.Locale;

/**
 * 风险网址判定：黑名单 + 钓鱼常用域名后缀/品牌词组合 + 裸 IP 承载登录页。
 * 命中时返回给用户看的理由，未命中返回 null。
 */
public final class Shield {

    private static final String[] BLACKLIST = {
            "phishing.testing.google.test",
            "malware.testing.google.test",
            "unwanted.testing.google.test",
            "phishing.example.com"
    };

    private static final String[] BRANDS = {
            "icbc", "abchina", "ccb", "bankofchina", "cmbchina", "alipay", "taobao",
            "tmall", "jd", "pinduoduo", "wechat", "weixin", "tencent", "qq",
            "apple", "icloud", "microsoft", "paypal", "binance", "okx", "huobi",
            "gov", "chinatax", "12306", "sina", "weibo", "douyin"
    };

    private static final String[] BAD_TLDS = {
            ".top", ".xyz", ".cc", ".icu", ".buzz", ".loan", ".cyou", ".shop",
            ".work", ".fit", ".monster", ".click"
    };

    private Shield() {
    }

    public static String check(String url) {
        if (TextUtils.isEmpty(url)) return null;
        String lower = url.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) return null;
        String host = Hosts.hostOf(lower);
        if (TextUtils.isEmpty(host)) return null;

        for (String bad : BLACKLIST) {
            if (host.equals(bad) || host.endsWith("." + bad)) {
                return "该域名在恶意网址清单中，可能用于钓鱼或传播恶意程序。";
            }
        }

        boolean brand = false;
        String brandName = null;
        for (String b : BRANDS) {
            if (host.contains(b)) {
                brand = true;
                brandName = b;
                break;
            }
        }
        if (brand) {
            for (String tld : BAD_TLDS) {
                if (host.endsWith(tld)) {
                    return "域名后缀 " + tld + " 常被诈骗网站滥用，且网址中出现了“"
                            + brandName + "”等品牌词，请核对是否为官方站点。";
                }
            }
        }

        if (host.matches("\\d{1,3}(\\.\\d{1,3}){3}")
                && (lower.contains("login") || lower.contains("signin")
                || lower.contains("bank") || lower.contains("pay")
                || lower.contains("account"))) {
            return "该页面由 IP 地址直接提供登录或支付功能，正常机构很少这样做。";
        }
        return null;
    }
}
