package android.content;

import android.content.pm.PackageManager;
import android.content.res.Resources;
import esikatselu.Host;
import fi.mahjong.pasianssi.R;
public class Context {
    public static final int MODE_PRIVATE = 0;
    public Resources getResources() { return Host.resources; }
    public String getString(int id) { return (Host.resources.configuration.english ? R.string.ENGLISH : R.string.VALUES)[id]; }
    public String getString(int id, Object... args) { return String.format(getString(id), args); }
    public SharedPreferences getSharedPreferences(String name, int mode) { return new SharedPreferences(name); }
    public PackageManager getPackageManager() { return new PackageManager(); }
    public String getPackageName() { return "fi.mahjong.pasianssi"; }
}
