package fi.mahjong.pasianssi;

/**
 * Vaikeustasot. Jokaisen jaon voi ratkaista, mutta vaikeammassa jaossa samannäköiset laatat
 * vapautuvat eri aikaan, joten väärä parivalinta vie helpommin umpikujaan.
 */
public enum Level {
    EASY("Helppo", Game.UNLIMITED, Game.UNLIMITED),
    MEDIUM("Keskitaso", Game.UNLIMITED, Game.UNLIMITED),
    HARD("Vaikea", 3, 2),
    EXPERT("Ekspertti", 0, 1);

    public final String title;
    /** Montako vihjettä ja sekoitusta yhdessä pelissä saa käyttää. */
    public final int hints, shuffles;

    Level(String title, int hints, int shuffles) {
        this.title = title;
        this.hints = hints;
        this.shuffles = shuffles;
    }

    static Level byName(String name) {
        for (Level l : values()) {
            if (l.name().equals(name)) return l;
        }
        return MEDIUM;
    }

    /** Saako pelaaja nähdä, mitkä laatat ovat vapaita. */
    public boolean showsFree() {
        return this != EXPERT;
    }
}
