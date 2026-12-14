package net.fusionapp.core.webcore;

import android.os.Build;
import android.webkit.WebView;

/* compiled from: DefaultWebLifeCycleImpl.java */
/* loaded from: classes2.dex */
public class u implements z0 {
    private WebView a;

    u(WebView webView) {
        this.a = webView;
    }

    @Override // net.fusionapp.core.webcore.z0
    public void onDestroy() {
        WebView webView = this.a;
        if (webView != null) {
            webView.resumeTimers();
        }
        n.d(this.a);
    }

    @Override // net.fusionapp.core.webcore.z0
    public void onPause() {
        WebView webView = this.a;
        if (webView != null) {
            if (Build.VERSION.SDK_INT >= 11) {
                webView.onPause();
            }
            this.a.pauseTimers();
        }
    }

    @Override // net.fusionapp.core.webcore.z0
    public void onResume() {
        WebView webView = this.a;
        if (webView != null) {
            if (Build.VERSION.SDK_INT >= 11) {
                webView.onResume();
            }
            this.a.resumeTimers();
        }
    }
}
