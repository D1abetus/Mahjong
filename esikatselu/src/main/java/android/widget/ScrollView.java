package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import esikatselu.Js;

public class ScrollView extends FrameLayout {
    private int scrollY;
    private boolean fill;
    public void setFillViewport(boolean b) { fill = b; }
    public ScrollView(Context c) { super(c); }
    @Override protected ViewGroup.LayoutParams defaultParams() { return new LayoutParams(-1, -2); }
    @Override protected void onMeasure(int w, int h) { super.onMeasure(w, MeasureSpec.UNSPECIFIED); setMeasuredDimension(measuredW, resolve(measuredH, h, false));
        for (View v : children) {
            if (fill && v.getMeasuredHeight() < measuredH) v.measure(MeasureSpec.make(v.getMeasuredWidth(), MeasureSpec.EXACTLY), MeasureSpec.make(measuredH, MeasureSpec.EXACTLY));
        }
    }
    @Override protected void onLayout() { super.onLayout(); scrollTo(0, scrollY); }
    public int getScrollY() { return scrollY; }
    public void scrollTo(int x, int y) {
        int max = children.isEmpty() ? 0 : Math.max(0, children.get(0).getMeasuredHeight() - height);
        scrollY = Math.max(0, Math.min(max, y));
        for (View v : children) v.top = -scrollY;
        invalidate();
    }
    @Override protected void dispatchDraw(Canvas c) {
        c.save();
        Js.clip(c.c, width, height);
        super.dispatchDraw(c);
        c.restore();
    }
}
