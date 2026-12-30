package fi.mahjong.pasianssi;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

/** Asetukset, keskeneräinen peli ja ennätykset. */
public final class Store {
    private final SharedPreferences prefs;

    public Store(Context context) {
        prefs = context.getSharedPreferences("mahjong", Context.MODE_PRIVATE);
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

    /** Keskeneräinen peli tai null. */
    public Game game() {
        return Game.restore(prefs.getString("game", null));
    }

    public void setGame(Game game) {
        prefs.edit().putString("game", game == null ? null : game.save()).apply();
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
