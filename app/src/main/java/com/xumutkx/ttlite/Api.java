package com.xumutkx.ttlite;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import org.json.JSONArray;
import org.json.JSONObject;

/** Türk Telekom Online İşlemler (OIM giriş + MOIM veri) istemcisi. */
final class Api {
    // Üretim adresleri APK'daki test adresinden (testonlineislemler.../oim/) türetildi. Çalışmazsa sadece bunları değiştir.
    static final String OIM = "https://onlineislemler.turktelekom.com.tr/oim/";
    // MOIM adresi APK'da düz yazı yok; sırayla denenir, çalışan adres saklanır.
    static final String[] MOIMS = {
        "https://onlineislemler.turktelekom.com.tr/pars/moim/api/v1/mobil/",
        "https://onlineislemler.turktelekom.com.tr/moim/api/v1/mobil/",
        "https://onlineislemler.turktelekom.com.tr/oim/moim/api/v1/mobil/",
        "https://onlineislemler.turktelekom.com.tr/mobil/moim/api/v1/mobil/",
        "https://moim.turktelekom.com.tr/moim/api/v1/mobil/",
        "https://mobil.turktelekom.com.tr/moim/api/v1/mobil/",
    };

    static final class Err extends Exception {
        final int code;
        final boolean captcha;
        Err(String m, int code) {
            super(m);
            this.code = code;
            String l = m == null ? "" : m.toLowerCase();
            this.captcha = l.contains("captcha") || l.contains("güvenlik kodu") || l.contains("doğrulama kodu");
        }
    }

    private static final class Resp { int code; String text; }

    private final Store s;

    Api(Store s) {
        this.s = s;
        if (CookieHandler.getDefault() == null) CookieHandler.setDefault(new CookieManager());
    }

    // ---------- düşük seviye ----------
    private static Resp http(String method, String url, JSONObject body, String[] hdr) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(25000);
        c.setRequestMethod(method);
        c.setRequestProperty("Accept", "application/json");
        c.setRequestProperty("User-Agent", "TTMobil/Android");
        if (hdr != null) for (int i = 0; i + 1 < hdr.length; i += 2) c.setRequestProperty(hdr[i], hdr[i + 1]);
        if (!method.equals("GET")) {
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            c.setDoOutput(true);
            byte[] b = body == null ? new byte[0] : body.toString().getBytes("UTF-8");
            OutputStream o = c.getOutputStream();
            o.write(b);
            o.close();
        }
        Resp r = new Resp();
        r.code = c.getResponseCode();
        InputStream in = r.code >= 400 ? c.getErrorStream() : c.getInputStream();
        ByteArrayOutputStream bo = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            in.close();
        }
        r.text = bo.toString("UTF-8");
        c.disconnect();
        return r;
    }

    private static JSONObject obj(String t) {
        try { return new JSONObject(t); } catch (Exception e) { return new JSONObject(); }
    }

    private static String snip(String s) {
        s = s == null ? "" : s.replaceAll("\\s+", " ").trim();
        return s.length() > 160 ? s.substring(0, 160) : s;
    }

    private static String enc(String v) throws Exception { return URLEncoder.encode(v == null ? "" : v, "UTF-8"); }

    // ---------- OIM (giriş) ----------
    private JSONObject oim(String method, String path, JSONObject body, String[] hdr) throws Exception {
        Resp r = http(method, OIM + path, body, hdr);
        JSONObject j = obj(r.text);
        if (r.code < 200 || r.code >= 300) {
            String m = j.optString("message", "");
            throw new Err((m.isEmpty() ? "Sunucu hatası" : m) + "\nHTTP " + r.code + " " + method + " " + path.replaceAll("\\?.*", "") + "\n" + snip(r.text), r.code);
        }
        JSONObject p = j.optJSONObject("payload");
        return p != null ? p : new JSONObject();
    }

    void sendOtp(String msisdn, String capCtx, String capVal) throws Exception {
        JSONObject b = new JSONObject();
        b.put("msisdn", msisdn);
        b.put("deviceId", s.deviceId());
        if (!capCtx.isEmpty()) { b.put("captchaContext", capCtx); b.put("captchaValue", capVal); }
        oim("POST", "customer/msisdn/otp", b, null);
    }

    void login(String msisdn, String otp, String capCtx, String capVal) throws Exception {
        JSONObject b = new JSONObject();
        b.put("msisdn", msisdn);
        b.put("otp", otp);
        b.put("deviceId", s.deviceId());
        b.put("rememberMe", true);
        String q = "?captchaValue=" + enc(capVal) + "&captchaContext=" + enc(capCtx);
        String[] paths = {"sso/msisdn-login", "sso/login/msisdn", "sso/msisdn/login", "customer/msisdn/login", "sso/login", "v2/sso/msisdn-login", "api/sso/msisdn-login"};
        JSONObject p = null;
        StringBuilder tried = new StringBuilder();
        for (String pa : paths) {
            try { p = oim("POST", pa + q, b, null); break; }
            catch (Err e) {
                if (e.code != 404 && e.code != 405) throw e;
                tried.append("\n- ").append(pa).append(" (").append(e.code).append(")");
            }
        }
        if (p == null) throw new Err("Giriş adresi bulunamadı (OIM)" + tried, 404);
        JSONObject t = p.optJSONObject("tokenData");
        if (t == null) t = p;
        if (t == null || t.optString("accessToken").isEmpty()) throw new Err("Giriş başarısız", 0);
        s.put("at", t.optString("accessToken"));
        s.put("rt", t.optString("refreshToken"));
        s.put("msisdn", msisdn);
    }

    /** {captchaContext, base64 görsel} */
    String[] captcha() throws Exception {
        JSONObject p = oim("GET", "captcha/generate", null, null);
        return new String[]{p.optString("captchaContext"), p.optString("encodedCaptcha")};
    }

    boolean refresh() {
        try {
            String rt = s.get("rt");
            if (rt.isEmpty()) return false;
            JSONObject p = oim("POST", "generateAccessToken", null, new String[]{"refreshToken", rt});
            String at = p.optString("accessToken");
            if (at.isEmpty()) return false;
            s.put("at", at);
            return true;
        } catch (Exception e) { return false; }
    }

    // ---------- MOIM (veri) ----------
    private Resp moimCall(String method, String path, JSONObject body) throws Exception {
        String cached = s.get("mb");
        java.util.List<String> bases = new java.util.ArrayList<>();
        if (!cached.isEmpty()) bases.add(cached);
        for (String b : MOIMS) if (!b.equals(cached)) bases.add(b);
        StringBuilder tried = new StringBuilder();
        Resp last = null;
        for (String b : bases) {
            Resp r;
            try { r = http(method, b + path, body, new String[]{"Authorization", "Bearer " + s.get("at")}); }
            catch (java.net.UnknownHostException e) { tried.append("\n- ").append(b).append(" (host yok)"); continue; }
            last = r;
            if (r.code == 404 || r.code == 405) { tried.append("\n- ").append(b).append(" (").append(r.code).append(")"); continue; }
            s.put("mb", b);
            return r;
        }
        throw new Err("Veri adresi bulunamadı: " + path + tried + (last == null ? "" : "\n" + snip(last.text)), 404);
    }

    private JSONObject moim(String method, String path, JSONObject body) throws Exception {
        for (int attempt = 0; ; attempt++) {
            Resp r = moimCall(method, path, body);
            if ((r.code == 401 || r.code == 403) && attempt == 0 && refresh()) continue;
            if (r.code == 401 || r.code == 403) throw new Err("Oturum süresi doldu\nHTTP " + r.code + " " + path + "\n" + snip(r.text), 401);
            JSONObject j = obj(r.text);
            if (r.code < 200 || r.code >= 300) throw new Err("Sunucu hatası\nHTTP " + r.code + " " + path + "\n" + snip(r.text), r.code);
            JSONObject res = j.optJSONObject("result");
            JSONObject bd = j.optJSONObject("body");
            if (res != null && !"SUCCESS".equals(res.optString("status", "SUCCESS"))) {
                String m = "";
                if (bd != null) {
                    JSONObject ex = bd.optJSONObject("external");
                    if (ex != null) m = ex.optString("errorMessage", "");
                    if (m.isEmpty()) { JSONObject in = bd.optJSONObject("internal"); if (in != null) m = in.optString("errorMessage", ""); }
                    if (m.isEmpty()) { JSONArray ms = bd.optJSONArray("messages"); if (ms != null && ms.length() > 0) m = ms.optString(0); }
                }
                throw new Err((m.isEmpty() ? "İstek reddedildi" : m) + "\n" + path, 200);
            }
            JSONObject d = bd == null ? null : bd.optJSONObject("data");
            return d != null ? d : new JSONObject();
        }
    }

    /** Fatura + kullanım. _t = post|pre */
    JSONObject usage() throws Exception {
        try {
            JSONObject d = moim("GET", "dashboard/getpostpaid", null);
            if (d.has("data") || d.has("amount")) { d.put("_t", "post"); return d; }
        } catch (Err e) { if (e.code == 401) throw e; }
        JSONObject d = moim("GET", "dashboard/getprepaid", null);
        d.put("_t", "pre");
        try { d.put("_bal", moim("GET", "users/balanceUsage", null).optString("moneyCredit", "")); } catch (Err e) { if (e.code == 401) throw e; }
        return d;
    }

    JSONObject campaigns() throws Exception { return moim("GET", "cbox/getCampaigns", null); }

    boolean activate(JSONObject c, boolean second) throws Exception {
        JSONObject b = new JSONObject();
        b.put("campaignDetailId", c.optString("campaignDetailId"));
        b.put("offerCode", c.optString("offerCode"));
        b.put("priority", c.optInt("priority"));
        b.put("transactionId", c.optString("transactionId"));
        b.put("afterOvit", "");
        JSONObject d = moim("POST", second ? "cbox/sendSecondFeaturedCampaignActivation" : "cbox/sendFeaturedCampaignActivation", b);
        return d.optBoolean("result", false);
    }
}
