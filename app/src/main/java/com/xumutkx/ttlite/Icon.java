package com.xumutkx.ttlite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Kodla çizilen basit ikonlar: yenile, çark, geri. */
final class Icon extends View {
    static final int REFRESH = 0, GEAR = 1, BACK = 2, TL = 3, GIFT = 4, CHART = 5, DOC = 6, CARD = 7, LIST = 8, DOWN = 9, UP = 10;
    private final int type;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF r = new RectF();

    Icon(Context c, int type, int color) {
        super(c);
        this.type = type;
        p.setColor(color);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth() - getPaddingLeft() - getPaddingRight(), h = getHeight() - getPaddingTop() - getPaddingBottom();
        float s = Math.min(w, h), cx = getPaddingLeft() + w / 2f, cy = getPaddingTop() + h / 2f;
        float u = s / 24f; // 24 birimlik ızgara
        p.setStrokeWidth(2f * u);
        path.reset();
        if (type == REFRESH) {
            p.setStyle(Paint.Style.STROKE);
            r.set(cx - 7 * u, cy - 7 * u, cx + 7 * u, cy + 7 * u);
            c.drawArc(r, -60, 300, false, p);
            // ok ucu, yayın başında (sağ üst)
            double a = Math.toRadians(-60);
            float ex = cx + (float) (7 * u * Math.cos(a)), ey = cy + (float) (7 * u * Math.sin(a));
            p.setStyle(Paint.Style.FILL);
            path.moveTo(ex + 3.2f * u, ey - 3.6f * u);
            path.lineTo(ex + 1.4f * u, ey + 2.6f * u);
            path.lineTo(ex - 3.4f * u, ey - 1.6f * u);
            path.close();
            c.drawPath(path, p);
        } else if (type == GEAR) {
            p.setStyle(Paint.Style.FILL);
            int teeth = 8;
            float ro = 9.5f * u, ri = 7f * u;
            for (int i = 0; i < teeth * 4; i++) {
                double a = Math.PI * 2 * i / (teeth * 4) - Math.PI / 2;
                float rad = (i % 4 == 0 || i % 4 == 1) ? ro : ri;
                float x = cx + (float) (rad * Math.cos(a)), y = cy + (float) (rad * Math.sin(a));
                if (i == 0) path.moveTo(x, y); else path.lineTo(x, y);
            }
            path.close();
            path.addCircle(cx, cy, 3.2f * u, Path.Direction.CCW);
            path.setFillType(Path.FillType.EVEN_ODD);
            c.drawPath(path, p);
        } else if (type == BACK) {
            p.setStyle(Paint.Style.STROKE);
            path.moveTo(cx + 4 * u, cy - 7 * u);
            path.lineTo(cx - 3 * u, cy);
            path.lineTo(cx + 4 * u, cy + 7 * u);
            c.drawPath(path, p);
        } else if (type == TL) {
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            p.setTextSize(s * 1.1f);
            c.drawText("\u20BA", cx, cy + s * 0.38f, p);
        } else if (type == GIFT) {
            p.setStyle(Paint.Style.STROKE);
            r.set(cx - 8 * u, cy - 1 * u, cx + 8 * u, cy + 9 * u);
            c.drawRoundRect(r, 1.5f * u, 1.5f * u, p);
            r.set(cx - 9.5f * u, cy - 5 * u, cx + 9.5f * u, cy - 1 * u);
            c.drawRoundRect(r, 1.2f * u, 1.2f * u, p);
            c.drawLine(cx, cy - 5 * u, cx, cy + 9 * u, p);
            c.drawCircle(cx - 3.2f * u, cy - 7.6f * u, 2.4f * u, p);
            c.drawCircle(cx + 3.2f * u, cy - 7.6f * u, 2.4f * u, p);
        } else if (type == CHART) {
            p.setStyle(Paint.Style.FILL);
            r.set(cx - 8 * u, cy + 1 * u, cx - 4 * u, cy + 8 * u); c.drawRoundRect(r, u, u, p);
            r.set(cx - 2 * u, cy - 4 * u, cx + 2 * u, cy + 8 * u); c.drawRoundRect(r, u, u, p);
            r.set(cx + 4 * u, cy - 9 * u, cx + 8 * u, cy + 8 * u); c.drawRoundRect(r, u, u, p);
        } else if (type == DOC) {
            p.setStyle(Paint.Style.STROKE);
            r.set(cx - 6.5f * u, cy - 9 * u, cx + 6.5f * u, cy + 9 * u);
            c.drawRoundRect(r, 2 * u, 2 * u, p);
            c.drawLine(cx - 3 * u, cy - 3.5f * u, cx + 3 * u, cy - 3.5f * u, p);
            c.drawLine(cx - 3 * u, cy + 0.5f * u, cx + 3 * u, cy + 0.5f * u, p);
            c.drawLine(cx - 3 * u, cy + 4.5f * u, cx + 1 * u, cy + 4.5f * u, p);
        } else if (type == CARD) {
            p.setStyle(Paint.Style.STROKE);
            r.set(cx - 9.5f * u, cy - 6.5f * u, cx + 9.5f * u, cy + 6.5f * u);
            c.drawRoundRect(r, 2.5f * u, 2.5f * u, p);
            c.drawLine(cx - 9.5f * u, cy - 2 * u, cx + 9.5f * u, cy - 2 * u, p);
            c.drawLine(cx - 6 * u, cy + 3 * u, cx - 1 * u, cy + 3 * u, p);
        } else if (type == LIST) {
            p.setStyle(Paint.Style.STROKE);
            for (int i = -1; i <= 1; i++) {
                float y = cy + i * 5.5f * u;
                c.drawLine(cx - 3 * u, y, cx + 8.5f * u, y, p);
                p.setStyle(Paint.Style.FILL);
                c.drawCircle(cx - 7.5f * u, y, 1.4f * u, p);
                p.setStyle(Paint.Style.STROKE);
            }
        } else {
            p.setStyle(Paint.Style.STROKE);
            float d = type == DOWN ? 1 : -1;
            path.moveTo(cx - 6 * u, cy - 2.5f * u * d);
            path.lineTo(cx, cy + 3.5f * u * d);
            path.lineTo(cx + 6 * u, cy - 2.5f * u * d);
            c.drawPath(path, p);
        }
    }
}
