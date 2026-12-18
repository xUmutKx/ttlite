package com.xumutkx.ttlite;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

/** Arka plan: kullanım eşikleri ve yeni Sil Süpür hakkı bildirimleri. */
final class Checker {
    static void schedule(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            if (js.getPendingJob(1) != null) js.cancel(1); // eski 3 saatlik iş
            if (js.getPendingJob(3) != null) return;
            js.schedule(new JobInfo.Builder(3, new ComponentName(c, UsageJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setPeriodic(60L * 60 * 1000)
                    .setPersisted(true)
                    .build());
        } catch (Exception ignored) { }
    }

    /** Widget eklenince / dokununca: ağ varken tek seferlik yenileme. */
    static void refreshNow(Context c) {
        try {
            JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
            js.schedule(new JobInfo.Builder(2, new ComponentName(c, UsageJob.class))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setOverrideDeadline(60 * 1000)
                    .build());
        } catch (Exception ignored) { }
    }

    static void run(Context c) {
        Store s = new Store(c);
        if (!s.loggedIn()) { TTWidget.update(c); return; }
        boolean notif = s.getFlag("notif", true);
        Api api = new Api(s);
        try {
            JSONObject d = api.usage();
            s.put("snap", d.toString());
            s.put("snapT", String.valueOf(System.currentTimeMillis()));
            TTWidget.update(c);
            if (!notif) return;
            List<Row> rows = Row.parse(d);
            for (Row r : rows) {
                if (r.pct < 0) continue;
                int lvl = r.pct >= 100 ? 100 : r.pct >= 90 ? 90 : r.pct >= 80 ? 80 : 0;
                String k = "al_" + r.key;
                int prev = s.getInt(k, 0);
                if (lvl > prev) {
                    String t = lvl == 100 ? r.name + " bitti" : r.name + " %" + lvl + " kullanıldı";
                    post(c, r.key.hashCode(), t, "Kalan: " + r.left + (r.total.isEmpty() ? "" : " / " + r.total));
                }
                if (lvl != prev) s.putInt(k, lvl);
            }
        } catch (Exception ignored) { }
        try {
            JSONObject cp = api.campaigns();
            String seen = s.get("ssSeen");
            StringBuilder nb = new StringBuilder(seen);
            for (String lk : new String[]{"featuredCampaignList", "silSupurExtraList"}) {
                JSONArray a = cp.optJSONArray(lk);
                if (a == null) continue;
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    if (o == null || o.optBoolean("activated") || !isSilSupur(o)) continue;
                    String id = o.optString("campaignDetailId");
                    if (id.isEmpty() || seen.contains("|" + id + "|")) continue;
                    post(c, 100 + id.hashCode(), "Sil Süpür hakkın hazır", title(o));
                    nb.append("|").append(id).append("|");
                }
            }
            String nbs = nb.toString();
            if (nbs.length() > 600) nbs = nbs.substring(nbs.length() - 600);
            s.put("ssSeen", nbs);
        } catch (Exception ignored) { }
    }

    /**
     * Yalnızca gerçek (ücretsiz) Sil Süpür hakkı. Fiyatı olan, adında TL geçen,
     * "Avantaj"/teklif türündeki her şey elenir; uygulama asla satın alma tetiklemez.
     */
    static boolean isSilSupur(JSONObject o) {
        if (o == null) return false;
        Locale tr = new Locale("tr");
        String t = (o.optString("title", "") + " " + o.optString("campaignName", "") + " " + o.optString("upperTitle", "")).toLowerCase(tr);
        if (!t.contains("sil süpür") && !t.contains("silsüpür") && !t.contains("sil supur")) return false;
        if (t.matches(".*\\d+\\s*(tl|₺).*") || t.contains("₺") || t.contains("yerine") || t.contains("avantaj")) return false;
        String price = o.optString("price", "").trim();
        if (!price.isEmpty() && !price.equals("null") && !price.matches("0+([.,]0+)?")) return false;
        String pd = o.optString("priceDescription", "").trim();
        if (!pd.isEmpty() && !pd.equals("null")) return false;
        JSONObject st = o.optJSONObject("subCampaignTypes");
        if (st != null) {
            String n = st.optString("name", "").toLowerCase(tr);
            if (n.contains("avantaj") || n.contains("monetization") || n.contains("dijital") || n.contains("fırsat") || n.contains("lira") || n.contains("paket")) return false;
        }
        JSONObject mp = o.optJSONObject("mesafeliParameters");
        if (mp != null && mp.length() > 0) return false; // mesafeli satış = ücretli ürün
        return true;
    }

    static String title(JSONObject o) {
        String[] k = {"title", "campaignName", "offer", "description"};
        for (String x : k) { String v = o.optString(x, ""); if (!v.isEmpty() && !v.equals("null")) return v; }
        return "Hediye";
    }

    static void post(Context c, int id, String title, String text) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(new NotificationChannel("u", "Kullanım", NotificationManager.IMPORTANCE_DEFAULT));
            b = new Notification.Builder(c, "u");
        } else b = new Notification.Builder(c);
        PendingIntent pi = PendingIntent.getActivity(c, 0, new Intent(c, MainActivity.class), PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        b.setSmallIcon(R.drawable.ic_stat).setContentTitle(title).setContentText(text).setContentIntent(pi).setAutoCancel(true);
        try { nm.notify(id, b.build()); } catch (Exception ignored) { }
    }
}
