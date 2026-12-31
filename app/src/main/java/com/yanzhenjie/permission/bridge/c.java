package com.yanzhenjie.permission.bridge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;

import net.fusionapp.core.ReceiverCompat;

/**
 * Permission bridge receiver, restored from fusionapp-libs.jar (formerly
 * com.yanzhenjie.permission.bridge.c and inner class c$a).
 *
 * <p>The patched registerReceiver call (ReceiverCompat.registerNotExported) is now
 * part of this source file, retiring PatchPermissionReceiverFlags.</p>
 */
class c extends BroadcastReceiver {

    private final Context a;
    private final a b;

    public c(Context context, a callback) {
        this.a = context;
        this.b = callback;
    }

    public static void b(Context context, String action) {
        context.sendBroadcast(new Intent(com.yanzhenjie.permission.b.a(context, action)));
    }

    public void a(String action) {
        IntentFilter filter = new IntentFilter(com.yanzhenjie.permission.b.a(this.a, action));
        ReceiverCompat.registerNotExported(this.a, this, filter);
    }

    public void c() {
        this.a.unregisterReceiver(this);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        this.b.a();
    }

    public interface a {
        void a();
    }
}
