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
                }
            } else {
                String q = u.optString("initialQuota"), us = u.optString("totalUsage");
                r.left = first(u.optString("reaming"));
                r.total = first(u.optString("initialQuotaText"), q);
                r.used = first(u.optString("totalUsageText"), us);
                double qn = num(q), un = num(us);
                if (qn > 0 && !Double.isNaN(un)) r.pct = (int) Math.round(un * 100 / qn);
                if (pk != null) for (int k = 0; k < pk.length() && !ok(r.date); k++) {
                    JSONObject o = pk.optJSONObject(k);
                    if (o == null) continue;
                    JSONArray l = o.optJSONArray("packageList");
                    if (l != null) for (int z = 0; z < l.length(); z++) {
                        JSONObject e = l.optJSONObject(z);
                        if (e == null) continue;
                        String ut = e.optString("unitType", "").toLowerCase(Locale.ROOT);
                        boolean hit = i == 0 ? ut.contains("byte") || ut.contains("gb") || ut.contains("mb") || ut.contains("data") : i == 1 ? ut.contains("dk") || ut.contains("dak") || ut.contains("sec") || ut.contains("san") : ut.contains("sms");
                        if (hit) { r.pack = first(o.optString("packageName")); r.date = date(e.optString("expiryDate"), true); break; }
                    }
                }
                if (!ok(r.pack) && pk != null && pk.length() > 0) r.pack = first(pk.optJSONObject(0) == null ? "" : pk.optJSONObject(0).optString("packageName"));
            }
            if (!ok(r.left) && !ok(r.total) && r.pct < 0) continue;
            if (r.pct > 100) r.pct = 100;
            if (r.pct < -1) r.pct = -1;
            out.add(r);
        }
        return out;
    }
}
