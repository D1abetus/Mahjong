package fi.mahjong.pasianssi;

import static org.junit.Assert.*;

import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class GameTest {

    @Test
    public void layoutsHaveExpectedSizeAndNoOverlaps() {
        assertEquals(144, Layout.PYRAMID.size());
        assertEquals(144, Layout.TURTLE.size());
        assertEquals(144, Layout.CASTLE.size());
        assertEquals(72, Layout.QUICK.size());
        for (Layout l : Layout.ALL) {
            for (int i = 0; i < l.size(); i++) {
                Layout.Slot a = l.slots[i];
                int support = 0;
                for (int j = 0; j < l.size(); j++) {
                    Layout.Slot b = l.slots[j];
                    int ox = 2 - Math.abs(a.x - b.x), oy = 2 - Math.abs(a.y - b.y);
                    if (i == j || ox <= 0 || oy <= 0) continue;
                    assertNotEquals(l.id, a.z, b.z);
                    if (b.z == a.z - 1) support += ox * oy;
                }
                if (a.z > 0) assertEquals(l.id + " laatta leijuu", 4, support);
            }
        }
    }

    @Test
    public void everyLayoutIsUpright() {
        for (Layout l : Layout.ALL) assertTrue(l.id, l.width < l.height * TileArt.ASPECT);
    }

    @Test
    public void fullSetHasFourOfEachTile() {
        Game g = Game.deal(Layout.TURTLE, Level.MEDIUM, new Random(1));
        Map<Integer, Integer> counts = new HashMap<>();
        for (int i = 0; i < 144; i++) counts.merge(g.face(i), 1, Integer::sum);
        assertEquals(Tiles.COUNT, counts.size());
        for (int f = 0; f < Tiles.COUNT; f++) {
            assertEquals(f < Tiles.FLOWERS ? 4 : 1, (int) counts.get(f));
        }
    }

    @Test
    public void everyLayoutDealsReliably() {
        for (Layout l : Layout.ALL) {
            for (Level level : Level.values()) {
                for (int seed = 0; seed < 40; seed++) Game.deal(l, level, new Random(seed));
            }
        }
    }

    @Test
    public void dealsAreSolvable() {
        for (Layout l : Layout.ALL) {
            for (Level level : Level.values()) {
                assertTrue(l.id + " " + level, solve(Game.deal(l, level, new Random(5)), 5));
            }
        }
    }

    @Test
    public void levelsGetHarder() {
        for (Layout l : Layout.ALL) {
            double previous = -1;
            for (Level level : Level.values()) {
                double left = 0;
                for (int seed = 0; seed < 40; seed++) {
                    Game g = Game.deal(l, level, new Random(seed));
                    int[] faces = new int[l.size()];
                    for (int i = 0; i < faces.length; i++) faces[i] = g.face(i);
                    left += Game.tilesLeftOnAverage(l, faces, new Random(seed + 1000)) / 40;
                }
                System.out.printf("%s %s: %.1f laattaa jää%n", l.id, level, left);
                assertTrue(l.id + " " + level, left > previous);
                previous = left;
            }
        }
    }

    @Test
    public void everyLevelUsesTheFullSet() {
        for (Level level : Level.values()) {
            Game g = Game.deal(Layout.TURTLE, level, new Random(2));
            int[] counts = new int[Tiles.COUNT];
            for (int i = 0; i < 144; i++) counts[g.face(i)]++;
            for (int f = 0; f < Tiles.COUNT; f++) assertEquals(f < Tiles.FLOWERS ? 4 : 1, counts[f]);
        }
    }

    /** Riippumaton ratkaisija: satunnaisia pelejä, juuttuessa perutaan osa siirroista. */
    private static boolean solve(Game g, long seed) {
        Random r = new Random(seed);
        for (int i = 0; i < 400_000; i++) {
            if (g.isWon()) return true;
            List<int[]> pairs = g.availablePairs();
            if (pairs.isEmpty()) {
                for (int back = 1 + r.nextInt(r.nextInt(40) + 1); back > 0; back--) g.undo();
            } else {
                int[] p = pairs.get(r.nextInt(pairs.size()));
                assertTrue(g.remove(p[0], p[1]));
            }
        }
        return false;
    }

    @Test
    public void rejectsBlockedAndMismatchedTiles() {
        Game g = Game.deal(Layout.PYRAMID, Level.MEDIUM, new Random(3));
        Set<String> allowed = new HashSet<>();
        for (int[] p : g.availablePairs()) allowed.add(p[0] + "," + p[1]);
        for (int a = 0; a < 144; a++) {
            for (int b = a; b < 144; b++) {
                if (!allowed.contains(a + "," + b)) assertFalse(g.remove(a, b));
            }
        }
        assertEquals(144, g.remaining());
    }

    @Test
    public void saveShuffleAndUndoRoundTrip() {
        Random r = new Random(7);
        Game g = Game.deal(Layout.CASTLE, Level.MEDIUM, r);
        String start = g.save();
        for (int i = 0; i < 10; i++) {
            int[] p = g.availablePairs().get(0);
            assertTrue(g.remove(p[0], p[1]));
            if (i == 4) assertTrue(g.shuffle(r));
            if (g.availablePairs().isEmpty()) assertTrue(g.shuffle(r));
        }
        g.elapsedMs = 1234;
        Game copy = Game.restore(g.save());
        assertEquals(g.save(), copy.save());
        assertEquals(1234, copy.elapsedMs);
        while (copy.canUndo()) copy.undo();
        copy.elapsedMs = 0;
        // Käytetyt sekoitukset eivät palaudu, muu palautuu.
        assertEquals(start.substring(0, start.lastIndexOf('|')),
                copy.save().substring(0, copy.save().lastIndexOf('|')));
    }

    @Test
    public void shuffleKeepsTilesAndGivesAMove() {
        for (int seed = 0; seed < 50; seed++) {
            Random r = new Random(seed);
            Game g = Game.deal(Layout.TURTLE, Level.MEDIUM, r);
            for (List<int[]> p = g.availablePairs(); !p.isEmpty(); p = g.availablePairs()) {
                int[] m = p.get(r.nextInt(p.size()));
                g.remove(m[0], m[1]);
            }
            int before = g.remaining();
            if (g.shuffle(r)) assertFalse(g.availablePairs().isEmpty());
            assertEquals(before, g.remaining());
        }
    }

    @Test
    public void brokenSaveIsIgnored() {
        assertNull(Game.restore(null));
        assertNull(Game.restore(""));
        assertNull(Game.restore("turtle|0|AAA|111|"));
        assertNull(Game.restore("ei-ole|0|||"));
    }
}
