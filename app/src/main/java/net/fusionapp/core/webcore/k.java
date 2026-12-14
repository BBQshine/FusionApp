package net.fusionapp.core.webcore;

import android.app.Activity;
import android.os.Handler;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.WebView;

/* compiled from: AgentWebUIControllerImplBase.java */
/* loaded from: classes2.dex */
public class k extends e {
    public static e r() {
        return new k();
    }

    @Override // net.fusionapp.core.webcore.e
    protected void a(b1 b1Var, Activity activity) {
        d().a(b1Var, activity);
    }

    @Override // net.fusionapp.core.webcore.e
    public void e() {
        d().e();
    }

    @Override // net.fusionapp.core.webcore.e
    public void f(String str, Handler.Callback callback) {
        d().f(str, callback);
    }

    @Override // net.fusionapp.core.webcore.e
    public void g(WebView webView, String str, String str2) {
        d().g(webView, str, str2);
    }

    @Override // net.fusionapp.core.webcore.e
    public void h(WebView webView, String str, String str2, JsResult jsResult) {
        d().h(webView, str, str2, jsResult);
    }

    @Override // net.fusionapp.core.webcore.e
    public void i(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
        d().i(webView, str, str2, str3, jsPromptResult);
    }

    @Override // net.fusionapp.core.webcore.e
    public void j(String str) {
        d().j(str);
    }

    @Override // net.fusionapp.core.webcore.e
    public void k(WebView webView, int i2, String str, String str2) {
        d().k(webView, i2, str, str2);
    }

    @Override // net.fusionapp.core.webcore.e
    public void l(WebView webView, String str, Handler.Callback callback) {
        d().l(webView, str, callback);
    }

    @Override // net.fusionapp.core.webcore.e
    public void m(String[] strArr, String str, String str2) {
        d().m(strArr, str, str2);
    }

    @Override // net.fusionapp.core.webcore.e
    public void n(WebView webView, String str, String[] strArr, Handler.Callback callback) {
        d().n(webView, str, strArr, callback);
    }

    @Override // net.fusionapp.core.webcore.e
    public void o() {
        d().o();
    }

    @Override // net.fusionapp.core.webcore.e
    public void p(String str, String str2) {
        d().p(str, str2);
    }
}
