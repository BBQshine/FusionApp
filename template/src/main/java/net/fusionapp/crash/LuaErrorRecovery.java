package net.fusionapp.crash;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

/**
 * Recovery for the packaged-app white screen caused by a truncated encrypted Lua chunk,
 * which the native loader (libluajava.so luaL_loadbufferx) reports as
 * "Invalid base64 text".
 *
 * <p>The engine calls {@code c.a.a.d.run()} (sendError's runnable) with the failing chunk name
 * and exception. When the message matches we recreate the Activity once per process. The
 * one-shot guard matters: if the chunk on disk is really broken, a naive recreate() on every
 * failure would loop forever, so the second occurrence is only logged.
 */
public final class LuaErrorRecovery {

    private static final String TAG = "FusionLua";
    private static final String MARKER = "Invalid base64 text";

    private static boolean sRetried;

    private LuaErrorRecovery() {
    }

    public static void maybeRecover(final Activity activity, String from, Throwable error) {
        if (activity == null || error == null) {
            return;
        }
        // LuaException.getMessage() has the message + stack traceback; also inspect the cause
        // chain because the engine sometimes wraps the Lua error.
        String detail = Log.getStackTraceString(error);
        if (error.getMessage() != null) {
            detail = error.getMessage() + "\n" + detail;
        }
        if (!detail.contains(MARKER)) {
            return;
        }
        synchronized (LuaErrorRecovery.class) {
            if (sRetried) {
                Log.w(TAG, "Invalid base64 text still present (" + from
                        + "), skip recreate to avoid a restart loop");
                return;
            }
            sRetried = true;
        }
        Log.w(TAG, "Invalid base64 text detected (" + from + "), recreate() once");
        new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
            @Override
            public void run() {
                try {
                    activity.recreate();
                } catch (Throwable t) {
                    Log.e(TAG, "recreate failed", t);
                }
            }
        }, 300L);
    }
}
