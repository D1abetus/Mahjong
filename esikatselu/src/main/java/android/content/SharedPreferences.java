package android.content;

import esikatselu.Js;
public class SharedPreferences {
    private final String prefix;
    SharedPreferences(String name) { prefix = name + "."; }
    public String getString(String k, String d) { String v = Js.load(prefix + k); return v == null ? d : v; }
    public boolean getBoolean(String k, boolean d) { String v = Js.load(prefix + k); return v == null ? d : v.equals("true"); }
    public long getLong(String k, long d) { String v = Js.load(prefix + k); return v == null ? d : Long.parseLong(v); }
    public Editor edit() { return new Editor(); }
    public class Editor {
        public Editor putString(String k, String v) { Js.store(prefix + k, v); return this; }
        public Editor putBoolean(String k, boolean v) { return putString(k, String.valueOf(v)); }
        public Editor putLong(String k, long v) { return putString(k, String.valueOf(v)); }
        public void apply() { }
    }
}
