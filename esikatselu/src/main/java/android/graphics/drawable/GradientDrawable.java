package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.Color;
import esikatselu.Js;

public class GradientDrawable extends Drawable {
    public enum Orientation { TOP_BOTTOM }
    private int[] colors = {0, 0};
    private float radius, stroke;
    private int strokeColor;
    public GradientDrawable() { }
    public GradientDrawable(Orientation o, int[] colors) { this.colors = colors; }
    public void setColor(int c) { colors = new int[]{c, c}; }
    public void setCornerRadius(float r) { radius = r; }
    public void setStroke(int w, int c) { stroke = w; strokeColor = c; }
    @Override public void draw(Canvas c, int w, int h, boolean pressed) {
        float s = stroke / 2;
        Js.roundRect(c.c, s, s, w - stroke, h - stroke, radius);
        Js.fillGradient(c.c, h, Color.css(colors[0]), Color.css(colors[1]));
        if (stroke > 0) {
            c.c.setStrokeStyle(Color.css(strokeColor));
            c.c.setLineWidth(stroke);
            c.c.stroke();
        }
    }
}
