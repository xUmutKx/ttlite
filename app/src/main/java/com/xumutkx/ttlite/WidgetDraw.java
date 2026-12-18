package com.xumutkx.ttlite;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.Typeface;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import org.json.JSONObject;

/** Widget'ı tek bir bitmap olarak çizer (halka / çubuk / liste / mini). */
final class WidgetDraw {
    static final int LIST = 0, RINGS = 1, BARS = 2, MINI = 3;
    static final String[] STYLE_NAMES = {"Liste", "Halkalar", "Çubuklar", "Mini halka"};
    static final String[] BG_NAMES = {"AMOLED siyah", "Uygulama teması", "Yarı saydam", "Şeffaf"};
    static final String[] ACC_NAMES = {"Gradyan", "Beyaz", "Mavi", "Yeşil", "Turuncu"};
    static final String[] KEYS = {"data", "dakika", "sms"};
    static final String[] LABELS = {"İnternet", "Dakika", "SMS"};

    /** Bir widget'ın ayarları. */
    static final class Opt {
        int style, bg = 0, acc = 0, one = 0, mask = 7;
        boolean time = true;

        static Opt load(Store s, int id, int style) {
            Opt o = new Opt();
            o.style = style;
            String p = "w" + id + "_";
            o.bg = s.getInt(p + "bg", 0);
            o.acc = s.getInt(p + "acc", 0);
            o.one = s.getInt(p + "one", 0);
            o.mask = s.getInt(p + "mask", 7);
            o.time = s.getFlag(p + "time", true);
            if (o.mask == 0) o.mask = 7;
            return o;
        }

        void save(Store s, int id) {
            String p = "w" + id + "_";
            s.putInt(p + "bg", bg); s.putInt(p + "acc", acc); s.putInt(p + "one", one); s.putInt(p + "mask", mask); s.setFlag(p + "time", time);
        }
    }

    /** Çizime giren tek satır. */
    static final class Item { String label, value, sub; float left; boolean unl; }

    static List<Item> items(Store s) {
        List<Item> out = new ArrayList<>();
        List<Row> rows = new ArrayList<>();
        try { String snap = s.get("snap"); if (!snap.isEmpty()) rows = Row.parse(new JSONObject(snap)); } catch (Exception ignored) { }
        for (int i = 0; i < 3; i++) {
            Item it = new Item();
            it.label = LABELS[i];
            it.value = "—";
            it.sub = "";
            it.left = 0f;
            for (Row r : rows) {
                if (!KEYS[i].equals(r.key)) continue;
                String l = r.left;
                if (l.isEmpty() && !r.packs.isEmpty()) l = r.packs.get(0).left;
                it.value = l.isEmpty() ? "—" : l;
                it.unl = r.unl;
                it.left = r.unl ? 1f : r.pct < 0 ? 0f : (100 - r.pct) / 100f;
                it.sub = r.unl ? "Sınırsız" : r.packs.size() > 1 ? r.packs.size() + " paket" : r.total.isEmpty() ? "" : "/ " + r.total;
            }
            out.add(it);
        }
        return out;
    }

    static int bgColor(Opt o) {
        switch (o.bg) {
            case 1: return MainActivity.CARD;
            case 2: return 0x99000000;
            case 3: return 0x00000000;
            default: return 0xFF000000;
        }
    }

    static boolean themed(Opt o) { return o.bg == 1; }

    static int[] accent(Opt o) {
        switch (o.acc) {
            case 1: return new int[]{0xFFFFFFFF, 0xFFFFFFFF};
            case 2: return new int[]{0xFF4FC3F7, 0xFF1E88E5};
            case 3: return new int[]{0xFF69F0AE, 0xFF00C853};
            case 4: return new int[]{0xFFFFD180, 0xFFFF6D00};
            default: return new int[]{0xFF00C2E0, 0xFF5B4FCF, 0xFFE0245E};
        }
    }

    static Bitmap render(Context c, Store s, Opt o, int wdp, int hdp) {
        float d = c.getResources().getDisplayMetrics().density;
        // RemoteViews bitmap sınırı için makul boyut
        float sc = Math.min(d, Math.min(1100f / Math.max(wdp, 1), 700f / Math.max(hdp, 1)));
        sc = Math.max(sc, 1f);
        int W = Math.max(60, Math.round(wdp * sc)), H = Math.max(60, Math.round(hdp * sc));
        Bitmap b = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        float u = sc; // 1dp
        boolean th = themed(o);
        int fg = th ? MainActivity.FG : 0xFFFFFFFF, dim = th ? MainActivity.DIM : 0xFFB0B6BC, track = th ? MainActivity.LINE : 0x33FFFFFF;
        boolean shadow = o.bg >= 2;

        Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG);
        bg.setColor(bgColor(o));
        cv.drawRoundRect(new RectF(0, 0, W, H), 22 * u, 22 * u, bg);

        Paint tp = new Paint(Paint.ANTI_ALIAS_FLAG);
        if (shadow) tp.setShadowLayer(3 * u, 0, u, 0xAA000000);

        List<Item> all = items(s);
        List<Item> its = new ArrayList<>();
        if (o.style == MINI) its.add(all.get(Math.max(0, Math.min(2, o.one))));
        else for (int i = 0; i < 3; i++) if ((o.mask & (1 << i)) != 0) its.add(all.get(i));
        if (its.isEmpty()) its.add(all.get(0));

        float pad = 14 * u;
        float top = pad;
        boolean logged = s.loggedIn();
        if (o.style != MINI) {
            text(cv, tp, "TT Lite • Kalan", pad, top + 13 * u, 13 * u, fg, true, Paint.Align.LEFT);
            String t = !logged ? "Giriş yap" : o.time ? time(s) : "";
            if (!t.isEmpty()) text(cv, tp, t, W - pad, top + 13 * u, 11 * u, dim, false, Paint.Align.RIGHT);
            top += 24 * u;
        }
        float areaH = H - top - pad;
        int[] ac = accent(o);
        int n = its.size();

        if (o.style == LIST) {
            float cw = (W - 2 * pad) / n;
            float vs = Math.min(22 * u, Math.min(areaH * 0.38f, cw * 0.24f));
            float y0 = top + (areaH - (vs + 30 * u)) / 2f;
            for (int i = 0; i < n; i++) {
                Item it = its.get(i);
                float x = pad + i * cw;
                text(cv, tp, it.label, x, y0 + 12 * u, 12 * u, dim, false, Paint.Align.LEFT);
                fit(cv, tp, it.unl ? "∞" : it.value, x, y0 + 14 * u + vs, vs, cw - 6 * u, fg, true, Paint.Align.LEFT);
                text(cv, tp, it.sub, x, y0 + 30 * u + vs, 11 * u, dim, false, Paint.Align.LEFT);
            }
        } else if (o.style == BARS) {
            float rowH = areaH / n;
            for (int i = 0; i < n; i++) {
                Item it = its.get(i);
                float y = top + i * rowH;
                float ts = Math.min(15 * u, rowH * 0.32f);
                text(cv, tp, it.label, pad, y + ts, ts * 0.85f, dim, false, Paint.Align.LEFT);
                fit(cv, tp, (it.unl ? "∞" : it.value) + (it.sub.isEmpty() || it.unl ? "" : "  " + it.sub), W - pad, y + ts, ts, W * 0.6f, fg, true, Paint.Align.RIGHT);
                float bh = Math.max(4 * u, Math.min(10 * u, rowH * 0.18f)), by = y + ts + 6 * u;
                Paint tr = new Paint(Paint.ANTI_ALIAS_FLAG);
                tr.setColor(track);
                RectF rf = new RectF(pad, by, W - pad, by + bh);
                cv.drawRoundRect(rf, bh / 2, bh / 2, tr);
                float lw = (W - 2 * pad) * Math.max(0f, Math.min(1f, it.left));
                if (lw > 0) {
                    Paint fp = new Paint(Paint.ANTI_ALIAS_FLAG);
                    fp.setShader(new LinearGradient(pad, 0, W - pad, 0, ac, null, Shader.TileMode.CLAMP));
                    cv.drawRoundRect(new RectF(pad, by, pad + Math.max(lw, bh), by + bh), bh / 2, bh / 2, fp);
                }
            }
        } else { // RINGS, MINI
            float cw = (W - 2 * pad) / n;
            float labelH = 16 * u;
            float dia = Math.min(cw - 8 * u, areaH - labelH - 4 * u);
            dia = Math.max(dia, 30 * u);
            float cy = top + (areaH - labelH) / 2f;
            for (int i = 0; i < n; i++) {
                Item it = its.get(i);
                float cx = pad + cw * i + cw / 2f;
                float sw = Math.max(4 * u, dia * 0.085f);
                RectF r = new RectF(cx - dia / 2 + sw / 2, cy - dia / 2 + sw / 2, cx + dia / 2 - sw / 2, cy + dia / 2 - sw / 2);
                Paint rp = new Paint(Paint.ANTI_ALIAS_FLAG);
                rp.setStyle(Paint.Style.STROKE);
                rp.setStrokeWidth(sw);
                rp.setColor(track);
                cv.drawArc(r, 0, 360, false, rp);
                float sweep = 360f * Math.max(0f, Math.min(1f, it.left));
                if (sweep > 0) {
                    int[] cols = new int[ac.length + 1];
                    System.arraycopy(ac, 0, cols, 0, ac.length);
                    cols[ac.length] = ac[0];
                    SweepGradient g = new SweepGradient(cx, cy, cols, null);
                    Matrix m = new Matrix(); m.setRotate(-90, cx, cy); g.setLocalMatrix(m);
                    rp.setShader(g);
                    rp.setStrokeCap(Paint.Cap.ROUND);
                    cv.drawArc(r, -90, sweep, false, rp);
                }
                float inner = dia - 2 * sw - 8 * u;
                float vs = it.unl ? inner * 0.5f : Math.min(inner * 0.28f, 22 * u);
                if (o.style == MINI && !it.unl) {
                    text(cv, tp, "Kalan", cx, cy - vs * 0.35f, Math.max(9 * u, vs * 0.5f), dim, false, Paint.Align.CENTER);
                    fit(cv, tp, it.value, cx, cy + vs * 0.85f, vs, inner, fg, true, Paint.Align.CENTER);
                } else fit(cv, tp, it.unl ? "∞" : it.value, cx, cy + vs * 0.36f, vs, inner, fg, true, Paint.Align.CENTER);
                text(cv, tp, it.label, cx, cy + dia / 2 + labelH - 2 * u, 12 * u, dim, false, Paint.Align.CENTER);
            }
        }
        return b;
    }

    static String time(Store s) {
        String t = s.get("snapT");
        if (t.isEmpty()) return "";
        try {
            Calendar k = Calendar.getInstance();
            k.setTimeInMillis(Long.parseLong(t));
            return String.format(Locale.US, "%02d:%02d", k.get(Calendar.HOUR_OF_DAY), k.get(Calendar.MINUTE));
        } catch (Exception e) { return ""; }
    }

    private static void text(Canvas c, Paint p, String t, float x, float y, float size, int color, boolean bold, Paint.Align a) {
        if (t == null || t.isEmpty()) return;
        p.setShader(null);
        p.setTextSize(size);
        p.setColor(color);
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextAlign(a);
        c.drawText(t, x, y, p);
    }

    private static void fit(Canvas c, Paint p, String t, float x, float y, float size, float maxW, int color, boolean bold, Paint.Align a) {
        p.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        p.setTextSize(size);
        while (p.measureText(t) > maxW && p.getTextSize() > 8) p.setTextSize(p.getTextSize() - 1);
        text(c, p, t, x, y, p.getTextSize(), color, bold, a);
    }
}
