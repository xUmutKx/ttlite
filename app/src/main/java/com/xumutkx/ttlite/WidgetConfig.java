package com.xumutkx.ttlite;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Widget yerleştirilince (ve sonradan uzun basınca) açılan özelleştirme ekranı, canlı önizlemeli. */
public class WidgetConfig extends Activity {
    int id = AppWidgetManager.INVALID_APPWIDGET_ID, style = WidgetDraw.LIST;
    Store s;
    WidgetDraw.Opt o;
    LinearLayout c;
    ImageView prev;

    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        setResult(RESULT_CANCELED);
        Bundle ex = getIntent().getExtras();
        if (ex != null) id = ex.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return; }
        try {
            AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(id);
            String cn = info.provider.getClassName();
            for (int k = 0; k < TTWidget.ALL.length; k++) if (TTWidget.ALL[k].getName().equals(cn)) style = k;
        } catch (Exception ignored) { }
        s = new Store(this);
        MainActivity.applyTheme(s.get("theme"));
        o = WidgetDraw.Opt.load(s, id, style);
        getWindow().setStatusBarColor(MainActivity.BG);
        getWindow().setNavigationBarColor(MainActivity.BG);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(MainActivity.BG));
        if (MainActivity.LIGHT && Build.VERSION.SDK_INT >= 23) getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        build();
    }

    TextView tv(String t, int sp, int col, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t); v.setTextSize(sp); v.setTextColor(col);
        if (bold) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return v;
    }

    GradientDrawable rr(int col, int r) { GradientDrawable g = new GradientDrawable(); g.setColor(col); g.setCornerRadius(dp(r)); return g; }

    LinearLayout.LayoutParams lp(int top) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2); p.topMargin = dp(top); return p; }

    /** Seçenek satırı: hap şeklinde butonlar, sarmalı. */
    void chips(String title, String[] names, boolean[] on, Click cl) {
        c.addView(tv(title, 14, MainActivity.DIM, false), lp(18));
        LinearLayout rowL = null;
        for (int i = 0; i < names.length; i++) {
            if (i % 3 == 0) { rowL = new LinearLayout(this); c.addView(rowL, lp(8)); }
            final int fi = i;
            TextView t = tv(names[i], 14, on[i] ? MainActivity.ON : MainActivity.FG, on[i]);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(8), dp(11), dp(8), dp(11));
            t.setBackground(rr(on[i] ? MainActivity.ACC : MainActivity.OFF, 18));
            t.setOnClickListener(v -> { cl.on(fi); build(); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i % 3 > 0) p.leftMargin = dp(8);
            rowL.addView(t, p);
        }
        if (rowL != null) for (int k = names.length % 3; k > 0 && k < 3; k++) rowL.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1));
    }

    interface Click { void on(int i); }

    static boolean[] one(int n, int sel) { boolean[] b = new boolean[n]; b[sel] = true; return b; }

    void build() {
        ScrollView sv = new ScrollView(this);
        c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(18), dp(18), dp(24));
        sv.addView(c);
        c.addView(tv("Widget ayarları", 22, MainActivity.FG, true));
        c.addView(tv("Stil: " + WidgetDraw.STYLE_NAMES[style] + " (başka stil için widget listesinden diğer TT Lite widget'larını ekle)", 13, MainActivity.DIM, false), lp(6));

        // önizleme: duvar kağıdı yerine koyu/açık degrade zemin
        FrameLayout pf = new FrameLayout(this);
        GradientDrawable wall = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{0xFF3A4A5C, 0xFF14181F, 0xFF6B5A7A});
        wall.setCornerRadius(dp(20));
        pf.setBackground(wall);
        pf.setPadding(dp(16), dp(16), dp(16), dp(16));
        prev = new ImageView(this);
        prev.setAdjustViewBounds(true);
        int[] sz = TTWidget.DEF[style];
        prev.setImageBitmap(WidgetDraw.render(this, s, o, sz[0] + (style == WidgetDraw.MINI ? 0 : 60), sz[1]));
        FrameLayout.LayoutParams ip = new FrameLayout.LayoutParams(style == WidgetDraw.MINI ? dp(150) : -1, -2, Gravity.CENTER);
        pf.addView(prev, ip);
        c.addView(pf, lp(14));

        chips("Arka plan", WidgetDraw.BG_NAMES, one(4, o.bg), i -> o.bg = i);
        chips("Renk", WidgetDraw.ACC_NAMES, one(5, o.acc), i -> o.acc = i);
        if (style == WidgetDraw.MINI) chips("Gösterilecek", WidgetDraw.LABELS, one(3, o.one), i -> o.one = i);
        else {
            boolean[] m = {(o.mask & 1) != 0, (o.mask & 2) != 0, (o.mask & 4) != 0};
            chips("Gösterilecekler", WidgetDraw.LABELS, m, i -> { int nm = o.mask ^ (1 << i); if (nm != 0) o.mask = nm; });
            chips("Güncelleme saati", new String[]{"Göster", "Gizle"}, one(2, o.time ? 0 : 1), i -> o.time = i == 0);
        }

        TextView ok = tv("Widget'ı ekle", 16, MainActivity.ON, true);
        ok.setGravity(Gravity.CENTER);
        ok.setPadding(dp(16), dp(15), dp(16), dp(15));
        ok.setBackground(rr(MainActivity.ACC, 26));
        ok.setOnClickListener(v -> {
            o.save(s, id);
            TTWidget.draw(this, AppWidgetManager.getInstance(this), id, style);
            setResult(RESULT_OK, new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id));
            finish();
        });
        c.addView(ok, lp(26));
        setContentView(sv);
    }
}
