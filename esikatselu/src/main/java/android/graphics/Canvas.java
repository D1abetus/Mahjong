package android.graphics;

import esikatselu.Js;
import org.teavm.jso.canvas.CanvasRenderingContext2D;

public class Canvas {
    public final CanvasRenderingContext2D c;
    public Canvas(CanvasRenderingContext2D c) { this.c = c; }
    public Canvas(Bitmap b) { c = Js.context(b.element); }
    public void save() { c.save(); }
    public void restore() { c.restore(); }
    public void clipRect(float l, float t, float r, float b) { c.beginPath(); c.rect(l, t, r - l, b - t); c.clip(); }
    public void translate(float x, float y) { c.translate(x, y); }
    public void scale(float x, float y) { c.scale(x, y); }
    public void scale(float x, float y, float px, float py) { c.translate(px, py); c.scale(x, y); c.translate(-px, -py); }
    public void rotate(float deg) { c.rotate(Math.toRadians(deg)); }
    public void rotate(float deg, float px, float py) { c.translate(px, py); rotate(deg); c.translate(-px, -py); }

    private void paint(Paint p) {
        if (p.style == Paint.Style.FILL) {
            c.setFillStyle(Color.css(p.color));
            c.fill();
        } else {
            c.setStrokeStyle(Color.css(p.color));
            c.setLineWidth(p.strokeWidth);
            c.setLineCap(p.cap == Paint.Cap.ROUND ? "round" : "butt");
            c.stroke();
        }
    }

    public void drawRoundRect(RectF r, float rx, float ry, Paint p) { drawRoundRect(r.left, r.top, r.right, r.bottom, rx, ry, p); }
    public void drawRoundRect(float l, float t, float r, float b, float rx, float ry, Paint p) {
        Js.roundRect(c, l, t, r - l, b - t, rx);
        paint(p);
    }
    public void drawCircle(float x, float y, float r, Paint p) { Js.ellipse(c, x, y, r, r); paint(p); }
    public void drawOval(float l, float t, float r, float b, Paint p) {
        Js.ellipse(c, (l + r) / 2, (t + b) / 2, (r - l) / 2, (b - t) / 2);
        paint(p);
    }
    public void drawLine(float x, float y, float x2, float y2, Paint p) {
        c.beginPath();
        c.moveTo(x, y);
        c.lineTo(x2, y2);
        paint(p);
    }
    public void drawPath(Path path, Paint p) { path.trace(c); paint(p); }
    public void drawText(String s, float x, float y, Paint p) {
        Js.text(c, s, x, y, p.typeface.css(p.textSize), Color.css(p.color), p.align == Paint.Align.CENTER ? "center" : "left");
    }
    public void drawBitmap(Bitmap b, float x, float y, Paint p) { Js.image(c, b.element, x, y, Color.alpha(p.color) / 255.0); }
}
