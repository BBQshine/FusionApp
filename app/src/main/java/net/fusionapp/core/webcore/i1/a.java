package net.fusionapp.core.webcore.i1;

import android.util.Log;
import android.webkit.WebView;
import net.fusionapp.core.webcore.w0;

/* compiled from: CommonWebChromeClient.java */
/* loaded from: classes2.dex */
public class a extends w0 {
    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onProgressChanged(WebView webView, int i2) {
        super.onProgressChanged(webView, i2);
        Log.i("CommonWebChromeClient", "onProgressChanged:" + i2 + "  view:" + webView);
    }
}
