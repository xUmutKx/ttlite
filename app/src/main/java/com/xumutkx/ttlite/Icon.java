package com.xumutkx.ttlite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Kodla çizilen basit ikonlar: yenile, çark, geri. */
final class Icon extends View {
    static final int REFRESH = 0, GEAR = 1, BACK = 2;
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
        } else {
            p.setStyle(Paint.Style.STROKE);
            path.moveTo(cx + 4 * u, cy - 7 * u);
            path.lineTo(cx - 3 * u, cy);
            path.lineTo(cx + 4 * u, cy + 7 * u);
            c.drawPath(path, p);
        }
    }
}
