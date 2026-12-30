package fi.mahjong.pasianssi;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Etusivun kuva: kolme laattaa viuhkana. */
final class TileFan extends View {
    private static final int[] FACES = {Tiles.DOTS + 4, Tiles.FLOWERS, Tiles.DRAGONS};

    private final TileArt art;
    private final int tileW;

    TileFan(Context context, Theme theme) {
        super(context);
        art = new TileArt(theme);
        tileW = Ui.dp(context, 58);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(Math.round(tileW * 3.4f), Math.round(tileW * 1.9f));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float x = (getWidth() - tileW) / 2f, y = tileW * 0.12f;
        for (int i = 0; i < FACES.length; i++) {
            canvas.save();
            canvas.rotate((i - 1) * 21, getWidth() / 2f, y + tileW * TileArt.ASPECT * 1.3f);
            art.drawTile(canvas, FACES[i], x, y, tileW);
            canvas.restore();
        }
    }
}
