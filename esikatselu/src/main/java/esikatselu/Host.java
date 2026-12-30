package esikatselu;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ScrollView;
import fi.mahjong.pasianssi.BoardView;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Pieni "puhelin": näkymäpino, asettelu, piirto, kosketukset ja kääntäminen. */
public final class Host {
    private static final int SHORT = 412, LONG = 892;
    public static final Resources resources = new Resources();

    private static Map<Class<?>, Supplier<Activity>> registry;
    private static final List<Activity> stack = new ArrayList<>();
    private static final List<Intent> intents = new ArrayList<>();
    private static final List<Runnable> afterLayout = new ArrayList<>();
    private static boolean frameQueued, layoutNeeded, heldLandscape;
    private static int width, height;

    private static View target;
    private static ScrollView scroller;
    private static float downY, lastY, hoverX, hoverY;
    private static final List<Integer> ids = new ArrayList<>();
    private static final List<float[]> points = new ArrayList<>();
    private static boolean scrolling;

    static void run(Map<Class<?>, Supplier<Activity>> activities, Class<?> first) {
        registry = activities;
        fit(false);
        start(new Intent(null, first));
        Js.listen(Host::pointer, Host::rotate, Host::resized, Host::back, () -> top().pause());
    }

    private static Activity top() { return stack.get(stack.size() - 1); }

    public static void start(Intent i) {
        if (i.data != null) {
            Js.open(i.data.toString());
            return;
        }
        if (!stack.isEmpty()) top().pause();
        push(i, null);
    }

    private static void push(Intent i, Bundle state) {
        Activity a = registry.get(i.target).get();
        stack.add(a);
        intents.add(i);
        a.create(i, state);
        settle();
    }

    /** Kääntää puhelimen näkymän pyytämään asentoon ja käynnistää näkymän. */
    private static void settle() {
        Activity a = top();
        boolean locked = a.orientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE;
        boolean landscape = locked || heldLandscape;
        Js.frameState(landscape, locked, locked ? "Tämä pohja pelataan vaakasuunnassa." : "");
        boolean isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        if (landscape != isLandscape) {
            fit(landscape);
            recreate();
        } else {
            a.resume();
            requestLayout();
        }
    }

    /** Android luo näkymän uudelleen vasta, kun nykyinen tapahtuma on käsitelty. */
    public static void recreate(Activity a) {
        Js.timeout(() -> {
            if (top() != a) return;
            a.pause();
            recreate();
        }, 0);
    }

    private static void recreate() {
        Activity old = stack.remove(stack.size() - 1);
        Intent i = intents.remove(intents.size() - 1);
        old.destroy();
        target = null;
        push(i, new Bundle());
    }

    public static void finish(Activity a) {
        a.pause();
        int i = stack.indexOf(a);
        if (i <= 0) return;
        stack.remove(i);
        intents.remove(i);
        a.destroy();
        // Taustalla ollut näkymä luodaan uudelleen, jos asento vaihtui välissä.
        settle();
        if (top().content != null) contentChanged(top());
    }

    private static void rotate() {
        heldLandscape = !heldLandscape;
        top().pause();
        settle();
    }

    private static void resized() {
        top().pause();
        fit(resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE);
        recreate();
    }

    private static void back() {
        Activity a = top();
        if (!a.dialogs.isEmpty()) {
            AlertDialog d = a.dialogs.get(a.dialogs.size() - 1);
            if (d.cancelable) d.cancel();
        } else {
            finish(a);
        }
    }

    private static void fit(boolean landscape) {
        int w = landscape ? LONG : SHORT, h = landscape ? SHORT : LONG;
        resources.metrics.density = Js.fit(w, h);
        width = Js.screen().getWidth();
        height = Js.screen().getHeight();
        resources.metrics.widthPixels = width;
        resources.configuration.orientation = landscape ? Configuration.ORIENTATION_LANDSCAPE : Configuration.ORIENTATION_PORTRAIT;
    }

    private static int dp(float v) { return Math.round(v * resources.metrics.density); }

    public static void contentChanged(Activity a) {
        boolean landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE;
        a.content.dispatchInsets(new WindowInsets(landscape
                ? new Insets(dp(40), dp(12), dp(12), dp(20)) : new Insets(0, dp(40), 0, dp(24))));
        target = null;
        requestLayout();
    }

    public static void requestLayout() { layoutNeeded = true; invalidate(); }
    public static void afterLayout(Runnable r) { afterLayout.add(r); requestLayout(); }
    public static void invalidate() {
        if (frameQueued) return;
        frameQueued = true;
        Js.frame(Host::frame);
    }

    private static void frame() {
        frameQueued = false;
        Activity a = top();
        if (a.content == null) return;
        if (layoutNeeded) {
            layoutNeeded = false;
            layout(a.content);
            for (AlertDialog d : a.dialogs) layout(d.root);
            List<Runnable> run = new ArrayList<>(afterLayout);
            afterLayout.clear();
            for (Runnable r : run) r.run();
        }
        Canvas c = new Canvas(Js.context(Js.screen()));
        c.c.clearRect(0, 0, width, height);
        a.content.draw(c);
        for (AlertDialog d : a.dialogs) d.root.draw(c);
    }

    private static void layout(View v) {
        v.measure(View.MeasureSpec.make(width, View.MeasureSpec.EXACTLY), View.MeasureSpec.make(height, View.MeasureSpec.EXACTLY));
        v.layout(0, 0, width, height);
    }

    private static ScrollView findScroll(View v, float x, float y) {
        if (v instanceof ScrollView) return (ScrollView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                View k = g.getChildAt(i);
                float kx = x - k.left, ky = y - k.top;
                if (kx < 0 || ky < 0 || kx >= k.getWidth() || ky >= k.getHeight()) continue;
                ScrollView s = findScroll(k, kx, ky);
                if (s != null) return s;
            }
        }
        return null;
    }

    private static BoardView findBoard(View v) {
        if (v instanceof BoardView) return (BoardView) v;
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) {
                BoardView b = findBoard(g.getChildAt(i));
                if (b != null) return b;
            }
        }
        return null;
    }

    /** Rulla vierittää sivua tai zoomaa pelipöytää hiiren kohdalta, koska hiirellä ei voi nipistää. */
    private static void wheel(float amount) {
        if (!top().dialogs.isEmpty()) return;
        ScrollView s = findScroll(top().content, width / 2f, height / 2f);
        if (s != null) {
            s.scrollTo(0, s.getScrollY() + Math.round(amount));
            return;
        }
        BoardView b = findBoard(top().content);
        if (b == null) return;
        float x = hoverX, y = hoverY;
        for (View v = b; v != null; v = v.parent) {
            x -= v.left;
            y -= v.top;
        }
        b.zoomBy((float) Math.exp(-amount / dp(500)), x, y);
        b.sharpen();
    }

    private static void pointer(int type, int id, double px, double py) {
        float x = (float) px, y = (float) py;
        if (type == 4) {
            wheel(y);
            return;
        }
        hoverX = x;
        hoverY = y;
        Activity a = top();
        AlertDialog dialog = a.dialogs.isEmpty() ? null : a.dialogs.get(a.dialogs.size() - 1);
        int index = ids.indexOf(id);
        if (type == 0 && !ids.isEmpty()) {
            if (target == null || scroller != null || index >= 0) return;
            ids.add(id);
            points.add(new float[]{x, y});
            send(MotionEvent.ACTION_POINTER_DOWN, ids.size() - 1);
        } else if (type == 0) {
            ids.add(id);
            points.add(new float[]{x, y});
            downY = lastY = y;
            scrolling = false;
            scroller = dialog == null ? findScroll(a.content, x, y) : null;
            target = (dialog != null ? dialog.root : a.content).dispatchDown(x, y);
            if (dialog != null && target == null && dialog.cancelable) dialog.cancel();
        } else if (index < 0) {
            return;
        } else if (type == 1) {
            points.set(index, new float[]{x, y});
            if (scroller == null) {
                send(MotionEvent.ACTION_MOVE, 0);
                return;
            }
            if (!scrolling && Math.abs(y - downY) > dp(8)) {
                scrolling = true;
                send(MotionEvent.ACTION_CANCEL, 0);
                target = null;
            }
            if (scrolling) {
                scroller.scrollTo(0, scroller.getScrollY() - Math.round(y - lastY));
                lastY = y;
            }
        } else {
            points.set(index, new float[]{x, y});
            boolean last = ids.size() == 1;
            View t = target;
            if (last) target = null;
            send(t, !last ? MotionEvent.ACTION_POINTER_UP
                    : type == 2 ? MotionEvent.ACTION_UP : MotionEvent.ACTION_CANCEL, index);
            // Napautus on voinut jo vaihtaa näkymän ja tyhjentää sormet.
            index = ids.indexOf(id);
            if (index >= 0) {
                ids.remove(index);
                points.remove(index);
            }
            if (last) scroller = null;
        }
    }

    private static void send(int action, int index) { send(target, action, index); }

    private static void send(View t, int action, int index) {
        if (t == null) return;
        float left = 0, top = 0;
        for (View v = t; v != null; v = v.parent) {
            left += v.left;
            top += v.top;
        }
        float[] x = new float[points.size()], y = new float[points.size()];
        for (int i = 0; i < x.length; i++) {
            x[i] = points.get(i)[0] - left;
            y[i] = points.get(i)[1] - top;
        }
        t.onTouchEvent(new MotionEvent(action, index, x, y));
    }
}
