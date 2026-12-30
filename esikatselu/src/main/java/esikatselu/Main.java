package esikatselu;

import android.app.Activity;
import fi.mahjong.pasianssi.GameActivity;
import fi.mahjong.pasianssi.HomeActivity;
import fi.mahjong.pasianssi.SettingsActivity;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class Main {
    public static void main(String[] args) {
        Map<Class<?>, Supplier<Activity>> a = new HashMap<>();
        a.put(HomeActivity.class, HomeActivity::new);
        a.put(GameActivity.class, GameActivity::new);
        a.put(SettingsActivity.class, SettingsActivity::new);
        Host.run(a, HomeActivity.class);
    }
}
