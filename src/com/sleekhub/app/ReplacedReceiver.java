package com.sleekhub.app;
import android.app.*;
import android.content.*;
import android.os.Build;

// Self-update replaces Hub itself: Android kills our process mid-install and
// the PackageInstaller result broadcast to our own InstallReceiver is lost
// with it. Without this, Hub just vanishes (looks like a crash) and the
// persisted in-flight marker wedges every later update as "already working".
// MY_PACKAGE_REPLACED is the one broadcast guaranteed to reach the new build:
// clear the stale marker, tell the user, and relaunch so any queued updates
// resume instead of dying with the old process.
public class ReplacedReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) {
        try {
            if (intent == null || !Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
            SharedPreferences prefs = ctx.getSharedPreferences("hub", Context.MODE_PRIVATE);
            prefs.edit().remove("currentPkg").remove("currentSince").commit();
            if (prefs.getBoolean("notify", true)) {
                NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                if (Build.VERSION.SDK_INT >= 26)
                    nm.createNotificationChannel(new NotificationChannel("hub", "Sleek Hub",
                            NotificationManager.IMPORTANCE_DEFAULT));
                Notification.Builder b = Build.VERSION.SDK_INT >= 26
                        ? new Notification.Builder(ctx, "hub") : new Notification.Builder(ctx);
                b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                 .setContentTitle("Sleek Hub updated")
                 .setContentText("Hub restarted itself to finish the update")
                 .setAutoCancel(true);
                try { nm.notify(0x5105, b.build()); } catch (Throwable ignored) {}
            }
            Intent launch = new Intent(ctx, MainActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            launch.putExtra("selfUpdated", true);
            try { ctx.startActivity(launch); } catch (Throwable ignored) {
                // Background-launch blocked: notification + manual open still
                // resume cleanly because the stale marker is already cleared.
            }
        } catch (Throwable ignored) {}
    }
}
