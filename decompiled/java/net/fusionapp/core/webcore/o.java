package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.ConsoleMessage;
import android.webkit.GeolocationPermissions;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebStorage;
import android.webkit.WebView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;
import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;
import net.fusionapp.core.R;
import net.fusionapp.core.webcore.ActionActivity;

/* compiled from: DefaultChromeClient.java */
/* loaded from: classes2.dex */
public class o extends o0 {
    private WeakReference<Activity> c;
    private String d;

    /* renamed from: e, reason: collision with root package name */
    private boolean f2285e;

    /* renamed from: f, reason: collision with root package name */
    private c0 f2286f;

    /* renamed from: g, reason: collision with root package name */
    private s0 f2287g;

    /* renamed from: h, reason: collision with root package name */
    private WebView f2288h;

    /* renamed from: i, reason: collision with root package name */
    private String f2289i;

    /* renamed from: j, reason: collision with root package name */
    private GeolocationPermissions.Callback f2290j;

    /* renamed from: k, reason: collision with root package name */
    private WeakReference<e> f2291k;
    private f0 l;
    private ActionActivity.b m;

    /* compiled from: DefaultChromeClient.java */
    class a extends BaseTransientBottomBar.BaseCallback<Snackbar> {
        final /* synthetic */ GeolocationPermissions.Callback a;
        final /* synthetic */ String b;

        a(o oVar, GeolocationPermissions.Callback callback, String str) {
            this.a = callback;
            this.b = str;
        }

        @Override // com.google.android.material.snackbar.BaseTransientBottomBar.BaseCallback
        public void onDismissed(Snackbar snackbar, int i2) {
            if (i2 == 0) {
                this.a.invoke(this.b, false, true);
            }
            super.onDismissed((a) snackbar, i2);
        }
    }

    /* compiled from: DefaultChromeClient.java */
    class b implements ActionActivity.b {
        b() {
        }

        @Override // net.fusionapp.core.webcore.ActionActivity.b
        public void a(@NonNull String[] strArr, @NonNull int[] iArr, Bundle bundle) {
            if (bundle.getInt("KEY_FROM_INTENTION") == 96) {
                boolean z = n.z((Context) o.this.c.get(), strArr);
                if (o.this.f2290j != null) {
                    if (z) {
                        o.this.f2290j.invoke(o.this.f2289i, true, false);
                    } else {
                        o.this.f2290j.invoke(o.this.f2289i, false, true);
                    }
                    o.this.f2290j = null;
                    o.this.f2289i = null;
                }
                if (z || o.this.f2291k.get() == null) {
                    return;
                }
                ((e) o.this.f2291k.get()).m(i.b, "Location", "Location");
            }
        }
    }

    o(Activity activity, f0 f0Var, WebChromeClient webChromeClient, @Nullable c0 c0Var, s0 s0Var, WebView webView) {
        super(webChromeClient);
        this.c = null;
        this.d = o.class.getSimpleName();
        this.f2285e = false;
        this.f2289i = null;
        this.f2290j = null;
        this.f2291k = null;
        this.m = new b();
        this.l = f0Var;
        this.f2285e = webChromeClient != null;
        this.c = new WeakReference<>(activity);
        this.f2286f = c0Var;
        this.f2287g = s0Var;
        this.f2288h = webView;
        this.f2291k = new WeakReference<>(n.m(webView));
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: j, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void k(GeolocationPermissions.Callback callback, String str, List list, Activity activity, View view) {
        n(callback, str, list, activity);
    }

    private void l(final String str, final GeolocationPermissions.Callback callback) {
        s0 s0Var = this.f2287g;
        if (s0Var != null && s0Var.a(this.f2288h.getUrl(), i.b, "location")) {
            callback.invoke(str, false, false);
            return;
        }
        final Activity activity = this.c.get();
        if (activity == null) {
            callback.invoke(str, false, false);
            return;
        }
        final List<String> o = n.o(activity, i.b);
        if (o.isEmpty()) {
            n0.c(this.d, "onGeolocationPermissionsShowPromptInternal:true");
            callback.invoke(str, true, false);
            return;
        }
        View findViewById = activity.findViewById(R.id.coordinator_content);
        if (findViewById == null) {
            findViewById = activity.findViewById(android.R.id.content);
        }
        Snackbar action = Snackbar.make(findViewById, activity.getString(R.string.web_request_geolocation_permission, new Object[]{n.q(str)}), 0).addCallback(new a(this, callback, str)).setAction(R.string.action_authorize, new View.OnClickListener() { // from class: net.fusionapp.core.webcore.a
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                o.this.k(callback, str, o, activity, view);
            }
        });
        n.M(activity, action);
        action.show();
    }

    @RequiresApi(api = 21)
    private boolean m(WebView webView, ValueCallback<Uri[]> valueCallback, WebChromeClient.FileChooserParams fileChooserParams) {
        n0.c(this.d, "fileChooserParams:" + fileChooserParams.getAcceptTypes() + "  getTitle:" + ((Object) fileChooserParams.getTitle()) + " accept:" + Arrays.toString(fileChooserParams.getAcceptTypes()) + " length:" + fileChooserParams.getAcceptTypes().length + "  :" + fileChooserParams.isCaptureEnabled() + "  " + fileChooserParams.getFilenameHint() + "  intent:" + fileChooserParams.createIntent().toString() + "   mode:" + fileChooserParams.getMode());
        Activity activity = this.c.get();
        if (activity == null || activity.isFinishing()) {
            return false;
        }
        return n.K(activity, webView, valueCallback, fileChooserParams, this.f2287g, null, null, null);
    }

    private void n(GeolocationPermissions.Callback callback, String str, List<String> list, Activity activity) {
        f a2 = f.a((String[]) list.toArray(new String[0]));
        a2.f(96);
        ActionActivity.i(this.m);
        this.f2290j = callback;
        this.f2289i = str;
        ActionActivity.j(activity, a2);
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
        super.onConsoleMessage(consoleMessage);
        return true;
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onExceededDatabaseQuota(String str, String str2, long j2, long j3, long j4, WebStorage.QuotaUpdater quotaUpdater) {
        quotaUpdater.updateQuota(j4 * 2);
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onGeolocationPermissionsHidePrompt() {
        super.onGeolocationPermissionsHidePrompt();
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onGeolocationPermissionsShowPrompt(String str, GeolocationPermissions.Callback callback) {
        l(str, callback);
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onHideCustomView() {
        c0 c0Var = this.f2286f;
        if (c0Var != null) {
            c0Var.b();
        }
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public boolean onJsAlert(WebView webView, String str, String str2, JsResult jsResult) {
        if (this.f2291k.get() != null) {
            this.f2291k.get().g(webView, str, str2);
        }
        jsResult.confirm();
        return true;
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public boolean onJsConfirm(WebView webView, String str, String str2, JsResult jsResult) {
        if (this.f2291k.get() == null) {
            return true;
        }
        this.f2291k.get().h(webView, str, str2, jsResult);
        return true;
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public boolean onJsPrompt(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
        try {
            if (this.f2291k.get() == null) {
                return true;
            }
            this.f2291k.get().i(this.f2288h, str, str2, str3, jsPromptResult);
            return true;
        } catch (Exception e2) {
            if (!n0.d()) {
                return true;
            }
            e2.printStackTrace();
            return true;
        }
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onProgressChanged(WebView webView, int i2) {
        super.onProgressChanged(webView, i2);
        f0 f0Var = this.l;
        if (f0Var != null) {
            f0Var.a(webView, i2);
        }
    }

    @Override // net.fusionapp.core.webcore.x0
    public void onReachedMaxAppCacheSize(long j2, long j3, WebStorage.QuotaUpdater quotaUpdater) {
        quotaUpdater.updateQuota(j2 * 2);
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onReceivedIcon(WebView webView, Bitmap bitmap) {
        super.onReceivedIcon(webView, bitmap);
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onReceivedTitle(WebView webView, String str) {
        if (this.f2285e) {
            super.onReceivedTitle(webView, str);
        }
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    public void onShowCustomView(View view, WebChromeClient.CustomViewCallback customViewCallback) {
        c0 c0Var = this.f2286f;
        if (c0Var != null) {
            c0Var.c(view, customViewCallback);
        }
    }

    @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
    @RequiresApi(api = 21)
    public boolean onShowFileChooser(WebView webView, ValueCallback<Uri[]> valueCallback, WebChromeClient.FileChooserParams fileChooserParams) {
        n0.c(this.d, "openFileChooser>=5.0");
        return m(webView, valueCallback, fileChooserParams);
    }
}
