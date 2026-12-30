package fi.mahjong.pasianssi;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** Pelipöytä: piirtää laatat ja muuttaa kosketukset siirroiksi. */
public final class BoardView extends View {

    public interface Listener {
        void onPairRemoved();
    }

    private static final long REMOVE_MS = 260;
    private static final long SHAKE_MS = 260;
    private static final long HINT_MS = 2400;

    private static final class Ghost {
        final Layout.Slot slot;
        final int face;
        final long start;

        Ghost(Layout.Slot slot, int face, long start) {
            this.slot = slot;
            this.face = face;
            this.start = start;
        }
    }

    private final Theme theme;
    private final TileArt art;
    private final boolean haptics;
    private final Paint bitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final Paint overlay = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outline = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final Bitmap[] cache = new Bitmap[Tiles.COUNT];
    private final List<Ghost> ghosts = new ArrayList<>();

    private Game game;
    private Listener listener;
    private boolean dimBlocked;
    private int selected = -1;
    private int shaking = -1;
    private long shakeStart;
    private int[] hint;
    private long hintStart;
    private float tileW, originX, originY;

    public BoardView(Context context, Theme theme, boolean haptics) {
        super(context);
        this.theme = theme;
        this.haptics = haptics;
        art = new TileArt(theme);
        outline.setStyle(Paint.Style.STROKE);
        outline.setColor(theme.accent);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setGame(Game game) {
        this.game = game;
        ghosts.clear();
        measureBoard();
        refresh();
    }

    /** Kutsutaan, kun pelin tila on muuttunut muuten kuin pöytää koskettamalla. */
    public void refresh() {
        selected = -1;
        hint = null;
        shaking = -1;
        invalidate();
    }

    boolean dimsBlocked() {
        return dimBlocked;
    }

    public void setDimBlocked(boolean dim) {
        dimBlocked = dim;
        invalidate();
    }

    public void showHint(int[] pair) {
        selected = -1;
        hint = pair;
        hintStart = SystemClock.uptimeMillis();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        measureBoard();
    }

    private void measureBoard() {
        if (game == null || getWidth() == 0 || getHeight() == 0) return;
        Layout l = game.layout;
        float pad = 8 * getResources().getDisplayMetrics().density;
        // Ylemmät kerrokset siirtyvät paksuutensa verran vasemmalle ja ylös.
        float extra = TileArt.DEPTH * (l.layers + 1);
        float cols = l.width / 2f + extra;
        float rows = l.height / 2f * TileArt.ASPECT + extra;
        float w = Math.min((getWidth() - 2 * pad) / cols, (getHeight() - 2 * pad) / rows);
        // Tabletilla laatat eivät kasva kohtuuttoman isoiksi.
        w = Math.min(w, 96 * getResources().getDisplayMetrics().density);
        if (w != tileW) {
            for (int i = 0; i < cache.length; i++) cache[i] = null;
        }
        tileW = w;
        originX = (getWidth() - cols * w) / 2f + l.layers * TileArt.DEPTH * w;
        originY = (getHeight() - rows * w) / 2f + l.layers * TileArt.DEPTH * w;
    }

    private float left(Layout.Slot s) {
        return originX + s.x * tileW / 2f - s.z * tileW * TileArt.DEPTH;
    }

    private float top(Layout.Slot s) {
        return originY + s.y * tileW * TileArt.ASPECT / 2f - s.z * tileW * TileArt.DEPTH;
    }

    private Bitmap bitmap(int face) {
        if (cache[face] == null) {
            int w = (int) Math.ceil(tileW * (1 + TileArt.DEPTH)) + 2;
            int h = (int) Math.ceil(tileW * (TileArt.ASPECT + TileArt.DEPTH)) + 2;
            cache[face] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            art.drawTile(new Canvas(cache[face]), face, 1, 1, tileW);
        }
        return cache[face];
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (game == null || tileW <= 0) return;
        long now = SystemClock.uptimeMillis();
        boolean animating = false;
        float w = tileW, h = w * TileArt.ASPECT, r = w * 0.11f, d = w * TileArt.DEPTH;

        float hintPulse = 0;
        if (hint != null) {
            long t = now - hintStart;
            if (t >= HINT_MS) {
                hint = null;
            } else {
                hintPulse = 0.5f + 0.5f * (float) Math.cos(t / 400.0 * Math.PI);
                animating = true;
            }
        }

        Layout.Slot[] slots = game.layout.slots;
        for (int i = 0; i < slots.length; i++) {
            if (!game.isPresent(i)) continue;
            float x = left(slots[i]), y = top(slots[i]);
            if (i == shaking) {
                float t = (now - shakeStart) / (float) SHAKE_MS;
                if (t >= 1) {
                    shaking = -1;
                } else {
                    x += (float) Math.sin(t * Math.PI * 5) * (1 - t) * w * 0.07f;
                    animating = true;
                }
            }
            overlay.setColor(0x33000000);
            rect.set(x + d * 1.4f, y + d * 1.4f, x + w + d * 1.75f, y + h + d * 1.75f);
            canvas.drawRoundRect(rect, r, r, overlay);

            if (i == selected) {
                x -= d * 0.6f;
                y -= d * 0.6f;
            }
            canvas.drawBitmap(bitmap(game.face(i)), x - 1, y - 1, bitmapPaint);
            rect.set(x, y, x + w, y + h);
            boolean hinted = hint != null && (hint[0] == i || hint[1] == i);
            if (i == selected || hinted) {
                float strength = hinted ? hintPulse : 1;
                overlay.setColor(Theme.alpha(theme.accent, (int) (70 * strength)));
                canvas.drawRoundRect(rect, r, r, overlay);
                outline.setStrokeWidth(w * 0.075f);
                outline.setAlpha((int) (90 + 165 * strength));
                canvas.drawRoundRect(rect, r, r, outline);
            } else if (dimBlocked && !game.isFree(i)) {
                overlay.setColor(Theme.alpha(Theme.mix(theme.bottom, 0xFF000000, 0.35f), 115));
                rect.right += d;
                rect.bottom += d;
                canvas.drawRoundRect(rect, r, r, overlay);
            }
        }

        for (int i = ghosts.size() - 1; i >= 0; i--) {
            Ghost g = ghosts.get(i);
            float t = (now - g.start) / (float) REMOVE_MS;
            if (t >= 1) {
                ghosts.remove(i);
                continue;
            }
            float x = left(g.slot), y = top(g.slot), scale = 1 + 0.18f * t;
            canvas.save();
            canvas.scale(scale, scale, x + w / 2, y + h / 2);
            bitmapPaint.setAlpha((int) (255 * (1 - t)));
            canvas.drawBitmap(bitmap(g.face), x - 1, y - 1, bitmapPaint);
            bitmapPaint.setAlpha(255);
            canvas.restore();
            animating = true;
        }
        if (animating) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (game == null || !isEnabled()) return false;
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) return true;
        if (e.getActionMasked() == MotionEvent.ACTION_UP) {
            performClick();
            tap(hitTest(e.getX(), e.getY()));
        }
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }

    private int hitTest(float px, float py) {
        Layout.Slot[] slots = game.layout.slots;
        float d = tileW * TileArt.DEPTH;
        for (int i = slots.length - 1; i >= 0; i--) {
            if (!game.isPresent(i)) continue;
            float x = left(slots[i]), y = top(slots[i]);
            if (px >= x && px < x + tileW + d && py >= y && py < y + tileW * TileArt.ASPECT + d) return i;
        }
        return -1;
    }

    private void tap(int i) {
        hint = null;
        if (i < 0 || i == selected) {
            selected = -1;
        } else if (!game.isFree(i)) {
            shaking = i;
            shakeStart = SystemClock.uptimeMillis();
        } else if (selected >= 0 && Tiles.match(game.face(selected), game.face(i))) {
            int other = selected;
            selected = -1;
            game.remove(other, i);
            if (ValueAnimator.areAnimatorsEnabled()) {
                long now = SystemClock.uptimeMillis();
                ghosts.add(new Ghost(game.layout.slots[other], game.face(other), now));
                ghosts.add(new Ghost(game.layout.slots[i], game.face(i), now));
            }
            buzz(HapticFeedbackConstants.VIRTUAL_KEY);
            if (listener != null) listener.onPairRemoved();
        } else {
            selected = i;
            buzz(HapticFeedbackConstants.KEYBOARD_TAP);
        }
        invalidate();
    }

    private void buzz(int kind) {
        if (haptics) performHapticFeedback(kind);
    }

    /** Laatan etupinnan keskikohta näkymän koordinaateissa. */
    float[] centerOf(int i) {
        Layout.Slot s = game.layout.slots[i];
        return new float[]{left(s) + tileW / 2, top(s) + tileW * TileArt.ASPECT / 2};
    }
}
