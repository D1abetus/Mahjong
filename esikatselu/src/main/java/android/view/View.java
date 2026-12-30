package android.view;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import esikatselu.Host;

public class View {
    public static final int SYSTEM_UI_FLAG_LAYOUT_STABLE = 0, SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN = 0,
            SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION = 0, SYSTEM_UI_FLAG_LIGHT_STATUS_BAR = 0,
            SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR = 0, IMPORTANT_FOR_ACCESSIBILITY_NO = 2,
            ACCESSIBILITY_LIVE_REGION_POLITE = 1;

    public interface OnClickListener { void onClick(View v); }
    public interface OnApplyWindowInsetsListener { WindowInsets onApplyWindowInsets(View v, WindowInsets in); }

    public static class MeasureSpec {
        public static final int UNSPECIFIED = 0, EXACTLY = 1 << 30, AT_MOST = 2 << 30;
        public static int make(int size, int mode) { return Math.max(0, size) | mode; }
        public static int mode(int spec) { return spec & (3 << 30); }
        public static int size(int spec) { return spec & ~(3 << 30); }
    }

    protected final Context context;
    protected int paddingLeft, paddingTop, paddingRight, paddingBottom, minHeight;
    public int left, top;
    protected int width, height, measuredW, measuredH;
    public ViewGroup.LayoutParams params;
    public ViewGroup parent;
    protected Drawable background;
    private OnClickListener click;
    private OnApplyWindowInsetsListener insets;
    private boolean clickable, enabled = true;
    private float alpha = 1;
    public boolean pressed;

    public View(Context c) { context = c; }
    public Context getContext() { return context; }
    public Resources getResources() { return context.getResources(); }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public ViewGroup getParent() { return parent; }
    public void setPadding(int l, int t, int r, int b) { paddingLeft = l; paddingTop = t; paddingRight = r; paddingBottom = b; requestLayout(); }
    public void setBackground(Drawable d) { background = d; invalidate(); }
    public void setBackgroundColor(int color) {
        android.graphics.drawable.GradientDrawable d = new android.graphics.drawable.GradientDrawable();
        d.setColor(color);
        setBackground(d);
    }
    public void setLayoutParams(ViewGroup.LayoutParams p) { params = p; requestLayout(); }
    public void setMinHeight(int h) { minHeight = h; }
    public void setOnClickListener(OnClickListener l) { click = l; clickable = true; }
    public void setClickable(boolean b) { clickable = b; }
    public void setFocusable(boolean b) { }
    public void setSelected(boolean b) { }
    public void setEnabled(boolean b) { enabled = b; }
    public boolean isEnabled() { return enabled; }
    public void setAlpha(float a) { alpha = a; invalidate(); }
    public void setContentDescription(CharSequence s) { }
    public void setImportantForAccessibility(int i) { }
    public void setAccessibilityLiveRegion(int i) { }
    public void setSystemUiVisibility(int i) { }
    public boolean performHapticFeedback(int kind) { return true; }
    public void setOnApplyWindowInsetsListener(OnApplyWindowInsetsListener l) { insets = l; }
    public void dispatchInsets(WindowInsets in) { if (insets != null) insets.onApplyWindowInsets(this, in); }
    public void invalidate() { Host.invalidate(); }
    public void postInvalidateOnAnimation() { Host.invalidate(); }
    public void requestLayout() { Host.requestLayout(); }
    public void post(Runnable r) { Host.afterLayout(r); }

    public final void measure(int w, int h) { onMeasure(w, h); }
    protected void onMeasure(int w, int h) {
        setMeasuredDimension(resolve(paddingLeft + paddingRight, w, true), resolve(minHeight, h, true));
    }
    protected static int resolve(int want, int spec, boolean fill) {
        int mode = MeasureSpec.mode(spec), size = MeasureSpec.size(spec);
        if (mode == MeasureSpec.EXACTLY) return size;
        if (mode == MeasureSpec.AT_MOST) return fill ? size : Math.min(want, size);
        return want;
    }
    protected void setMeasuredDimension(int w, int h) { measuredW = w; measuredH = h; }
    public int getMeasuredWidth() { return measuredW; }
    public int getMeasuredHeight() { return measuredH; }
    public void layout(int l, int t, int r, int b) {
        left = l;
        top = t;
        int ow = width, oh = height;
        width = r - l;
        height = b - t;
        if (ow != width || oh != height) onSizeChanged(width, height, ow, oh);
        onLayout();
    }
    protected void onLayout() { }
    protected void onSizeChanged(int w, int h, int ow, int oh) { }

    public void draw(Canvas c) {
        c.save();
        if (alpha < 1) c.c.setGlobalAlpha(alpha);
        if (background != null) background.draw(c, width, height, pressed);
        onDraw(c);
        dispatchDraw(c);
        c.restore();
    }
    protected void onDraw(Canvas c) { }
    protected void dispatchDraw(Canvas c) { }

    /** Etsii päällimmäisen kosketusta käsittelevän näkymän; palauttaa null, jos sellaista ei ole. */
    public View dispatchDown(float x, float y) { return onTouchEvent(new MotionEvent(MotionEvent.ACTION_DOWN, x, y)) ? this : null; }
    public boolean onTouchEvent(MotionEvent e) {
        if (!clickable) return false;
        if (e.getActionMasked() >= MotionEvent.ACTION_POINTER_DOWN || e.getActionMasked() == MotionEvent.ACTION_MOVE) return true;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) pressed = enabled;
        else {
            boolean fire = pressed && e.getActionMasked() == MotionEvent.ACTION_UP
                    && e.getX() >= 0 && e.getY() >= 0 && e.getX() < width && e.getY() < height;
            pressed = false;
            if (fire) performClick();
        }
        invalidate();
        return true;
    }
    public boolean performClick() {
        if (click == null) return false;
        click.onClick(this);
        return true;
    }
}
