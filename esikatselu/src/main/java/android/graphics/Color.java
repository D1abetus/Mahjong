package android.graphics;

public class Color {
    public static int alpha(int c) { return c >>> 24; }
    public static int red(int c) { return c >> 16 & 255; }
    public static int green(int c) { return c >> 8 & 255; }
    public static int blue(int c) { return c & 255; }
    public static int rgb(int r, int g, int b) { return 0xFF000000 | r << 16 | g << 8 | b; }

    public static float luminance(int c) {
        return (float) (0.2126 * lin(red(c)) + 0.7152 * lin(green(c)) + 0.0722 * lin(blue(c)));
    }

    private static double lin(int v) {
        double s = v / 255.0;
        return s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
    }

    public static String css(int c) {
        return "rgba(" + red(c) + "," + green(c) + "," + blue(c) + "," + alpha(c) / 255.0 + ")";
    }
}
