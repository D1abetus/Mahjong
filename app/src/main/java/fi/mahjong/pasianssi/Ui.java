package fi.mahjong.pasianssi;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.function.IntConsumer;

/** Pienet apurit, joilla kaikki näkymät saavat valitun teeman ilmeen. */
final class Ui {
    private Ui() {
    }

    static int dp(Context c, float dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    /** Asettaa näkymän, taustan ja järjestelmäpalkkien vaatimat reunat. */
    @SuppressWarnings("deprecation")
    static void setContent(Activity a, View root, Theme t) {
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{t.top, t.bottom}));
        int bars = View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        if (t.isLight()) {
            bars |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        a.getWindow().getDecorView().setSystemUiVisibility(bars);
        root.setOnApplyWindowInsetsListener((v, in) -> {
            if (Build.VERSION.SDK_INT >= 30) {
                Insets i = in.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
            } else {
                v.setPadding(in.getSystemWindowInsetLeft(), in.getSystemWindowInsetTop(),
                        in.getSystemWindowInsetRight(), in.getSystemWindowInsetBottom());
            }
            return in;
        });
        a.setContentView(root);
    }

    static TextView text(Context c, CharSequence s, float sp, int color, boolean bold) {
        TextView v = new TextView(c);
        v.setText(s);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return v;
    }

    static TextView heading(Context c, CharSequence s, float sp, int color) {
        TextView v = text(c, s, sp, color, false);
        v.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        return v;
    }

    static int lineColor(Theme t) {
        return Theme.mix(Theme.mix(t.top, t.bottom, 0.5f), t.text, 0.25f);
    }

    static TextView outlinedButton(Context c, CharSequence s, Theme t) {
        TextView b = text(c, s, 16, t.text, false);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 48));
        GradientDrawable shape = new GradientDrawable();
        shape.setCornerRadius(dp(c, 10));
        shape.setStroke(Math.max(1, dp(c, 1)), lineColor(t));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(dp(c, 10));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(Theme.alpha(t.text, 50)), shape, mask));
        return b;
    }

    /** Vaihtoehdot vierekkäin, valittu korostettuna. */
    static LinearLayout segments(Context c, Theme t, String[] labels, int chosen, IntConsumer pick) {
        LinearLayout box = new LinearLayout(c);
        int p = dp(c, 4);
        box.setPadding(p, p, p, p);
        box.setBackground(rounded(c, Theme.mix(t.bottom, t.isLight() ? t.text : 0xFF000000,
                t.isLight() ? 0.1f : 0.3f), 10, 0));
        for (int i = 0; i < labels.length; i++) {
            TextView b = heading(c, labels[i], 15, t.text);
            b.setGravity(Gravity.CENTER);
            b.setMinHeight(dp(c, 44));
            b.setBackground(rounded(c, i == chosen ? lineColor(t) : 0, 7, t.text));
            b.setSelected(i == chosen);
            int index = i;
            b.setOnClickListener(v -> pick.accept(index));
            box.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
        }
        return box;
    }

    static Drawable rounded(Context c, int color, float radiusDp, int rippleColor) {
        GradientDrawable shape = new GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(dp(c, radiusDp));
        GradientDrawable mask = new GradientDrawable();
        mask.setColor(0xFFFFFFFF);
        mask.setCornerRadius(dp(c, radiusDp));
        return new RippleDrawable(ColorStateList.valueOf(Theme.alpha(rippleColor, 50)), shape, mask);
    }

    static TextView primaryButton(Context c, CharSequence s, Theme t) {
        TextView b = heading(c, s, 16, t.onAccent());
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 48));
        b.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        b.setBackground(rounded(c, t.accent, 10, t.onAccent()));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    static ImageButton iconButton(Context c, int icon, int label, Theme t) {
        ImageButton b = new ImageButton(c);
        b.setImageResource(icon);
        b.setImageTintList(ColorStateList.valueOf(t.text));
        b.setContentDescription(c.getString(label));
        b.setBackground(rounded(c, 0, 24, t.text));
        return b;
    }

    static AlertDialog.Builder dialog(Context c, Theme t) {
        return new AlertDialog.Builder(c, t.isLight()
                ? android.R.style.Theme_Material_Light_Dialog_Alert
                : android.R.style.Theme_Material_Dialog_Alert);
    }

    /** Näyttää dialogin ja värjää sen painikkeet teeman korostusvärillä. */
    static AlertDialog show(AlertDialog.Builder builder, Theme t) {
        AlertDialog d = builder.show();
        d.getWindow().setBackgroundDrawable(new InsetDrawable(
                rounded(d.getContext(), t.surface, 20, t.text), dp(d.getContext(), 20)));
        for (int which : new int[]{AlertDialog.BUTTON_POSITIVE, AlertDialog.BUTTON_NEGATIVE,
                AlertDialog.BUTTON_NEUTRAL}) {
            if (d.getButton(which) != null) d.getButton(which).setTextColor(t.accent);
        }
        return d;
    }
}
