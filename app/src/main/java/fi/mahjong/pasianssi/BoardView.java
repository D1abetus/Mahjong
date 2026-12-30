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

    private static final float MAX_ZOOM = 3;
    /** Laattojen kuvat piirretään enintään tämän levyisinä (px), jotta muisti riittää. */
    private static final float MAX_CACHED = 360;
    private final float density;
    /** Laatan leveys, kun koko pöytä näkyy, ja leveys, jolle kuvat on piirretty. */
    private float fitW, cacheW;
    private float zoom = 1, boardX, boardY;
    /** Sormien keskipiste ja keskimääräinen etäisyys siitä edellisessä tapahtumassa. */
    private float lastX, lastY, lastSpan;
    private float downX, downY;
    /** Ele on zoomaus tai siirto, joten sormen nosto ei valitse laattaa. */
    private boolean moved;

    public BoardView(Context context, Theme theme, boolean haptics) {
        super(context);
        this.theme = theme;
        this.haptics = haptics;
        art = new TileArt(theme);
        density = getResources().getDisplayMetrics().density;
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
        // Vihjeen pitää näkyä, vaikka pöytä olisi zoomattu muualle.
        if (!onScreen(pair[0]) || !onScreen(pair[1])) measureBoard();
        invalidate();
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        measureBoard();
    }

    /** Sovittaa koko pöydän näkymään. */
    private void measureBoard() {
        if (game == null || getWidth() == 0 || getHeight() == 0) return;
        float pad = 8 * density;
        float w = Math.min((getWidth() - 2 * pad) / cols(), (getHeight() - 2 * pad) / rows());
        // Tabletilla laatat eivät kasva kohtuuttoman isoiksi.
        fitW = Math.min(w, 96 * density);
        zoom = 1;
        place();
        sharpen();
    }

    /** Pöydän koko laatan leveyksinä. Ylemmät kerrokset siirtyvät paksuutensa verran vasemmalle ja ylös. */
    private float cols() {
        return game.layout.width / 2f + TileArt.DEPTH * (game.layout.layers + 1);
    }

    private float rows() {
        return game.layout.height / 2f * TileArt.ASPECT + TileArt.DEPTH * (game.layout.layers + 1);
    }

    /** Laskee laattojen paikat zoomauksesta ja pitää pöydän näkymän reunoissa kiinni. */
    private void place() {
        tileW = fitW * zoom;
        boardX = keepInside(boardX, cols() * tileW, getWidth());
        boardY = keepInside(boardY, rows() * tileW, getHeight());
        originX = boardX + game.layout.layers * TileArt.DEPTH * tileW;
        originY = boardY + game.layout.layers * TileArt.DEPTH * tileW;
    }

    private float keepInside(float start, float size, float room) {
        float pad = 8 * density;
        if (size + 2 * pad <= room + 1) return (room - size) / 2;
        return Math.max(room - pad - size, Math.min(pad, start));
    }

    /** Piirtää laattojen kuvat uudelleen nykyiseen kokoon. Eleen aikana vanhoja kuvia venytetään. */
    public void sharpen() {
        float w = Math.min(tileW, Math.max(fitW, MAX_CACHED));
        if (w == cacheW) return;
        cacheW = w;
        for (int i = 0; i < cache.length; i++) cache[i] = null;
    }

    /** Zoomaa niin, että kohta (x, y) pysyy paikallaan. */
    public void zoomBy(float factor, float x, float y) {
        if (game == null || fitW <= 0) return;
        float max = Math.max(1, Math.min(MAX_ZOOM, 160 * density / fitW));
        float next = Math.max(1, Math.min(max, zoom * factor));
        boardX = x - (x - boardX) * next / zoom;
        boardY = y - (y - boardY) * next / zoom;
        zoom = next;
        place();
        invalidate();
    }

    float zoom() {
        return zoom;
    }

    private boolean onScreen(int i) {
        float x = left(game.layout.slots[i]), y = top(game.layout.slots[i]);
        return x >= 0 && y >= 0 && x + tileW <= getWidth() && y + tileW * TileArt.ASPECT <= getHeight();
    }

    private float left(Layout.Slot s) {
        return originX + s.x * tileW / 2f - s.z * tileW * TileArt.DEPTH;
    }

    private float top(Layout.Slot s) {
        return originY + s.y * tileW * TileArt.ASPECT / 2f - s.z * tileW * TileArt.DEPTH;
    }

    private Bitmap bitmap(int face) {
        if (cache[face] == null) {
            int w = (int) Math.ceil(cacheW * (1 + TileArt.DEPTH)) + 2;
            int h = (int) Math.ceil(cacheW * (TileArt.ASPECT + TileArt.DEPTH)) + 2;
            cache[face] = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            art.drawTile(new Canvas(cache[face]), face, 1, 1, cacheW);
        }
        return cache[face];
    }

    private void drawTile(Canvas canvas, int face, float x, float y) {
        if (cacheW == tileW) {
            canvas.drawBitmap(bitmap(face), x - 1, y - 1, bitmapPaint);
            return;
        }
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(tileW / cacheW, tileW / cacheW);
        canvas.drawBitmap(bitmap(face), -1, -1, bitmapPaint);
        canvas.restore();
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

        canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        Layout.Slot[] slots = game.layout.slots;
        for (int i = 0; i < slots.length; i++) {
            if (!game.isPresent(i)) continue;
            float x = left(slots[i]), y = top(slots[i]);
            if (x > getWidth() + d || y > getHeight() + d || x + w + 2 * d < 0 || y + h + 2 * d < 0) continue;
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
            drawTile(canvas, game.face(i), x, y);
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
            drawTile(canvas, g.face, x, y);
            bitmapPaint.setAlpha(255);
            canvas.restore();
            animating = true;
        }
        canvas.restore();
        if (animating) postInvalidateOnAnimation();
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        if (game == null || !isEnabled()) return false;
        int action = e.getActionMasked();
        // Nouseva sormi on vielä mukana tapahtumassa, mutta sitä ei enää lasketa.
        int lifted = action == MotionEvent.ACTION_POINTER_UP ? e.getActionIndex() : -1;
        int fingers = 0;
        float x = 0, y = 0, span = 0;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i == lifted) continue;
            x += e.getX(i);
            y += e.getY(i);
            fingers++;
        }
        x /= fingers;
        y /= fingers;
        for (int i = 0; i < e.getPointerCount(); i++) {
            if (i != lifted) span += (float) Math.hypot(e.getX(i) - x, e.getY(i) - y) / fingers;
        }

        if (action == MotionEvent.ACTION_DOWN) {
            moved = false;
            downX = x;
            downY = y;
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            moved = true;
        } else if (action == MotionEvent.ACTION_MOVE) {
            // Pieni liike on napautus, ja kokonaan näkyvää pöytää ei voi siirtää.
            if (!moved && zoom > 1 && Math.hypot(x - downX, y - downY) > 10 * density) {
                moved = true;
            } else if (moved) {
                boardX += x - lastX;
                boardY += y - lastY;
                zoomBy(fingers > 1 && lastSpan > density && span > density ? span / lastSpan : 1, x, y);
            }
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            if (moved) {
                sharpen();
                invalidate();
            } else if (action == MotionEvent.ACTION_UP) {
                performClick();
                tap(hitTest(x, y));
            }
        }
        lastX = x;
        lastY = y;
        lastSpan = span;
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
