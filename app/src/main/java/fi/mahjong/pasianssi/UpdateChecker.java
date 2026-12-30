package fi.mahjong.pasianssi;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Kysyy GitHubista projektin uusimman julkaisun ja vertaa sitä asennettuun versioon. */
final class UpdateChecker {

    enum Status { NEWER, UP_TO_DATE, NO_RELEASES, ERROR }

    static final class Result {
        final Status status;
        final String version, url;

        Result(Status status, String version, String url) {
            this.status = status;
            this.version = version;
            this.url = url;
        }
    }

    interface Callback {
        void onResult(Result result);
    }

    private UpdateChecker() {
    }

    static void check(String repo, String installed, Callback callback) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Result r = fetch(repo, installed);
            main.post(() -> callback.onResult(r));
        }, "update-check").start();
    }

    private static Result fetch(String repo, String installed) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL("https://api.github.com/repos/" + repo + "/releases/latest")
                    .openConnection();
            c.setConnectTimeout(10_000);
            c.setReadTimeout(10_000);
            c.setRequestProperty("Accept", "application/vnd.github+json");
            c.setRequestProperty("User-Agent", "Mahjong-Android");
            int code = c.getResponseCode();
            if (code == 404) return new Result(Status.NO_RELEASES, null, null);
            if (code != 200) return new Result(Status.ERROR, null, null);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (InputStream in = c.getInputStream()) {
                byte[] buffer = new byte[8192];
                for (int n; (n = in.read(buffer)) > 0; ) out.write(buffer, 0, n);
            }
            return parse(new String(out.toByteArray(), StandardCharsets.UTF_8), repo, installed);
        } catch (IOException | JSONException | RuntimeException e) {
            return new Result(Status.ERROR, null, null);
        } finally {
            if (c != null) c.disconnect();
        }
    }

    static Result parse(String json, String repo, String installed) throws JSONException {
        JSONObject release = new JSONObject(json);
        String version = release.getString("tag_name").replaceFirst("^[vV]", "");
        if (compare(version, installed) <= 0) return new Result(Status.UP_TO_DATE, version, null);
        String base = "https://github.com/" + repo + "/releases";
        String url = base;
        JSONArray assets = release.optJSONArray("assets");
        for (int i = 0; assets != null && i < assets.length(); i++) {
            String asset = assets.getJSONObject(i).optString("browser_download_url");
            // Hyväksytään vain oman projektin julkaisuissa oleva APK.
            if (asset.regionMatches(true, 0, base + "/", 0, base.length() + 1) && asset.endsWith(".apk")) {
                url = asset;
                break;
            }
        }
        return new Result(Status.NEWER, version, url);
    }

    /** Vertaa versioita osa kerrallaan, joten 1.10 on uudempi kuin 1.9. */
    static int compare(String a, String b) {
        String[] x = a.split("[.\\-+]"), y = b.split("[.\\-+]");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = Integer.compare(number(x, i), number(y, i));
            if (d != 0) return d;
        }
        return 0;
    }

    private static int number(String[] parts, int i) {
        if (i >= parts.length) return 0;
        try {
            return Integer.parseInt(parts[i]);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
