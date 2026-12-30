package fi.mahjong.pasianssi;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/** Asetukset, keskeneräinen peli ja ennätykset. */
public final class Store {
    /** Vihjeiden väli, sama kuin Pasianssissa. */
    public static final long HINT_WAIT_MS = 30_000;

    private final SharedPreferences prefs;

    public Store(Context context) {
        prefs = context.getSharedPreferences("mahjong", Context.MODE_PRIVATE);
        // Versiossa 1.0 oli vain yksi yhteinen keskeneräinen peli.
        Game old = Game.restore(prefs.getString("game", null));
        if (old != null) {
            setGame(old.layout, old);
            prefs.edit().putString("game", null).apply();
        }
    }

    public Theme theme() {
        try {
            return Theme.valueOf(prefs.getString("theme", Theme.JADE.name()));
        } catch (IllegalArgumentException e) {
            return Theme.JADE;
        }
    }

    public void setTheme(Theme theme) {
        prefs.edit().putString("theme", theme.name()).apply();
    }

    public boolean dimBlocked() {
        return prefs.getBoolean("dim", false);
    }

    public void setDimBlocked(boolean on) {
        prefs.edit().putBoolean("dim", on).apply();
    }

    public boolean haptics() {
        return prefs.getBoolean("haptics", true);
    }

    public void setHaptics(boolean on) {
        prefs.edit().putBoolean("haptics", on).apply();
    }

    public boolean helpSeen() {
        return prefs.getBoolean("help", false);
    }

    public void setHelpSeen() {
        prefs.edit().putBoolean("help", true).apply();
    }

    /** Pohjan keskeneräinen peli tai null. */
    public Game game(Layout layout) {
        Game game = Game.restore(prefs.getString("game_" + layout.id, null));
        return game != null && game.layout == layout ? game : null;
    }

    public void setGame(Layout layout, Game game) {
        prefs.edit().putString("game_" + layout.id, game == null ? null : game.save()).apply();
    }

    /** Montako millisekuntia seuraavaan vihjeeseen on. */
    public long hintWait() {
        long left = prefs.getLong("hintAt", 0) - System.currentTimeMillis();
        // Jos puhelimen kelloa on siirretty taaksepäin, vihje ei jää lukkoon.
        return left > HINT_WAIT_MS ? 0 : Math.max(0, left);
    }

    public void startHintWait() {
        prefs.edit().putLong("hintAt", System.currentTimeMillis() + HINT_WAIT_MS).apply();
    }

    /** Paras aika millisekunteina tai 0, jos pohjaa ei ole vielä voitettu. */
    public long best(Layout layout) {
        return prefs.getLong("best_" + layout.id, 0);
    }

    public void setBest(Layout layout, long ms) {
        prefs.edit().putLong("best_" + layout.id, ms).apply();
    }

    public static String time(long ms) {
        long s = ms / 1000;
        return s >= 3600
                ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
