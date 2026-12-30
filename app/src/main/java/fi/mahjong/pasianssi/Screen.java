package fi.mahjong.pasianssi;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;

import java.util.Locale;

/** Näkymä, jonka tekstit ovat asetuksissa valitulla kielellä. */
abstract class Screen extends Activity {
    private Language language;

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        language = Store.language(base);
        Configuration c = new Configuration();
        c.fontScale = 0; // nolla säilyttää puhelimen oman tekstikoon
        c.setLocale(new Locale(language.code));
        applyOverrideConfiguration(c);
    }

    /** Onko kieli vaihdettu tämän näkymän luomisen jälkeen? */
    final boolean languageChanged() {
        return language != Store.language(this);
    }
}
