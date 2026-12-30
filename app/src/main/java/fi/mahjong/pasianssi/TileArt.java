package fi.mahjong.pasianssi;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;

import java.util.Locale;

/** Piirtää laatat. Kuviot piirretään 30 x 40 yksikön ruudukkoon ja skaalataan kokoon. */
public final class TileArt {
    /** Laatan paksuus suhteessa leveyteen. */
    public static final float DEPTH = 0.13f;
    public static final float ASPECT = 4f / 3f;

    private static final String[] NUMERALS = {"一", "二", "三", "四", "五", "六", "七", "八", "九"};
    private static final String[] WINDS = {"東", "南", "西", "北"};
    private static final String[] WIND_LETTERS = {"E", "S", "W", "N"};
    private static final String[] SEASONS = {"春", "夏", "秋", "冬"};

    private final Theme theme;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint glyph = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint index = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();
    private final Rect bounds = new Rect();

    public TileArt(Theme theme) {
        this.theme = theme;
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        glyph.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        glyph.setTextLocale(Locale.TRADITIONAL_CHINESE);
        glyph.setTextAlign(Paint.Align.CENTER);
        index.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        index.setTextAlign(Paint.Align.CENTER);
    }

    /** Koko laatta: etupinta kohdassa (x, y), kyljet sen oikealla ja alla. */
    public void drawTile(Canvas c, int face, float x, float y, float w) {
        float h = w * ASPECT, d = w * DEPTH, r = w * 0.11f;
        // Selkä, runko ja etupinta portaittain, jolloin kylki näyttää kaksivärisenä.
        for (int i = 6; i >= 1; i--) {
            float o = d * i / 6f;
            fill.setColor(i > 3 ? Theme.mix(theme.back, 0xFF000000, i == 6 ? 0.25f : 0.08f)
                    : Theme.mix(theme.tile, 0xFF6B5A3A, 0.32f));
            rect.set(x + o, y + o, x + w + o, y + h + o);
            c.drawRoundRect(rect, r, r, fill);
        }
        fill.setColor(theme.tile);
        rect.set(x, y, x + w, y + h);
        c.drawRoundRect(rect, r, r, fill);
        line.setColor(theme.darkTiles() ? Theme.mix(theme.tile, theme.back, 0.75f)
                : Theme.mix(theme.tile, 0xFF000000, 0.22f));
        line.setStrokeWidth(Math.max(1f, w * 0.014f));
        c.drawRoundRect(rect, r, r, line);

        c.save();
        c.translate(x, y);
        c.scale(w / 30f, w / 30f);
        drawFace(c, face);
        c.restore();
    }

    private void drawFace(Canvas c, int f) {
        if (f < Tiles.BAMBOO) {
            dots(c, f + 1);
        } else if (f < Tiles.CHARACTERS) {
            bamboo(c, f - Tiles.BAMBOO + 1);
        } else if (f < Tiles.WINDS) {
            int n = f - Tiles.CHARACTERS;
            text(c, NUMERALS[n], String.valueOf(n + 1), 16.5f, 13, 15, theme.ink);
            text(c, "萬", "M", 15, 28.5f, 16, theme.red);
            corner(c, String.valueOf(n + 1), theme.ink);
        } else if (f < Tiles.DRAGONS) {
            int n = f - Tiles.WINDS;
            text(c, WINDS[n], WIND_LETTERS[n], 15, 22, 23, theme.ink);
            corner(c, WIND_LETTERS[n], theme.ink);
        } else if (f == Tiles.DRAGONS) {
            text(c, "中", "C", 15, 20, 26, theme.red);
        } else if (f == Tiles.DRAGONS + 1) {
            text(c, "發", "F", 15, 20, 25, theme.green);
        } else if (f == Tiles.DRAGONS + 2) {
            stroke(theme.blue, 2.2f);
            c.drawRoundRect(5, 6, 25, 34, 2, 2, line);
            line.setStrokeWidth(0.9f);
            c.drawRoundRect(8, 9, 22, 31, 1, 1, line);
        } else if (f < Tiles.SEASONS) {
            flower(c, f - Tiles.FLOWERS);
        } else {
            season(c, f - Tiles.SEASONS);
        }
    }

    private void dots(Canvas c, int n) {
        int R = theme.red, G = theme.green, B = theme.blue;
        switch (n) {
            case 1:
                fill.setColor(G);
                c.drawCircle(15, 20, 11, fill);
                fill.setColor(theme.tile);
                c.drawCircle(15, 20, 8.6f, fill);
                fill.setColor(R);
                for (int i = 0; i < 8; i++) {
                    double a = Math.PI * i / 4;
                    c.drawCircle(15 + 5.8f * (float) Math.cos(a), 20 + 5.8f * (float) Math.sin(a), 1.7f, fill);
                }
                c.drawCircle(15, 20, 3.1f, fill);
                break;
            case 2:
                dot(c, 15, 11.5f, 5.6f, G);
                dot(c, 15, 28.5f, 5.6f, B);
                break;
            case 3:
                dot(c, 8, 9, 4.7f, B);
                dot(c, 15, 20, 4.7f, R);
                dot(c, 22, 31, 4.7f, G);
                break;
            case 4:
                dot(c, 9, 11.5f, 4.8f, B);
                dot(c, 21, 11.5f, 4.8f, G);
                dot(c, 9, 28.5f, 4.8f, G);
                dot(c, 21, 28.5f, 4.8f, B);
                break;
            case 5:
                dot(c, 8, 9.5f, 4.3f, B);
                dot(c, 22, 9.5f, 4.3f, G);
                dot(c, 15, 20, 4.3f, R);
                dot(c, 8, 30.5f, 4.3f, G);
                dot(c, 22, 30.5f, 4.3f, B);
                break;
            case 6:
                for (int i = 0; i < 3; i++) {
                    float y = i == 0 ? 8.5f : 11f + i * 10.2f;
                    dot(c, 9.5f, y, 4.3f, i == 0 ? G : R);
                    dot(c, 20.5f, y, 4.3f, i == 0 ? G : R);
                }
                break;
            case 7:
                dot(c, 7, 7, 3.6f, G);
                dot(c, 15, 10.5f, 3.6f, G);
                dot(c, 23, 14, 3.6f, G);
                dot(c, 10, 24, 3.9f, R);
                dot(c, 20, 24, 3.9f, R);
                dot(c, 10, 33, 3.9f, R);
                dot(c, 20, 33, 3.9f, R);
                break;
            case 8:
                for (int i = 0; i < 8; i++) {
                    dot(c, i % 2 == 0 ? 10 : 20, 6.8f + (i / 2) * 8.8f, 3.9f, B);
                }
                break;
            default:
                int[] rows = {G, R, B};
                for (int i = 0; i < 9; i++) {
                    dot(c, 6.6f + (i % 3) * 8.4f, 9 + (i / 3) * 11, 3.7f, rows[i / 3]);
                }
        }
    }

    private void dot(Canvas c, float x, float y, float r, int color) {
        fill.setColor(color);
        c.drawCircle(x, y, r, fill);
        stroke(theme.tile, r * 0.2f);
        c.drawCircle(x, y, r * 0.62f, line);
        fill.setColor(theme.tile);
        c.drawCircle(x, y, r * 0.2f, fill);
    }

    private void bamboo(Canvas c, int n) {
        int R = theme.red, G = theme.green, B = theme.blue;
        switch (n) {
            case 1:
                // Yksi iso verso lehtineen erottuu selvästi muista.
                stick(c, 15, 21, 27, 6.5f, G, 0);
                leaf(c, 18, 16, -35, 9, G);
                leaf(c, 12, 23, 215, 9, G);
                leaf(c, 18, 28, -20, 7, G);
                fill.setColor(R);
                c.drawCircle(15, 6.5f, 2.6f, fill);
                break;
            case 2:
                stick(c, 15, 11.5f, 14, 4.2f, B, 0);
                stick(c, 15, 28.5f, 14, 4.2f, G, 0);
                break;
            case 3:
                stick(c, 15, 11.5f, 14, 4.2f, B, 0);
                row(c, 28.5f, 14, G, G);
                break;
            case 4:
                row(c, 11.5f, 14, B, G);
                row(c, 28.5f, 14, G, B);
                break;
            case 5:
                row(c, 11.5f, 14, G, B);
                row(c, 28.5f, 14, B, G);
                stick(c, 15, 20, 14, 4.2f, R, 0);
                break;
            case 6:
                row(c, 11.5f, 14, G, G, G);
                row(c, 28.5f, 14, B, B, B);
                break;
            case 7:
                stick(c, 15, 8, 9.5f, 4.2f, R, 0);
                row(c, 20, 9.5f, G, B, G);
                row(c, 32, 9.5f, G, B, G);
                break;
            case 8:
                for (int i = 0; i < 2; i++) {
                    float y = i == 0 ? 11.5f : 28.5f;
                    int col = i == 0 ? G : B;
                    float tilt = i == 0 ? 28 : -28;
                    stick(c, 6, y, 14, 3.8f, col, 0);
                    stick(c, 24, y, 14, 3.8f, col, 0);
                    stick(c, 12, y, 13, 3.8f, col, tilt);
                    stick(c, 18, y, 13, 3.8f, col, -tilt);
                }
                break;
            default:
                for (int i = 0; i < 3; i++) row(c, 8 + i * 12, 9.5f, R, B, G);
        }
    }

    private void row(Canvas c, float y, float len, int... colors) {
        float gap = colors.length == 2 ? 11 : 8;
        float x = 15 - gap * (colors.length - 1) / 2f;
        for (int color : colors) {
            stick(c, x, y, len, 4.2f, color, 0);
            x += gap;
        }
    }

    private void stick(Canvas c, float x, float y, float len, float w, int color, float degrees) {
        c.save();
        c.rotate(degrees, x, y);
        fill.setColor(color);
        float half = len / 2, r = w * 0.45f;
        c.drawRoundRect(x - w * 0.4f, y - half, x + w * 0.4f, y + half, r, r, fill);
        c.drawRoundRect(x - w / 2, y - half, x + w / 2, y - half + w * 0.55f, r, r, fill);
        c.drawRoundRect(x - w / 2, y - w * 0.28f, x + w / 2, y + w * 0.28f, r, r, fill);
        c.drawRoundRect(x - w / 2, y + half - w * 0.55f, x + w / 2, y + half, r, r, fill);
        stroke(theme.tile, w * 0.16f);
        c.drawLine(x, y - half + w * 0.8f, x, y - w * 0.55f, line);
        c.drawLine(x, y + w * 0.55f, x, y + half - w * 0.8f, line);
        c.restore();
    }

    private void leaf(Canvas c, float x, float y, float degrees, float len, int color) {
        c.save();
        c.translate(x, y);
        c.rotate(degrees);
        path.rewind();
        path.moveTo(0, 0);
        path.quadTo(len * 0.45f, -len * 0.38f, len, 0);
        path.quadTo(len * 0.45f, len * 0.38f, 0, 0);
        fill.setColor(color);
        c.drawPath(path, fill);
        c.restore();
    }

    private void flower(Canvas c, int n) {
        int[] colors = {theme.red, Theme.mix(theme.blue, theme.red, 0.45f),
                Theme.mix(theme.red, 0xFFF0B020, 0.72f), theme.blue};
        int[] petals = {5, 6, 10, 4};
        stroke(theme.green, 1.6f);
        c.drawLine(15, 20, 15, 36, line);
        leaf(c, 15, 33, -35, 9, theme.green);
        leaf(c, 15, 30, 215, 9, theme.green);
        float cx = 15, cy = 15;
        int count = petals[n];
        fill.setColor(colors[n]);
        for (int i = 0; i < count; i++) {
            c.save();
            c.rotate(360f * i / count, cx, cy);
            float half = n == 2 ? 1.7f : n == 3 ? 4.2f : 3.4f;
            c.drawOval(cx - half, cy - 10.5f, cx + half, cy - 1, fill);
            c.restore();
        }
        fill.setColor(n == 2 ? theme.red : Theme.mix(theme.tile, 0xFFF0B020, 0.8f));
        c.drawCircle(cx, cy, 2.7f, fill);
    }

    private void season(Canvas c, int n) {
        int[] colors = {theme.green, theme.red,
                Theme.mix(theme.red, 0xFFE08A00, 0.65f), theme.blue};
        fill.setColor(colors[n]);
        c.drawCircle(15, 20, 12.5f, fill);
        text(c, SEASONS[n], String.valueOf(n + 1), 15, 20, 17, theme.tile);
    }

    private void corner(Canvas c, String s, int color) {
        index.setColor(color);
        index.setTextSize(8.5f);
        c.drawText(s, 5.2f, 9.2f, index);
    }

    /** Keskittää merkin; jos laitteen fontista puuttuu kiinalainen merkki, käytetään varamerkkiä. */
    private void text(Canvas c, String s, String fallback, float cx, float cy, float size, int color) {
        String shown = glyph.hasGlyph(s) ? s : fallback;
        // Mitataan isona, koska pienen fonttikoon rajat pyöristyvät.
        glyph.setTextSize(100);
        glyph.getTextBounds(shown, 0, shown.length(), bounds);
        glyph.setColor(color);
        glyph.setTextSize(size);
        c.drawText(shown, cx, cy - bounds.exactCenterY() * size / 100f, glyph);
    }

    private void stroke(int color, float width) {
        line.setColor(color);
        line.setStrokeWidth(width);
    }
}
