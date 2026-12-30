package android.os;

import esikatselu.Js;
import java.util.HashMap;
import java.util.Map;
public class Handler {
    private final Map<Runnable, Integer> pending = new HashMap<>();
    public Handler(Looper l) { }
    public void post(Runnable r) { postDelayed(r, 0); }
    public void postDelayed(Runnable r, long ms) {
        removeCallbacks(r);
        pending.put(r, Js.timeout(() -> { pending.remove(r); r.run(); }, (int) ms));
    }
    public void removeCallbacks(Runnable r) {
        Integer id = pending.remove(r);
        if (id != null) Js.clearTimeout(id);
    }
}
