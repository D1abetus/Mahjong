package fi.mahjong.pasianssi;

import esikatselu.Js;

/** Esikatselun versio: sama kysely GitHubiin, mutta selaimen kautta. */
final class UpdateChecker {
    enum Status { NEWER, UP_TO_DATE, NO_RELEASES, ERROR }

    static final class Result {
        final Status status;
        final String version, url;
        Result(Status status, String version, String url) { this.status = status; this.version = version; this.url = url; }
    }

    interface Callback { void onResult(Result r); }

    static void check(String repo, String installed, Callback callback) {
        Js.latestRelease("https://api.github.com/repos/" + repo + "/releases/latest", s -> {
            if (s.equals("404")) {
                callback.onResult(new Result(Status.NO_RELEASES, null, null));
            } else if (s.isEmpty()) {
                callback.onResult(new Result(Status.ERROR, null, null));
            } else {
                String version = s.substring(0, s.indexOf('\n')).replaceFirst("^[vV]", "");
                String url = s.substring(s.indexOf('\n') + 1);
                boolean newer = compare(version, installed) > 0 && url.startsWith("https://github.com/");
                callback.onResult(new Result(newer ? Status.NEWER : Status.UP_TO_DATE, version, url));
            }
        });
    }

    private static int compare(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = Integer.compare(number(x, i), number(y, i));
            if (d != 0) return d;
        }
        return 0;
    }

    private static int number(String[] p, int i) {
        try {
            return i < p.length ? Integer.parseInt(p[i]) : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
