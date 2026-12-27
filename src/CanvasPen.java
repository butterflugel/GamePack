package com.butterflugel.gamepack;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;

final class CanvasPen implements Pen {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final int[] colors;
    Canvas canvas;

    CanvasPen(int[] colors) {
        this.colors = colors;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setStrokeCap(Paint.Cap.ROUND);
    }

    public int text() { return colors[0]; }
    public int muted() { return colors[1]; }
    public int line() { return colors[2]; }
    public int accent() { return colors[3]; }
    public int surface() { return colors[4]; }
    public int back() { return colors[5]; }
    public int danger() { return colors[6]; }

    private Paint fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        return paint;
    }

    private Paint stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(width);
        paint.setColor(color);
        return paint;
    }

    public void rect(float x, float y, float w, float h, float radius, int color) {
        canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, fill(color));
    }

    public void frame(float x, float y, float w, float h, float radius, float width, int color) {
        canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, stroke(color, width));
    }

    public void circle(float x, float y, float r, int color) { canvas.drawCircle(x, y, r, fill(color)); }

    public void line(float x1, float y1, float x2, float y2, float width, int color) {
        canvas.drawLine(x1, y1, x2, y2, stroke(color, width));
    }

    public void poly(int color, float... points) {
        path.reset();
        path.moveTo(points[0], points[1]);
        for (int i = 2; i < points.length; i += 2) path.lineTo(points[i], points[i + 1]);
        path.close();
        canvas.drawPath(path, fill(color));
    }

    private void shade(float x, float y, float r, float cx, float cy, float reach, int[] colors, float[] stops) {
        fill(0xFF000000).setShader(new RadialGradient(cx, cy, reach, colors, stops, Shader.TileMode.CLAMP));
        canvas.drawCircle(x, y, r, paint);
        paint.setShader(null);
    }

    private int mix(int color, int toward, float part) {
        int out = 0xFF000000;
        for (int shift = 0; shift < 24; shift += 8) {
            int a = color >> shift & 255, b = toward >> shift & 255;
            out |= Math.round(a + (b - a) * part) << shift;
        }
        return out;
    }

    public void sphere(float x, float y, float r, int color) {
        if (r <= 0) return;
        shade(x, y, r, x - r * .35f, y - r * .4f, r * 1.6f,
                new int[]{mix(color, 0xFFFFFFFF, .45f), color, mix(color, 0xFF000000, .45f)}, new float[]{0, .45f, 1});
    }

    public void gloss(float x, float y, float r) {
        if (r <= 0) return;
        shade(x, y, r, x, y, r, new int[]{0x00000000, 0x00000000, 0x66000000}, new float[]{0, .65f, 1});
        shade(x, y, r, x - r * .4f, y - r * .45f, r * .7f, new int[]{0x99FFFFFF, 0x00FFFFFF}, new float[]{0, 1});
    }

    public void write(String value, float x, float y, float size, int color) {
        fill(color).setTextSize(size);
        canvas.drawText(value, x, y - (paint.ascent() + paint.descent()) / 2, paint);
    }
}
