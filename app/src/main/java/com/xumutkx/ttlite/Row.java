package com.xumutkx.ttlite;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Tek kullanım satırı (internet / dakika / sms). */
final class Row {
    String key, name, left = "", total = "";
    int pct = -1; // kullanılan %

    static double num(String s) {
        if (s == null) return Double.NaN;
        String t = s.replaceAll("[^0-9,.\\-]", "").replace(',', '.');
        try { return Double.parseDouble(t); } catch (Exception e) { return Double.NaN; }
    }

    static String f(double v) {
        if (Double.isNaN(v)) return "";
        return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.1f", v);
    }

    private static String first(String a, String b) { return a != null && !a.trim().isEmpty() && !a.equals("null") ? a : b; }

    static List<Row> parse(JSONObject d) {
        List<Row> out = new ArrayList<>();
        String[] keys = {"data", "dakika", "sms"};
        String[] names = {"İnternet", "Dakika", "SMS"};
        boolean post = "post".equals(d.optString("_t"));
        for (int i = 0; i < 3; i++) {
            JSONObject u = d.optJSONObject(keys[i]);
            if (u == null) continue;
            Row r = new Row();
            r.key = keys[i];
            r.name = names[i];
            if (post) {
                double g = u.optDouble("grantedUnits", Double.NaN), a = u.optDouble("appliedUnits", Double.NaN), m = u.optDouble("remaing", Double.NaN);
                r.left = first(u.optString("remaingText"), f(m));
                r.total = first(u.optString("grantedUnitsText"), f(g));
                if (g > 0 && !Double.isNaN(a)) r.pct = (int) Math.round(a * 100 / g);
                else if (g > 0 && !Double.isNaN(m)) r.pct = (int) Math.round((g - m) * 100 / g);
            } else {
                String q = u.optString("initialQuota"), used = u.optString("totalUsage");
                r.left = first(u.optString("reaming"), "");
                r.total = first(u.optString("initialQuotaText"), q);
                double qn = num(q), un = num(used);
                if (qn > 0 && !Double.isNaN(un)) r.pct = (int) Math.round(un * 100 / qn);
            }
            if (r.pct > 100) r.pct = 100;
            if (r.pct < -1) r.pct = -1;
            out.add(r);
        }
        return out;
    }
}
