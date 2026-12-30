package fi.mahjong.pasianssi;

import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Etusivu: jokaisella pohjalla on oma peli, jota voi jatkaa. Alla tilastot ja asetukset. */
public final class HomeActivity extends Screen {
    private Store store;
    private Theme theme;
    private ScrollView scroll;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (languageChanged()) {
            recreate();
            return;
        }
        // Rakennetaan aina uudelleen, koska teema, peli tai ennätys on voinut muuttua.
        build();
    }

    private void build() {
        theme = store.theme();
        boolean wide = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int side = Ui.dp(this, 20), ends = Ui.dp(this, 10);
        column.setPadding(side, ends, side, ends);
        TextView title = Ui.heading(this, getString(R.string.app_name), 34, theme.text);

        if (wide) {
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            top.addView(nav(), new LinearLayout.LayoutParams(Ui.dp(this, 300), -2));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 8);
            column.addView(top, lp);
            for (int i = 0; i < Layout.ALL.length; i += 2) {
                column.addView(line());
                LinearLayout pair = new LinearLayout(this);
                pair.addView(mode(Layout.ALL[i]), new LinearLayout.LayoutParams(0, -2, 1));
                LinearLayout.LayoutParams right = new LinearLayout.LayoutParams(0, -2, 1);
                right.leftMargin = Ui.dp(this, 28);
                pair.addView(mode(Layout.ALL[i + 1]), right);
                column.addView(pair);
            }
        } else {
            LinearLayout.LayoutParams fan = new LinearLayout.LayoutParams(-2, -2);
            fan.gravity = Gravity.CENTER_HORIZONTAL;
            column.addView(new TileFan(this, theme), fan);
            title.setGravity(Gravity.CENTER);
            title.setPadding(0, 0, 0, Ui.dp(this, 14));
            column.addView(title);
            for (Layout l : Layout.ALL) {
                column.addView(line());
                column.addView(mode(l));
            }
            column.addView(nav());
        }

        // Sisältö on keskellä näyttöä; pienellä näytöllä sitä voi vierittää.
        FrameLayout center = new FrameLayout(this);
        int max = Ui.dp(this, wide ? 860 : 560);
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 100) < max ? -1 : max;
        center.addView(column, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
        int scrolled = scroll == null ? 0 : scroll.getScrollY();
        scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(center);
        FrameLayout root = new FrameLayout(this);
        root.addView(scroll);
        Ui.setContent(this, root, theme);
        ScrollView current = scroll;
        current.post(() -> current.scrollTo(0, scrolled));
    }

    private View nav() {
        LinearLayout nav = new LinearLayout(this);
        View stats = Ui.outlinedButton(this, getString(R.string.stats), theme);
        stats.setOnClickListener(v -> startActivity(new Intent(this, StatsActivity.class)));
        nav.addView(stats, new LinearLayout.LayoutParams(0, -2, 1));
        View settings = Ui.outlinedButton(this, getString(R.string.settings), theme);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, -2, 1);
        second.leftMargin = Ui.dp(this, 12);
        nav.addView(settings, second);
        return nav;
    }

    /** Pohjan oma vaikeustaso. Joka tasolla on omat pelit ja ennätykset. */
    private View levelPicker(Layout layout, Level level) {
        Level[] levels = Level.values();
        String[] titles = new String[levels.length];
        for (int i = 0; i < levels.length; i++) titles[i] = getString(levels[i].title);
        LinearLayout box = Ui.segments(this, theme, titles, level.ordinal(), i -> {
            store.setLevel(layout, levels[i]);
            build();
        });
        for (int i = 0; i < levels.length; i++) {
            box.getChildAt(i).setContentDescription(getString(layout.name) + ", " + titles[i]);
        }
        return box;
    }

    private View line() {
        View line = new View(this);
        line.setBackgroundColor(Ui.lineColor(theme));
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
        return line;
    }

    /** Pohjan kuva, nimi, tilanne ja painike sekä niiden alla vaikeustaso. */
    private View mode(Layout l) {
        Level level = store.level(l);
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(new LayoutPreview(this, theme, l),
                new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 12), 0);
        labels.addView(Ui.heading(this, getString(l.name), 21, theme.text));
        labels.addView(Ui.text(this, detail(l, level), 15, theme.muted, false));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(playButton(l, level), new LinearLayout.LayoutParams(Ui.dp(this, 104), -2));

        LinearLayout mode = new LinearLayout(this);
        mode.setOrientation(LinearLayout.VERTICAL);
        mode.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 12));
        mode.addView(row);
        LinearLayout.LayoutParams picker = new LinearLayout.LayoutParams(-1, -2);
        picker.topMargin = Ui.dp(this, 10);
        mode.addView(levelPicker(l, level), picker);
        return mode;
    }

    private String detail(Layout l, Level level) {
        Game saved = store.game(l, level);
        if (saved != null) return getString(R.string.home_unfinished, Store.time(saved.elapsedMs));
        long best = store.best(l, level);
        return best > 0 ? getString(R.string.home_best, Store.time(best)) : getString(about(l));
    }

    private static int about(Layout l) {
        if (l == Layout.PYRAMID) return R.string.about_pyramid;
        if (l == Layout.TURTLE) return R.string.about_turtle;
        if (l == Layout.CASTLE) return R.string.about_castle;
        return R.string.about_quick;
    }

    private View playButton(Layout l, Level level) {
        String label = getString(store.game(l, level) != null ? R.string.home_continue : R.string.home_play);
        View b = Ui.primaryButton(this, label, theme);
        b.setContentDescription(label + ", " + getString(l.name));
        b.setOnClickListener(v -> startActivity(
                new Intent(this, GameActivity.class).putExtra(GameActivity.EXTRA_LAYOUT, l.id)
                        .putExtra(GameActivity.EXTRA_LEVEL, level.name())));
        return b;
    }
}
