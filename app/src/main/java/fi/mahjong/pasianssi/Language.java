package fi.mahjong.pasianssi;

/** Pelin kielet. Suomi on oletus puhelimen kielestä riippumatta. */
public enum Language {
    FI("fi", "Suomi"),
    EN("en", "English");

    public final String code, title;

    Language(String code, String title) {
        this.code = code;
        this.title = title;
    }

    static Language byCode(String code) {
        return EN.code.equals(code) ? EN : FI;
    }
}
