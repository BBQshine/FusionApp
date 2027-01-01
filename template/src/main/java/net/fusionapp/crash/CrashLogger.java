package net.fusionapp.crash;

import android.content.Context;
import android.os.Process;
import android.util.Log;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import net.fusionapp.core.ConfigJsonBase64;

/**
 * Writes Lua/engine error logs into the app-specific external directory: files/crash/.
 * One file per event, named lua-yyyyMMdd-HHmmss-SSS.log.
 *
 * <p>Called from the engine's error runnable and from h.b()'s LuaException catch (see
 * tools/patch_template_crash.py). Fatal Java/background exceptions are handled by
 * RuntimeCrashHandler (installed from init below), which writes crash-*.log into the
 * same directory and opens the template's ErrorActivity; Lua-only errors stay here.</p>
 */
public final class CrashLogger {

    private static final String TAG = "FusionCrash";
    private static final Object LOCK = new Object();
    private static Context sContext;

    private CrashLogger() {
    }

    /** Called once at startup so background threads can resolve the crash directory. */
    public static void init(Context context) {
        if (context != null) {
            sContext = context.getApplicationContext();
            RuntimeCrashHandler.install(sContext);
            ConfigJsonBase64.install(sContext);
            ThemeJsonInitializer.install(sContext);
        }
    }

    /** Engine error path: write the Lua/engine error instead of showing a Toast. */
    public static void logError(String from, Throwable throwable) {
        write("lua", "engine error, from=" + from, throwable);
    }

    private static File crashDir() {
        Context ctx = sContext;
        if (ctx == null) {
            return null;
        }
        File dir = null;
        try {
            dir = ctx.getExternalFilesDir("crash");
        } catch (Throwable ignored) {
        }
        if (dir == null) {
            try {
                dir = new File(ctx.getFilesDir(), "crash");
            } catch (Throwable ignored) {
                return null;
            }
        }
        return dir;
    }

    private static void write(String kind, String headline, Throwable throwable) {
        synchronized (LOCK) {
            try {
                File dir = crashDir();
                if (dir == null) {
                    return;
                }
                if (!dir.exists() && !dir.mkdirs()) {
                    return;
                }
                Date now = new Date();
                String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US).format(now);
                File file = new File(dir, kind + "-" + stamp + ".log");
                PrintWriter out = new PrintWriter(new FileWriter(file, true));
                try {
                    out.println("time=" + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z",
                            Locale.US).format(now));
                    out.println("kind=" + kind);
                    out.println("pid=" + Process.myPid()
                            + " thread=" + Thread.currentThread().getName());
                    out.println(headline);
                    if (throwable != null) {
                        throwable.printStackTrace(out);
                    }
                } finally {
                    out.flush();
                    out.close();
                }
                Log.i(TAG, "log written: " + file.getAbsolutePath());
            } catch (Throwable ignored) {
                // logging must never crash the app
            }
        }
    }
}
