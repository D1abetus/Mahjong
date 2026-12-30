package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
public class RadioButton extends CompoundButton {
    private ColorStateList tint;
    private final Paint p = new Paint(1);
    public RadioButton(Context c) { super(c); }
    public void setButtonTintList(ColorStateList l) { tint = l; }
    @Override protected void onMeasure(int w, int h) {
        int s = Math.round(32 * getResources().getDisplayMetrics().density);
        setMeasuredDimension(s, s);
    }
    @Override protected void onDraw(Canvas c) {
        float d = getResources().getDisplayMetrics().density;
        p.setColor(tint.getDefaultColor());
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2 * d);
        c.drawCircle(width / 2f, height / 2f, 9 * d, p);
        if (checked) {
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(width / 2f, height / 2f, 5 * d, p);
        }
    }
}
