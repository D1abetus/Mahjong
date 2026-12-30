package android.widget;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;

public class LinearLayout extends ViewGroup {
    public static final int HORIZONTAL = 0, VERTICAL = 1;
    public static class LayoutParams extends ViewGroup.MarginLayoutParams {
        public float weight;
        public int gravity;
        public LayoutParams(int w, int h) { super(w, h); }
        public LayoutParams(int w, int h, float weight) { super(w, h); this.weight = weight; }
    }
    private boolean vertical;
    private int gravity;
    public LinearLayout(Context c) { super(c); }
    public void setOrientation(int o) { vertical = o == VERTICAL; }
    public void setGravity(int g) { gravity = g; }
    @Override protected ViewGroup.LayoutParams defaultParams() { return new LayoutParams(vertical ? -1 : -2, -2); }

    @Override protected void onMeasure(int w, int h) {
        int pw = paddingLeft + paddingRight, ph = paddingTop + paddingBottom;
        int used = vertical ? ph : pw, cross = 0;
        float weights = 0;
        for (View v : children) {
            LayoutParams p = (LayoutParams) v.params;
            weights += p.weight;
            int mx = p.leftMargin + p.rightMargin, my = p.topMargin + p.bottomMargin;
            if (p.weight == 0) {
                if (vertical) v.measure(childSpec(w, pw + mx, p.width), childSpec(h, used + my, p.height));
                else v.measure(childSpec(w, used + mx, p.width), childSpec(h, ph + my, p.height));
                used += vertical ? v.getMeasuredHeight() : v.getMeasuredWidth();
            }
            used += vertical ? my : mx;
        }
        float free = Math.max(0, MeasureSpec.size(vertical ? h : w) - used);
        for (View v : children) {
            LayoutParams p = (LayoutParams) v.params;
            if (p.weight > 0) {
                int share = Math.round(free * p.weight / weights);
                free -= share;
                weights -= p.weight;
                int s = MeasureSpec.make(share, MeasureSpec.EXACTLY);
                if (vertical) v.measure(childSpec(w, pw + p.leftMargin + p.rightMargin, p.width), s);
                else v.measure(s, childSpec(h, ph + p.topMargin + p.bottomMargin, p.height));
                used += share;
            }
            cross = Math.max(cross, vertical ? v.getMeasuredWidth() + p.leftMargin + p.rightMargin
                    : v.getMeasuredHeight() + p.topMargin + p.bottomMargin);
        }
        int mw = resolve(vertical ? cross + pw : used, w, false), mh = resolve(vertical ? used : cross + ph, h, false);
        // Kapean pinon leveyteen venyvät lapset mitataan uudelleen lopulliseen leveyteen.
        if (vertical && MeasureSpec.mode(w) != MeasureSpec.EXACTLY) {
            for (View v : children) {
                LayoutParams p = (LayoutParams) v.params;
                if (p.width == -1) v.measure(MeasureSpec.make(mw - pw - p.leftMargin - p.rightMargin, MeasureSpec.EXACTLY),
                        MeasureSpec.make(v.getMeasuredHeight(), MeasureSpec.EXACTLY));
            }
        }
        setMeasuredDimension(mw, mh);
    }

    @Override protected void onLayout() {
        int total = 0;
        for (View v : children) {
            LayoutParams p = (LayoutParams) v.params;
            total += vertical ? v.getMeasuredHeight() + p.topMargin + p.bottomMargin : v.getMeasuredWidth() + p.leftMargin + p.rightMargin;
        }
        boolean cx = (gravity & Gravity.CENTER_HORIZONTAL) != 0, cy = (gravity & Gravity.CENTER_VERTICAL) != 0;
        int fw = width - paddingLeft - paddingRight, fh = height - paddingTop - paddingBottom;
        int x = paddingLeft + (!vertical && cx ? (fw - total) / 2 : 0), y = paddingTop + (vertical && cy ? (fh - total) / 2 : 0);
        for (View v : children) {
            LayoutParams p = (LayoutParams) v.params;
            if (vertical) {
                y += p.topMargin;
                place(v, x + p.leftMargin + (cx || (p.gravity & Gravity.CENTER_HORIZONTAL) != 0 ? (fw - v.getMeasuredWidth() - p.leftMargin - p.rightMargin) / 2 : 0), y);
                y += v.getMeasuredHeight() + p.bottomMargin;
            } else {
                x += p.leftMargin;
                place(v, x, y + p.topMargin + (cy ? (fh - v.getMeasuredHeight() - p.topMargin - p.bottomMargin) / 2 : 0));
                x += v.getMeasuredWidth() + p.rightMargin;
            }
        }
    }
}
