package fi.mahjong.pasianssi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.pm.ActivityInfo;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Pelinäkymä: pöytä, kello ja toimintopainikkeet. */
public final class GameActivity extends Activity {
    static final String EXTRA_LAYOUT = "layout";
    static final String EXTRA_LEVEL = "level";

    private final Random random = new Random();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable hintTick = this::updateHint;
    private final Runnable tick = new Runnable() {
        @Override
        public void run() {
            updateClock();
            showTime();
            handler.postDelayed(this, 1000 - game.elapsedMs % 1000);
        }
    };

    Game game;
    BoardView board;
    private Store store;
    private Theme theme;
    private TextView status, clock;
    private View undoButton, hintButton, shuffleButton, freeButton;
    private AlertDialog dialog;
    private long resumedAt;
    private boolean running;
    private int hintIndex;
    private String wonText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        theme = store.theme();

        Layout layout = Layout.byId(getIntent().getStringExtra(EXTRA_LAYOUT));
        if (layout == null) layout = Layout.PYRAMID;
        Level level = Level.byName(getIntent().getStringExtra(EXTRA_LEVEL));
        game = store.game(layout, level);
        if (game == null) {
            game = Game.deal(layout, level, random);
            store.setGame(layout, level, game);
        }
        // Leveä pohja pelataan vaakasuunnassa, jotta laatat ovat tarpeeksi isoja.
        boolean wide = game.layout.width > game.layout.height * TileArt.ASPECT;
        setRequestedOrientation(wide ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                : ActivityInfo.SCREEN_ORIENTATION_FULL_USER);
        build();
        if (!store.helpSeen()) {
            // Merkitään nähdyksi vasta suljettaessa, koska näytön kääntyminen luo näkymän uudelleen.
            showDialog(Ui.dialog(this, theme).setTitle(R.string.help).setMessage(R.string.help_text)
                    .setPositiveButton(R.string.ok, (d, w) -> store.setHelpSeen())
                    .setOnCancelListener(d -> store.setHelpSeen()));
        }
    }

    private void build() {
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        board = new BoardView(this, theme, store.haptics());
        board.setContentDescription(getString(R.string.app_name));
        board.setListener(this::onPairRemoved);

        LinearLayout root = new LinearLayout(this);
        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.iconButton(this, R.drawable.ic_back, R.string.back, theme);
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams iconSize =
                new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48));
        status = Ui.text(this, "", 14, theme.muted, false);
        clock = Ui.text(this, "", 20, theme.text, true);
        clock.setFontFeatureSettings("tnum");

        LinearLayout actions = new LinearLayout(this);
        undoButton = action(R.drawable.ic_undo, R.string.undo, v -> undo());
        hintButton = action(R.drawable.ic_hint, R.string.hint, v -> hint());
        shuffleButton = action(R.drawable.ic_shuffle, R.string.shuffle, v -> shuffle());
        freeButton = action(R.drawable.ic_free, R.string.show_free, v -> {
            store.setDimBlocked(!store.dimBlocked());
            updateFreeButton();
        });
        View restart = action(R.drawable.ic_new, R.string.restart, v -> confirmRestart());
        List<View> buttons = new ArrayList<>(
                Arrays.asList(undoButton, hintButton, shuffleButton, freeButton, restart));
        // Ekspertissä ei ole vihjettä eikä vapaiden laattojen näyttöä.
        if (game.level.hints == 0) buttons.remove(hintButton);
        if (!game.level.showsFree()) buttons.remove(freeButton);

        if (landscape) {
            root.setOrientation(LinearLayout.HORIZONTAL);
            LinearLayout side = new LinearLayout(this);
            side.setOrientation(LinearLayout.VERTICAL);
            side.setGravity(Gravity.CENTER_HORIZONTAL);
            clock.setGravity(Gravity.CENTER);
            side.addView(clock);
            actions.setOrientation(LinearLayout.VERTICAL);
            for (View b : buttons) actions.addView(b, new LinearLayout.LayoutParams(-1, 0, 1));
            side.addView(actions, new LinearLayout.LayoutParams(-1, 0, 1));
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.VERTICAL);
            left.addView(back, iconSize);
            root.addView(left);
            LinearLayout middle = new LinearLayout(this);
            middle.setOrientation(LinearLayout.VERTICAL);
            status.setGravity(Gravity.CENTER);
            middle.addView(board, new LinearLayout.LayoutParams(-1, 0, 1));
            middle.addView(status, new LinearLayout.LayoutParams(-1, -2));
            root.addView(middle, new LinearLayout.LayoutParams(0, -1, 1));
            root.addView(side, new LinearLayout.LayoutParams(Ui.dp(this, 80), -1));
        } else {
            root.setOrientation(LinearLayout.VERTICAL);
            bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 20), 0);
            bar.addView(back, iconSize);
            LinearLayout labels = new LinearLayout(this);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.setPadding(Ui.dp(this, 8), 0, 0, 0);
            labels.addView(Ui.text(this, getString(R.string.game_title,
                    game.layout.name, game.level.title), 18, theme.text, true));
            labels.addView(status);
            bar.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
            bar.addView(clock);
            root.addView(bar);
            root.addView(board, new LinearLayout.LayoutParams(-1, 0, 1));
            for (View b : buttons) actions.addView(b, new LinearLayout.LayoutParams(0, Ui.dp(this, 64), 1));
            actions.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), Ui.dp(this, 8));
            root.addView(actions);
        }
        Ui.setContent(this, root, theme);
        updateFreeButton();
        board.setGame(game);
        update();
    }

    private View action(int icon, int label, View.OnClickListener click) {
        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.rounded(this, 0, 14, theme.text));
        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        image.setImageTintList(ColorStateList.valueOf(theme.text));
        b.addView(image, new LinearLayout.LayoutParams(Ui.dp(this, 24), Ui.dp(this, 24)));
        TextView text = Ui.text(this, getString(label), 12, theme.text, false);
        text.setPadding(0, Ui.dp(this, 3), 0, 0);
        text.setGravity(Gravity.CENTER);
        b.addView(text);
        b.setOnClickListener(click);
        return b;
    }

    private void updateFreeButton() {
        boolean on = store.dimBlocked() && game.level.showsFree();
        board.setDimBlocked(on);
        LinearLayout b = (LinearLayout) freeButton;
        int color = on ? theme.accent : theme.text;
        ((ImageView) b.getChildAt(0)).setImageTintList(ColorStateList.valueOf(color));
        ((TextView) b.getChildAt(1)).setTextColor(color);
        b.setSelected(on);
    }

    private void update() {
        int pairs = game.availablePairs().size();
        boolean landscape = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;
        String text = getString(R.string.status, game.remaining(), pairs);
        // Vaakanäkymässä ei ole otsikkoa, joten taso näytetään tilarivillä.
        status.setText(landscape ? game.level.title + ": " + text : text);
        enable(undoButton, game.canUndo());
        updateHint();
        label(shuffleButton, counted(R.string.shuffle, game.shufflesLeft()));
        enable(shuffleButton, !game.isWon() && game.shufflesLeft() > 0);
        showTime();
    }

    private static void label(View button, String text) {
        ((TextView) ((LinearLayout) button).getChildAt(1)).setText(text);
    }

    /** Painikkeen teksti; rajatulla tasolla perään tulee, montako kertaa on jäljellä. */
    private String counted(int text, int left) {
        return left == Game.UNLIMITED ? getString(text)
                : getString(R.string.counted, getString(text), left);
    }

    private static void enable(View v, boolean on) {
        v.setEnabled(on);
        v.setAlpha(on ? 1 : 0.4f);
    }

    private void showTime() {
        clock.setText(Store.time(game.elapsedMs));
    }

    private void updateClock() {
        if (!running) return;
        long now = SystemClock.elapsedRealtime();
        game.elapsedMs += now - resumedAt;
        resumedAt = now;
    }

    private void startClock() {
        if (running || game.isWon()) return;
        running = true;
        resumedAt = SystemClock.elapsedRealtime();
        handler.post(tick);
    }

    private void stopClock() {
        updateClock();
        running = false;
        handler.removeCallbacks(tick);
    }

    @Override
    protected void onResume() {
        super.onResume();
        startClock();
        updateHint();
        if (game.isWon()) showWon(); else checkStuck();
    }

    @Override
    protected void onPause() {
        stopClock();
        handler.removeCallbacks(hintTick);
        store.setGame(game.layout, game.level, game.isWon() ? null : game);
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (dialog != null) dialog.dismiss();
        super.onDestroy();
    }

    private void onPairRemoved() {
        hintIndex = 0;
        if (game.isWon()) {
            stopClock();
            store.setGame(game.layout, game.level, null);
            update();
            recordWin();
            showWon();
        } else {
            update();
            checkStuck();
        }
    }

    private void undo() {
        if (game.undo()) {
            hintIndex = 0;
            board.refresh();
            update();
        }
    }

    private void hint() {
        List<int[]> pairs = game.availablePairs();
        if (pairs.isEmpty() || game.hintsLeft() == 0 || store.hintWait() > 0) return;
        // Seuraava vihje samassa tilanteessa näyttää eri parin.
        board.showHint(pairs.get(hintIndex++ % pairs.size()));
        game.useHint();
        store.startHintWait();
        showTime();
        updateHint();
    }

    /** Näyttää vihjeen odotusajan painikkeessa ja päivittää sitä sekunnin välein. */
    private void updateHint() {
        handler.removeCallbacks(hintTick);
        long wait = game.hintsLeft() > 0 ? store.hintWait() : 0;
        label(hintButton, wait > 0 ? getString(R.string.hint_wait, (wait + 999) / 1000)
                : counted(R.string.hint, game.hintsLeft()));
        enable(hintButton, wait == 0 && game.hintsLeft() > 0 && !game.availablePairs().isEmpty());
        if (wait > 0) handler.postDelayed(hintTick, (wait - 1) % 1000 + 1);
    }

    private void shuffle() {
        if (game.shuffle(random)) {
            hintIndex = 0;
            board.refresh();
            update();
        } else {
            showDialog(Ui.dialog(this, theme).setMessage(R.string.unshufflable_text)
                    .setPositiveButton(R.string.undo, (d, w) -> undo())
                    .setNegativeButton(R.string.restart_confirm, (d, w) -> restart()));
        }
    }

    private void confirmRestart() {
        if (!game.canUndo()) {
            restart();
            return;
        }
        showDialog(Ui.dialog(this, theme).setTitle(R.string.restart_title)
                .setMessage(R.string.restart_text)
                .setPositiveButton(R.string.restart_confirm, (d, w) -> restart())
                .setNegativeButton(R.string.cancel, null));
    }

    private void restart() {
        stopClock();
        if (!game.isWon() && game.canUndo()) store.addLoss(game.layout, game.level);
        game = Game.deal(game.layout, game.level, random);
        store.setGame(game.layout, game.level, game);
        hintIndex = 0;
        board.setGame(game);
        update();
        startClock();
    }

    private void checkStuck() {
        if (!game.availablePairs().isEmpty()) return;
        if (game.shufflesLeft() == 0) {
            showDialog(Ui.dialog(this, theme).setTitle(R.string.stuck_title)
                    .setMessage(R.string.stuck_text_no_shuffle)
                    .setPositiveButton(R.string.undo, (d, w) -> undo())
                    .setNegativeButton(R.string.restart_confirm, (d, w) -> restart()));
            return;
        }
        showDialog(Ui.dialog(this, theme).setTitle(R.string.stuck_title)
                .setMessage(R.string.stuck_text)
                .setPositiveButton(R.string.shuffle, (d, w) -> shuffle())
                .setNegativeButton(R.string.undo, (d, w) -> undo())
                .setNeutralButton(R.string.restart_confirm, (d, w) -> restart()));
    }

    /** Kirjaa voiton kerran; ikkuna voidaan näyttää uudelleen, kun peliin palataan. */
    private void recordWin() {
        long time = game.elapsedMs, best = store.best(game.layout, game.level);
        if (best == 0) {
            wonText = getString(R.string.won_text, Store.time(time));
        } else if (time < best) {
            wonText = getString(R.string.won_best, Store.time(time));
        } else {
            wonText = getString(R.string.won_text_with_best, Store.time(time), Store.time(best));
        }
        store.addWin(game.layout, game.level, time);
    }

    private void showWon() {
        showDialog(Ui.dialog(this, theme).setTitle(R.string.won_title).setMessage(wonText)
                .setCancelable(false)
                .setPositiveButton(R.string.play_again, (d, w) -> restart())
                .setNegativeButton(R.string.to_home, (d, w) -> finish()));
    }

    private void showDialog(AlertDialog.Builder builder) {
        if (dialog != null) dialog.dismiss();
        dialog = Ui.show(builder, theme);
    }
}
