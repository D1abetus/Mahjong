package fi.mahjong.pasianssi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Laattojen kuviot numeroina 0–41. */
public final class Tiles {
    public static final int DOTS = 0;         // 0–8
    public static final int BAMBOO = 9;       // 9–17
    public static final int CHARACTERS = 18;  // 18–26
    public static final int WINDS = 27;       // 27–30: itä, etelä, länsi, pohjoinen
    public static final int DRAGONS = 31;     // 31–33: punainen, vihreä, valkoinen
    public static final int FLOWERS = 34;     // 34–37
    public static final int SEASONS = 38;     // 38–41
    public static final int COUNT = 42;

    private Tiles() {
    }

    /** Kukat käyvät pariksi keskenään, samoin vuodenajat. Muiden pitää olla samat. */
    public static int group(int face) {
        if (face >= SEASONS) return SEASONS;
        if (face >= FLOWERS) return FLOWERS;
        return face;
    }

    public static boolean match(int a, int b) {
        return group(a) == group(b);
    }

    /** Arpoo pareja täydestä 144 laatan sarjasta. */
    static List<int[]> randomPairs(int count, Random random) {
        List<int[]> pairs = new ArrayList<>();
        for (int f = 0; f < FLOWERS; f++) {
            pairs.add(new int[]{f, f});
            pairs.add(new int[]{f, f});
        }
        for (int start : new int[]{FLOWERS, SEASONS}) {
            List<Integer> four = new ArrayList<>();
            for (int i = 0; i < 4; i++) four.add(start + i);
            Collections.shuffle(four, random);
            pairs.add(new int[]{four.get(0), four.get(1)});
            pairs.add(new int[]{four.get(2), four.get(3)});
        }
        Collections.shuffle(pairs, random);
        return new ArrayList<>(pairs.subList(0, count));
    }
}
