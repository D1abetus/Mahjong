package android.widget;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;
import esikatselu.Js;
import fi.mahjong.pasianssi.R;
public class ImageView extends View {
    private int icon, tint = 0xFFFFFFFF;
    public ImageView(Context c) { super(c); }
    public void setImageResource(int id) { icon = id; }
    public void setImageTintList(ColorStateList l) { tint = l.getDefaultColor(); invalidate(); }
    @Override protected void onDraw(Canvas c) {
        float s = Math.min(24 * getResources().getDisplayMetrics().density, Math.min(width, height));
        c.save();
        c.translate((width - s) / 2, (height - s) / 2);
        c.scale(s / 24, s / 24);
        Js.fillPath(c.c, R.drawable.VALUES[icon], Color.css(tint));
        c.restore();
    }
}
