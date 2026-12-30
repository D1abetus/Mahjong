package fi.mahjong.pasianssi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

/** Etusivu: jatka peliä, valitse pohja, asetukset ja ohje. */
public final class HomeActivity extends Activity {
    private Store store;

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
        Theme t = store.theme();
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, Ui.dp(this, 12), pad, pad);

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = Ui.text(this, getString(R.string.app_name), 34, t.text, true);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        View settings = Ui.iconButton(this, R.drawable.ic_settings, R.string.settings, t);
        settings.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        top.addView(settings, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        column.addView(top);

        LinearLayout.LayoutParams tiles = new LinearLayout.LayoutParams(-2, -2);
        tiles.topMargin = Ui.dp(this, 16);
        tiles.bottomMargin = Ui.dp(this, 24);
        column.addView(new TilesView(this, t, 48, Tiles.DRAGONS, Tiles.DOTS + 4, Tiles.BAMBOO + 7,
                Tiles.FLOWERS, Tiles.CHARACTERS + 2, Tiles.SEASONS + 3), tiles);

        Game saved = store.game();
        if (saved != null) {
            TextView resume = Ui.primaryButton(this, getString(R.string.home_continue), t);
            resume.setOnClickListener(v -> startActivity(new Intent(this, GameActivity.class)));
            column.addView(resume, new LinearLayout.LayoutParams(-1, -2));
            TextView detail = Ui.text(this, getString(R.string.home_continue_detail,
                    saved.layout.name, saved.remaining()), 14, t.muted, false);
            detail.setGravity(Gravity.CENTER);
            detail.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 24));
            column.addView(detail);
        }

        TextView heading = Ui.text(this, getString(R.string.home_new), 20, t.text, true);
        heading.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(heading);
        for (Layout l : Layout.ALL) column.addView(layoutRow(l, saved, t));

        TextView help = Ui.text(this, getString(R.string.help), 16, t.accent, true);
        help.setGravity(Gravity.CENTER);
        help.setMinHeight(Ui.dp(this, 48));
        help.setBackground(Ui.rounded(this, 0, 14, t.accent));
        help.setOnClickListener(v -> Ui.show(help(this, t), t));
        column.addView(help, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        // Leveällä näytöllä sisältö pysyy luettavan levyisenä.
        FrameLayout center = new FrameLayout(this);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 560));
        center.addView(column, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER_HORIZONTAL));
        scroll.addView(center);
        FrameLayout root = new FrameLayout(this);
        root.addView(scroll);
        Ui.setContent(this, root, t);
    }

    private View layoutRow(Layout l, Game saved, Theme t) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int p = Ui.dp(this, 14);
        row.setPadding(p, p, p, p);
        row.setBackground(Ui.rounded(this, t.surface, 16, t.text));
        row.addView(new LayoutPreview(this, t, l),
                new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 68)));

        LinearLayout labels = new LinearLayout(this);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(Ui.dp(this, 18), 0, 0, 0);
        labels.addView(Ui.text(this, l.name, 18, t.text, true));
        long best = store.best(l);
        labels.addView(Ui.text(this, best > 0
                ? getString(R.string.home_layout_best, l.size(), Store.time(best))
                : getString(R.string.home_layout_detail, l.size()), 14, t.muted, false));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1));

        row.setOnClickListener(v -> {
            if (saved != null && saved.canUndo()) {
                Ui.show(Ui.dialog(this, t).setTitle(R.string.restart_title)
                        .setMessage(R.string.restart_text)
                        .setPositiveButton(R.string.restart_confirm, (d, w) -> start(l))
                        .setNegativeButton(R.string.cancel, null), t);
            } else {
                start(l);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        row.setLayoutParams(lp);
        return row;
    }

    private void start(Layout l) {
        startActivity(new Intent(this, GameActivity.class).putExtra(GameActivity.EXTRA_LAYOUT, l.id));
    }

    static AlertDialog.Builder help(Activity a, Theme t) {
        return Ui.dialog(a, t).setTitle(R.string.help).setMessage(R.string.help_text)
                .setPositiveButton(R.string.ok, null);
    }
}
