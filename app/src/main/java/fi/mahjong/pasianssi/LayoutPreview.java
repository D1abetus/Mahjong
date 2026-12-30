package fi.mahjong.pasianssi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Pieni kuva pohjan muodosta. Ylemmät kerrokset ovat vaaleampia. */
final class LayoutPreview extends View {
    private final Theme theme;
    private final Layout layout;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    LayoutPreview(Context context, Theme theme, Layout layout) {
        super(context);
        this.theme = theme;
        this.layout = layout;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float unit = Math.min(getWidth() / (float) layout.width,
                getHeight() / (layout.height * TileArt.ASPECT));
        float uy = unit * TileArt.ASPECT, gap = Math.max(1, unit * 0.16f);
        float ox = (getWidth() - unit * layout.width) / 2;
        float oy = (getHeight() - uy * layout.height) / 2;
        int low = Theme.mix(theme.surface, theme.back, 0.75f);
        int high = theme.isLight() ? Theme.mix(theme.back, 0xFF000000, 0.55f) : theme.tile;
        if (theme == Theme.NIGHT) high = theme.accent;
        for (Layout.Slot s : layout.slots) {
            paint.setColor(Theme.mix(low, high, s.z / (float) (layout.layers - 1)));
            float x = ox + s.x * unit, y = oy + s.y * uy;
            canvas.drawRoundRect(x, y, x + 2 * unit - gap, y + 2 * uy - gap, unit * 0.3f, unit * 0.3f, paint);
        }
    }
}
