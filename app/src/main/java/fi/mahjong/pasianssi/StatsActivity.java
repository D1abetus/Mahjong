package fi.mahjong.pasianssi;

import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Tilastot: valitun pohjan tulokset kaikilla vaikeustasoilla rinnakkain. */
public final class StatsActivity extends Screen {
    private Store store;
    private Theme theme;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        theme = store.theme();
        build(store.statsLayout());
    }

    private void build(Layout layout) {
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, Ui.dp(this, 12), pad, pad);

        String[] names = new String[Layout.ALL.length];
        int chosen = 0;
        for (int i = 0; i < names.length; i++) {
            names[i] = getString(Layout.ALL[i].name);
            if (Layout.ALL[i] == layout) chosen = i;
        }
        column.addView(Ui.segments(this, theme, names, chosen, i -> {
            store.setStatsLayout(Layout.ALL[i]);
            build(Layout.ALL[i]);
        }));

        Level[] levels = Level.values();
        String[][] cells = new String[levels.length][];
        String[] titles = new String[levels.length];
        for (int i = 0; i < levels.length; i++) {
            Store.Stats s = store.stats(layout, levels[i]);
            titles[i] = getString(levels[i].title);
            cells[i] = new String[]{
                    String.valueOf(s.played),
                    String.valueOf(s.wins),
                    s.played == 0 ? "–" : getString(R.string.stats_percent, Math.round(100f * s.wins / s.played)),
                    s.best == 0 ? "–" : Store.time(s.best),
                    String.valueOf(s.streak),
                    String.valueOf(s.longest)};
        }
        column.addView(row("", titles, true));
        int[] labels = {R.string.stats_played, R.string.stats_wins, R.string.stats_rate,
                R.string.stats_best, R.string.stats_streak, R.string.stats_longest};
        for (int r = 0; r < labels.length; r++) {
            View line = new View(this);
            line.setBackgroundColor(Ui.lineColor(theme));
            column.addView(line, new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
            String[] values = new String[levels.length];
            for (int i = 0; i < values.length; i++) values[i] = cells[i][r];
            column.addView(row(getString(labels[r]), values, false));
        }

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), 0, 0);
        View back = Ui.iconButton(this, R.drawable.ic_back, R.string.back, theme);
        back.setOnClickListener(v -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        TextView title = Ui.text(this, getString(R.string.stats), 22, theme.text, true);
        title.setPadding(Ui.dp(this, 8), 0, 0, 0);
        bar.addView(title);

        ScrollView scroll = new ScrollView(this);
        FrameLayout center = new FrameLayout(this);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 560));
        center.addView(column, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER_HORIZONTAL));
        scroll.addView(center);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(bar);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.setContent(this, root, theme);
    }

    private View row(String label, String[] values, boolean header) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, header ? 10 : 13);
        row.setPadding(0, Ui.dp(this, header ? 20 : 13), 0, p);
        row.addView(Ui.text(this, label, 15, theme.muted, false),
                new LinearLayout.LayoutParams(0, -2, 1.45f));
        for (String value : values) {
            TextView v = header ? Ui.text(this, value, 13, theme.muted, false)
                    : Ui.heading(this, value, 16, theme.text);
            v.setGravity(Gravity.CENTER);
            row.addView(v, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return row;
    }
}
