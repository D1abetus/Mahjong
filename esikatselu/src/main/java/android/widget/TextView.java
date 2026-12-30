package android.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import esikatselu.Js;
import java.util.ArrayList;
import java.util.List;

public class TextView extends View {
    // Roboton rivimitat Androidissa suhteessa fonttikokoon.
    private static final float TOP = 1.056f, BOTTOM = 0.271f, LINE = 1.172f;
    protected String text = "";
    protected float size;
    protected int color = 0xFFFFFFFF, gravity;
    protected Typeface typeface = Typeface.SANS_SERIF;
    private List<String> lines = new ArrayList<>();
    public TextView(Context c) { super(c); }
    public void setText(CharSequence s) { text = s.toString(); requestLayout(); }
    public void setText(int id) { setText(context.getString(id)); }
    public CharSequence getText() { return text; }
    public void setTextSize(float sp) { size = sp * getResources().getDisplayMetrics().density; }
    public void setTextColor(int c) { color = c; invalidate(); }
    public void setTypeface(Typeface t) { typeface = t; }
    public void setGravity(int g) { gravity = g; }
    public void setFontFeatureSettings(String s) { }

    protected int extraWidth() { return 0; }
    private float measure(String s) { return Js.width(typeface.css(size), s); }
    private float textHeight() { return size * (TOP + BOTTOM + LINE * (lines.size() - 1)); }

    @Override protected void onMeasure(int w, int h) {
        int pad = paddingLeft + paddingRight + extraWidth();
        float max = MeasureSpec.mode(w) == MeasureSpec.UNSPECIFIED ? Float.MAX_VALUE : MeasureSpec.size(w) - pad + 0.5f;
        lines = new ArrayList<>();
        for (String para : text.split("\n", -1)) {
            String line = "";
            for (String word : para.split(" ", -1)) {
                String next = line.isEmpty() ? word : line + " " + word;
                if (!line.isEmpty() && measure(next) > max) { lines.add(line); line = word; } else line = next;
            }
            lines.add(line);
        }
        float widest = 0;
        for (String l : lines) widest = Math.max(widest, measure(l));
        setMeasuredDimension(resolve((int) Math.ceil(widest) + pad, w, false),
                resolve(Math.max(minHeight, Math.round(textHeight()) + paddingTop + paddingBottom), h, false));
    }
    @Override protected void onDraw(Canvas c) {
        float y = paddingTop + size * TOP;
        int free = height - paddingTop - paddingBottom - Math.round(textHeight());
        if ((gravity & Gravity.CENTER_VERTICAL) != 0) y += free / 2f;
        for (String l : lines) {
            float x = paddingLeft;
            if ((gravity & Gravity.CENTER_HORIZONTAL) != 0) x += (width - paddingLeft - paddingRight - measure(l)) / 2;
            Js.text(c.c, l, x, y, typeface.css(size), Color.css(color), "left");
            y += size * LINE;
        }
    }
}
