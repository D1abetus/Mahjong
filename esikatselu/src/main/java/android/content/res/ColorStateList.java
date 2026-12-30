package android.content.res;

public class ColorStateList {
    private final int[] colors;
    public ColorStateList(int[][] states, int[] colors) { this.colors = colors; }
    public static ColorStateList valueOf(int c) { return new ColorStateList(null, new int[]{c}); }
    public int getDefaultColor() { return colors[colors.length - 1]; }
    public int get(boolean checked) { return checked ? colors[0] : getDefaultColor(); }
}
