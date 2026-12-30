package android.graphics.drawable;

import android.graphics.Canvas;
public class InsetDrawable extends Drawable {
    private final Drawable inner;
    private final int inset;
    public InsetDrawable(Drawable inner, int inset) { this.inner = inner; this.inset = inset; }
    @Override public int inset() { return inset; }
    @Override public void draw(Canvas c, int w, int h, boolean pressed) {
        c.save();
        c.translate(inset, inset);
        inner.draw(c, w - 2 * inset, h - 2 * inset, pressed);
        c.restore();
    }
}
