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
import android.widget.TextView;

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
        TextView b = text(c, s, 16, t.onAccent(), true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 52));
        b.setPadding(dp(c, 20), dp(c, 12), dp(c, 20), dp(c, 12));
        b.setBackground(rounded(c, t.accent, 14, t.onAccent()));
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
