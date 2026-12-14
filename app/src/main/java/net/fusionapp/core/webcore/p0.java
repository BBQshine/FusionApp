package net.fusionapp.core.webcore;

import android.webkit.WebViewClient;

/* compiled from: MiddlewareWebClientBase.java */
/* loaded from: classes2.dex */
public class p0 extends h1 {
    private p0 b;

    protected p0(WebViewClient webViewClient) {
        super(webViewClient);
    }

    @Override // net.fusionapp.core.webcore.h1
    final void a(WebViewClient webViewClient) {
        super.a(webViewClient);
    }

    final p0 b(p0 p0Var) {
        a(p0Var);
        this.b = p0Var;
        return p0Var;
    }

    final p0 c() {
        return this.b;
    }

    protected p0() {
        super(null);
    }
}
