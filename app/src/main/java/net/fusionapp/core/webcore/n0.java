package net.fusionapp.core.webcore;

import android.util.Log;

/* compiled from: LogUtils.java */
/* loaded from: classes2.dex */
class n0 {
    static void a(String str, String str2) {
        if (d()) {
            Log.e("agentweb-".concat(str), str2);
        }
    }

    static void b(String str, String str2, Throwable th) {
        Log.e(str, str2, th);
    }

    static void c(String str, String str2) {
        if (d()) {
            Log.i("agentweb-".concat(str), str2);
        }
    }

    static boolean d() {
        return g.c;
    }

    static void e(String str, String str2, Throwable th) {
        if (!d()) {
            Log.e("agentweb-".concat(str), str2, th);
            return;
        }
        throw new RuntimeException("agentweb-".concat(str) + " " + str2, th);
    }
}
