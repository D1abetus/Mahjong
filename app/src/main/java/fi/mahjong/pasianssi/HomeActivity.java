package fi.mahjong.pasianssi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Etusivu: jokaisella pohjalla on oma peli, jota voi jatkaa. Alla ohje ja asetukset. */
public final class HomeActivity extends Activity {
    private Store store;
    private Theme theme;
    private Level level;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Rakennetaan aina uudelleen, koska teema, peli tai ennätys on voinut muuttua.
        build();
    }

    private void build() {
        theme = store.theme();
        level = store.level();
        boolean wide = getResources().getConfiguration().orientation
                == Configuration.ORIENTATION_LANDSCAPE;

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, pad, pad, pad);

        if (!wide) {
            LinearLayout.LayoutParams fan = new LinearLayout.LayoutParams(-2, -2);
            fan.gravity = Gravity.CENTER_HORIZONTAL;
            column.addView(new TileFan(this, theme), fan);
        }
        TextView title = Ui.heading(this, getString(R.string.app_name), 34, theme.text);
        LinearLayout.LayoutParams levels = new LinearLayout.LayoutParams(-1, -2);
        levels.bottomMargin = Ui.dp(this, 16);
        if (wide) {
            LinearLayout top = new LinearLayout(this);
            top.setGravity(Gravity.CENTER_VERTICAL);
            top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            top.addView(levelPicker(), new LinearLayout.LayoutParams(Ui.dp(this, 440), -2));
            levels.bottomMargin = Ui.dp(this, 12);
            column.addView(top, levels);
        } else {
            title.setGravity(Gravity.CENTER);
            title.setPadding(0, 0, 0, Ui.dp(this, 14));
            column.addView(title);
            column.addView(levelPicker(), levels);
        }

        if (wide) {
            column.addView(line());
            LinearLayout modes = new LinearLayout(this);
            for (Layout l : Layout.ALL) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                if (modes.getChildCount() > 0) lp.leftMargin = pad;
                modes.addView(tallMode(l), lp);
            }
            column.addView(modes);
        } else {
            for (Layout l : Layout.ALL) {
                column.addView(line());
                column.addView(rowMode(l));
            }
        }

        LinearLayout nav = new LinearLayout(this);
        View help = Ui.outlinedButton(this, getString(R.string.help), theme);
        help.setOnClickListener(v -> Ui.show(help(this, theme), theme));
        nav.addView(help, new LinearLayout.LayoutParams(0, -2, 1));
        View settings = Ui.outlinedButton(this, getString(R.string.settings), theme);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        LinearLayout.LayoutParams second = new LinearLayout.LayoutParams(0, -2, 1);
        second.leftMargin = Ui.dp(this, 12);
        nav.addView(settings, second);
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, -2);
        navParams.topMargin = Ui.dp(this, 4);
        column.addView(nav, navParams);

        // Sisältö on keskellä näyttöä; pienellä näytöllä sitä voi vierittää.
        FrameLayout center = new FrameLayout(this);
        int max = Ui.dp(this, wide ? 860 : 560);
        int width = getResources().getDisplayMetrics().widthPixels - Ui.dp(this, 100) < max ? -1 : max;
        center.addView(column, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.addView(center);
        FrameLayout root = new FrameLayout(this);
        root.addView(scroll);
        Ui.setContent(this, root, theme);
    }

    /** Vaikeustaso koskee kaikkia pohjia. Joka tasolla on omat pelit ja ennätykset. */
    private View levelPicker() {
        LinearLayout box = new LinearLayout(this);
        int p = Ui.dp(this, 4);
        box.setPadding(p, p, p, p);
        box.setBackground(Ui.rounded(this, Theme.mix(theme.bottom,
                theme.isLight() ? theme.text : 0xFF000000, theme.isLight() ? 0.1f : 0.3f), 10, 0));
        for (Level l : Level.values()) {
            boolean chosen = l == level;
            TextView b = chosen ? Ui.heading(this, l.title, 15, theme.text)
                    : Ui.text(this, l.title, 15, theme.muted, false);
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(Ui.dp(this, 44));
            b.setBackground(Ui.rounded(this, chosen ? Ui.lineColor(theme) : 0, 7, theme.text));
            b.setSelected(chosen);
            b.setOnClickListener(v -> {
                store.setLevel(l);
                build();
            });
            box.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return box;
    }

    private View line() {
        View line = new View(this);
        line.setBackgroundColor(Ui.lineColor(theme));
        line.setLayoutParams(new LinearLayout.LayoutParams(-1, Math.max(1, Ui.dp(this, 1))));
        return line;
    }

    /** Pystynäkymän rivi: pohjan kuva, nimi ja kuvaus sekä painike oikealla. */
    private View rowMode(Layout l) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        row.addView(new LayoutPreview(this, theme, l),
                new LinearLayout.LayoutParams(Ui.dp(this, 52), Ui.dp(this, 52)));
        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 12), 0);
        labels.addView(Ui.heading(this, l.name, 21, theme.text));
        labels.addView(Ui.text(this, detail(l), 15, theme.muted, false));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(playButton(l), new LinearLayout.LayoutParams(Ui.dp(this, 104), -2));
        return row;
    }

    /** Vaakanäkymän sarake: samat asiat allekkain. */
    private View tallMode(Layout l) {
        LinearLayout mode = new LinearLayout(this);
        mode.setOrientation(LinearLayout.VERTICAL);
        mode.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 14));
        LinearLayout.LayoutParams image =
                new LinearLayout.LayoutParams(Ui.dp(this, 60), Ui.dp(this, 52));
        image.bottomMargin = Ui.dp(this, 8);
        mode.addView(new LayoutPreview(this, theme, l), image);
        mode.addView(Ui.heading(this, l.name, 21, theme.text));
        TextView detail = Ui.text(this, detail(l), 15, theme.muted, false);
        // Sama korkeus joka sarakkeessa, jotta painikkeet ovat samalla tasolla.
        detail.setMinHeight(Ui.dp(this, 66));
        mode.addView(detail);
        mode.addView(playButton(l));
        return mode;
    }

    private String detail(Layout l) {
        Game saved = store.game(l, level);
        String text = saved != null && saved.canUndo()
                ? getString(R.string.home_left, saved.remaining()) : getString(about(l));
        long best = store.best(l, level);
        return best > 0 ? text + "\n" + getString(R.string.home_best, Store.time(best)) : text;
    }

    private static int about(Layout l) {
        if (l == Layout.PYRAMID) return R.string.about_pyramid;
        if (l == Layout.TURTLE) return R.string.about_turtle;
        if (l == Layout.CASTLE) return R.string.about_castle;
        return R.string.about_quick;
    }

    private View playButton(Layout l) {
        String label = getString(store.game(l, level) != null ? R.string.home_continue : R.string.home_play);
        View b = Ui.primaryButton(this, label, theme);
        b.setContentDescription(label + ", " + l.name);
        b.setOnClickListener(v -> startActivity(
                new Intent(this, GameActivity.class).putExtra(GameActivity.EXTRA_LAYOUT, l.id)
                        .putExtra(GameActivity.EXTRA_LEVEL, level.name())));
        return b;
    }

    static AlertDialog.Builder help(Activity a, Theme t) {
        return Ui.dialog(a, t).setTitle(R.string.help).setMessage(R.string.help_text)
                .setPositiveButton(R.string.ok, null);
    }
}
