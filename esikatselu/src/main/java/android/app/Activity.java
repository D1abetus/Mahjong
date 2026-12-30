package android.app;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.res.Configuration;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import esikatselu.Host;
import java.util.ArrayList;
import java.util.List;

public class Activity extends Context {
    private final Window window = new Window();
    private Intent intent;
    public View content;
    public int orientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED;
    public final List<AlertDialog> dialogs = new ArrayList<>();
    private boolean destroyed;

    protected void attachBaseContext(Context base) { }
    public void applyOverrideConfiguration(Configuration c) { getResources().getConfiguration().english = c.english; }
    public void recreate() { Host.recreate(this); }
    protected void onCreate(Bundle state) { }
    protected void onResume() { }
    protected void onPause() { }
    protected void onDestroy() { }

    public void create(Intent i, Bundle state) { intent = i; attachBaseContext(this); onCreate(state); }
    public void resume() { onResume(); }
    public void pause() { onPause(); }
    public void destroy() { destroyed = true; onDestroy(); dialogs.clear(); }

    public Intent getIntent() { return intent; }
    public Window getWindow() { return window; }
    public boolean isDestroyed() { return destroyed; }
    public void setRequestedOrientation(int o) { orientation = o; }
    public void setContentView(View v) { content = v; Host.contentChanged(this); }
    public void startActivity(Intent i) throws ActivityNotFoundException { Host.start(i); }
    public void finish() { Host.finish(this); }
}
