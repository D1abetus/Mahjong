package android.graphics.drawable;

import android.graphics.Canvas;
public abstract class Drawable {
    public abstract void draw(Canvas c, int w, int h, boolean pressed);
    public int inset() { return 0; }
}
