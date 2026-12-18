package com.xumutkx.ttlite;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

/** Ana ekran widget'ları. Her stil ayrı sağlayıcı, böylece widget listesinde ayrı ayrı görünür. */
public class TTWidget extends AppWidgetProvider {
    int style() { return WidgetDraw.LIST; }

    public static class Rings extends TTWidget { @Override int style() { return WidgetDraw.RINGS; } }
    public static class Bars extends TTWidget { @Override int style() { return WidgetDraw.BARS; } }
    public static class Mini extends TTWidget { @Override int style() { return WidgetDraw.MINI; } }

    static final Class<?>[] ALL = {TTWidget.class, Rings.class, Bars.class, Mini.class};
    static final int[][] DEF = {{250, 110}, {250, 110}, {250, 140}, {110, 110}}; // dp

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) draw(c, m, id, style());
        Checker.refreshNow(c);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle b) { draw(c, m, id, style()); }

    @Override public void onEnabled(Context c) { Checker.schedule(c); }

    @Override public void onDeleted(Context c, int[] ids) {
        // ayarlar küçük; silmeye gerek yok
    }

    static void update(Context c) {
        try {
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            for (int k = 0; k < ALL.length; k++) {
                int[] ids = m.getAppWidgetIds(new ComponentName(c, ALL[k]));
                if (ids != null) for (int id : ids) draw(c, m, id, k);
            }
        } catch (Exception ignored) { }
    }

    static int[] sizeDp(AppWidgetManager m, int id, int style) {
        int w = 0, h = 0;
        try {
            Bundle o = m.getAppWidgetOptions(id);
            w = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
        } catch (Exception ignored) { }
        if (w <= 0) w = DEF[style][0];
        if (h <= 0) h = DEF[style][1];
        return new int[]{w, h};
    }

    static void draw(Context c, AppWidgetManager m, int id, int style) {
        try {
            Store s = new Store(c);
            MainActivity.applyTheme(s.get("theme"));
            WidgetDraw.Opt o = WidgetDraw.Opt.load(s, id, style);
            int[] sz = sizeDp(m, id, style);
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget_img);
            v.setImageViewBitmap(R.id.w_img, WidgetDraw.render(c, s, o, sz[0], sz[1]));
            Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            v.setOnClickPendingIntent(R.id.w_root, PendingIntent.getActivity(c, 7, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            m.updateAppWidget(id, v);
        } catch (Exception ignored) { }
    }
}
