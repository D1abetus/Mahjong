package android.content.res;

import java.util.Locale;

public class Configuration {
    public static final int ORIENTATION_PORTRAIT = 1, ORIENTATION_LANDSCAPE = 2;
    public int orientation;
    public float fontScale;
    public boolean english;
    public void setLocale(Locale l) { english = l.getLanguage().equals("en"); }
}
