package com.sleekhub.app;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.widget.Toast;

public class InstallReceiver extends BroadcastReceiver {
    // Never send a bare INSTALL_RESULT from a failure path: MainActivity
    // used to advance the queue on it, starting the next install while
    // this session was still pending, which abandoned this session
    // (INSTALL_FAILED_ABORTED: Session was abandoned).
    @Override public void onReceive(Context ctx, Intent intent) {
        try { handle(ctx, intent); } catch (Throwable ignored) {}
    }
    void handle(Context ctx, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String name = intent.getStringExtra("name");
        String pkg = intent.getStringExtra("pkg");
        if (name == null) name = "App";
        SharedPreferences prefs = ctx.getSharedPreferences("hub", Context.MODE_PRIVATE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            // Remember a confirm dialog was offered for this package, so a
            // later ABORTED reads as "user cancelled" (no auto-retry),
            // not "system abandoned it" (retry once).
            prefs.edit().putString("pendingPkg", pkg == null ? "" : pkg).commit();
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { ctx.startActivity(confirm); return; }
                catch (Throwable e) {
                    // Background-launch blocked etc.: keep the session
                    // alive and let the user tap through a notification.
                    // Do NOT report a result — the install is still pending.
                    try {
                        NotificationManager nm = (NotificationManager)
                                ctx.getSystemService(Context.NOTIFICATION_SERVICE);
                        if (nm != null) {
                            if (Build.VERSION.SDK_INT >= 26)
                                nm.createNotificationChannel(new NotificationChannel(
                                        "hub", "Sleek Hub", NotificationManager.IMPORTANCE_HIGH));
                            PendingIntent tap = PendingIntent.getActivity(ctx,
                                    (pkg == null ? name : pkg).hashCode(), confirm,
                                    PendingIntent.FLAG_UPDATE_CURRENT
                                            | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0));
                            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                                    ? new Notification.Builder(ctx, "hub") : new Notification.Builder(ctx);
                            b.setSmallIcon(android.R.drawable.stat_sys_download_done)
                             .setContentTitle("Confirm " + name + " update")
                             .setContentText("Tap to finish installing")
                             .setContentIntent(tap).setAutoCancel(true);
                            nm.notify((int) System.currentTimeMillis(), b.build());
                        }
                    } catch (Throwable ignored) {}
                    try { Toast.makeText(ctx, "Tap the notification to confirm " + name,
                            Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
                }
            }
            return;
        }
        boolean pendingShown = pkg != null && pkg.equals(prefs.getString("pendingPkg", ""));
        prefs.edit().remove("currentPkg").remove("currentSince")
                .remove("pendingPkg").remove("currentSessionId").commit();
        boolean ok = status == PackageInstaller.STATUS_SUCCESS;
        Intent done = new Intent("com.sleekhub.INSTALL_RESULT");
        done.setPackage(ctx.getPackageName());
        done.putExtra("pkg", pkg); done.putExtra("ok", ok);
        done.putExtra("status", status); done.putExtra("pendingShown", pendingShown);
        ctx.sendBroadcast(done);
        String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        // System-aborted with no dialog shown gets one automatic retry in
        // MainActivity; don't scare the user with a failure toast for it.
        boolean willRetry = status == PackageInstaller.STATUS_FAILURE_ABORTED && !pendingShown
                && pkg != null && prefs.getInt("abortRetry_" + pkg, 0) < 1;
        if (!willRetry) try { Toast.makeText(ctx, ok ? name + " installed" : name + " install failed" + (msg == null ? "" : ": " + msg),
                Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
        if (prefs.getBoolean("notify", true) && !willRetry) {
            NotificationManager nm = (NotificationManager) ctx.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
            if (Build.VERSION.SDK_INT >= 26)
                nm.createNotificationChannel(new NotificationChannel("hub", "Sleek Hub", NotificationManager.IMPORTANCE_DEFAULT));
            Notification.Builder b = Build.VERSION.SDK_INT >= 26
                    ? new Notification.Builder(ctx, "hub") : new Notification.Builder(ctx);
            b.setSmallIcon(android.R.drawable.stat_sys_download_done)
             .setContentTitle(ok ? name + " installed" : name + " install failed")
             .setContentText(ok ? "Done" : (msg == null ? "Failed" : msg)).setAutoCancel(true);
            try { nm.notify((int) System.currentTimeMillis(), b.build()); } catch (Throwable ignored) {} }
        }
        // Home-screen icon ONLY if the user ticked the per-install option for this app.
        if (ok && pkg != null && prefs.getBoolean("pin_" + pkg, false)) {
            prefs.edit().remove("pin_" + pkg).apply();
            try {
                ShortcutManager sm = ctx.getSystemService(ShortcutManager.class);
                Intent launch = ctx.getPackageManager().getLaunchIntentForPackage(pkg);
                if (sm != null && sm.isRequestPinShortcutSupported() && launch != null) {
                    ShortcutInfo info = new ShortcutInfo.Builder(ctx, "pin_" + pkg)
                            .setShortLabel(name)
                            .setIcon(Icon.createWithResource(ctx, R.mipmap.ic_launcher))
                            .setIntent(launch).build();
                    sm.requestPinShortcut(info, null);
                }
            } catch (Exception ignored) {}
        } else if (pkg != null) {
            prefs.edit().remove("pin_" + pkg).apply();
        }
    }
}
