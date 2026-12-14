package net.fusionapp.core.webcore;

import android.webkit.WebChromeClient;

/* compiled from: MiddlewareWebChromeBase.java */
/* loaded from: classes2.dex */
public class o0 extends x0 {
    private o0 b;

    protected o0(WebChromeClient webChromeClient) {
        super(webChromeClient);
    }

    @Override // net.fusionapp.core.webcore.x0
    final void a(WebChromeClient webChromeClient) {
        super.a(webChromeClient);
    }

    final o0 b(o0 o0Var) {
        a(o0Var);
        this.b = o0Var;
        return o0Var;
    }

    final o0 c() {
        return this.b;
    }

    protected o0() {
        super(null);
    }
}
