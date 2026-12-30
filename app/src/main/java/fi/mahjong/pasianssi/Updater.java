package fi.mahjong.pasianssi;

import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Lataa uusimman julkaisun ja antaa sen Androidin asentajalle, kuten Pasianssissa.
 * Android kysyy käyttäjältä luvan eikä hyväksy eri avaimella allekirjoitettua APK:ta.
 */
public final class Updater extends BroadcastReceiver {
    enum State { PROGRESS, CONFIRM, CANCELLED, FAILED }

    /** Kuulee pääsäikeessä, missä päivitys on menossa. */
    interface Listener {
        void onUpdate(State state, int percent);
    }

    static volatile Listener listener;
    private static final AtomicBoolean installing = new AtomicBoolean();

    static boolean isInstalling() {
        return installing.get();
    }

    static void install(Context activity) {
        if (!installing.compareAndSet(false, true)) return;
        Context context = activity.getApplicationContext();
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                UpdateChecker.Result r = UpdateChecker.latest(context.getString(R.string.update_repo), "0");
                c = UpdateChecker.open(r.url);
                try (InputStream in = c.getInputStream()) {
                    install(context, in, r.size);
                }
            } catch (IOException | JSONException | RuntimeException e) {
                tell(State.FAILED, 0);
            } finally {
                if (c != null) c.disconnect();
                installing.set(false);
            }
        }, "update-install").start();
    }

    static void install(Context context, InputStream in, long size) throws IOException {
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        for (PackageInstaller.SessionInfo old : installer.getMySessions()) {
            try {
                installer.abandonSession(old.getSessionId()); // keskeytyneestä päivityksestä jäänyt
            } catch (SecurityException e) {
                // Istunto ehti jo päättyä.
            }
        }
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        params.setAppPackageName(context.getPackageName());
        params.setSize(size);
        int id = installer.createSession(params);
        PackageInstaller.Session session = installer.openSession(id);
        boolean done = false;
        try {
            copy(in, session, size);
            // Asentaja lisää vastauksensa intentiin, joten sen pitää olla muokattava.
            int flags = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            session.commit(PendingIntent.getBroadcast(context, id, new Intent(context, Updater.class), flags)
                    .getIntentSender());
            done = true;
        } finally {
            if (!done) session.abandon();
            session.close();
        }
    }

    private static void copy(InputStream in, PackageInstaller.Session session, long size) throws IOException {
        try (OutputStream out = session.openWrite("base.apk", 0, size)) {
            byte[] buffer = new byte[32768];
            long total = 0;
            int shown = -1;
            for (int n; (n = in.read(buffer)) > 0; ) {
                total += n;
                if (total > size) throw new IOException("Liian pitkä");
                out.write(buffer, 0, n);
                int percent = (int) (100 * total / size);
                if (percent != shown) tell(State.PROGRESS, shown = percent);
            }
            if (total != size) throw new IOException("Lataus jäi kesken");
            session.fsync(out);
        }
    }

    private static void tell(State state, int percent) {
        new Handler(Looper.getMainLooper()).post(() -> {
            Listener l = listener;
            if (l != null) l.onUpdate(state, percent);
        });
    }

    /** Asentajan vastaus: ensin pyyntö näyttää sen kysymys, myöhemmin lopputulos. */
    @Override
    @SuppressWarnings("deprecation") // tyypitetty getParcelableExtra vaatii Android 13:n
    public void onReceive(Context context, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent question = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (question == null) {
                tell(State.FAILED, 0);
                return;
            }
            tell(State.CONFIRM, 0);
            context.startActivity(question.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } else if (status == PackageInstaller.STATUS_FAILURE_ABORTED) {
            tell(State.CANCELLED, 0);
        } else if (status != PackageInstaller.STATUS_SUCCESS) {
            tell(State.FAILED, 0);
        }
    }
}
