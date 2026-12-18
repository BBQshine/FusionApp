package net.fusionapp.core;

import android.os.Build;
import android.util.Log;

/**
 * targetSdk 34 enforces the non-SDK interface list for reflection as well.
 * FusionApp is a Lua/IDE runtime whose LuaJava bridge reflects constructors,
 * fields and methods selected by user scripts (including legacy Android
 * classes such as internal R classes).  Install the process-wide exemption
 * once at application start, before any Lua state is created.
 */
public final class HiddenApiCompat {
    private static final String TAG = "FA2HiddenApi";
    private static boolean attempted;

    private HiddenApiCompat() {
    }

    public static synchronized void install() {
        if (attempted) {
            return;
        }
        attempted = true;
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return;
        }
        try {
            boolean ok = org.lsposed.hiddenapibypass.HiddenApiBypass
                    .setHiddenApiExemptions("");
            Log.i(TAG, "hidden API exemptions installed: " + ok);
        } catch (Throwable error) {
            Log.w(TAG, "hidden API exemptions failed", error);
        }
    }
}
