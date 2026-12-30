package fi.mahjong.pasianssi;

/**
 * Vaikeustasot. Jokaisen jaon voi ratkaista, mutta vaikeammassa jaossa samannäköiset laatat
 * vapautuvat eri aikaan, joten väärä parivalinta vie helpommin umpikujaan.
 */
public enum Level {
    EASY(R.string.level_easy, Game.UNLIMITED, Game.UNLIMITED),
    MEDIUM(R.string.level_medium, Game.UNLIMITED, Game.UNLIMITED),
    HARD(R.string.level_hard, 3, 2),
    EXPERT(R.string.level_expert, 0, 1);

    /** Nimen tekstiresurssi. */
    public final int title;
    /** Montako vihjettä ja sekoitusta yhdessä pelissä saa käyttää. */
    public final int hints, shuffles;

    Level(int title, int hints, int shuffles) {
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
