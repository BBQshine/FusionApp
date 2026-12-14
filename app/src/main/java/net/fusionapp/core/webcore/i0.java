package net.fusionapp.core.webcore;

import android.os.Handler;
import android.os.Looper;
import android.webkit.ValueCallback;
import android.webkit.WebView;

/* compiled from: JsAccessEntraceImpl.java */
/* loaded from: classes2.dex */
public class i0 extends m {
    private Handler b;

    /* compiled from: JsAccessEntraceImpl.java */
    class a implements Runnable {
        final /* synthetic */ String d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ ValueCallback e;

        a(String str, ValueCallback valueCallback) {
            this.d = str;
            this.e = valueCallback;
        }

        @Override // java.lang.Runnable
        public void run() {
            i0.this.b(this.d, this.e);
        }
    }

    private i0(WebView webView) {
        super(webView);
        this.b = new Handler(Looper.getMainLooper());
    }

    public static i0 g(WebView webView) {
        return new i0(webView);
    }

    private void h(String str, ValueCallback valueCallback) {
        this.b.post(new a(str, valueCallback));
    }

    @Override // net.fusionapp.core.webcore.m
    public void b(String str, ValueCallback<String> valueCallback) {
        if (Thread.currentThread() != Looper.getMainLooper().getThread()) {
            h(str, valueCallback);
        } else {
            super.b(str, valueCallback);
        }
    }
}
