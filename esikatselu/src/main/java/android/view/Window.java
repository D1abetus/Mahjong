package android.view;

import android.content.Context;
import android.graphics.drawable.Drawable;
public class Window {
    public Drawable background;
    public View getDecorView() { return new View(new Context()); }
    public void setBackgroundDrawable(Drawable d) { background = d; }
}
