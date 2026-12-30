package android.view;

import android.graphics.Insets;
public class WindowInsets {
    private final Insets i;
    public WindowInsets(Insets i) { this.i = i; }
    public Insets getInsets(int types) { return i; }
    public int getSystemWindowInsetLeft() { return i.left; }
    public int getSystemWindowInsetTop() { return i.top; }
    public int getSystemWindowInsetRight() { return i.right; }
    public int getSystemWindowInsetBottom() { return i.bottom; }
    public static class Type {
        public static int systemBars() { return 1; }
        public static int displayCutout() { return 2; }
    }
}
