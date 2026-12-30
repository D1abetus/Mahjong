package fi.mahjong.pasianssi;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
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
        final long size;

        Result(Status status, String version, String url, long size) {
            this.status = status;
            this.version = version;
            this.url = url;
            this.size = size;
        }
    }

    interface Callback {
        void onResult(Result result);
    }

    private static final long MAX_SIZE = 100L << 20;

    private UpdateChecker() {
    }

    static void check(String repo, String installed, Callback callback) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            Result r;
            try {
                r = latest(repo, installed);
            } catch (FileNotFoundException e) {
                r = new Result(Status.NO_RELEASES, null, null, 0);
            } catch (IOException | JSONException | RuntimeException e) {
                r = new Result(Status.ERROR, null, null, 0);
            }
            Result result = r;
            main.post(() -> callback.onResult(result));
        }, "update-check").start();
    }

    static Result latest(String repo, String installed) throws IOException, JSONException {
        HttpURLConnection c = open("https://api.github.com/repos/" + repo + "/releases/latest");
        try (InputStream in = c.getInputStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int n; (n = in.read(buffer)) > 0; ) {
                out.write(buffer, 0, n);
                if (out.size() > 1 << 20) throw new IOException("Liian pitkä vastaus");
            }
            return parse(new String(out.toByteArray(), StandardCharsets.UTF_8), repo, installed);
        } finally {
            c.disconnect();
        }
    }

    static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15_000);
        c.setReadTimeout(30_000);
        c.setRequestProperty("User-Agent", "Mahjong-Android"); // GitHub vaatii tämän
        int code = c.getResponseCode();
        if (code == 200) return c;
        c.disconnect();
        if (code == 404) throw new FileNotFoundException(url);
        throw new IOException("HTTP " + code);
    }

    static Result parse(String json, String repo, String installed) throws JSONException {
        JSONObject release = new JSONObject(json);
        String version = release.getString("tag_name").replaceFirst("^[vV]", "");
        if (compare(version, installed) <= 0) return new Result(Status.UP_TO_DATE, version, null, 0);
        String base = "https://github.com/" + repo + "/releases/download/";
        JSONArray assets = release.getJSONArray("assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            String url = asset.getString("browser_download_url");
            long size = asset.getLong("size");
            // Hyväksytään vain oman projektin julkaisuissa oleva APK.
            if (url.regionMatches(true, 0, base, 0, base.length()) && url.endsWith(".apk")
                    && size > 0 && size <= MAX_SIZE) {
                return new Result(Status.NEWER, version, url, size);
            }
        }
        throw new JSONException("Julkaisussa ei ole APK:ta");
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
