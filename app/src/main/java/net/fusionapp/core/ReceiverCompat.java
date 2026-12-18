package net.fusionapp.core;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;

/**
 * targetSdk 34 requires an explicit exported flag when registering a dynamic
 * receiver for a non-system broadcast. AndPermission 2.x calls the deprecated
 * two-argument registerReceiver from a background thread; the old AndPermission
 * package is not maintained for that API. This helper keeps the bridge working
 * on Android 13+ while leaving older Android versions unchanged.
 */
public final class ReceiverCompat {
    private ReceiverCompat() {
    }

    /**
     * The AndPermission bridge sends its own (same-app) broadcast to a dynamic
     * receiver, so NOT_EXPORTED is the correct, least-privilege flag.
     */
    public static Intent registerNotExported(Context context, BroadcastReceiver receiver,
                                             IntentFilter filter) {
        if (Build.VERSION.SDK_INT >= 33) {
            return context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED);
        }
        return context.registerReceiver(receiver, filter);
    }
}
