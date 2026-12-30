package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
public class RippleDrawable extends Drawable {
    private final Drawable content, press;
    public RippleDrawable(ColorStateList color, Drawable content, Drawable mask) {
        this.content = content;
        ((GradientDrawable) mask).setColor(color.getDefaultColor());
        press = mask;
    }
    @Override public void draw(Canvas c, int w, int h, boolean pressed) {
        content.draw(c, w, h, false);
        if (pressed) press.draw(c, w, h, false);
    }
}
