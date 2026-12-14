package net.fusionapp.core.webcore;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Build;
import android.webkit.CookieManager;
import android.webkit.CookieSyncManager;
import android.webkit.ValueCallback;
import androidx.annotation.Nullable;
import java.io.File;

/* compiled from: AgentWebConfig.java */
/* loaded from: classes2.dex */
public class g {
    static String b;
    private static volatile boolean d;

    /* renamed from: e, reason: collision with root package name */
    private static final String e;

    /* renamed from: f, reason: collision with root package name */
    public static int f;
    static final String a = File.separator + "web-cache";
    public static boolean c = false;

    /* compiled from: AgentWebConfig.java */
    static class a implements Runnable {
        a() {
        }

        @Override // java.lang.Runnable
        public void run() {
            CookieManager.getInstance().flush();
        }
    }

    /* compiled from: AgentWebConfig.java */
    static class b implements ValueCallback<Boolean> {
        b() {
        }

        @Override // android.webkit.ValueCallback
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public void onReceiveValue(Boolean bool) {
            n0.c(g.e, "removeExpiredCookies:" + bool);
        }
    }

    static {
        int i2 = Build.VERSION.SDK_INT;
        d = false;
        e = g.class.getSimpleName();
        f = 5242880;
    }

    private static void b(Context context) {
        if (Build.VERSION.SDK_INT < 21) {
            CookieSyncManager.createInstance(context);
        }
    }

    public static String c(Context context) {
        return context.getCacheDir().getAbsolutePath() + a;
    }

    public static String d(String str) {
        if (CookieManager.getInstance() == null) {
            return null;
        }
        return CookieManager.getInstance().getCookie(str);
    }

    private static ValueCallback<Boolean> e() {
        return new b();
    }

    static synchronized void f(Context context) {
        synchronized (g.class) {
            if (!d) {
                b(context);
                d = true;
            }
        }
    }

    public static void g(@Nullable ValueCallback<Boolean> valueCallback) {
        if (valueCallback == null) {
            valueCallback = e();
        }
        if (Build.VERSION.SDK_INT >= 21) {
            CookieManager.getInstance().removeAllCookies(valueCallback);
            h();
        } else {
            CookieManager.getInstance().removeAllCookie();
            h();
            valueCallback.onReceiveValue(Boolean.valueOf(!CookieManager.getInstance().hasCookies()));
        }
    }

    private static void h() {
        if (Build.VERSION.SDK_INT < 21) {
            CookieSyncManager.getInstance().sync();
        } else {
            AsyncTask.THREAD_POOL_EXECUTOR.execute(new a());
        }
    }
}
