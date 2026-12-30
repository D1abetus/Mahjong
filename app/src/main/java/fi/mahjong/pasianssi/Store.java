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
        // Ennen vaikeustasoja tallennettu peli ja ennätykset siirtyvät keskitasolle.
        Game old = Game.restore(prefs.getString("game", null));
        if (old != null) {
            setGame(old.layout, old.level, old);
            prefs.edit().putString("game", null).apply();
        }
        for (Layout l : Layout.ALL) {
            Game unfinished = Game.restore(prefs.getString("game_" + l.id, null));
            if (unfinished != null) {
                setGame(l, unfinished.level, unfinished);
                prefs.edit().putString("game_" + l.id, null).apply();
            }
            long best = prefs.getLong("best_" + l.id, 0);
            if (best > 0) {
                setBest(l, Level.MEDIUM, best);
                // Ennätys kertoo ainakin yhdestä voitosta.
                add("played", l, Level.MEDIUM);
                add("wins", l, Level.MEDIUM);
                prefs.edit().putLong("best_" + l.id, 0).apply();
            }
        }
    }

    /** Pohjalle viimeksi valittu vaikeustaso. */
    public Level level(Layout layout) {
        return Level.byName(prefs.getString("level_" + layout.id, null));
    }

    public void setLevel(Layout layout, Level level) {
        prefs.edit().putString("level_" + layout.id, level.name()).apply();
    }

    private static String key(String kind, Layout layout, Level level) {
        return kind + "_" + layout.id + "_" + level.name();
    }

    static Language language(Context context) {
        return Language.byCode(context.getSharedPreferences("mahjong", Context.MODE_PRIVATE)
                .getString("language", null));
    }

    public void setLanguage(Language language) {
        prefs.edit().putString("language", language.code).apply();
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

    /** Pohjan ja tason keskeneräinen peli tai null. */
    public Game game(Layout layout, Level level) {
        Game game = Game.restore(prefs.getString(key("game", layout, level), null));
        return game != null && game.layout == layout && game.level == level ? game : null;
    }

    public void setGame(Layout layout, Level level, Game game) {
        prefs.edit().putString(key("game", layout, level), game == null ? null : game.save()).apply();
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

    /** Paras aika millisekunteina tai 0, jos pohjaa ei ole vielä voitettu sillä tasolla. */
    public long best(Layout layout, Level level) {
        return prefs.getLong(key("best", layout, level), 0);
    }

    public void setBest(Layout layout, Level level, long ms) {
        prefs.edit().putLong(key("best", layout, level), ms).apply();
    }

    /** Yhden pohjan ja tason tulokset. */
    public static final class Stats {
        public int played, wins, streak, longest;
        public long best;
    }

    public Stats stats(Layout layout, Level level) {
        Stats s = new Stats();
        s.played = count("played", layout, level);
        s.wins = count("wins", layout, level);
        s.streak = count("streak", layout, level);
        s.longest = count("longest", layout, level);
        s.best = best(layout, level);
        return s;
    }

    public void addWin(Layout layout, Level level, long ms) {
        add("played", layout, level);
        add("wins", layout, level);
        add("streak", layout, level);
        long streak = count("streak", layout, level);
        if (streak > count("longest", layout, level)) set("longest", layout, level, streak);
        long best = best(layout, level);
        if (best == 0 || ms < best) setBest(layout, level, ms);
    }

    /** Kesken jätetty peli lasketaan häviöksi, kuten Pasianssissa. */
    public void addLoss(Layout layout, Level level) {
        add("played", layout, level);
        set("streak", layout, level, 0);
    }

    /** Poistaa tulokset ja ennätykset. Keskeneräiset pelit ja asetukset säilyvät. */
    public void resetStats() {
        for (Layout layout : Layout.ALL) {
            for (Level level : Level.values()) {
                for (String kind : new String[]{"played", "wins", "streak", "longest", "best"}) {
                    set(kind, layout, level, 0);
                }
            }
        }
    }

    public Layout statsLayout() {
        Layout layout = Layout.byId(prefs.getString("stats_layout", ""));
        return layout == null ? Layout.PYRAMID : layout;
    }

    public void setStatsLayout(Layout layout) {
        prefs.edit().putString("stats_layout", layout.id).apply();
    }

    private int count(String kind, Layout layout, Level level) {
        return (int) prefs.getLong(key(kind, layout, level), 0);
    }

    private void add(String kind, Layout layout, Level level) {
        set(kind, layout, level, count(kind, layout, level) + 1);
    }

    private void set(String kind, Layout layout, Level level, long value) {
        prefs.edit().putLong(key(kind, layout, level), value).apply();
    }

    public static String time(long ms) {
        long s = ms / 1000;
        return s >= 3600
                ? String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
                : String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60);
    }
}
