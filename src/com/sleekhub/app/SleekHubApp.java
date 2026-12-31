package com.sleekhub.app;
import android.app.Application;
import java.io.*;

// Crash handler installed in Application.onCreate, before any activity,
// receiver or service runs — a crash in InstallReceiver/PhoneWearService
// (or during MainActivity.onCreate itself) used to leave no log at all
// because the handler was only installed partway through onCreate.
// The log is fsynced before chaining to the system handler, and kept
// until the user dismisses it in the UI (never auto-deleted on show).
public class SleekHubApp extends Application {
    @Override public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler prev =
                Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
            try {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                File f = new File(getFilesDir(), "crash.log");
                FileOutputStream fos = new FileOutputStream(f, true);
                fos.write((new java.util.Date() + " thread=" + t.getName()
                        + "\n" + sw + "\n---\n").getBytes("UTF-8"));
                fos.flush();
                fos.getFD().sync();
                fos.close();
            } catch (Throwable ignored) {}
            if (prev != null) prev.uncaughtException(t, e);
        });
    }
}
