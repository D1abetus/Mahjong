package android.view;

import android.content.Context;
import android.graphics.Canvas;
import java.util.ArrayList;
import java.util.List;

public abstract class ViewGroup extends View {
    public static class LayoutParams {
        public static final int MATCH_PARENT = -1, WRAP_CONTENT = -2;
        public int width, height;
        public LayoutParams(int w, int h) { width = w; height = h; }
    }
    public static class MarginLayoutParams extends LayoutParams {
        public int leftMargin, topMargin, rightMargin, bottomMargin;
        public MarginLayoutParams(int w, int h) { super(w, h); }
    }

    protected final List<View> children = new ArrayList<>();
    public ViewGroup(Context c) { super(c); }
    protected abstract LayoutParams defaultParams();
    public void addView(View v) { addView(v, v.params != null ? v.params : defaultParams()); }
    public void addView(View v, LayoutParams p) { v.params = p; v.parent = this; children.add(v); requestLayout(); }
    public int getChildCount() { return children.size(); }
    public View getChildAt(int i) { return children.get(i); }

    protected static int childSpec(int parentSpec, int used, int wanted) {
        int mode = MeasureSpec.mode(parentSpec), size = Math.max(0, MeasureSpec.size(parentSpec) - used);
        if (wanted >= 0) return MeasureSpec.make(wanted, MeasureSpec.EXACTLY);
        if (mode == MeasureSpec.UNSPECIFIED) return MeasureSpec.UNSPECIFIED;
        if (wanted == LayoutParams.MATCH_PARENT) return MeasureSpec.make(size, mode);
        return MeasureSpec.make(size, MeasureSpec.AT_MOST);
    }
    protected static void place(View v, int l, int t) { v.layout(l, t, l + v.getMeasuredWidth(), t + v.getMeasuredHeight()); }

    @Override protected void dispatchDraw(Canvas c) {
        for (View v : children) {
            c.save();
            c.translate(v.left, v.top);
            v.draw(c);
            c.restore();
        }
    }
    @Override public View dispatchDown(float x, float y) {
        for (int i = children.size() - 1; i >= 0; i--) {
            View v = children.get(i);
            float cx = x - v.left, cy = y - v.top;
            if (cx < 0 || cy < 0 || cx >= v.getWidth() || cy >= v.getHeight()) continue;
            View hit = v.dispatchDown(cx, cy);
            if (hit != null) return hit;
        }
        return super.dispatchDown(x, y);
    }
}
