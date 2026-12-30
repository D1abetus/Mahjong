package android.graphics;

import esikatselu.Js;
import org.teavm.jso.canvas.CanvasRenderingContext2D;
import java.util.ArrayList;
import java.util.List;

public class Path {
    private final List<float[]> ops = new ArrayList<>();
    public void rewind() { ops.clear(); }
    public void moveTo(float x, float y) { ops.add(new float[]{x, y}); }
    public void quadTo(float a, float b, float x, float y) { ops.add(new float[]{a, b, x, y}); }
    void trace(CanvasRenderingContext2D c) {
        c.beginPath();
        for (float[] o : ops) {
            if (o.length == 2) c.moveTo(o[0], o[1]); else Js.quad(c, o[0], o[1], o[2], o[3]);
        }
    }
}
