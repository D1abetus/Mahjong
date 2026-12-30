package fi.mahjong.pasianssi;

import android.graphics.Color;

/** Väriteemat. Uuden teeman voi lisätä yhdellä rivillä. */
public enum Theme {
    //       nimi               tausta ylä/ala        pinta      teksti     himmeä     korostus   laatta     selkä      muste      punainen   vihreä     sininen
    JADE(R.string.theme_jade, 0xFF1D4A52, 0xFF0F2329, 0xFF285B63, 0xFFF6F0DF, 0xFFB5CBC9, 0xFFEBB84F, 0xFFF8F2E1, 0xFF2F8F74, 0xFF26303A, 0xFFC0342C, 0xFF1F7A4D, 0xFF22578F),
    FELT(R.string.theme_felt, 0xFF23774D, 0xFF114A2D, 0xFF2F895C, 0xFFFFFAEB, 0xFFC4E0CF, 0xFFFFD36B, 0xFFFFFBEF, 0xFFD39A38, 0xFF22292E, 0xFFC62B2B, 0xFF167345, 0xFF1D4F94),
    NIGHT(R.string.theme_night, 0xFF181923, 0xFF0A0A0F, 0xFF282A38, 0xFFECECF4, 0xFFA3A5B8, 0xFFB3A6FF, 0xFF3A3E53, 0xFF7A69EA, 0xFFECECF4, 0xFFFF8580, 0xFF62D6A4, 0xFF86BDFF),
    CHERRY(R.string.theme_cherry, 0xFFFCEDEF, 0xFFF1C9D2, 0xFFFFFFFF, 0xFF4A2531, 0xFF85586A, 0xFFB2345A, 0xFFFFFDF9, 0xFFD46A86, 0xFF3A2A33, 0xFFC22F45, 0xFF2F7D55, 0xFF3A5C9C),
    SAND(R.string.theme_sand, 0xFFF0E4CC, 0xFFD3BB92, 0xFFFFFAEF, 0xFF3B2D1D, 0xFF6E5B43, 0xFF9A4A1F, 0xFFFFFDF5, 0xFF2E6F8E, 0xFF2B2A28, 0xFFB93A22, 0xFF2C7349, 0xFF23598A);

    public final int title;
    public final int top, bottom, surface, text, muted, accent, tile, back, ink, red, green, blue;

    Theme(int title, int top, int bottom, int surface, int text, int muted, int accent,
          int tile, int back, int ink, int red, int green, int blue) {
        this.title = title;
        this.top = top;
        this.bottom = bottom;
        this.surface = surface;
        this.text = text;
        this.muted = muted;
        this.accent = accent;
        this.tile = tile;
        this.back = back;
        this.ink = ink;
        this.red = red;
        this.green = green;
        this.blue = blue;
    }

    public boolean isLight() {
        return Color.luminance(top) > 0.4f;
    }

    public boolean darkTiles() {
        return Color.luminance(tile) < 0.4f;
    }

    public int onAccent() {
        return Color.luminance(accent) > 0.35f ? 0xFF1E1B16 : 0xFFFFFFFF;
    }

    /** Sekoittaa kaksi väriä; amount 0 = a, 1 = b. */
    public static int mix(int a, int b, float amount) {
        return Color.rgb(
                Math.round(Color.red(a) + (Color.red(b) - Color.red(a)) * amount),
                Math.round(Color.green(a) + (Color.green(b) - Color.green(a)) * amount),
                Math.round(Color.blue(a) + (Color.blue(b) - Color.blue(a)) * amount));
    }

    public static int alpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (alpha << 24);
    }
}
