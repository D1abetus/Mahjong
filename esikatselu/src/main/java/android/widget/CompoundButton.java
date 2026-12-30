package android.widget;

import android.content.Context;
public abstract class CompoundButton extends TextView {
    public interface OnCheckedChangeListener { void onCheckedChanged(CompoundButton b, boolean on); }
    protected boolean checked;
    private OnCheckedChangeListener listener;
    public CompoundButton(Context c) { super(c); setClickable(true); }
    public void setChecked(boolean on) {
        if (on == checked) return;
        checked = on;
        invalidate();
        if (listener != null) listener.onCheckedChanged(this, on);
    }
    public boolean isChecked() { return checked; }
    public void setOnCheckedChangeListener(OnCheckedChangeListener l) { listener = l; }
    @Override public boolean performClick() { setChecked(!checked); return super.performClick(); }
}
