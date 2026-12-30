package fi.mahjong.pasianssi;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

/** Esikatselun versio: näyttää latauksen vaiheet, mutta ei lataa tai asenna mitään. */
final class Updater {
    enum State { PROGRESS, CONFIRM, CANCELLED, FAILED }

    interface Listener { void onUpdate(State state, int percent); }

    static Listener listener;
    private static boolean installing;

    static boolean isInstalling() { return installing; }

    static void install(Context context) {
        if (installing) return;
        installing = true;
        step(new Handler(Looper.getMainLooper()), 0);
    }

    private static void step(Handler h, int percent) {
        if (percent > 100) installing = false;
        if (listener != null) listener.onUpdate(percent > 100 ? State.CONFIRM : State.PROGRESS, percent);
        if (percent <= 100) h.postDelayed(() -> step(h, percent + 5), 100);
    }
}
