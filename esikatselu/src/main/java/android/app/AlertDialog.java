package android.app;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import esikatselu.Host;

public class AlertDialog implements DialogInterface {
    public static final int BUTTON_POSITIVE = -1, BUTTON_NEGATIVE = -2, BUTTON_NEUTRAL = -3;
    private final Activity activity;
    private final Window window = new Window();
    private final Button[] buttons = new Button[3];
    public FrameLayout root;
    public boolean cancelable;
    private TextView message;
    public void setMessage(CharSequence s) { message.setText(s.toString()); Host.requestLayout(); }
    private DialogInterface.OnCancelListener cancel;
    public void cancel() { dismiss(); if (cancel != null) cancel.onCancel(this); }

    private AlertDialog(Activity a) { activity = a; }
    public Context getContext() { return activity; }
    public Window getWindow() { return window; }
    public Button getButton(int which) { return buttons[-1 - which]; }
    public boolean isShowing() { return activity.dialogs.contains(this); }
    public void dismiss() { activity.dialogs.remove(this); Host.requestLayout(); }

    public static class Builder {
        private final Activity a;
        private final boolean light;
        private final String[] labels = new String[3];
        private final DialogInterface.OnClickListener[] clicks = new DialogInterface.OnClickListener[3];
        private String title, message;
        private boolean cancelable = true;
        private DialogInterface.OnCancelListener cancel;

        public Builder(Context c, int theme) { a = (Activity) c; light = theme == android.R.style.Theme_Material_Light_Dialog_Alert; }
        public Builder setTitle(int id) { title = a.getString(id); return this; }
        public Builder setMessage(int id) { message = a.getString(id); return this; }
        public Builder setMessage(CharSequence s) { message = s.toString(); return this; }
        public Builder setOnCancelListener(DialogInterface.OnCancelListener l) { cancel = l; return this; }
        public Builder setCancelable(boolean b) { cancelable = b; return this; }
        public Builder setPositiveButton(int id, DialogInterface.OnClickListener l) { return button(0, id, l); }
        public Builder setNegativeButton(int id, DialogInterface.OnClickListener l) { return button(1, id, l); }
        public Builder setNeutralButton(int id, DialogInterface.OnClickListener l) { return button(2, id, l); }
        private Builder button(int i, int id, DialogInterface.OnClickListener l) { labels[i] = a.getString(id); clicks[i] = l; return this; }

        public AlertDialog show() {
            AlertDialog d = new AlertDialog(a);
            d.cancelable = cancelable;
            d.cancel = cancel;
            float dp = a.getResources().getDisplayMetrics().density;
            int ink = light ? 0xDE000000 : 0xFFFFFFFF;
            // Tausta tulee ikkunalta, kuten Androidissa.
            LinearLayout box = new LinearLayout(a) {
                @Override protected void onMeasure(int w, int h) {
                    int i = d.window.background == null ? 0 : d.window.background.inset();
                    paddingLeft = paddingRight = paddingTop = paddingBottom = i;
                    super.onMeasure(w, h);
                }
                @Override public void draw(Canvas c) {
                    if (d.window.background != null) d.window.background.draw(c, width, height, false);
                    super.draw(c);
                }
                @Override public View dispatchDown(float x, float y) {
                    View v = super.dispatchDown(x, y);
                    return v == null ? this : v;
                }
            };
            box.setOrientation(LinearLayout.VERTICAL);
            if (title != null) {
                TextView t = new TextView(a);
                t.setText(title);
                t.setTextSize(20);
                t.setTypeface(Typeface.create("sans-serif-medium", 0));
                t.setTextColor(ink);
                t.setPadding((int) (24 * dp), (int) (18 * dp), (int) (24 * dp), 0);
                box.addView(t);
            }
            TextView m = new TextView(a);
            m.setText(message);
            m.setTextSize(16);
            m.setTextColor(ink);
            m.setPadding((int) (24 * dp), (int) (20 * dp), (int) (24 * dp), (int) (8 * dp));
            d.message = m;
            box.addView(m);
            LinearLayout bar = new LinearLayout(a);
            bar.setGravity(Gravity.CENTER_VERTICAL);
            bar.setPadding((int) (12 * dp), (int) (4 * dp), (int) (12 * dp), (int) (4 * dp));
            for (int i : new int[]{2, -1, 1, 0}) {
                if (i < 0) {
                    bar.addView(new View(a), new LinearLayout.LayoutParams(0, 0, 1));
                    continue;
                }
                if (labels[i] == null) continue;
                Button b = new Button(a);
                b.setText(labels[i].toUpperCase());
                b.setTextSize(14);
                b.setTypeface(Typeface.create("sans-serif-medium", 0));
                b.setGravity(Gravity.CENTER);
                b.setMinHeight((int) (48 * dp));
                b.setPadding((int) (12 * dp), 0, (int) (12 * dp), 0);
                final int which = i;
                b.setOnClickListener(v -> {
                    d.dismiss();
                    if (clicks[which] != null) clicks[which].onClick(d, -1 - which);
                });
                d.buttons[i] = b;
                bar.addView(b);
            }
            box.addView(bar);
            FrameLayout root = new FrameLayout(a);
            GradientDrawable scrim = new GradientDrawable();
            scrim.setColor(0x99000000);
            root.setBackground(scrim);
            int width = Math.min((int) (a.getResources().getDisplayMetrics().widthPixels * 0.95f), (int) (440 * dp));
            root.addView(box, new FrameLayout.LayoutParams(width, -2, Gravity.CENTER));
            d.root = root;
            a.dialogs.add(d);
            Host.requestLayout();
            return d;
        }
    }
}
