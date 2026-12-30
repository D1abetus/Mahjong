package fi.mahjong.pasianssi;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** Rivi laattoja koristeeksi ja teemojen esikatseluun. */
final class TilesView extends View {
    private final TileArt art;
    private final int[] faces;
    private final int tileW;

    TilesView(Context context, Theme theme, float tileDp, int... faces) {
        super(context);
        art = new TileArt(theme);
        this.faces = faces;
        tileW = Ui.dp(context, tileDp);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        setMeasuredDimension(
                (int) Math.ceil(tileW * (faces.length + TileArt.DEPTH)) + 2,
                (int) Math.ceil(tileW * (TileArt.ASPECT + TileArt.DEPTH)) + 2);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        for (int i = 0; i < faces.length; i++) art.drawTile(canvas, faces[i], 1 + i * tileW, 1, tileW);
    }
}
