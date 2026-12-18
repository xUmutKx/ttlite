package com.xumutkx.ttlite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.SweepGradient;
import android.view.View;

/** Kalan miktar halkası (resmi uygulamadaki gibi, AMOLED). */
final class Ring extends View {
    private final Paint bg = new Paint(Paint.ANTI_ALIAS_FLAG), fg = new Paint(Paint.ANTI_ALIAS_FLAG), t1 = new Paint(Paint.ANTI_ALIAS_FLAG), t2 = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float sweep = 0f; // kalan oranı 0..1
    private String label = "Kalan", value = "";
    private final float d;

    Ring(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        bg.setStyle(Paint.Style.STROKE); bg.setStrokeWidth(10 * d); bg.setColor(MainActivity.LINE);
        fg.setStyle(Paint.Style.STROKE); fg.setStrokeWidth(10 * d); fg.setStrokeCap(Paint.Cap.ROUND);
        t1.setColor(MainActivity.DIM); t1.setTextSize(14 * d); t1.setTextAlign(Paint.Align.CENTER);
        t2.setColor(MainActivity.FG); t2.setTextSize(20 * d); t2.setTextAlign(Paint.Align.CENTER); t2.setFakeBoldText(true);
    }

    void set(float leftRatio, String label, String value) {
        this.label = label; this.value = value == null ? "" : value;
        float to = Math.max(0f, Math.min(1f, leftRatio));
        android.animation.ValueAnimator a = android.animation.ValueAnimator.ofFloat(0f, to);
        a.setDuration(800);
        a.setInterpolator(new android.view.animation.DecelerateInterpolator());
        a.addUpdateListener(x -> { sweep = (float) x.getAnimatedValue(); invalidate(); });
        a.start();
    }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        float p = fg.getStrokeWidth() / 2 + d;
        r.set(p, p, w - p, h - p);
        SweepGradient g = new SweepGradient(w / 2f, h / 2f, new int[]{0xFF00C2E0, 0xFF5B4FCF, 0xFFE0245E, 0xFF00C2E0}, new float[]{0f, 0.55f, 0.85f, 1f});
        Matrix m = new Matrix(); m.setRotate(-90, w / 2f, h / 2f); g.setLocalMatrix(m);
        fg.setShader(g);
        float tw = w - 2 * fg.getStrokeWidth() - 12 * d;
        t2.setTextSize(("∞".equals(value) ? 40 : 20) * d);
        while (t2.measureText(value) > tw && t2.getTextSize() > 10 * d) t2.setTextSize(t2.getTextSize() - d);
    }

    @Override protected void onDraw(Canvas c) {
        c.drawArc(r, 0, 360, false, bg);
        if (sweep > 0) c.drawArc(r, -90, 360 * sweep, false, fg);
        float cy = getHeight() / 2f;
        c.drawText(label, getWidth() / 2f, cy - 6 * d, t1);
        float tw = getWidth() - 2 * fg.getStrokeWidth() - 12 * d;
        while (t2.measureText(value) > tw && t2.getTextSize() > 10 * d) t2.setTextSize(t2.getTextSize() - d);
        c.drawText(value, getWidth() / 2f, cy + 20 * d, t2);
    }
}
