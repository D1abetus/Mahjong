package android.graphics;

import esikatselu.Js;
import java.util.Locale;

public class Paint {
    public static final int ANTI_ALIAS_FLAG = 1, FILTER_BITMAP_FLAG = 2;
    public enum Style { FILL, STROKE }
    public enum Cap { BUTT, ROUND }
    public enum Align { LEFT, CENTER }
    int color = 0xFF000000;
    Style style = Style.FILL;
    Cap cap = Cap.BUTT;
    Align align = Align.LEFT;
    Typeface typeface = Typeface.SANS_SERIF;
    float strokeWidth, textSize = 12;
    public Paint(int flags) { }
    public void setColor(int c) { color = c; }
    public void setAlpha(int a) { color = color & 0xFFFFFF | a << 24; }
    public void setStyle(Style s) { style = s; }
    public void setStrokeCap(Cap c) { cap = c; }
    public void setStrokeWidth(float w) { strokeWidth = w; }
    public void setTypeface(Typeface t) { typeface = t; }
    public void setTextLocale(Locale l) { }
    public void setTextAlign(Align a) { align = a; }
    public void setTextSize(float s) { textSize = s; }
    public boolean hasGlyph(String s) { return true; }
    public void getTextBounds(String s, int from, int to, Rect r) {
        String font = typeface.css(textSize);
        r.top = -(int) Math.ceil(Js.ascent(font, s));
        r.bottom = (int) Math.ceil(Js.descent(font, s));
    }
}
