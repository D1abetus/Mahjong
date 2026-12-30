package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
public class Switch extends CompoundButton {
    private ColorStateList thumb, track;
    private final Paint p = new Paint(1);
    public Switch(Context c) { super(c); gravity = Gravity.CENTER_VERTICAL; }
    public void setThumbTintList(ColorStateList l) { thumb = l; }
    public void setTrackTintList(ColorStateList l) { track = l; }
    @Override protected int extraWidth() { return Math.round(47 * getResources().getDisplayMetrics().density); }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        float d = getResources().getDisplayMetrics().density, cy = height / 2f, right = width - 7 * d;
        p.setColor(track.get(checked));
        p.setAlpha(checked ? 77 : 66);
        c.drawRoundRect(right - 33 * d, cy - 7 * d, right, cy + 7 * d, 7 * d, 7 * d, p);
        p.setColor(thumb.get(checked));
        c.drawCircle(checked ? right - 7 * d : right - 26 * d, cy, 10 * d, p);
    }
}
