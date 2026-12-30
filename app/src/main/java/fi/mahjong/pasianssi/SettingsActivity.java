package fi.mahjong.pasianssi;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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

/** Asetukset: teema, pelin asetukset ja päivitysten tarkistus. */
public final class SettingsActivity extends Activity {
    private Store store;
    private Theme theme;
    private ScrollView scroll;
    private TextView updateStatus, updateButton;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        store = new Store(this);
        build(0);
    }

    private void build(int scrollY) {
        theme = store.theme();
        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 20);
        column.setPadding(pad, 0, pad, pad);

        heading(column, R.string.settings_theme);
        for (Theme t : Theme.values()) column.addView(themeRow(t));

        heading(column, R.string.settings_game);
        column.addView(toggle(R.string.settings_free, store.dimBlocked(),
                (b, on) -> store.setDimBlocked(on)));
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
        updateStatus = Ui.text(this, getString(R.string.settings_version, installedVersion()),
                15, theme.muted, false);
        updateStatus.setPadding(0, 0, 0, Ui.dp(this, 12));
        updateStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        column.addView(updateStatus);
        updateButton = Ui.primaryButton(this, getString(R.string.update_check), theme);
        updateButton.setOnClickListener(v -> checkUpdate());
        column.addView(updateButton, new LinearLayout.LayoutParams(-1, -2));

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
        TextView name = Ui.text(this, t.title, 17, t.text, true);
        name.setPadding(Ui.dp(this, 16), 0, 0, 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1));
        RadioButton radio = new RadioButton(this);
        radio.setChecked(chosen);
        radio.setClickable(false);
        radio.setFocusable(false);
        radio.setContentDescription(t.title);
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

    private void checkUpdate() {
        updateButton.setEnabled(false);
        updateButton.setAlpha(0.5f);
        updateStatus.setText(R.string.update_checking);
        // Jos teema vaihtuu kesken haun, näkymät vaihtuvat; päivitetään aina nykyisiä.
        UpdateChecker.check(getString(R.string.update_repo), installedVersion(), r -> {
            if (!isDestroyed()) showResult(r);
        });
    }

    void showResult(UpdateChecker.Result r) {
        updateButton.setEnabled(true);
        updateButton.setAlpha(1);
        switch (r.status) {
            case NEWER:
                updateStatus.setText(getString(R.string.update_available, r.version));
                updateButton.setText(getString(R.string.update_download, r.version));
                updateButton.setOnClickListener(v -> open(r.url));
                break;
            case UP_TO_DATE:
                updateStatus.setText(R.string.update_latest);
                break;
            case NO_RELEASES:
                updateStatus.setText(R.string.update_none);
                break;
            default:
                updateStatus.setText(R.string.update_error);
        }
    }

    private void open(String url) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException e) {
            updateStatus.setText(R.string.update_no_browser);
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
