package com.xumutkx.ttlite;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Ana ekran widget'ı: kalan internet / dakika / SMS. Kayıtlı oturumla arka planda yenilenir. */
public class TTWidget extends AppWidgetProvider {
    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        update(c);
        Checker.refreshNow(c); // ağ gelince bir kez çek, sonra widget'ı yenile
    }

    @Override public void onEnabled(Context c) { Checker.schedule(c); }

    static void update(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, TTWidget.class));
            if (ids == null || ids.length == 0) return;
            Store s = new Store(c);
            MainActivity.applyTheme(s.get("theme"));
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
            v.setInt(R.id.w_bg, "setColorFilter", MainActivity.CARD);
            v.setTextColor(R.id.w_title, MainActivity.FG);
            v.setTextColor(R.id.w_time, MainActivity.DIM);
            int[] l = {R.id.l0, R.id.l1, R.id.l2}, val = {R.id.v0, R.id.v1, R.id.v2}, tt = {R.id.t0, R.id.t1, R.id.t2};
            String[] keys = {"data", "dakika", "sms"};
            for (int i = 0; i < 3; i++) {
                v.setTextColor(l[i], MainActivity.DIM);
                v.setTextColor(val[i], MainActivity.FG);
                v.setTextColor(tt[i], MainActivity.DIM);
                v.setTextViewText(val[i], "—");
                v.setTextViewText(tt[i], "");
            }
            if (!s.loggedIn()) {
                v.setTextViewText(R.id.w_time, "Giriş yap");
            } else {
                String snap = s.get("snap");
                if (!snap.isEmpty()) {
                    List<Row> rows = Row.parse(new JSONObject(snap));
                    for (Row r : rows) {
                        for (int i = 0; i < 3; i++) {
                            if (!keys[i].equals(r.key)) continue;
                            String left = r.left;
                            if (left.isEmpty() && !r.packs.isEmpty()) left = r.packs.get(0).left;
                            v.setTextViewText(val[i], left.isEmpty() ? "—" : left);
                            String tot = r.total.isEmpty() ? "" : "/ " + r.total;
                            if (r.unl) tot = "Sınırsız";
                            if (r.packs.size() > 1) tot = r.packs.size() + " paket";
                            v.setTextViewText(tt[i], tot);
                            if (r.pct >= 90) v.setTextColor(val[i], r.pct >= 100 ? MainActivity.BAD : MainActivity.WARN);
                        }
                    }
                }
                String t = s.get("snapT");
                if (!t.isEmpty()) {
                    Calendar k = Calendar.getInstance();
                    k.setTimeInMillis(Long.parseLong(t));
                    v.setTextViewText(R.id.w_time, String.format(Locale.US, "%02d:%02d", k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE)));
                }
            }
            Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            m.updateAppWidget(ids, v);
        } catch (Exception ignored) { }
    }
}
