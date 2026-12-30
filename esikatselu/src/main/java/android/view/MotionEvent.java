package android.view;

public class MotionEvent {
    public static final int ACTION_DOWN = 0, ACTION_UP = 1, ACTION_MOVE = 2, ACTION_CANCEL = 3,
            ACTION_POINTER_DOWN = 5, ACTION_POINTER_UP = 6;
    private final int action, index;
    private final float[] x, y;
    public MotionEvent(int action, float x, float y) { this(action, 0, new float[]{x}, new float[]{y}); }
    public MotionEvent(int action, int index, float[] x, float[] y) { this.action = action; this.index = index; this.x = x; this.y = y; }
    public int getActionMasked() { return action; }
    public int getActionIndex() { return index; }
    public int getPointerCount() { return x.length; }
    public float getX() { return x[0]; }
    public float getY() { return y[0]; }
    public float getX(int i) { return x[i]; }
    public float getY(int i) { return y[i]; }
}
