package com.sleekhub.app;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.drawable.Icon;
import android.os.Build;
import android.widget.Toast;

public class InstallReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context ctx, Intent intent) { try{ handle(ctx,intent); }catch(Throwable ignored){ try{Intent d=new Intent("com.sleekhub.INSTALL_RESULT");d.setPackage(ctx.getPackageName());ctx.sendBroadcast(d);}catch(Throwable ignored2){} } }
    void handle(Context ctx, Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        String name = intent.getStringExtra("name");
        String pkg = intent.getStringExtra("pkg");
        if (name == null) name = "App";
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (confirm != null) {
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try{ctx.startActivity(confirm);}catch(Throwable e){
                    Intent d=new Intent("com.sleekhub.INSTALL_RESULT");d.setPackage(ctx.getPackageName());ctx.sendBroadcast(d);}
            } else {
                Intent d=new Intent("com.sleekhub.INSTALL_RESULT");d.setPackage(ctx.getPackageName());ctx.sendBroadcast(d);
            }
            return;
        }
        ctx.getSharedPreferences("hub", Context.MODE_PRIVATE).edit()
                .remove("currentPkg").remove("currentSince").commit();
        boolean ok = status == PackageInstaller.STATUS_SUCCESS;
        Intent done = new Intent("com.sleekhub.INSTALL_RESULT");
        done.setPackage(ctx.getPackageName());
        done.putExtra("pkg", pkg); done.putExtra("ok", ok);
        ctx.sendBroadcast(done);
        String msg = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        try { Toast.makeText(ctx, ok ? name + " installed" : name + " install failed" + (msg == null ? "" : ": " + msg),
                Toast.LENGTH_LONG).show(); } catch (Throwable ignored) {}
        SharedPreferences prefs = ctx.getSharedPreferences("hub", Context.MODE_PRIVATE);
        if (prefs.getBoolean("notify", true)) {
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
