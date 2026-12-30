package fi.mahjong.pasianssi;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

/** Asetukset: kieli, teema, pelin asetukset ja päivitysten tarkistus. */
public final class SettingsActivity extends Screen {
    private Store store;
    private Theme theme;
    private ScrollView scroll;
    /** Avoin päivitysikkuna tai null. */
    private AlertDialog updateDialog;
    private String newVersion;
    private final Updater.Listener updates = this::showProgress;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        build(0);
        Updater.listener = updates;
        // Näytön kääntyminen luo näkymän uudelleen, mutta lataus jatkuu.
        if (Updater.isInstalling()) updateWindow(getString(R.string.update_loading), 0, null);
    }

    @Override
    protected void onDestroy() {
        if (Updater.listener == updates) Updater.listener = null;
        if (updateDialog != null) updateDialog.dismiss();
        super.onDestroy();
    }

    private void build(int scrollY) {
        theme = store.theme();
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, 0, pad, pad);

        heading(column, R.string.settings_language);
        Language[] languages = Language.values();
        String[] names = new String[languages.length];
        for (int i = 0; i < names.length; i++) names[i] = languages[i].title;
        column.addView(Ui.segments(this, theme, names, Store.language(this).ordinal(), i -> {
            store.setLanguage(languages[i]);
            if (languageChanged()) recreate();
        }));

        heading(column, R.string.settings_theme);
        for (Theme t : Theme.values()) column.addView(themeRow(t));

        heading(column, R.string.settings_game);
        column.addView(toggle(R.string.settings_haptics, store.haptics(),
                (b, on) -> store.setHaptics(on)));

        heading(column, R.string.settings_stats);
        View reset = Ui.outlinedButton(this, getString(R.string.stats_reset), theme);
        reset.setOnClickListener(v -> Ui.show(Ui.dialog(this, theme)
                .setTitle(R.string.stats_reset_title)
                .setMessage(R.string.stats_reset_text)
                .setPositiveButton(R.string.stats_reset_confirm, (d, w) -> store.resetStats())
                .setNegativeButton(R.string.cancel, null), theme));
        column.addView(reset, new LinearLayout.LayoutParams(-1, -2));

        heading(column, R.string.settings_update);
        TextView version = Ui.text(this, getString(R.string.settings_version, installedVersion()),
                15, theme.muted, false);
        version.setPadding(0, 0, 0, Ui.dp(this, 12));
        column.addView(version);
        View check = Ui.primaryButton(this, getString(R.string.update_check), theme);
        check.setOnClickListener(v -> checkUpdate());
        column.addView(check, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout bar = new LinearLayout(this);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), 0, 0);
        View back = Ui.iconButton(this, R.drawable.ic_back, R.string.back, theme);
        back.setOnClickListener(v -> finish());
        bar.addView(back, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        TextView title = Ui.text(this, getString(R.string.settings), 22, theme.text, true);
        title.setPadding(Ui.dp(this, 8), 0, 0, 0);
        bar.addView(title);

        scroll = new ScrollView(this);
        FrameLayout center = new FrameLayout(this);
        int width = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 560));
        center.addView(column, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER_HORIZONTAL));
        scroll.addView(center);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.addView(bar);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));
        Ui.setContent(this, root, theme);
        scroll.post(() -> scroll.scrollTo(0, scrollY));
    }

    private void heading(LinearLayout column, int text) {
        TextView h = Ui.text(this, getString(text), 18, theme.text, true);
        h.setPadding(0, Ui.dp(this, 24), 0, Ui.dp(this, 12));
        column.addView(h);
    }

    /** Jokainen teema näytetään omissa väreissään, joten valinta on helppo tehdä. */
    private View themeRow(Theme t) {
        boolean chosen = t == theme;
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.top, t.bottom});
        bg.setCornerRadius(Ui.dp(this, 16));
        bg.setStroke(Ui.dp(this, chosen ? 3 : 1), chosen ? theme.accent : Theme.alpha(theme.text, 50));
        row.setBackground(bg);
        row.addView(new TilesView(this, t, 32, Tiles.DRAGONS, Tiles.DOTS + 4, Tiles.FLOWERS + 1));
        TextView name = Ui.text(this, getString(t.title), 17, t.text, true);
        name.setPadding(Ui.dp(this, 16), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        RadioButton radio = new RadioButton(this);
        radio.setChecked(chosen);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(getString(t.title));
        radio.setButtonTintList(ColorStateList.valueOf(t.accent));
        row.addView(radio);
        row.setOnClickListener(v -> {
            store.setTheme(t);
            build(scroll.getScrollY());
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, 10);
        row.setLayoutParams(lp);
        return row;
    }

    private View toggle(int label, boolean on, CompoundButton.OnCheckedChangeListener change) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextSize(16);
        s.setTextColor(theme.text);
        s.setMinHeight(Ui.dp(this, 52));
        int[][] states = {{android.R.attr.state_checked}, {}};
        s.setThumbTintList(new ColorStateList(states, new int[]{theme.accent, theme.muted}));
        s.setTrackTintList(new ColorStateList(states, new int[]{theme.accent, theme.muted}));
        s.setChecked(on);
        s.setOnCheckedChangeListener(change);
        return s;
    }

    /** Päivitysikkuna, jossa on Sulje ja halutessa toinen painike. */
    private void updateWindow(String text, int label, Runnable action) {
        if (updateDialog != null) updateDialog.dismiss();
        AlertDialog.Builder b = Ui.dialog(this, theme).setTitle(R.string.update).setMessage(text)
                .setNegativeButton(R.string.close, (d, w) -> updateDialog = null)
                .setOnCancelListener(d -> updateDialog = null);
        if (action != null) b.setPositiveButton(label, (d, w) -> action.run());
        updateDialog = Ui.show(b, theme);
    }

    private void checkUpdate() {
        updateWindow(getString(R.string.update_checking), 0, null);
        AlertDialog checking = updateDialog;
        UpdateChecker.check(getString(R.string.update_repo), installedVersion(), r -> {
            // Vastausta ei näytetä, jos ikkuna on jo suljettu.
            if (!isDestroyed() && updateDialog == checking) showResult(r);
        });
    }

    void showResult(UpdateChecker.Result r) {
        switch (r.status) {
            case NEWER:
                newVersion = r.version;
                offerUpdate();
                break;
            case UP_TO_DATE:
                updateWindow(getString(R.string.update_latest, installedVersion()), 0, null);
                break;
            case NO_RELEASES:
                updateWindow(getString(R.string.update_none), 0, null);
                break;
            default:
                updateWindow(getString(R.string.update_error), R.string.retry, this::checkUpdate);
        }
    }

    private void offerUpdate() {
        updateWindow(getString(R.string.update_available, newVersion), R.string.update_install, this::installUpdate);
    }

    private void installUpdate() {
        updateWindow(getString(R.string.update_loading), 0, null);
        Updater.install(this);
    }

    private void showProgress(Updater.State state, int percent) {
        if (updateDialog == null) return;
        switch (state) {
            case PROGRESS:
                updateDialog.setMessage(getString(R.string.update_percent, percent));
                break;
            case CONFIRM:
                updateWindow(getString(R.string.update_confirm), R.string.retry, this::installUpdate);
                break;
            case CANCELLED:
                if (newVersion != null) {
                    offerUpdate();
                } else {
                    updateDialog.dismiss();
                    updateDialog = null;
                }
                break;
            default:
                updateWindow(getString(R.string.update_failed), R.string.retry, this::installUpdate);
        }
    }

    private String installedVersion() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException e) {
            return "0";
        }
    }
}
