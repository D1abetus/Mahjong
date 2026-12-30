package fi.mahjong.pasianssi;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Yhden pelin tila ja säännöt. Ei riipu Androidista, joten tämän voi testata sellaisenaan. */
public final class Game {
    public static final long HINT_PENALTY_MS = 10_000;
    public static final long SHUFFLE_PENALTY_MS = 30_000;
    static final int UNLIMITED = Integer.MAX_VALUE;
    private static final int MAX_DEAL_ATTEMPTS = 2_000;

    /** Yksi kumottava teko: joko poistettu pari tai sekoitusta edeltänyt järjestys. */
    private static final class Step {
        final int a, b;
        final int[] facesBefore;

        Step(int a, int b, int[] facesBefore) {
            this.a = a;
            this.b = b;
            this.facesBefore = facesBefore;
        }
    }

    public final Layout layout;
    public final Level level;
    private final int[] faces;
    private final boolean[] present;
    private final Deque<Step> history = new ArrayDeque<>();
    private int remaining;
    /** Peliaika sakkoineen. */
    public long elapsedMs;
    private int hintsUsed, shufflesUsed;

    private Game(Layout layout, Level level, int[] faces, boolean[] present) {
        this.layout = layout;
        this.level = level;
        this.faces = faces;
        this.present = present;
        for (boolean p : present) {
            if (p) remaining++;
        }
    }

    public static Game deal(Layout layout, Level level, Random random) {
        int candidates = candidates(layout, level);
        int[] best = null;
        double bestScore = 0;
        for (int i = 0; i < candidates; i++) {
            int[] faces = dealFaces(layout, level, random);
            double score = candidates == 1 ? 0 : tilesLeftOnAverage(layout, faces, random);
            if (level == Level.EASY) score = -score;
            if (best == null || score > bestScore) {
                best = faces;
                bestScore = score;
            }
        }
        return new Game(layout, level, best, full(layout));
    }

    /** Montako jakoa tehdään, kun niistä valitaan helpoin (Helppo) tai vaikein (muut tasot). */
    private static int candidates(Layout layout, Level level) {
        if (level == Level.EASY) return 8;
        // Pystyssä olevan Kilpikonnan riveillä on paljon vapaita laattoja, joten sen jaot
        // olisivat muuten selvästi muita pohjia helpompia.
        if (layout == Layout.TURTLE) return level == Level.EXPERT ? 24 : 8;
        return level == Level.EXPERT ? 12 : 1;
    }

    private static int[] dealFaces(Layout layout, Level level, Random random) {
        boolean[] present = full(layout);
        int[] faces = new int[layout.size()];
        if (!assign(layout, present, faces, Tiles.pairsFor(level, layout.size() / 2, random), random)) {
            throw new IllegalStateException("Jako ei onnistunut: " + layout.id);
        }
        return faces;
    }

    private static boolean[] full(Layout layout) {
        boolean[] present = new boolean[layout.size()];
        Arrays.fill(present, true);
        return present;
    }

    /** Jaon vaikeus: montako laattaa jää keskimäärin, kun parit valitaan umpimähkään. */
    static double tilesLeftOnAverage(Layout layout, int[] faces, Random random) {
        int games = 10, total = 0;
        for (int g = 0; g < games; g++) {
            boolean[] present = full(layout);
            int left = layout.size();
            for (int[] move = randomMove(layout, faces, present, random); move != null;
                    move = randomMove(layout, faces, present, random)) {
                present[move[0]] = false;
                present[move[1]] = false;
                left -= 2;
            }
            total += left;
        }
        return total / (double) games;
    }

    private static int[] randomMove(Layout layout, int[] faces, boolean[] present, Random random) {
        List<Integer> free = freeTiles(layout, present);
        int[] move = null;
        int seen = 0;
        for (int i = 0; i < free.size(); i++) {
            for (int j = i + 1; j < free.size(); j++) {
                int a = free.get(i), b = free.get(j);
                if (Tiles.match(faces[a], faces[b]) && random.nextInt(++seen) == 0) {
                    move = new int[]{a, b};
                }
            }
        }
        return move;
    }

    /** Jäljellä olevat vihjeet ja sekoitukset; UNLIMITED, jos niitä ei ole rajattu. */
    public int hintsLeft() {
        return level.hints == UNLIMITED ? UNLIMITED : Math.max(0, level.hints - hintsUsed);
    }

    public int shufflesLeft() {
        return level.shuffles == UNLIMITED ? UNLIMITED : Math.max(0, level.shuffles - shufflesUsed);
    }

    public void useHint() {
        hintsUsed++;
        elapsedMs += HINT_PENALTY_MS;
    }

    /**
     * Jakaa parit niin, että peli on varmasti ratkaistavissa: pelataan pöytä tyhjäksi
     * satunnaisessa järjestyksessä ja annetaan jokaiselle poistetulle parille sama kuvio.
     */
    private static boolean assign(Layout layout, boolean[] present, int[] faces,
                                  List<int[]> pairs, Random random) {
        for (int attempt = 0; attempt < MAX_DEAL_ATTEMPTS; attempt++) {
            boolean[] left = present.clone();
            int[] result = faces.clone();
            boolean ok = true;
            for (int[] pair : pairs) {
                List<Integer> free = freeTiles(layout, left);
                if (free.size() < 2) {
                    ok = false;
                    break;
                }
                int a = free.remove(random.nextInt(free.size()));
                int b = free.get(random.nextInt(free.size()));
                result[a] = pair[0];
                result[b] = pair[1];
                left[a] = false;
                left[b] = false;
            }
            if (ok) {
                System.arraycopy(result, 0, faces, 0, faces.length);
                return true;
            }
        }
        return false;
    }

    private static List<Integer> freeTiles(Layout layout, boolean[] present) {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < present.length; i++) {
            if (layout.isFree(i, present)) free.add(i);
        }
        return free;
    }

    public int face(int i) {
        return faces[i];
    }

    public boolean isPresent(int i) {
        return present[i];
    }

    public boolean isFree(int i) {
        return layout.isFree(i, present);
    }

    public int remaining() {
        return remaining;
    }

    public boolean isWon() {
        return remaining == 0;
    }

    public boolean canUndo() {
        return !history.isEmpty();
    }

    /** Kaikki parit, jotka voi poistaa juuri nyt. */
    public List<int[]> availablePairs() {
        List<Integer> free = freeTiles(layout, present);
        List<int[]> pairs = new ArrayList<>();
        for (int i = 0; i < free.size(); i++) {
            for (int j = i + 1; j < free.size(); j++) {
                if (Tiles.match(faces[free.get(i)], faces[free.get(j)])) {
                    pairs.add(new int[]{free.get(i), free.get(j)});
                }
            }
        }
        return pairs;
    }

    public boolean remove(int a, int b) {
        if (a == b || !isFree(a) || !isFree(b) || !Tiles.match(faces[a], faces[b])) return false;
        present[a] = false;
        present[b] = false;
        remaining -= 2;
        history.push(new Step(a, b, null));
        return true;
    }

    public boolean undo() {
        if (history.isEmpty()) return false;
        Step s = history.pop();
        if (s.facesBefore != null) {
            System.arraycopy(s.facesBefore, 0, faces, 0, faces.length);
        } else {
            present[s.a] = true;
            present[s.b] = true;
            remaining += 2;
        }
        return true;
    }

    /**
     * Sekoittaa jäljellä olevat laatat niin, että loppupeli on ratkaistavissa.
     * Palauttaa false, jos laatat ovat niin päällekkäin, ettei se ole mahdollista, tai jos
     * sekoitukset on käytetty. Käytetty sekoitus ei palaudu kumoamalla.
     */
    public boolean shuffle(Random random) {
        if (remaining == 0 || shufflesLeft() == 0) return false;
        Map<Integer, List<Integer>> groups = new HashMap<>();
        for (int i = 0; i < faces.length; i++) {
            if (present[i]) {
                groups.computeIfAbsent(Tiles.group(faces[i]), k -> new ArrayList<>()).add(faces[i]);
            }
        }
        List<int[]> pairs = new ArrayList<>();
        for (List<Integer> g : groups.values()) {
            for (int i = 0; i + 1 < g.size(); i += 2) pairs.add(new int[]{g.get(i), g.get(i + 1)});
        }
        Collections.shuffle(pairs, random);
        int[] before = faces.clone();
        if (!assign(layout, present, faces, pairs, random)) return false;
        history.push(new Step(-1, -1, before));
        shufflesUsed++;
        elapsedMs += SHUFFLE_PENALTY_MS;
        return true;
    }

    // Tallennus: pohja|aika|kuviot|jäljellä|historia|taso|vihjeet|sekoitukset

    public String save() {
        StringBuilder sb = new StringBuilder(layout.id).append('|').append(elapsedMs).append('|');
        appendFaces(sb, faces);
        sb.append('|');
        for (boolean p : present) sb.append(p ? '1' : '0');
        sb.append('|');
        for (Step s : history) {
            if (s.facesBefore != null) {
                sb.append('S');
                appendFaces(sb, s.facesBefore);
            } else {
                sb.append(s.a).append(',').append(s.b);
            }
            sb.append(';');
        }
        sb.append('|').append(level.name()).append('|').append(hintsUsed).append('|').append(shufflesUsed);
        return sb.toString();
    }

    /** Palauttaa null, jos tallennus puuttuu tai on viallinen. */
    public static Game restore(String text) {
        if (text == null) return null;
        try {
            String[] parts = text.split("\\|", -1);
            Layout layout = Layout.byId(parts[0]);
            if (layout == null || parts[3].length() != layout.size()) return null;
            boolean[] present = new boolean[layout.size()];
            for (int i = 0; i < present.length; i++) present[i] = parts[3].charAt(i) == '1';
            // Version 1.0 tallennuksessa ei ollut tasoa.
            Level level = parts.length > 5 ? Level.byName(parts[5]) : Level.MEDIUM;
            Game game = new Game(layout, level, parseFaces(parts[2], layout.size()), present);
            game.elapsedMs = Long.parseLong(parts[1]);
            if (parts.length > 7) {
                game.hintsUsed = Integer.parseInt(parts[6]);
                game.shufflesUsed = Integer.parseInt(parts[7]);
            }
            for (String s : parts[4].split(";")) {
                if (s.isEmpty()) continue;
                if (s.charAt(0) == 'S') {
                    game.history.addLast(new Step(-1, -1, parseFaces(s.substring(1), layout.size())));
                } else {
                    String[] ab = s.split(",");
                    game.history.addLast(new Step(Integer.parseInt(ab[0]), Integer.parseInt(ab[1]), null));
                }
            }
            return game;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void appendFaces(StringBuilder sb, int[] faces) {
        for (int f : faces) sb.append((char) ('A' + f));
    }

    private static int[] parseFaces(String s, int size) {
        if (s.length() != size) throw new IllegalArgumentException();
        int[] faces = new int[size];
        for (int i = 0; i < size; i++) {
            faces[i] = s.charAt(i) - 'A';
            if (faces[i] < 0 || faces[i] >= Tiles.COUNT) throw new IllegalArgumentException();
        }
        return faces;
    }
}
