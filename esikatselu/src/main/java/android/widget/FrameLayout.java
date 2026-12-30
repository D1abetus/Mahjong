package android.widget;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

public class FrameLayout extends ViewGroup {
    public static class LayoutParams extends ViewGroup.MarginLayoutParams {
        public int gravity;
        public LayoutParams(int w, int h) { super(w, h); }
        public LayoutParams(int w, int h, int gravity) { super(w, h); this.gravity = gravity; }
    }
    public FrameLayout(Context c) { super(c); }
    @Override protected ViewGroup.LayoutParams defaultParams() { return new LayoutParams(-1, -1); }
    @Override protected void onMeasure(int w, int h) {
        int mw = 0, mh = 0;
        for (View v : children) {
            v.measure(childSpec(w, paddingLeft + paddingRight, v.params.width), childSpec(h, paddingTop + paddingBottom, v.params.height));
            mw = Math.max(mw, v.getMeasuredWidth());
            mh = Math.max(mh, v.getMeasuredHeight());
        }
        setMeasuredDimension(resolve(mw + paddingLeft + paddingRight, w, false), resolve(mh + paddingTop + paddingBottom, h, false));
    }
    @Override protected void onLayout() {
        for (View v : children) {
            int g = v.params instanceof LayoutParams ? ((LayoutParams) v.params).gravity : 0;
            int fw = width - paddingLeft - paddingRight, fh = height - paddingTop - paddingBottom;
            int x = (g & Gravity.CENTER_HORIZONTAL) != 0 ? (fw - v.getMeasuredWidth()) / 2 : 0;
            int y = (g & Gravity.CENTER_VERTICAL) != 0 ? (fh - v.getMeasuredHeight()) / 2 : 0;
            place(v, paddingLeft + x, paddingTop + y);
        }
    }
}
