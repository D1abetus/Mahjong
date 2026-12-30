package fi.mahjong.pasianssi;

import static org.junit.Assert.*;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.Shadows;
import org.robolectric.android.controller.ActivityController;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import org.robolectric.shadows.ShadowAlertDialog;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Avaa oikeat näkymät, pelaa niitä kosketuksilla ja tallentaa kuvat kansioon build/screens. */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 35, qualifiers = "w411dp-h891dp-port-420dpi")
public class ScreenTest {
    private final Context app = RuntimeEnvironment.getApplication();
    private final Store store = new Store(app);

    private static void shoot(Activity a, String name) throws Exception {
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View v = a.getWindow().getDecorView();
        assertTrue(v.getWidth() > 0);
        Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        File dir = new File("build/screens");
        dir.mkdirs();
        try (FileOutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
            b.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
    }

    private static void tap(BoardView v, int tile) {
        float[] p = v.centerOf(tile);
        long t = SystemClock.uptimeMillis();
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, p[0], p[1], 0));
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_UP, p[0], p[1], 0));
    }

    private static View find(View v, String text) {
        if (v instanceof TextView && ((TextView) v).getText().toString().equals(text)) return v;
        if (v instanceof ViewGroup) {
            for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) {
                View f = find(((ViewGroup) v).getChildAt(i), text);
                if (f != null) return f;
            }
        }
        return null;
    }

    private static void click(Activity a, String text) {
        View v = find(a.getWindow().getDecorView(), text);
        assertNotNull(text, v);
        while (!v.hasOnClickListeners()) v = (View) v.getParent();
        assertTrue(v.performClick());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    private Intent play(Layout l) {
        return play(l, Level.MEDIUM);
    }

    private Intent play(Layout l, Level level) {
        store.setHelpSeen();
        return new Intent(app, GameActivity.class).putExtra(GameActivity.EXTRA_LAYOUT, l.id)
                .putExtra(GameActivity.EXTRA_LEVEL, level.name());
    }

    @Test
    public void homeAndSettingsInEveryTheme() throws Exception {
        Game g = Game.deal(Layout.CASTLE, Level.MEDIUM, new Random(2));
        int[] p = g.availablePairs().get(0);
        g.remove(p[0], p[1]);
        store.setGame(g.layout, g.level, g);
        store.setBest(Layout.PYRAMID, Level.MEDIUM, 754_000);
        for (Theme t : Theme.values()) {
            store.setTheme(t);
            shoot(Robolectric.setupActivity(HomeActivity.class), "home-" + t);
        }
        SettingsActivity s = Robolectric.setupActivity(SettingsActivity.class);
        click(s, "Yö");
        assertEquals(Theme.NIGHT, store.theme());
        shoot(s, "settings-NIGHT");
        click(s, "Jade");
        shoot(s, "settings-JADE");
    }

    @Test
    @Config(qualifiers = "w411dp-h1300dp-port-420dpi")
    public void updateResultsAreShown() throws Exception {
        SettingsActivity s = Robolectric.setupActivity(SettingsActivity.class);
        shoot(s, "settings-update");
        s.showResult(new UpdateChecker.Result(UpdateChecker.Status.NO_RELEASES, null, null, 0));
        assertEquals("Päivityksiä ei ole vielä julkaistu.", message());
        s.showResult(new UpdateChecker.Result(UpdateChecker.Status.NEWER, "9.0", "", 1));
        assertTrue(message().startsWith("Uusi versio 9.0 on saatavilla."));

        // Käyttäjä peruu Androidin kysymyksen: päivitystä tarjotaan uudelleen.
        Intent question = new Intent("kysymys");
        answer(PackageInstaller.STATUS_PENDING_USER_ACTION, question);
        assertTrue(message().startsWith("Hyväksy asennus"));
        assertEquals("kysymys", Shadows.shadowOf(RuntimeEnvironment.getApplication())
                .getNextStartedActivity().getAction());
        answer(PackageInstaller.STATUS_FAILURE_ABORTED, null);
        assertTrue(message().startsWith("Uusi versio 9.0 on saatavilla."));
        answer(PackageInstaller.STATUS_FAILURE_CONFLICT, null);
        assertTrue(message().startsWith("Päivitys ei onnistunut."));

        // Suljettu ikkuna ei avaudu itsestään.
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        answer(PackageInstaller.STATUS_FAILURE, null);
        assertSame(d, ShadowAlertDialog.getLatestAlertDialog());
        assertFalse(d.isShowing());
    }

    private static String message() {
        return Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getMessage().toString();
    }

    private void answer(int status, Intent question) {
        new Updater().onReceive(app, new Intent().putExtra(PackageInstaller.EXTRA_STATUS, status)
                .putExtra(Intent.EXTRA_INTENT, question));
        Shadows.shadowOf(Looper.getMainLooper()).idle();
    }

    @Test
    public void updateIsGivenToInstallerOnlyWhenWhole() throws Exception {
        List<Integer> percents = new ArrayList<>();
        Updater.listener = (state, percent) -> percents.add(percent);
        PackageInstaller installer = app.getPackageManager().getPackageInstaller();
        byte[] apk = new byte[100_000];
        for (long wrong : new long[]{99_999, 100_001}) {
            assertThrows(IOException.class,
                    () -> Updater.install(app, new ByteArrayInputStream(apk), wrong));
            assertTrue(installer.getMySessions().isEmpty());
        }
        Updater.install(app, new ByteArrayInputStream(apk), apk.length);
        assertEquals(1, installer.getMySessions().size());
        assertEquals(app.getPackageName(), installer.getMySessions().get(0).getAppPackageName());
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(percents.contains(100));
        Updater.listener = null;
    }

    @Test
    public void boardsInPortrait() throws Exception {
        for (Theme t : Theme.values()) {
            store.setTheme(t);
            GameActivity a = Robolectric.buildActivity(GameActivity.class, play(Layout.PYRAMID)).setup().get();
            shoot(a, "game-" + t);
        }
        store.setTheme(Theme.JADE);
        store.setDimBlocked(true);
        for (Layout l : new Layout[]{Layout.TURTLE, Layout.CASTLE, Layout.QUICK}) {
            GameActivity a = Robolectric.buildActivity(GameActivity.class, play(l)).setup().get();
            int[] p = a.game.availablePairs().get(0);
            tap(a.board, p[0]);
            shoot(a, "game-" + l.id);
        }
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-420dpi")
    public void boardInLandscape() throws Exception {
        GameActivity a = Robolectric.buildActivity(GameActivity.class, play(Layout.PYRAMID)).setup().get();
        click(a, "Vihje");
        shoot(a, "game-landscape");
    }

    /** Etsii ratkaisun ensin pelkällä logiikalla; juuttuessa perutaan osa siirroista. */
    private static List<int[]> solution(Game g) {
        Random r = new Random(1);
        ArrayList<int[]> moves = new ArrayList<>();
        for (int i = 0; i < 2_000_000 && !g.isWon(); i++) {
            List<int[]> pairs = g.availablePairs();
            if (pairs.isEmpty()) {
                for (int back = 1 + r.nextInt(r.nextInt(40) + 1); back > 0 && g.undo(); back--) {
                    moves.remove(moves.size() - 1);
                }
            } else {
                int[] p = pairs.get(r.nextInt(pairs.size()));
                g.remove(p[0], p[1]);
                moves.add(p);
            }
        }
        assertTrue(g.isWon());
        return moves;
    }

    private GameActivity resume(Game g) {
        store.setHelpSeen();
        store.setGame(g.layout, g.level, g);
        GameActivity a = Robolectric.buildActivity(GameActivity.class, play(g.layout, g.level)).setup().get();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        return a;
    }

    @Test
    public void playsToTheEndByTouch() {
        for (Layout l : new Layout[]{Layout.QUICK, Layout.PYRAMID, Layout.CASTLE}) {
            GameActivity a = resume(Game.deal(l, Level.MEDIUM, new Random(3)));
            for (int[] p : solution(Game.deal(l, Level.MEDIUM, new Random(3)))) {
                int before = a.game.remaining();
                tap(a.board, p[0]);
                tap(a.board, p[1]);
                assertEquals(before - 2, a.game.remaining());
            }
            assertTrue(a.game.isWon());
            assertNull(store.game(l, Level.MEDIUM));
            assertEquals(1, store.stats(l, Level.MEDIUM).wins);
            assertEquals("Pöytä on tyhjä!",
                    Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).getTitle().toString());
        }
    }

    @Test
    public void stuckGameOffersShuffleAndUndo() throws Exception {
        for (int button : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE}) {
            Random r = new Random(4);
            Game g = Game.deal(Layout.PYRAMID, Level.MEDIUM, r);
            for (List<int[]> p = g.availablePairs(); !p.isEmpty(); p = g.availablePairs()) {
                int[] m = p.get(r.nextInt(p.size()));
                g.remove(m[0], m[1]);
            }
            assertFalse(g.isWon());
            GameActivity a = resume(g);
            AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
            assertEquals("Ei enää siirtoja", Shadows.shadowOf(d).getTitle().toString());
            d.getButton(button).performClick();
            Shadows.shadowOf(Looper.getMainLooper()).idle();
            assertFalse(a.game.availablePairs().isEmpty());
        }
    }

    @Test
    public void hintHasCooldown() {
        GameActivity a = resume(Game.deal(Layout.PYRAMID, Level.MEDIUM, new Random(3)));
        click(a, "Vihje");
        View root = a.getWindow().getDecorView();
        assertNull(find(root, "Vihje"));
        TextView label = (TextView) find(root, "30 s");
        assertNotNull(label);
        View button = (View) label.getParent();
        assertFalse(button.isEnabled());
        long time = a.game.elapsedMs;
        button.performClick();
        assertTrue(a.game.elapsedMs < time + Game.HINT_PENALTY_MS);

        // Odotus jatkuu toisessakin pelissä ja päättyy ajallaan.
        GameActivity b = resume(Game.deal(Layout.QUICK, Level.MEDIUM, new Random(3)));
        assertNull(find(b.getWindow().getDecorView(), "Vihje"));
        app.getSharedPreferences("mahjong", 0).edit()
                .putLong("hintAt", System.currentTimeMillis() - 1).commit();
        Shadows.shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
        assertTrue(((View) find(b.getWindow().getDecorView(), "Vihje").getParent()).isEnabled());
    }

    @Test
    public void everyLayoutKeepsItsOwnGame() {
        Game quick = Game.deal(Layout.QUICK, Level.MEDIUM, new Random(1));
        Game castle = Game.deal(Layout.CASTLE, Level.MEDIUM, new Random(1));
        // Version 1.0 tallennus siirtyy oman pohjansa peliksi.
        app.getSharedPreferences("mahjong", 0).edit().putString("game", quick.save().split("\\|MEDIUM")[0]).putLong("best_quick", 5000).commit();
        Store s = new Store(app);
        s.setGame(Layout.CASTLE, Level.MEDIUM, castle);
        assertEquals(quick.save(), new Store(app).game(Layout.QUICK, Level.MEDIUM).save());
        assertEquals(castle.save(), new Store(app).game(Layout.CASTLE, Level.MEDIUM).save());
        assertEquals(5000, new Store(app).best(Layout.QUICK, Level.MEDIUM));
        assertEquals(0, s.best(Layout.QUICK, Level.EASY));
        assertNull(s.game(Layout.CASTLE, Level.HARD));
        assertNull(s.game(Layout.TURTLE, Level.MEDIUM));
        s.setGame(Layout.QUICK, Level.MEDIUM, null);
        assertNull(new Store(app).game(Layout.QUICK, Level.MEDIUM));
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-420dpi")
    public void homeInLandscape() throws Exception {
        store.setBest(Layout.QUICK, Level.MEDIUM, 200_000);
        shoot(Robolectric.setupActivity(HomeActivity.class), "home-landscape");
    }

    @Test
    public void expertHasNoHintNoFreeTilesAndOneShuffle() throws Exception {
        // Toisella tasolla päälle jätetty tummennus ei saa paljastaa vapaita laattoja.
        store.setDimBlocked(true);
        GameActivity a = resume(Game.deal(Layout.PYRAMID, Level.EXPERT, new Random(3)));
        assertFalse(a.board.dimsBlocked());
        assertNull(find(a.getWindow().getDecorView(), "Vapaat"));
        View root = a.getWindow().getDecorView();
        assertNull(find(root, "Vihje"));
        assertNull(find(root, "Vihje (0)"));
        shoot(a, "game-expert");
        click(a, "Sekoita (1)");
        assertFalse(((View) find(root, "Sekoita (0)").getParent()).isEnabled());
        click(a, "Kumoa");
        assertNotNull(find(root, "Sekoita (0)"));

        // Umpikujassa ei tarjota sekoitusta, kun se on käytetty.
        Game g = a.game;
        Random r = new Random(1);
        for (List<int[]> p = g.availablePairs(); !p.isEmpty(); p = g.availablePairs()) {
            int[] m = p.get(r.nextInt(p.size()));
            g.remove(m[0], m[1]);
        }
        GameActivity b = resume(g);
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertEquals("Kumoa", d.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertFalse(b.game.availablePairs().isEmpty());
    }

    @Test
    public void levelIsChosenOnHomePage() throws Exception {
        store.setHelpSeen();
        HomeActivity h = Robolectric.setupActivity(HomeActivity.class);
        // Ensimmäinen valitsin kuuluu Pyramidille, eikä se muuta muita pohjia.
        click(h, "Vaikea");
        assertEquals(Level.HARD, store.level(Layout.PYRAMID));
        assertEquals(Level.MEDIUM, store.level(Layout.TURTLE));
        store.setLevel(Layout.QUICK, Level.EXPERT);
        click(h, "Pelaa");
        Intent i = Shadows.shadowOf(h).getNextStartedActivity();
        ActivityController<GameActivity> c = Robolectric.buildActivity(GameActivity.class, i).setup();
        GameActivity a = c.get();
        assertEquals(Level.HARD, a.game.level);
        assertNotNull(find(a.getWindow().getDecorView(), "Pyramidi, Vaikea"));
        click(a, "Vihje (3)");
        assertEquals(2, a.game.hintsLeft());
        c.pause();
        h = Robolectric.setupActivity(HomeActivity.class);
        shoot(h, "home-hard");
        assertNotNull(find(h.getWindow().getDecorView(), "Kesken, aika 0:10"));
    }

    @Test
    public void statsAreCountedShownAndReset() throws Exception {
        Layout l = Layout.PYRAMID;
        store.addWin(l, Level.HARD, 700_000);
        store.addWin(l, Level.HARD, 600_000);
        store.addLoss(l, Level.HARD);
        store.addWin(l, Level.HARD, 3_800_000);
        Store.Stats s = store.stats(l, Level.HARD);
        assertEquals(4, s.played);
        assertEquals(3, s.wins);
        assertEquals(1, s.streak);
        assertEquals(2, s.longest);
        assertEquals(600_000, s.best);
        assertEquals(0, store.stats(l, Level.EASY).played);

        // Aloitettu peli on uuden alkaessa häviö, koskematon ei.
        GameActivity a = resume(Game.deal(l, Level.EASY, new Random(1)));
        click(a, "Uusi");
        assertEquals(0, store.stats(l, Level.EASY).played);
        int[] p = a.game.availablePairs().get(0);
        tap(a.board, p[0]);
        tap(a.board, p[1]);
        click(a, "Uusi");
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(1, store.stats(l, Level.EASY).played);
        assertEquals(0, store.stats(l, Level.EASY).wins);

        StatsActivity view = Robolectric.setupActivity(StatsActivity.class);
        assertNotNull(find(view.getWindow().getDecorView(), "75 %"));
        assertNotNull(find(view.getWindow().getDecorView(), "10:00"));
        shoot(view, "stats");
        click(view, "Linna");
        assertNull(find(view.getWindow().getDecorView(), "75 %"));

        SettingsActivity settings = Robolectric.setupActivity(SettingsActivity.class);
        click(settings, "Nollaa tilasto");
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertEquals("Oletko varma?", Shadows.shadowOf(d).getTitle().toString());
        d.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(4, store.stats(l, Level.HARD).played);
        click(settings, "Nollaa tilasto");
        ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertEquals(0, store.stats(l, Level.HARD).played);
        assertEquals(0, store.best(l, Level.HARD));
        assertNotNull(store.game(l, Level.EASY));
    }

    /** Kaksi sormea vaakasuunnassa kohdan (x, y) molemmin puolin. */
    private static void fingers(BoardView v, int action, float x, float y, float apart) {
        MotionEvent.PointerProperties[] ids = {new MotionEvent.PointerProperties(), new MotionEvent.PointerProperties()};
        MotionEvent.PointerCoords[] at = {new MotionEvent.PointerCoords(), new MotionEvent.PointerCoords()};
        for (int i = 0; i < 2; i++) {
            ids[i].id = i;
            at[i].x = x + (i == 0 ? -apart : apart) / 2;
            at[i].y = y;
        }
        long t = SystemClock.uptimeMillis();
        int count = action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_UP ? 1 : 2;
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, action, count, ids, at, 0, 0, 1, 1, 0, 0, 0, 0));
    }

    private static void pinch(BoardView v, float x, float y, float from, float to) {
        int second = 1 << MotionEvent.ACTION_POINTER_INDEX_SHIFT;
        fingers(v, MotionEvent.ACTION_DOWN, x, y, from);
        fingers(v, MotionEvent.ACTION_POINTER_DOWN | second, x, y, from);
        for (int i = 1; i <= 5; i++) fingers(v, MotionEvent.ACTION_MOVE, x, y, from + (to - from) * i / 5);
        fingers(v, MotionEvent.ACTION_POINTER_UP | second, x, y, to);
        fingers(v, MotionEvent.ACTION_UP, x, y, to);
    }

    private static void drag(BoardView v, float x, float y, float dx, float dy) {
        long t = SystemClock.uptimeMillis();
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0));
        for (int i = 1; i <= 10; i++) {
            v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_MOVE, x + dx * i / 10, y + dy * i / 10, 0));
        }
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_UP, x + dx, y + dy, 0));
    }

    @Test
    public void boardZoomsAndMovesWithFingers() throws Exception {
        GameActivity a = resume(Game.deal(Layout.PYRAMID, Level.EASY, new Random(4)));
        BoardView v = a.board;
        int[] pair = a.game.availablePairs().get(0);
        float[] home = v.centerOf(pair[0]);
        int tiles = a.game.remaining();

        // Zoomaus pitää sormien välisen kohdan paikallaan eikä valitse laattaa.
        pinch(v, home[0], home[1], 200, 400);
        assertEquals(2, v.zoom(), 0.01f);
        shoot(a, "game-zoom");
        pinch(v, home[0], home[1], 200, 2000);
        assertEquals(3, v.zoom(), 0.01f);
        assertEquals(tiles, a.game.remaining());

        // Siirto näyttää muut laatat, ja pöytä pysyy reunoissa.
        for (int tile : pair) {
            for (int i = 0; i < 20; i++) {
                float[] p = v.centerOf(tile);
                float dx = v.getWidth() / 2f - p[0], dy = v.getHeight() / 2f - p[1];
                drag(v, v.getWidth() / 2f, v.getHeight() / 2f, Math.signum(dx) * Math.min(300, Math.abs(dx)),
                        Math.signum(dy) * Math.min(300, Math.abs(dy)));
            }
            float[] p = v.centerOf(tile);
            assertTrue(p[0] > 0 && p[0] < v.getWidth() && p[1] > 0 && p[1] < v.getHeight());
            tap(v, tile);
        }
        assertEquals(tiles - 2, a.game.remaining());

        // Vihje tuo koko pöydän näkyviin, jos pari ei muuten näy.
        for (int[] next : a.game.availablePairs()) {
            pinch(v, 0, 0, 200, 2000);
            v.showHint(next);
            for (int tile : next) {
                float[] p = v.centerOf(tile);
                assertTrue(p[0] > 0 && p[0] < v.getWidth() && p[1] > 0 && p[1] < v.getHeight());
            }
        }
        pinch(v, 300, 300, 2000, 100);
        assertEquals(1, v.zoom(), 0);
        assertEquals(home[0], v.centerOf(pair[0])[0], 0.5f);
        assertEquals(home[1], v.centerOf(pair[0])[1], 0.5f);
    }

    @Test
    public void languageIsFinnishUntilChanged() throws Exception {
        // Testipuhelimen kieli on englanti, mutta peli alkaa suomeksi.
        assertEquals("en", app.getResources().getConfiguration().getLocales().get(0).getLanguage());
        ActivityController<HomeActivity> home = Robolectric.buildActivity(HomeActivity.class).setup();
        assertNotNull(find(home.get().getWindow().getDecorView(), "Kilpikonna"));
        home.pause();

        ActivityController<SettingsActivity> settings = Robolectric.buildActivity(SettingsActivity.class).setup();
        click(settings.get(), "English");
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertNotNull(find(settings.get().getWindow().getDecorView(), "Settings"));
        shoot(settings.get(), "settings-english");

        home.resume();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        View root = home.get().getWindow().getDecorView();
        assertNotNull(find(root, "Turtle"));
        assertNull(find(root, "Kilpikonna"));
        shoot(home.get(), "home-english");
        shoot(Robolectric.setupActivity(StatsActivity.class), "stats-english");
        GameActivity a = resume(Game.deal(Layout.PYRAMID, Level.HARD, new Random(2)));
        assertNotNull(find(a.getWindow().getDecorView(), "Pyramid, Hard"));
        shoot(a, "game-english");

        click(settings.get(), "Suomi");
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertNotNull(find(settings.get().getWindow().getDecorView(), "Asetukset"));
    }

    @Test
    public void helpStaysUntilClosed() {
        Intent i = new Intent(app, GameActivity.class).putExtra(GameActivity.EXTRA_LAYOUT, "pyramid");
        ActivityController<GameActivity> c = Robolectric.buildActivity(GameActivity.class, i).setup();
        c.recreate();
        assertFalse(store.helpSeen());
        AlertDialog d = ShadowAlertDialog.getLatestAlertDialog();
        assertTrue(d.isShowing());
        d.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
        Shadows.shadowOf(Looper.getMainLooper()).idle();
        assertTrue(store.helpSeen());
    }

    @Test
    public void gameSurvivesRecreation() {
        ActivityController<GameActivity> c =
                Robolectric.buildActivity(GameActivity.class, play(Layout.PYRAMID)).setup();
        int[] p = c.get().game.availablePairs().get(0);
        tap(c.get().board, p[0]);
        tap(c.get().board, p[1]);
        assertEquals(142, c.get().game.remaining());
        int face = c.get().game.face(50);
        c.recreate();
        assertEquals(142, c.get().game.remaining());
        assertEquals(face, c.get().game.face(50));
    }

    @Test
    public void versionsAndReleasesAreParsed() throws Exception {
        assertTrue(UpdateChecker.compare("1.10", "1.9") > 0);
        assertEquals(0, UpdateChecker.compare("1.0", "1.0.0"));
        String json = "{\"tag_name\":\"v1.1\",\"assets\":["
                + "{\"size\":5,\"browser_download_url\":\"https://evil.example/x.apk\"},"
                + "{\"size\":7,\"browser_download_url\":\"https://github.com/a/b/releases/download/v1.1/m.apk\"}]}";
        UpdateChecker.Result r = UpdateChecker.parse(json, "a/b", "1.0");
        assertEquals(UpdateChecker.Status.NEWER, r.status);
        assertEquals("https://github.com/a/b/releases/download/v1.1/m.apk", r.url);
        assertEquals(7, r.size);
        assertEquals(UpdateChecker.Status.UP_TO_DATE, UpdateChecker.parse(json, "a/b", "1.1").status);
    }
}
