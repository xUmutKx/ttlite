package com.xumutkx.ttlite;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Tek kullanım satırı (internet / dakika / sms). */
final class Row {
    String key, name, left = "", total = "", used = "", pack = "", date = "";
    int pct = -1; // kullanılan %
    final List<Row> packs = new ArrayList<>(); // bu türdeki tek tek paketler

    /** Ham sayıyı birimiyle yazar: um 2=byte, 1=saniye, 3=sms. */
    static String unit(double v, String um) {
        if (Double.isNaN(v)) return "";
        if ("2".equals(um)) {
            if (v > 1e7) v = v / 1073741824d; else v = v / 1024d; // byte ya da MB
            return f(Math.round(v * 100) / 100d) + " GB";
        }
        if ("1".equals(um)) return f(Math.round(v)) + " DK"; // sunucu dakika veriyor (3000DK paket = 3000)
        if ("3".equals(um)) return f(v) + " SMS";
        return f(v);
    }

    private static String suffix(String t) { return t == null ? "" : t.replaceAll("[0-9.,\\s]", "").trim(); }

    static final String INF = "∞";
    /** false: sınırsız olmayan paketler önce (varsayılan); true: sunucunun sırası. Store açılınca ayarlanır. */
    static boolean serverOrder = false;
    boolean unl = false;

    private static boolean unlimited(String... t) {
        for (String x : t) {
            if (x == null) continue;
            String l = x.toLowerCase(new Locale("tr"));
            if (l.contains("sınırsız") || l.contains("sinirsiz") || l.contains("limitsiz") || l.contains("unlimited") || l.contains("∞")) return true;
        }
        return false;
    }

    /** Çok büyük kota (ör. 999999 GB / dk) da sınırsız sayılır. */
    private static boolean huge(double g, String um) {
        if (Double.isNaN(g)) return false;
        if ("2".equals(um)) return g >= 1e15 || (g < 1e7 && g >= 1e6); // ~1 PB byte ya da ~1 TB MB
        if ("1".equals(um)) return g >= 6e6; // 100.000 dk üstü
        if ("3".equals(um)) return g >= 1e5;
        return false;
    }

    private Row inf() {
        unl = true;
        left = INF;
        total = INF;
        pct = -1;
        return this;
    }

    /** Metni temel birime çevirir: veri GB, diğerleri olduğu gibi. [değer, birim] */
    static Object[] base(String t) {
        if (t == null) return null;
        String sx = suffix(t).toUpperCase(Locale.ROOT);
        String n = t.replaceAll("[^0-9,.]", "");
        // DK/SMS tam sayıdır: "2.887" binlik ayraçlı yazılmış olabilir
        if (!sx.endsWith("B") && n.matches("\\d{1,3}([.,]\\d{3})+")) n = n.replaceAll("[.,]", "");
        double v = num(n);
        if (Double.isNaN(v)) return null;
        if (sx.equals("MB")) { v /= 1024d; sx = "GB"; }
        else if (sx.equals("KB")) { v /= 1048576d; sx = "GB"; }
        else if (sx.equals("TB")) { v *= 1024d; sx = "GB"; }
        return new Object[]{v, sx};
    }

    /** Kullanılan + kalan tutarlıysa toplamı ve yüzdeyi onlardan kurar (toplam alanı yanlış/eksik gelebiliyor). */
    void reconcile() {
        if (unl) return;
        Object[] u = base(used), l = base(left), t = base(total);
        if (u == null || l == null || !u[1].equals(l[1])) return;
        double uv = (Double) u[0], lv = (Double) l[0], sum = uv + lv;
        if (sum <= 0) return;
        boolean bad = t == null || !t[1].equals(u[1]) || Math.abs((Double) t[0] - sum) > Math.max(0.02 * sum, 0.05);
        if (bad) total = f(Math.round(sum * 100) / 100d) + (((String) u[1]).isEmpty() ? "" : " " + u[1]);
        pct = (int) Math.round(uv * 100 / sum);
    }

    /** Faturalı: result[] içindeki tek paket. */
    static Row postPack(JSONObject o, String key, String um) {
        Row r = new Row();
        r.key = key;
        r.name = r.pack = first(o.optString("rpeDes"), o.optString("packageType"), "Paket");
        double g = dbl(o, "grantedUnits", "granted_units"), a = dbl(o, "appliedUnits", "applied_units");
        String gt = first(o.optString("granted_unitsText"), o.optString("grantedUnitsText"));
        String at = first(o.optString("applied_unitsText"), o.optString("appliedUnitsText"));
        r.total = first(gt, unit(g, um));
        r.used = first(at, unit(a, um));
        r.left = first(o.optString("remaingText"));
        if (!ok(r.left) && g > 0 && !Double.isNaN(a)) r.left = unit(Math.max(0, g - a), um);
        if (g > 0 && !Double.isNaN(a)) r.pct = (int) Math.round(a * 100 / g);
        r.date = date(o.optString("endDate"), true);
        if (r.pct > 100) r.pct = 100;
        if (unlimited(gt, r.name, o.optString("packageType"), o.optString("remaingText")) || huge(g, um)) r.inf();
        r.reconcile();
        return r;
    }

    /** Faturasız: packages[].packageList[] içindeki tek paket. */
    static Row prePack(JSONObject e, String name, String key) {
        Row r = new Row();
        r.key = key;
        r.name = r.pack = first(name, "Paket");
        String qt = first(e.optString("initialQuotaText")), ut = first(e.optString("totalUsageText"));
        r.total = first(qt, e.optString("initialQuota"));
        r.used = first(ut, e.optString("totalUsage"));
        double qn = num(e.optString("initialQuota")), un = num(e.optString("totalUsage"));
        if (qn > 0 && !Double.isNaN(un)) r.pct = (int) Math.round(un * 100 / qn);
        String sx = suffix(qt);
        if (ok(qt) && ok(ut) && sx.equals(suffix(ut))) {
            double l = num(qt) - num(ut);
            if (!Double.isNaN(l)) r.left = f(Math.round(Math.max(0, l) * 100) / 100d) + (sx.isEmpty() ? "" : " " + sx);
        }
        if (!ok(r.left) && e.has("remaining")) r.left = f(e.optDouble("remaining")) + (sx.isEmpty() ? "" : " " + sx);
        r.date = date(e.optString("expiryDate"), true);
        if (r.pct > 100) r.pct = 100;
        if (unlimited(qt, r.name, e.optString("unitType"), e.optString("usedBonusDesc"))) r.inf();
        r.reconcile();
        return r;
    }

    static int kind(String unitType) {
        String ut = unitType == null ? "" : unitType.toLowerCase(Locale.ROOT);
        if (ut.contains("sms") || ut.equals("3")) return 2;
        if (ut.contains("byte") || ut.contains("gb") || ut.contains("mb") || ut.contains("kb") || ut.contains("data") || ut.equals("2")) return 0;
        if (ut.contains("dk") || ut.contains("dak") || ut.contains("sec") || ut.contains("san") || ut.contains("min") || ut.equals("1")) return 1;
        return -1;
    }

    static double num(String s) {
        if (s == null) return Double.NaN;
        String t = s.replaceAll("[^0-9,.\\-]", "");
        if (t.contains(",") && t.contains(".")) t = t.replace(".", "").replace(',', '.');
        else t = t.replace(',', '.');
        try { return Double.parseDouble(t); } catch (Exception e) { return Double.NaN; }
    }

    static String f(double v) {
        if (Double.isNaN(v)) return "";
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v);
    }

    private static boolean ok(String a) { return a != null && !a.trim().isEmpty() && !a.equals("null"); }
    private static String first(String... a) { for (String x : a) if (ok(x)) return x; return ""; }
    private static double dbl(JSONObject u, String... k) {
        for (String x : k) { double v = u.optDouble(x, Double.NaN); if (!Double.isNaN(v)) return v; double n = num(u.optString(x, null)); if (!Double.isNaN(n)) return n; }
        return Double.NaN;
    }

    static final String[] MON = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"};

    /** Sunucudan gelen tarihi "10 Ocak 2027 00:00" biçimine çevirir; çözemezse olduğu gibi döner. */
    static String date(String raw, boolean time) {
        if (!ok(raw)) return "";
        String r = raw.trim();
        if (r.matches("\\d{12,13}")) return fmt(new Date(Long.parseLong(r)), time);
        String[] ps = {"yyyy-MM-dd'T'HH:mm:ss", "yyyy-MM-dd HH:mm:ss", "yyyy-MM-dd", "dd.MM.yyyy HH:mm:ss", "dd.MM.yyyy HH:mm", "dd.MM.yyyy", "dd/MM/yyyy HH:mm:ss", "dd/MM/yyyy", "yyyyMMddHHmmss", "yyyyMMdd"};
        for (String p : ps) {
            try {
                SimpleDateFormat f = new SimpleDateFormat(p, Locale.US);
                f.setLenient(false);
                java.text.ParsePosition pp = new java.text.ParsePosition(0);
                Date d = f.parse(r, pp);
                if (d != null && pp.getIndex() >= 8) return fmt(d, time && p.contains("HH"));
            } catch (Exception ignored) { }
        }
        return r;
    }

    private static String fmt(Date d, boolean time) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTime(d);
        String s = c.get(java.util.Calendar.DAY_OF_MONTH) + " " + MON[c.get(java.util.Calendar.MONTH)] + " " + c.get(java.util.Calendar.YEAR);
        return time ? s + String.format(Locale.US, " %02d:%02d", c.get(java.util.Calendar.HOUR_OF_DAY), c.get(java.util.Calendar.MINUTE)) : s;
    }

    static List<Row> parse(JSONObject d) {
        List<Row> out = new ArrayList<>();
        String[] keys = {"data", "dakika", "sms"};
        String[] names = {"İnternet", "Dakika", "SMS"};
        String[] um = {"2", "1", "3"};
        boolean post = "post".equals(d.optString("_t"));
        JSONArray res = d.optJSONArray("result");
        JSONArray pk = d.optJSONArray("packages");
        for (int i = 0; i < 3; i++) {
            JSONObject u = d.optJSONObject(keys[i]);
            if (u == null) u = new JSONObject();
            Row r = new Row();
            r.key = keys[i];
            r.name = names[i];
            if (post) {
                double g = dbl(u, "granted_units", "grantedUnits"), a = dbl(u, "applied_units", "appliedUnits"), m = dbl(u, "remaing", "remaining");
                r.left = first(u.optString("remaingText"), f(m));
                r.total = first(u.optString("granted_unitsText"), u.optString("grantedUnitsText"), f(g));
                r.used = first(u.optString("applied_unitsText"), u.optString("appliedUnitsText"), f(a));
                if (g > 0 && !Double.isNaN(a)) r.pct = (int) Math.round(a * 100 / g);
                else if (g > 0 && !Double.isNaN(m)) r.pct = (int) Math.round((g - m) * 100 / g);
                if (res != null) for (int k = 0; k < res.length(); k++) {
                    JSONObject o = res.optJSONObject(k);
                    if (o == null || !um[i].equals(o.optString("chargedQuantityUmcode"))) continue;
                    if (!ok(r.pack)) r.pack = first(o.optString("rpeDes"), o.optString("packageType"));
                    if (!ok(r.date)) r.date = date(o.optString("endDate"), true);
                    Row p = postPack(o, keys[i], um[i]);
                    if (ok(p.total) || ok(p.used) || ok(p.left)) r.packs.add(p);
                }
            } else {
                String q = u.optString("initialQuota"), us = u.optString("totalUsage");
                r.left = first(u.optString("reaming"));
                r.total = first(u.optString("initialQuotaText"), q);
                r.used = first(u.optString("totalUsageText"), us);
                double qn = num(q), un = num(us);
                if (qn > 0 && !Double.isNaN(un)) r.pct = (int) Math.round(un * 100 / qn);
                if (pk != null) for (int k = 0; k < pk.length(); k++) {
                    JSONObject o = pk.optJSONObject(k);
                    if (o == null) continue;
                    JSONArray l = o.optJSONArray("packageList");
                    if (l != null) for (int z = 0; z < l.length(); z++) {
                        JSONObject e = l.optJSONObject(z);
                        if (e == null || kind(e.optString("unitType")) != i) continue;
                        if (!ok(r.date)) { r.pack = first(o.optString("packageName")); r.date = date(e.optString("expiryDate"), true); }
                        Row p = prePack(e, o.optString("packageName"), keys[i]);
                        if (ok(p.total) || ok(p.used) || ok(p.left)) r.packs.add(p);
                    }
                }
                if (!ok(r.pack) && pk != null && pk.length() > 0) r.pack = first(pk.optJSONObject(0) == null ? "" : pk.optJSONObject(0).optString("packageName"));
            }
            if (!serverOrder) {
                List<Row> lim = new ArrayList<>(), inf = new ArrayList<>();
                for (Row p : r.packs) (p.unl ? inf : lim).add(p);
                r.packs.clear(); r.packs.addAll(lim); r.packs.addAll(inf);
                if (!lim.isEmpty()) { r.pack = lim.get(0).pack; r.date = lim.get(0).date; }
            }
            boolean anyInf = false;
            for (Row p : r.packs) anyInf |= p.unl;
            boolean allInf = anyInf;
            for (Row p : r.packs) allInf &= p.unl;
            // toplam satır: sınırsız paket varsa ve (dakika/SMS ya da kalan boş/0 ise) ∞ göster; bildirimlerde "bitti" demesin
            double ln = num(r.left);
            if (allInf || (anyInf && (i > 0 || !ok(r.left) || (!Double.isNaN(ln) && ln == 0)))) { r.inf(); if (r.used.isEmpty()) r.used = ""; }
            r.reconcile();
            if (!ok(r.left) && !ok(r.total) && r.pct < 0 && r.packs.isEmpty()) continue;
            if (r.pct > 100) r.pct = 100;
            if (r.pct < -1) r.pct = -1;
            out.add(r);
        }
        return out;
    }
}
