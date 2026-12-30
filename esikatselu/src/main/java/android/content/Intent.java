package android.content;

import android.net.Uri;
import java.util.HashMap;
import java.util.Map;
public class Intent {
    public static final String ACTION_VIEW = "view";
    public Class<?> target;
    public Uri data;
    private final Map<String, String> extras = new HashMap<>();
    public Intent(Context c, Class<?> target) { this.target = target; }
    public Intent(String action, Uri data) { this.data = data; }
    public Intent putExtra(String k, String v) { extras.put(k, v); return this; }
    public String getStringExtra(String k) { return extras.get(k); }
}
