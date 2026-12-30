package fi.mahjong.pasianssi;

import java.util.ArrayList;
import java.util.List;

/**
 * Laattojen paikat. Koordinaatit ovat puolikkaina laattoina, eli yksi laatta on
 * 2 x 2 yksikköä. Näin laatta voi olla myös kahden alla olevan laatan välissä.
 */
public final class Layout {

    public static final class Slot {
        public final int x, y, z;

        Slot(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static final Layout PYRAMID = new Builder("pyramid", R.string.layout_pyramid)
            .block(0, 0, 0, 8, 10)
            .block(1, 2, 3, 6, 7)
            .block(2, 4, 6, 4, 4)
            .block(3, 6, 7, 2, 3)
            .build();

    public static final Layout TURTLE = new Builder("turtle", R.string.layout_turtle)
            .block(0, 2, 0, 12, 1)
            .block(0, 6, 2, 8, 1)
            .block(0, 4, 4, 10, 1)
            .block(0, 2, 6, 12, 2)
            .block(0, 4, 10, 10, 1)
            .block(0, 6, 12, 8, 1)
            .block(0, 2, 14, 12, 1)
            .block(0, 0, 7, 1, 1)
            .block(0, 26, 7, 2, 1)
            .block(1, 8, 2, 6, 6)
            .block(2, 10, 4, 4, 4)
            .block(3, 12, 6, 2, 2)
            .block(4, 13, 7, 1, 1)
            .upright()
            .build();

    public static final Layout CASTLE = new Builder("castle", R.string.layout_castle)
            .block(0, 0, 0, 8, 10)
            .towers(1).towers(2).towers(3)
            .block(1, 6, 6, 2, 4)
            .block(2, 6, 6, 2, 4)
            .build();

    public static final Layout QUICK = new Builder("quick", R.string.layout_quick)
            .block(0, 0, 0, 6, 8)
            .block(1, 2, 3, 4, 5)
            .block(2, 4, 6, 2, 2)
            .build();

    public static final Layout[] ALL = {PYRAMID, TURTLE, CASTLE, QUICK};

    public final String id;
    /** Nimen tekstiresurssi. */
    public final int name;
    public final Slot[] slots;
    /** Koko puolikkaina laattoina. */
    public final int width, height;
    public final int layers;

    private final int[][] above, left, right;

    private Layout(String id, int name, List<Slot> list) {
        this.id = id;
        this.name = name;
        // Piirtojärjestys: alin kerros ensin, sitten vasemmalta ylhäältä oikealle alas.
        list.sort((a, b) -> a.z != b.z ? a.z - b.z : (a.x + a.y) - (b.x + b.y));
        slots = list.toArray(new Slot[0]);
        int w = 0, h = 0, l = 0;
        for (Slot s : slots) {
            w = Math.max(w, s.x + 2);
            h = Math.max(h, s.y + 2);
            l = Math.max(l, s.z + 1);
        }
        width = w;
        height = h;
        layers = l;

        above = new int[slots.length][];
        left = new int[slots.length][];
        right = new int[slots.length][];
        for (int i = 0; i < slots.length; i++) {
            List<Integer> a = new ArrayList<>(), le = new ArrayList<>(), ri = new ArrayList<>();
            Slot s = slots[i];
            for (int j = 0; j < slots.length; j++) {
                Slot o = slots[j];
                if (Math.abs(o.y - s.y) >= 2) continue;
                if (o.z == s.z + 1 && Math.abs(o.x - s.x) < 2) a.add(j);
                if (o.z == s.z && o.x == s.x - 2) le.add(j);
                if (o.z == s.z && o.x == s.x + 2) ri.add(j);
            }
            above[i] = toArray(a);
            left[i] = toArray(le);
            right[i] = toArray(ri);
        }
    }

    public int size() {
        return slots.length;
    }

    /** Laatta on vapaa, kun sen päällä ei ole mitään ja vasen tai oikea sivu on auki. */
    public boolean isFree(int i, boolean[] present) {
        return present[i]
                && !any(above[i], present)
                && (!any(left[i], present) || !any(right[i], present));
    }

    public static Layout byId(String id) {
        for (Layout l : ALL) {
            if (l.id.equals(id)) return l;
        }
        return null;
    }

    private static boolean any(int[] indices, boolean[] present) {
        for (int i : indices) {
            if (present[i]) return true;
        }
        return false;
    }

    private static int[] toArray(List<Integer> list) {
        int[] r = new int[list.size()];
        for (int i = 0; i < r.length; i++) r[i] = list.get(i);
        return r;
    }

    private static final class Builder {
        private final String id;
        private final int name;
        private final List<Slot> slots = new ArrayList<>();

        Builder(String id, int name) {
            this.id = id;
            this.name = name;
        }

        /** Suorakaide: x ja y puolikkaina laattoina, koko kokonaisina laattoina. */
        Builder block(int z, int x, int y, int cols, int rows) {
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    slots.add(new Slot(x + 2 * c, y + 2 * r, z));
                }
            }
            return this;
        }

        Builder towers(int z) {
            return block(z, 0, 0, 2, 2).block(z, 12, 0, 2, 2)
                    .block(z, 0, 16, 2, 2).block(z, 12, 16, 2, 2);
        }

        /**
         * Kääntää leveän pohjan pystyyn. Laattojen järjestys ei muutu, joten ennen kääntämistä
         * tallennettu peli jatkuu samoilla laatoilla.
         */
        Builder upright() {
            slots.replaceAll(s -> new Slot(s.y, s.x, s.z));
            return this;
        }

        Layout build() {
            return new Layout(id, name, slots);
        }
    }
}
