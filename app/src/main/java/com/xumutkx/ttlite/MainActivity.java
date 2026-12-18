package com.xumutkx.ttlite;

import android.app.Activity;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Outline;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.util.Base64;
import android.view.Gravity;
import android.view.View;
import android.view.ViewOutlineProvider;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends Activity {
    static final int WARN = 0xFFFFB300, BAD = 0xFFFF5252;
    // tema renkleri: BG zemin, CARD kart, FG yazı, DIM ikincil yazı, ACC vurgu, ON vurgu üstü yazı,
    // SUB iç kart, LINE çizgi/halka zemini, OFF pasif sekme, DOT pasif nokta, B1/B2 arkadaki kartlar
    static int BG, CARD, FG, DIM, ACC, ON, SUB, LINE, OFF, DOT, B1, B2;
    static boolean LIGHT;

    static void applyTheme(String t) {
        LIGHT = "light".equals(t);
        if (LIGHT) {
            BG = 0xFFF2F3F5; CARD = 0xFFFFFFFF; FG = 0xFF111111; DIM = 0xFF6B7280; ACC = 0xFF111111; ON = 0xFFFFFFFF;
            SUB = 0xFFF4F5F7; LINE = 0xFFE3E5E8; OFF = 0xFFEDEEF1; DOT = 0xFFD0D3D8; B1 = 0xFFE9EBEE; B2 = 0xFFDFE2E6;
        } else if ("dark".equals(t)) {
            BG = 0xFF121212; CARD = 0xFF1E1E1E; FG = 0xFFFFFFFF; DIM = 0xFF9AA0A6; ACC = 0xFFFFFFFF; ON = 0xFF000000;
            SUB = 0xFF272727; LINE = 0xFF333333; OFF = 0xFF2C2C2C; DOT = 0xFF444444; B1 = 0xFF232323; B2 = 0xFF1A1A1A;
        } else { // amoled
            BG = 0xFF000000; CARD = 0xFF111111; FG = 0xFFFFFFFF; DIM = 0xFF9AA0A6; ACC = 0xFFFFFFFF; ON = 0xFF000000;
            SUB = 0xFF181818; LINE = 0xFF2A2A2A; OFF = 0xFF1C1C1C; DOT = 0xFF333333; B1 = 0xFF141414; B2 = 0xFF0F0F0F;
        }
    }

    void applyWindow() {
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(BG));
        int f = 0;
        if (LIGHT && Build.VERSION.SDK_INT >= 23) f |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (LIGHT && Build.VERSION.SDK_INT >= 26) f |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(f);
        if (root != null) root.setBackgroundColor(BG);
    }

    Store s;
    Api api;
    FrameLayout root;
    LinearLayout body;
    TextView status;
    int tab = 0;
    String capCtx = "", capVal = "", msisdn = "";
    boolean inSettings = false, inBill = false;
    JSONObject lastD;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        s = new Store(this);
        api = new Api(s);
        applyTheme(s.get("theme"));
        root = new FrameLayout(this);
        applyWindow();
        setContentView(root);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        Checker.schedule(this);
        if (s.loggedIn()) home(); else login();
    }

    // ---------- yardımcılar ----------
    int dp(int v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    void bg(Runnable r) { new Thread(r).start(); }
    void ui(Runnable r) { runOnUiThread(r); }

    GradientDrawable rr(int color, int r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(r));
        return g;
    }

    TextView tv(String t, int sp, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(t);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        return v;
    }

    LinearLayout col() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    LinearLayout row() { LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); return l; }

    LinearLayout.LayoutParams lp(int w, int h, int top) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.topMargin = dp(top);
        return p;
    }

    LinearLayout card() {
        LinearLayout k = col();
        k.setBackground(rr(CARD, 20));
        k.setPadding(dp(18), dp(16), dp(18), dp(16));
        k.setLayoutParams(lp(-1, -2, 12));
        return k;
    }

    TextView btn(String t) {
        TextView v = tv(t, 15, ON, true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(rr(ACC, 26));
        v.setPadding(dp(16), dp(14), dp(16), dp(14));
        v.setOnTouchListener((x, e) -> {
            int a = e.getAction();
            if (a == android.view.MotionEvent.ACTION_DOWN) x.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
            else if (a == android.view.MotionEvent.ACTION_UP || a == android.view.MotionEvent.ACTION_CANCEL) x.animate().scaleX(1f).scaleY(1f).setDuration(140).start();
            return false;
        });
        return v;
    }

    void appear(View v, int i) {
        v.setAlpha(0f);
        v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0).setStartDelay(i * 70L).setDuration(320).start();
    }

    EditText field(String hint, int type) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setHintTextColor(DIM);
        e.setTextColor(FG);
        e.setInputType(type);
        e.setSingleLine(true);
        e.setBackground(rr(CARD, 14));
        e.setPadding(dp(16), dp(14), dp(16), dp(14));
        return e;
    }

    ImageView logo(int size) {
        ImageView im = new ImageView(this);
        im.setImageResource(R.drawable.logo);
        im.setLayoutParams(new LinearLayout.LayoutParams(dp(size), dp(size)));
        final int rad = dp(size / 4);
        im.setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), rad); }
        });
        im.setClipToOutline(true);
        return im;
    }

    ProgressBar bar(int pct) {
        ProgressBar b = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        int col = pct >= 90 ? BAD : pct >= 70 ? WARN : ACC;
        LayerDrawable ld = new LayerDrawable(new Drawable[]{rr(LINE, 4), new ClipDrawable(rr(col, 4), Gravity.START, ClipDrawable.HORIZONTAL)});
        ld.setId(0, android.R.id.background);
        ld.setId(1, android.R.id.progress);
        b.setProgressDrawable(ld);
        b.setMax(100);
        android.animation.ObjectAnimator.ofInt(b, "progress", 0, Math.max(2, pct)).setDuration(700).start();
        b.setLayoutParams(lp(-1, dp(8), 8));
        return b;
    }

    static String digits(String v) { return v.replaceAll("[^0-9]", ""); }

    static String norm(String v) {
        String d = digits(v);
        if (d.length() == 12 && d.startsWith("90")) d = d.substring(2);
        if (d.length() == 11 && d.startsWith("0")) d = d.substring(1);
        return d.length() == 10 && d.startsWith("5") ? d : null;
    }

    static String fmtNo(String m) {
        return m.length() == 10 ? m.substring(0, 3) + " " + m.substring(3, 6) + " " + m.substring(6, 8) + " " + m.substring(8) : m;
    }

    static String cl(String v) { return v == null || v.equals("null") ? "" : v; }

    static String money(String a) {
        if (a == null || a.isEmpty() || a.equals("null")) return "—";
        String u = a.toUpperCase(Locale.ROOT);
        return a.matches(".*[0-9].*") && !u.contains("TL") && !a.contains("₺") ? a + " ₺" : a;
    }

    // ---------- giriş ----------
    void login() {
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        root.addView(sv);
        LinearLayout c = col();
        c.setPadding(dp(24), dp(56), dp(24), dp(24));
        c.setGravity(Gravity.CENTER_HORIZONTAL);
        sv.addView(c);
        ImageView lg0 = logo(96);
        c.addView(lg0);
        appear(lg0, 0);
        TextView t = tv("TT Lite", 28, FG, true);
        t.setPadding(0, dp(16), 0, dp(4));
        c.addView(t);
        c.addView(tv("Hat numaranla giriş yap", 14, DIM, false));

        final EditText ph = field("Telefon (5xx xxx xx xx)", InputType.TYPE_CLASS_PHONE);
        c.addView(ph, lp(-1, -2, 32));
        final ImageView cap = new ImageView(this);
        cap.setVisibility(View.GONE);
        c.addView(cap, lp(-1, dp(80), 12));
        final EditText capIn = field("Görseldeki kod", InputType.TYPE_CLASS_TEXT);
        capIn.setVisibility(View.GONE);
        c.addView(capIn, lp(-1, -2, 8));
        final EditText code = field("SMS kodu", InputType.TYPE_CLASS_NUMBER);
        // klavye (Gboard vb.) gelen SMS kodunu öneri olarak gösterir; izin gerekmez
        if (Build.VERSION.SDK_INT >= 26) {
            code.setAutofillHints("smsOTPCode");
            code.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_YES);
        }
        code.setVisibility(View.GONE);
        c.addView(code, lp(-1, -2, 12));
        final TextView st = tv("", 13, DIM, false);
        st.setTextIsSelectable(true);
        st.setGravity(Gravity.CENTER);
        c.addView(st, lp(-1, -2, 12));
        final TextView b1 = btn("Kod gönder");
        c.addView(b1, lp(-1, -2, 12));
        final TextView b2 = btn("Giriş yap");
        b2.setVisibility(View.GONE);
        c.addView(b2, lp(-1, -2, 12));
        final TextView b3 = tv("Güvenlik kodu ile dene", 13, ACC, false);
        b3.setGravity(Gravity.CENTER);
        b3.setPadding(0, dp(16), 0, dp(8));
        b3.setVisibility(View.GONE);
        c.addView(b3, lp(-1, -2, 4));

        b3.setOnClickListener(v -> loadCap(cap, capIn, st));
        b1.setOnClickListener(v -> {
            final String m = norm(ph.getText().toString());
            if (m == null) { st.setText("Numara geçersiz"); return; }
            msisdn = m;
            capVal = capIn.getText().toString().trim();
            st.setText("Gönderiliyor…");
            bg(() -> {
                try {
                    api.sendOtp(m, capCtx, capVal);
                    ui(() -> {
                        st.setText("Kod gönderildi");
                        code.setVisibility(View.VISIBLE);
                        b2.setVisibility(View.VISIBLE);
                        b1.setText("Tekrar gönder");
                    });
                } catch (Api.Err e) {
                    ui(() -> {
                        st.setText(e.getMessage());
                        if (e.captcha) loadCap(cap, capIn, st); else b3.setVisibility(View.VISIBLE);
                    });
                } catch (Exception e) {
                    ui(() -> st.setText("Bağlantı hatası"));
                }
            });
        });
        b2.setOnClickListener(v -> {
            final String otp = digits(code.getText().toString());
            if (otp.isEmpty()) { st.setText("Kodu gir"); return; }
            capVal = capIn.getText().toString().trim();
            st.setText("Giriş yapılıyor…");
            bg(() -> {
                try {
                    api.login(msisdn, otp, capCtx, capVal);
                    ui(() -> { Checker.schedule(this); home(); });
                } catch (Api.Err e) {
                    ui(() -> {
                        st.setText(e.getMessage());
                        if (e.captcha) loadCap(cap, capIn, st);
                    });
                } catch (Exception e) {
                    ui(() -> st.setText("Bağlantı hatası"));
                }
            });
        });
    }

    void loadCap(final ImageView cap, final EditText capIn, final TextView st) {
        bg(() -> {
            try {
                String[] r = api.captcha();
                capCtx = r[0];
                byte[] by = Base64.decode(r[1].replaceAll("^data:[^,]*,", ""), Base64.DEFAULT);
                final Bitmap bm = BitmapFactory.decodeByteArray(by, 0, by.length);
                ui(() -> {
                    cap.setImageBitmap(bm);
                    cap.setVisibility(View.VISIBLE);
                    capIn.setVisibility(View.VISIBLE);
                });
            } catch (Exception e) {
                ui(() -> st.setText("Güvenlik kodu alınamadı"));
            }
        });
    }

    View iconBtn(int type, String desc) {
        Icon i = new Icon(this, type, FG);
        i.setContentDescription(desc);
        i.setBackground(rr(CARD, 22));
        i.setClickable(true);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(34), dp(34));
        p.leftMargin = dp(6);
        i.setLayoutParams(p);
        int pd = dp(8);
        i.setPadding(pd, pd, pd, pd);
        return i;
    }

    // ---------- ayarlar / hesap ----------
    boolean notifOk() {
        return Build.VERSION.SDK_INT < 33 || checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED;
    }

    void askNotif() {
        if (notifOk()) return;
        if (Build.VERSION.SDK_INT >= 33 && shouldShowRequestPermissionRationale("android.permission.POST_NOTIFICATIONS") || s.getInt("nask", 0) == 0) {
            s.putInt("nask", 1);
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        } else {
            // kalıcı reddedildiyse sistem penceresi açılmaz: uygulama bildirim ayarına git
            try {
                startActivity(new android.content.Intent("android.settings.APP_NOTIFICATION_SETTINGS")
                        .putExtra("android.provider.extra.APP_PACKAGE", getPackageName()));
            } catch (Exception e) { requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1); }
        }
    }

    @Override public void onRequestPermissionsResult(int rc, String[] p, int[] g) {
        super.onRequestPermissionsResult(rc, p, g);
        if (inSettings) { if (sp >= 0) spage(sp); else settings(); }
    }

    int sp = -1; // ayar alt sayfası: -1 menü

    LinearLayout pageHeader(String title, View.OnClickListener back) {
        LinearLayout h = row();
        h.setGravity(Gravity.CENTER_VERTICAL);
        View b = iconBtn(Icon.BACK, "Geri");
        ((LinearLayout.LayoutParams) b.getLayoutParams()).leftMargin = 0;
        b.setOnClickListener(back);
        h.addView(b);
        TextView ttl = tv(title, 20, FG, true);
        ttl.setPadding(dp(12), 0, 0, 0);
        h.addView(ttl);
        return h;
    }

    LinearLayout menuRow(String t, String val, View.OnClickListener cl) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.setBackground(rr(CARD, 18));
        r.setPadding(dp(18), dp(16), dp(14), dp(16));
        TextView a = tv(t, 16, FG, true);
        r.addView(a, new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(tv(val, 14, DIM, false));
        Icon ch = new Icon(this, Icon.DOWN, DIM);
        ch.setRotation(-90);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(22), dp(22));
        p.leftMargin = dp(6);
        r.addView(ch, p);
        r.setOnClickListener(cl);
        r.setLayoutParams(lp(-1, -2, 10));
        return r;
    }

    void settings() {
        inSettings = true;
        sp = -1;
        root.removeAllViews();
        LinearLayout c = col();
        c.setPadding(dp(16), dp(12), dp(16), dp(24));
        root.addView(c);
        c.addView(pageHeader("Ayarlar", v -> { inSettings = false; home(); }));

        LinearLayout k = card();
        LinearLayout ar = row();
        ar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout ac = col();
        String nm = s.get("name");
        ac.addView(tv(nm.isEmpty() ? "Türk Telekom hattı" : nm, 16, FG, true));
        ac.addView(tv(fmtNo(s.get("msisdn")), 13, DIM, false), lp(-2, -2, 2));
        ar.addView(ac, new LinearLayout.LayoutParams(0, -2, 1));
        TextView out = tv("Çıkış yap", 14, BAD, true);
        out.setGravity(Gravity.CENTER);
        out.setBackground(rr(SUB, 22));
        out.setPadding(dp(16), dp(10), dp(16), dp(10));
        out.setOnClickListener(v -> { s.logout(); inSettings = false; TTWidget.update(this); login(); });
        ar.addView(out);
        k.addView(ar);
        appear(k, 0);
        c.addView(k);

        String th = s.get("theme");
        String thn = "dark".equals(th) ? "Koyu" : "light".equals(th) ? "Açık" : "AMOLED siyah";
        String[] lays = {"Sekmeli", "Kartlar", "Liste"};
        String bn = !s.getFlag("notif", true) ? "Kapalı" : Checker.THR_NAMES[Math.min(Math.max(s.getInt("nthr", 0), 0), Checker.THR_NAMES.length - 1)];
        View[] rows = {
            menuRow("Tema", thn, v -> spage(0)),
            menuRow("Bildirimler", bn, v -> spage(1)),
            menuRow("Görünüm", lays[Math.min(Math.max(s.getInt("layout", 0), 0), 2)], v -> spage(2)),
            menuRow("Paket sırası", s.getFlag("porder", false) ? "Operatör sırası" : "Sınırlılar önce", v -> spage(3))
        };
        for (int i = 0; i < rows.length; i++) { appear(rows[i], i + 1); c.addView(rows[i]); }
    }

    void spage(int which) {
        inSettings = true;
        sp = which;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        root.addView(sv);
        LinearLayout c = col();
        c.setPadding(dp(16), dp(12), dp(16), dp(24));
        sv.addView(c);
        String[] ttl = {"Tema", "Bildirimler", "Görünüm", "Paket sırası"};
        c.addView(pageHeader(ttl[which], v -> settings()));
        LinearLayout k = card();
        if (which == 0) {
        
        String cur = s.get("theme");
        if (cur.isEmpty()) cur = "amoled";
        String[] ids = {"amoled", "dark", "light"};
        String[] names = {"AMOLED siyah", "Koyu", "Açık"};
        int[][] sw = {{0xFF000000, 0xFF111111}, {0xFF121212, 0xFF2A2A2A}, {0xFFF2F3F5, 0xFFFFFFFF}};
        for (int i = 0; i < 3; i++) {
            final String id = ids[i];
            boolean on = id.equals(cur);
            LinearLayout r = row();
            r.setGravity(Gravity.CENTER_VERTICAL);
            r.setBackground(rr(on ? SUB : CARD, 16));
            r.setPadding(dp(12), dp(12), dp(12), dp(12));
            View chip = new View(this);
            GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TL_BR, sw[i]);
            g.setCornerRadius(dp(12));
            g.setStroke(dp(1), LINE);
            chip.setBackground(g);
            r.addView(chip, new LinearLayout.LayoutParams(dp(28), dp(28)));
            TextView tn = tv(names[i], 15, FG, on);
            tn.setPadding(dp(12), 0, 0, 0);
            r.addView(tn, new LinearLayout.LayoutParams(0, -2, 1));
            View dot = new View(this);
            GradientDrawable dg = new GradientDrawable();
            dg.setShape(GradientDrawable.OVAL);
            if (on) dg.setColor(ACC); else dg.setStroke(dp(2), DOT);
            dot.setBackground(dg);
            r.addView(dot, new LinearLayout.LayoutParams(dp(18), dp(18)));
            r.setOnClickListener(v -> {
                s.put("theme", id);
                applyTheme(id);
                applyWindow();
                TTWidget.update(this);
                spage(sp);
            });
            k.addView(r, lp(-1, -2, 8));
        }
        } else if (which == 1) {
        
        k.addView(sw("Kullanım bildirimleri", s.getFlag("notif", true), on -> { s.setFlag("notif", on); if (on) askNotif(); spage(sp); }), lp(-1, -2, 10));
        if (s.getFlag("notif", true) && !notifOk()) {
            TextView w = tv("Bildirim izni kapalı, uyarılar gelmez. İzin vermek için dokun.", 12, BAD, false);
            w.setOnClickListener(v -> askNotif());
            k.addView(w, lp(-2, -2, 10));
        }
        if (s.getFlag("notif", true)) {
            k.addView(tv("Ne zaman uyarsın", 13, DIM, false), lp(-2, -2, 12));
            k.addView(seg(Checker.THR_NAMES, s.getInt("nthr", 0), i -> { s.putInt("nthr", i); spage(sp); }), lp(-1, -2, 8));
            k.addView(sw("Yeni Sil Süpür hakkı", s.getFlag("nss", true), on -> s.setFlag("nss", on)), lp(-1, -2, 12));
            k.addView(tv("Sınırsız paketler için uyarı gelmez. Arka planda saatte bir kontrol edilir.", 12, DIM, false), lp(-2, -2, 8));
        }
        } else if (which == 2) {
        
        k.addView(seg(new String[]{"Sekmeli", "Kartlar", "Liste"}, s.getInt("layout", 0), i -> { s.putInt("layout", i); spage(sp); }), lp(-1, -2, 10));
        k.addView(tv(new String[]{"İnternet, Dakika ve SMS sekmelerde; yana kaydırarak geç.",
                "Her tür ayrı kartta, hepsi aynı anda görünür.",
                "Tüm paketler tek kartta, kalan ve çubukla."}[Math.min(Math.max(s.getInt("layout", 0), 0), 2)], 12, DIM, false), lp(-2, -2, 8));
        } else {
        
        k.addView(seg(new String[]{"Sınırlılar önce", "Operatör sırası"}, s.getFlag("porder", false) ? 1 : 0, i -> {
            s.setFlag("porder", i == 1);
            Row.serverOrder = i == 1;
            TTWidget.update(this);
            spage(sp);
        }), lp(-1, -2, 10));
        }
        appear(k, 0);
        c.addView(k);
    }

    interface On { void set(boolean on); }
    interface Pick { void at(int i); }

    View sw(String t, boolean on, On cb) {
        Switch w = new Switch(this);
        w.setText(t);
        w.setTextColor(FG);
        w.setTextSize(15);
        w.setChecked(on);
        w.setOnCheckedChangeListener((bv, x) -> cb.set(x));
        return w;
    }

    View seg(String[] names, int sel, Pick cb) {
        LinearLayout r = row();
        for (int i = 0; i < names.length; i++) {
            final int fi = i;
            TextView t = tv(names[i], 13, i == sel ? ON : FG, i == sel);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(6), dp(10), dp(6), dp(10));
            t.setBackground(rr(i == sel ? ACC : OFF, 16));
            t.setOnClickListener(v -> cb.at(fi));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) p.leftMargin = dp(6);
            r.addView(t, p);
        }
        return r;
    }

    @Override public void onBackPressed() {
        if (inSettings) { if (sp >= 0) settings(); else { inSettings = false; home(); } return; }
        if (inBill) { inBill = false; home(); return; }
        super.onBackPressed();
    }

    // ---------- ana sayfa ----------
    void home() {
        inSettings = false;
        inBill = false;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        root.addView(sv);
        LinearLayout c = col();
        c.setPadding(dp(16), dp(12), dp(16), dp(24));
        sv.addView(c);
        LinearLayout h = row();
        h.setGravity(Gravity.CENTER_VERTICAL);
        h.addView(logo(40));
        LinearLayout tt = col();
        tt.setPadding(dp(12), 0, 0, 0);
        String nm = s.get("name");
        tt.addView(tv(nm.isEmpty() ? "TT Lite" : nm, 18, FG, true));
        tt.addView(tv(fmtNo(s.get("msisdn")), 13, DIM, false));
        h.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
        final View rf = iconBtn(Icon.REFRESH, "Yenile");
        rf.setOnClickListener(v -> { v.animate().rotationBy(360).setDuration(500).start(); load(); });
        View gear = iconBtn(Icon.GEAR, "Ayarlar");
        gear.setOnClickListener(v -> settings());
        h.addView(rf);
        h.addView(gear);
        c.addView(h);
        status = tv("", 12, DIM, false);
        status.setTextIsSelectable(true);
        status.setPadding(0, dp(8), 0, dp(4));
        c.addView(status);
        body = col();
        c.addView(body);
        String snap = s.get("snap");
        if (!snap.isEmpty()) { try { String sa = s.get("snapA"); if (!sa.isEmpty()) ap = new JSONObject(sa); String sc = s.get("snapC"); render(new JSONObject(snap), null, sc.isEmpty() ? null : new JSONObject(sc)); } catch (Exception ignored) { } }
        load();
    }

    void load() {
        if (status != null) status.setText("Güncelleniyor…");
        bg(() -> {
            JSONObject d = null, cp = null, cm = null, apx = null;
            String err = null;
            try {
                d = api.usage();
                s.put("snap", d.toString());
                s.put("snapT", String.valueOf(System.currentTimeMillis()));
                TTWidget.update(this);
            } catch (Api.Err e) {
                err = (e.code == 401 ? "Oturum açılamadı, Çıkış yapıp tekrar gir.\n" : "") + e.getMessage();
            } catch (Exception e) {
                err = "Bağlantı hatası: " + e;
            }
            if (d != null) {
                try { cm = api.commitment(); s.put("snapC", cm.toString()); } catch (Exception ignored) { }
                try { cp = api.campaigns(); } catch (Exception ignored) { }
                if ("post".equals(d.optString("_t"))) { try { apx = api.autopay(); s.put("snapA", apx.toString()); } catch (Exception ignored) { } }
            }
            final JSONObject fd = d, fcp = cp, fcm = cm, fap = apx;
            final String fe = err;
            ui(() -> {
                if (fap != null) ap = fap;
                if (fd != null) render(fd, fcp, fcm);
                if (status != null) status.setText(fe != null ? fe : "Güncellendi " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date()));
            });
        });
    }

    TextView tab(String t, boolean on) {
        TextView v = tv(t, 14, on ? ON : FG, on);
        v.setGravity(Gravity.CENTER);
        v.setPadding(dp(8), dp(10), dp(8), dp(10));
        v.setBackground(rr(on ? ACC : OFF, 18));
        return v;
    }

    LinearLayout title(int ic, String text) {
        LinearLayout r = row();
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(new Icon(this, ic, FG), new LinearLayout.LayoutParams(dp(22), dp(22)));
        TextView x = tv(text, 16, FG, true);
        x.setPadding(dp(10), 0, 0, 0);
        r.addView(x);
        return r;
    }

    static String hdr(String h) {
        switch (h) {
            case "TARIFF_FESS": return "Tarife ücreti";
            case "TARIFF": return "Tarife";
            case "ADDITIONAL_SERVICES": return "Ek hizmetler";
            case "DISCOUNTS": return "İndirimler";
            case "TAX_FESS": return "Vergiler";
            case "OTHER_FESS": return "Diğer ücretler";
            case "ROAMING_FEE": return "Roaming";
            case "ABROAD_FESS": return "Yurt dışı";
            case "SUM_FESS": return "Toplam";
            default: return h.replace('_', ' ');
        }
    }

    JSONObject ap;

    static final String[] MFULL = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"};
    static final String[] MSHORT = {"Oca", "Şub", "Mar", "Nis", "May", "Haz", "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara"};

    void fillInvoice(final LinearLayout box, final String[] periods) {
        box.removeAllViews();
        box.addView(tv("Yükleniyor…", 13, DIM, false));
        bg(() -> {
            JSONObject iv = null;
            String err = null;
            try { iv = api.invoice(periods); } catch (Exception e) { err = e.getMessage() == null ? "Hata" : e.getMessage(); }
            final JSONObject fi = iv;
            final String fe = err;
            ui(() -> {
                box.removeAllViews();
                if (fi == null) { box.addView(tv(fe, 12, DIM, false)); return; }
                JSONArray a = fi.optJSONArray("invoiceDetailList");
                for (int i = 0; a != null && i < a.length(); i++) {
                    JSONObject g = a.optJSONObject(i);
                    if (g == null) continue;
                    JSONArray it = g.optJSONArray("items");
                    if (it == null || it.length() == 0) continue;
                    box.addView(tv(hdr(cl(g.optString("header"))), 13, DIM, true), lp(-2, -2, box.getChildCount() == 0 ? 0 : 14));
                    for (int j = 0; j < it.length(); j++) {
                        JSONObject o = it.optJSONObject(j);
                        if (o == null) continue;
                        LinearLayout rw = row();
                        rw.addView(tv(cl(o.optString("itemDescription")), 14, FG, false), new LinearLayout.LayoutParams(0, -2, 1));
                        rw.addView(tv(money(o.optString("invoiceAmount")), 14, FG, false));
                        box.addView(rw, lp(-1, -2, 6));
                    }
                }
                if (box.getChildCount() == 0) box.addView(tv("Bu dönem için fatura kalemi yok", 13, DIM, false));
            });
        });
    }

    View autoPayRow() {
        if (ap == null) return null;
        JSONArray ol = ap.optJSONArray("postpaidOrderList");
        boolean has = ol != null && ol.length() > 0;
        LinearLayout ar = row();
        ar.setGravity(Gravity.CENTER_VERTICAL);
        ar.addView(new Icon(this, Icon.CARD, DIM), new LinearLayout.LayoutParams(dp(22), dp(22)));
        LinearLayout ac = col();
        ac.setPadding(dp(10), 0, 0, 0);
        ac.addView(tv("Otomatik ödeme talimatı", 13, DIM, false));
        ac.addView(tv(has ? "Var" : "Yok", 16, has ? FG : DIM, true));
        if (has) {
            JSONObject o = ol.optJSONObject(0);
            StringBuilder sb = new StringBuilder();
            for (String kk : new String[]{"cardNo", "channelName", "orderDate"}) {
                JSONObject w = o == null ? null : o.optJSONObject(kk);
                String c1 = w == null ? "" : cl(w.optString("content"));
                if (!c1.isEmpty()) sb.append(sb.length() > 0 ? " • " : "").append(c1);
            }
            if (sb.length() > 0) ac.addView(tv(sb.toString(), 12, DIM, false));
        }
        ar.addView(ac, new LinearLayout.LayoutParams(0, -2, 1));
        return ar;
    }

    void billPage() {
        final JSONObject d = lastD;
        if (d == null) return;
        inBill = true;
        root.removeAllViews();
        ScrollView sv = new ScrollView(this);
        root.addView(sv);
        LinearLayout c = col();
        c.setPadding(dp(16), dp(12), dp(16), dp(24));
        sv.addView(c);
        c.addView(pageHeader("Fatura", v -> { inBill = false; home(); }));

        String co = cl(d.optString("cutOff"));
        int cm = -1, cy;
        for (int i = 0; i < 12; i++) if (co.contains(MFULL[i])) cm = i;
        java.util.regex.Matcher ym = java.util.regex.Pattern.compile("(20\\d\\d)").matcher(co);
        java.util.Calendar now = java.util.Calendar.getInstance();
        cy = ym.find() ? Integer.parseInt(ym.group(1)) : now.get(java.util.Calendar.YEAR);
        if (cm < 0) cm = now.get(java.util.Calendar.MONTH);

        LinearLayout k = card();
        String mn = cl(d.optString("monthName"));
        k.addView(title(Icon.TL, "Güncel Fatura" + (mn.isEmpty() ? "" : "  •  " + mn)));
        k.addView(tv(money(d.optString("amount")), 36, FG, true), lp(-2, -2, 8));
        int g = d.optInt("kesimTarihiKalanGun", -1);
        LinearLayout tr = row();
        tr.addView(kv("Kesim tarihi", co, Gravity.START), new LinearLayout.LayoutParams(0, -2, 1));
        tr.addView(kv("Kalan süre", g >= 0 ? g + " gün" : "", Gravity.END), new LinearLayout.LayoutParams(0, -2, 1));
        k.addView(tr, lp(-1, -2, 12));
        View apr = autoPayRow();
        if (apr != null) k.addView(apr, lp(-1, -2, 14));
        appear(k, 0);
        c.addView(k);

        k = card();
        k.addView(title(Icon.LIST, "Dönemler"));
        final TextView[] chips = new TextView[12];
        final String[][] per = new String[12][];
        final LinearLayout items = card();
        items.setPadding(dp(18), dp(16), dp(18), dp(16));
        final LinearLayout box = col();
        for (int r = 0; r < 3; r++) {
            LinearLayout rw = row();
            for (int j = 0; j < 4; j++) {
                final int i = r * 4 + j;
                int mm = cm - i, yy = cy;
                while (mm < 0) { mm += 12; yy--; }
                String cur = yy + String.format(java.util.Locale.US, "%02d", mm + 1);
                int pm = mm - 1, py = yy;
                if (pm < 0) { pm = 11; py--; }
                String prv = py + String.format(java.util.Locale.US, "%02d", pm + 1);
                per[i] = i == 0 ? new String[]{cur, prv, null} : new String[]{cur};
                TextView ch = tv(MSHORT[mm] + " " + (yy % 100), 13, i == 0 ? ON : FG, i == 0);
                ch.setGravity(Gravity.CENTER);
                ch.setPadding(dp(4), dp(10), dp(4), dp(10));
                ch.setBackground(rr(i == 0 ? ACC : OFF, 16));
                chips[i] = ch;
                ch.setOnClickListener(v -> {
                    for (int x = 0; x < 12; x++) {
                        chips[x].setTextColor(x == i ? ON : FG);
                        chips[x].setTypeface(null, x == i ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
                        chips[x].setBackground(rr(x == i ? ACC : OFF, 16));
                    }
                    fillInvoice(box, per[i]);
                });
                LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0, -2, 1);
                if (j > 0) cp.leftMargin = dp(6);
                rw.addView(ch, cp);
            }
            k.addView(rw, lp(-1, -2, 10));
        }
        appear(k, 1);
        c.addView(k);

        items.addView(title(Icon.DOC, "Kalemler"));
        items.addView(box, lp(-1, -2, 12));
        appear(items, 2);
        c.addView(items);
        fillInvoice(box, per[0]);
    }

    LinearLayout kv(String k, String v, int gravity) {
        LinearLayout l = col();
        l.setGravity(gravity);
        l.addView(tv(k, 13, DIM, false));
        TextView x = tv(v.isEmpty() ? "—" : v, 17, FG, false);
        x.setPadding(0, dp(2), 0, 0);
        l.addView(x);
        return l;
    }

    final int[] pk = new int[3]; // her sekmedeki seçili paket

    static List<Row> packsOf(Row r) {
        if (r.packs.isEmpty()) { List<Row> one = new ArrayList<>(); one.add(r); return one; }
        return r.packs;
    }

    /** Tek paketin içeriği: ad, kullanılan/toplam, tarih, halka. */
    View packView(Row r, int idx, int n) {
        LinearLayout c = col();
        c.setBackground(rr(SUB, 18));
        c.setPadding(dp(14), dp(14), dp(14), dp(14));
        LinearLayout hd = row();
        hd.setGravity(Gravity.CENTER_VERTICAL);
        hd.addView(tv(r.pack.isEmpty() ? r.name : r.pack, 18, FG, true), new LinearLayout.LayoutParams(0, -2, 1));
        if (n > 1) hd.addView(tv((idx + 1) + "/" + n, 12, DIM, false));
        c.addView(hd);
        LinearLayout mid = row();
        mid.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout lc = col();
        LinearLayout ut = row();
        ut.addView(kv("Kullanılan", r.used, Gravity.START), new LinearLayout.LayoutParams(0, -2, 1));
        ut.addView(kv("Toplam", r.total, Gravity.START), new LinearLayout.LayoutParams(0, -2, 1));
        lc.addView(ut);
        View ln = new View(this);
        ln.setBackgroundColor(LINE);
        lc.addView(ln, lp(-1, dp(1), 12));
        lc.addView(kv("Yenileme / Bitiş Tarihi", r.date, Gravity.START), lp(-1, -2, 12));
        mid.addView(lc, new LinearLayout.LayoutParams(0, -2, 1));
        Ring ring = new Ring(this);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(dp(124), dp(124));
        rp.leftMargin = dp(10);
        mid.addView(ring, rp);
        c.addView(mid, lp(-1, -2, 12));
        ring.set(r.unl ? 1f : r.pct < 0 ? 0f : (100 - r.pct) / 100f, "Kalan", r.left);
        if (n > 1) {
            LinearLayout vd = row();
            vd.setGravity(Gravity.CENTER);
            for (int i = 0; i < n; i++) {
                View dv = new View(this);
                dv.setBackground(rr(i == idx ? ACC : DOT, 3));
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(6), dp(6));
                p.leftMargin = p.rightMargin = dp(3);
                vd.addView(dv, p);
            }
            c.addView(vd, lp(-1, -2, 10));
        }
        return c;
    }

    /** Arkadaki kartlar + öndeki paket. dir: 0 yok, 1 aşağıdan gelir, -1 yukarıdan gelir. */
    void fillStack(android.widget.FrameLayout st, List<Row> ps, int idx, int dir) {
        st.removeAllViews();
        int n = ps.size();
        int behind = Math.min(2, n - 1);
        for (int i = behind; i >= 1; i--) {
            View b = new View(this);
            b.setBackground(rr(i == 1 ? B1 : B2, 18));
            android.widget.FrameLayout.LayoutParams p = new android.widget.FrameLayout.LayoutParams(-1, -1);
            p.topMargin = dp(8 * i);
            p.leftMargin = p.rightMargin = dp(10 * i);
            p.bottomMargin = dp(8 * (behind - i));
            st.addView(b, p);
        }
        View f = packView(ps.get(idx), idx, n);
        android.widget.FrameLayout.LayoutParams fp = new android.widget.FrameLayout.LayoutParams(-1, -2);
        fp.bottomMargin = dp(8 * behind);
        st.addView(f, fp);
        if (dir != 0) {
            f.setTranslationY(dp(dir > 0 ? 40 : -40));
            f.setScaleX(0.94f);
            f.setScaleY(0.94f);
            f.setAlpha(0f);
            f.animate().translationY(0).scaleX(1f).scaleY(1f).alpha(1f).setDuration(260)
                    .setInterpolator(new android.view.animation.DecelerateInterpolator()).start();
        }
    }

    /** Görünüm 1: her tür ayrı kart, paketler dikey kaydırılır. */
    void typeCard(final LinearLayout k, final Row r, final int ti) {
        k.removeAllViews();
        k.addView(tv(r.name, 16, FG, true));
        final List<Row> ps = packsOf(r);
        if (pk[ti] >= ps.size()) pk[ti] = 0;
        final android.widget.FrameLayout st = new android.widget.FrameLayout(this);
        st.setClipChildren(false);
        k.setClipChildren(false);
        fillStack(st, ps, pk[ti], 0);
        k.addView(st, lp(-1, -2, 12));
        if (ps.size() > 1) k.addView(tv("Diğer paketler için yukarı/aşağı kaydır", 11, DIM, false), lp(-2, -2, 10));
        if (ps.size() < 2) return;
        final float[] p0 = {0, 0};
        k.setOnTouchListener((v, e) -> {
            if (e.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                p0[0] = e.getX(); p0[1] = e.getY();
                if (e.getY() >= st.getTop() && e.getY() <= st.getBottom() && v.getParent() != null)
                    v.getParent().requestDisallowInterceptTouchEvent(true);
            } else if (e.getAction() == android.view.MotionEvent.ACTION_UP) {
                float dx = e.getX() - p0[0], dy = e.getY() - p0[1];
                if (Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > dp(40)) {
                    int d = dy < 0 ? 1 : -1;
                    pk[ti] = (pk[ti] + (d > 0 ? 1 : ps.size() - 1)) % ps.size();
                    fillStack(st, ps, pk[ti], d);
                }
            }
            return true;
        });
    }

    /** Görünüm 2: tek kartta tüm paketler, çubuklu liste. */
    void compactCard(LinearLayout k, List<Row> rows) {
        k.addView(title(Icon.CHART, "Kullanım Detayları"));
        if (rows.isEmpty()) { k.addView(tv("Kullanım verisi alınamadı", 13, DIM, false), lp(-2, -2, 8)); return; }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            k.addView(tv(r.name.toUpperCase(new java.util.Locale("tr")), 12, ACC, true), lp(-2, -2, i == 0 ? 12 : 18));
            for (Row p : packsOf(r)) {
                LinearLayout hd = row();
                hd.setGravity(Gravity.CENTER_VERTICAL);
                hd.addView(tv(p.pack.isEmpty() ? p.name : p.pack, 14, FG, false), new LinearLayout.LayoutParams(0, -2, 1));
                hd.addView(tv(p.unl ? Row.INF : p.left + (p.total.isEmpty() ? "" : " / " + p.total), 13, p.unl ? ACC : DIM, p.unl));
                k.addView(hd, lp(-1, -2, 10));
                if (!p.unl && p.pct >= 0) k.addView(bar(p.pct));
                if (!p.date.isEmpty()) k.addView(tv(p.date, 11, DIM, false), lp(-2, -2, 4));
            }
        }
    }

    void usageCard(final LinearLayout k, final List<Row> rows) { usageCard(k, rows, 0); }

    void usageCard(final LinearLayout k, final List<Row> rows, int hdir) {
        k.removeAllViews();
        k.addView(title(Icon.CHART, "Kullanım Detayları"));
        if (rows.isEmpty()) { k.addView(tv("Kullanım verisi alınamadı", 13, DIM, false), lp(-2, -2, 8)); return; }
        if (tab >= rows.size()) tab = 0;
        LinearLayout tabs = row();
        for (int i = 0; i < rows.size(); i++) {
            final int fi = i;
            TextView t = tab(rows.get(i).name, i == tab);
            t.setOnClickListener(v -> { int d = fi > tab ? 1 : -1; tab = fi; usageCard(k, rows, d); });
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) p.leftMargin = dp(8);
            tabs.addView(t, p);
        }
        k.addView(tabs, lp(-1, -2, 12));
        final List<Row> ps = packsOf(rows.get(tab));
        final int ti = Math.min(tab, 2);
        if (pk[ti] >= ps.size()) pk[ti] = 0;
        final android.widget.FrameLayout st = new android.widget.FrameLayout(this);
        st.setClipChildren(false);
        k.setClipChildren(false);
        fillStack(st, ps, pk[ti], 0);
        k.addView(st, lp(-1, -2, 14));
        if (hdir != 0) {
            st.setTranslationX(dp(hdir > 0 ? 48 : -48));
            st.setAlpha(0f);
            st.animate().translationX(0).alpha(1f).setDuration(220).start();
        }
        if (ps.size() > 1) k.addView(tv("Diğer paketler için yukarı/aşağı kaydır", 11, DIM, false), lp(-2, -2, 10));
        LinearLayout dots = row();
        dots.setGravity(Gravity.CENTER);
        for (int i = 0; i < rows.size(); i++) {
            View dv = new View(this);
            dv.setBackground(rr(i == tab ? ACC : DOT, 2));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(dp(28), dp(4));
            p.leftMargin = p.rightMargin = dp(4);
            dots.addView(dv, p);
        }
        k.addView(dots, lp(-1, -2, 14));
        final float[] p0 = {0, 0};
        k.setOnTouchListener((v, e) -> {
            switch (e.getAction()) {
                case android.view.MotionEvent.ACTION_DOWN:
                    p0[0] = e.getX(); p0[1] = e.getY();
                    // paket yığını üzerinde dikey kaydırmayı sayfa kaydırmasına bırakma
                    if (ps.size() > 1 && e.getY() >= st.getTop() && e.getY() <= st.getBottom() && v.getParent() != null)
                        v.getParent().requestDisallowInterceptTouchEvent(true);
                    return true;
                case android.view.MotionEvent.ACTION_UP: {
                    float dx = e.getX() - p0[0], dy = e.getY() - p0[1];
                    if (Math.abs(dx) > Math.abs(dy) && Math.abs(dx) > dp(56) && rows.size() > 1) {
                        int d = dx < 0 ? 1 : -1;
                        tab = (tab + (d > 0 ? 1 : rows.size() - 1)) % rows.size();
                        usageCard(k, rows, d);
                    } else if (Math.abs(dy) > dp(40) && ps.size() > 1) {
                        int d = dy < 0 ? 1 : -1;
                        pk[ti] = (pk[ti] + (d > 0 ? 1 : ps.size() - 1)) % ps.size();
                        fillStack(st, ps, pk[ti], d);
                    }
                    return true;
                }
                case android.view.MotionEvent.ACTION_CANCEL:
                    return true;
                default:
                    return true;
            }
        });
    }

    void render(JSONObject d, JSONObject cp, JSONObject cm) {
        if (body == null) return;
        lastD = d;
        body.removeAllViews();

        LinearLayout k;
        List<Row> rs = Row.parse(d);
        int lay = s.getInt("layout", 0);
        if (lay == 1 && !rs.isEmpty()) {
            for (int i = 0; i < rs.size(); i++) {
                k = card();
                typeCard(k, rs.get(i), Math.min(i, 2));
                appear(k, body.getChildCount());
                body.addView(k);
            }
        } else {
            k = card();
            if (lay == 2) compactCard(k, rs); else usageCard(k, rs);
            appear(k, body.getChildCount());
            body.addView(k);
        }

        if (cm != null && (!cl(cm.optString("startDate")).isEmpty() || !cl(cm.optString("endDate")).isEmpty())) {
            k = card();
            String lb = cl(cm.optString("commitmentLabel"));
            int rd = cm.optInt("remainingDay", -1);
            LinearLayout th = row();
            th.setGravity(Gravity.CENTER_VERTICAL);
            th.addView(title(Icon.DOC, lb.isEmpty() ? "Tarife Taahhüdünüz" : lb), new LinearLayout.LayoutParams(0, -2, 1));
            if (rd >= 0) th.addView(tv(rd + " gün kaldı", 13, DIM, false));
            k.addView(th);
            LinearLayout tr = row();
            String sl = cl(cm.optString("startDateLabel")), el = cl(cm.optString("endDateLabel"));
            tr.addView(kv(sl.isEmpty() ? "Taahhüt Başlangıç" : sl, Row.date(cm.optString("startDate"), false), Gravity.START), new LinearLayout.LayoutParams(0, -2, 1));
            tr.addView(kv(el.isEmpty() ? "Taahhüt Bitiş" : el, Row.date(cm.optString("endDate"), false), Gravity.END), new LinearLayout.LayoutParams(0, -2, 1));
            k.addView(tr, lp(-1, -2, 10));
            appear(k, body.getChildCount());
            body.addView(k);
        }

        k = card();
        k.addView(title(Icon.GIFT, "Sil Süpür"));
        int n = 0;
        if (cp != null) {
            String[] lists = {"featuredCampaignList", "silSupurExtraList"};
            for (int li = 0; li < 2; li++) {
                JSONArray a = cp.optJSONArray(lists[li]);
                if (a == null) continue;
                for (int i = 0; i < a.length(); i++) {
                    final JSONObject o = a.optJSONObject(i);
                    if (!Checker.isSilSupur(o)) continue; // ücretli teklifler gösterilmez
                    n++;
                    final boolean second = li == 1;
                    LinearLayout rw = row();
                    rw.setGravity(Gravity.CENTER_VERTICAL);
                    rw.addView(tv(Checker.title(o), 14, FG, false), new LinearLayout.LayoutParams(0, -2, 1));
                    final TextView bt = btn(o.optBoolean("activated") ? "Aktif" : "Kazı");
                    bt.setTextSize(13);
                    bt.setPadding(dp(16), dp(8), dp(16), dp(8));
                    if (o.optBoolean("activated")) bt.setAlpha(0.4f);
                    else bt.setOnClickListener(v -> {
                        bt.setAlpha(0.4f);
                        bg(() -> {
                            String msg;
                            try { msg = api.activate(o, second) ? "Hediye tanımlandı" : "Olmadı"; }
                            catch (Exception e) { msg = e.getMessage() == null ? "Hata" : e.getMessage(); }
                            final String fm = msg;
                            ui(() -> { Toast.makeText(this, fm, Toast.LENGTH_LONG).show(); load(); });
                        });
                    });
                    rw.addView(bt);
                    k.addView(rw, lp(-1, -2, 12));
                }
            }
        }
        if (n == 0) k.addView(tv("Şu an Sil Süpür hakkı yok", 13, DIM, false), lp(-2, -2, 8));
        appear(k, body.getChildCount());
        body.addView(k);

        k = card();
        if ("post".equals(d.optString("_t"))) {
            String mn = cl(d.optString("monthName")), co = cl(d.optString("cutOff")).replaceAll("\\s*\\d{1,2}:\\d{2}$", "");
            int g = d.optInt("kesimTarihiKalanGun", -1);
            LinearLayout top = row();
            top.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout lc = col();
            lc.addView(title(Icon.TL, "Güncel Fatura" + (mn.isEmpty() ? "" : "  •  " + mn)));
            lc.addView(tv(money(d.optString("amount")), 32, FG, true), lp(-2, -2, 6));
            top.addView(lc, new LinearLayout.LayoutParams(0, -2, 1));
            LinearLayout rc = col();
            rc.setGravity(Gravity.END);
            if (!co.isEmpty()) rc.addView(tv("Kesim " + co, 13, DIM, false));
            if (g >= 0) rc.addView(tv(g + " gün kaldı", 13, DIM, false), lp(-2, -2, 2));
            top.addView(rc);
            Icon ch = new Icon(this, Icon.DOWN, DIM);
            ch.setRotation(-90);
            LinearLayout.LayoutParams chp = new LinearLayout.LayoutParams(dp(22), dp(22));
            chp.leftMargin = dp(6);
            top.addView(ch, chp);
            k.addView(top);
            k.setOnClickListener(v -> billPage());
        } else {
            k.addView(title(Icon.TL, "Bakiye"));
            k.addView(tv(money(d.optString("_bal")), 32, FG, true), lp(-2, -2, 6));
        }
        appear(k, body.getChildCount());
        body.addView(k);

    }
}
