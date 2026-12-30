package android.graphics;

import esikatselu.Js;
import org.teavm.jso.dom.html.HTMLCanvasElement;

public class Bitmap {
    public enum Config { ARGB_8888 }
    final HTMLCanvasElement element;
    private Bitmap(HTMLCanvasElement e) { element = e; }
    public static Bitmap createBitmap(int w, int h, Config c) { return new Bitmap(Js.canvas(w, h)); }
}
