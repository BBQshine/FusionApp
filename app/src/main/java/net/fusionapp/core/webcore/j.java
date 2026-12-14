package net.fusionapp.core.webcore;

import android.webkit.DownloadListener;
import android.webkit.WebView;

/* compiled from: AgentWebSettingsImpl.java */
/* loaded from: classes2.dex */
public class j extends d {

    /* renamed from: e, reason: collision with root package name */
    private AgentWeb e;

    @Override // net.fusionapp.core.webcore.d, net.fusionapp.core.webcore.a1
    public a1 c(WebView webView, DownloadListener downloadListener) {
        if (downloadListener == null) {
            downloadListener = q.c(this.e.getActivity(), webView, this.e.getPermissionInterceptor());
        }
        super.c(webView, downloadListener);
        return this;
    }

    @Override // net.fusionapp.core.webcore.d
    protected void f(AgentWeb agentWeb) {
        this.e = agentWeb;
    }
}
