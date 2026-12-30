package android.graphics;

public class Typeface {
    public static final int NORMAL = 0, BOLD = 1;
    public static final Typeface SERIF = new Typeface("TileSerif, serif", 400);
    public static final Typeface SANS_SERIF = new Typeface("Roboto, sans-serif", 400);
    final String family;
    final int weight;
    private Typeface(String family, int weight) { this.family = family; this.weight = weight; }
    public static Typeface create(Typeface t, int style) { return new Typeface(t.family, style == BOLD ? 700 : t.weight); }
    public static Typeface create(String name, int style) {
        return new Typeface(SANS_SERIF.family, style == BOLD ? 700 : name.endsWith("medium") ? 500 : 400);
    }
    public String css(float px) { return weight + " " + px + "px " + family; }
}
