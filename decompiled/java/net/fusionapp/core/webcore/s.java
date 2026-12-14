package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.HttpAuthHandler;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.annotation.RequiresApi;
import androidx.core.view.PointerIconCompat;
import androidx.recyclerview.widget.ItemTouchHelper;
import com.google.android.material.snackbar.Snackbar;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.net.URISyntaxException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.fusionapp.core.R;

/* compiled from: DefaultWebClient.java */
/* loaded from: classes2.dex */
public class s extends p0 {
    private static final boolean o;
    private static final String p = s.class.getSimpleName();
    private WeakReference<Activity> c;
    private WebViewClient d;

    /* renamed from: e, reason: collision with root package name */
    private boolean f2312e;

    /* renamed from: f, reason: collision with root package name */
    private int f2313f;

    /* renamed from: g, reason: collision with root package name */
    private boolean f2314g;

    /* renamed from: h, reason: collision with root package name */
    private WeakReference<e> f2315h;

    /* renamed from: i, reason: collision with root package name */
    private WebView f2316i;

    /* renamed from: j, reason: collision with root package name */
    private Handler.Callback f2317j;

    /* renamed from: k, reason: collision with root package name */
    private Method f2318k;
    private Object l;
    private Set<String> m;
    private Set<String> n;

    /* compiled from: DefaultWebClient.java */
    class a implements e.a.f.a.c {
        final /* synthetic */ WebView a;

        a(WebView webView) {
            this.a = webView;
        }

        @Override // e.a.f.a.c
        public void a(e.a.f.j.a aVar) {
            final String b = aVar.b();
            if (aVar.a() != null && aVar.a().equals("9000")) {
                View findViewById = ((Activity) s.this.c.get()).findViewById(R.id.coordinator_content);
                if (findViewById == null) {
                    findViewById = ((Activity) s.this.c.get()).findViewById(android.R.id.content);
                }
                Snackbar action = Snackbar.make(findViewById, R.string.message_pay_success, -1).setAction(R.string.action_authorize, (View.OnClickListener) null);
                n.M((Context) s.this.c.get(), action);
                action.show();
            }
            if (TextUtils.isEmpty(b)) {
                return;
            }
            final WebView webView = this.a;
            n.I(new Runnable() { // from class: net.fusionapp.core.webcore.c
                @Override // java.lang.Runnable
                public final void run() {
                    webView.loadUrl(b);
                }
            });
        }
    }

    /* compiled from: DefaultWebClient.java */
    class b implements Handler.Callback {
        final /* synthetic */ String a;

        b(String str) {
            this.a = str;
        }

        @Override // android.os.Handler.Callback
        public boolean handleMessage(Message message) {
            if (message.what != 1) {
                return true;
            }
            s.this.l(this.a);
            return true;
        }
    }

    /* compiled from: DefaultWebClient.java */
    public static class c {
        private Activity a;
        private WebViewClient b;
        private boolean c;
        private s0 d;

        /* renamed from: e, reason: collision with root package name */
        private WebView f2319e;

        /* renamed from: f, reason: collision with root package name */
        private boolean f2320f;

        /* renamed from: g, reason: collision with root package name */
        private int f2321g;

        public s g() {
            return new s(this);
        }

        public c h(Activity activity) {
            this.a = activity;
            return this;
        }

        public c i(boolean z) {
            this.f2320f = z;
            return this;
        }

        public c j(s0 s0Var) {
            this.d = s0Var;
            return this;
        }

        public c k(int i2) {
            this.f2321g = i2;
            return this;
        }

        public c l(boolean z) {
            this.c = z;
            return this;
        }

        public c m(WebView webView) {
            this.f2319e = webView;
            return this;
        }
    }

    /* compiled from: DefaultWebClient.java */
    public enum d {
        DERECT(PointerIconCompat.TYPE_CONTEXT_MENU),
        ASK(ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION),
        DISALLOW(62);

        int code;

        d(int i2) {
            this.code = i2;
        }
    }

    static {
        boolean z;
        try {
            Class.forName("e.a.f.a.d");
            z = true;
        } catch (Throwable unused) {
            z = false;
        }
        o = z;
        n0.c(p, "HAS_ALIPAY_LIB:" + z);
    }

    s(c cVar) {
        super(cVar.b);
        this.c = null;
        this.f2312e = true;
        this.f2313f = ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION;
        this.f2314g = true;
        this.f2315h = null;
        this.f2317j = null;
        this.f2318k = null;
        this.m = new HashSet();
        this.n = new HashSet();
        this.f2316i = cVar.f2319e;
        this.d = cVar.b;
        this.c = new WeakReference<>(cVar.a);
        this.f2312e = cVar.c;
        this.f2315h = new WeakReference<>(n.m(cVar.f2319e));
        this.f2314g = cVar.f2320f;
        if (cVar.f2321g <= 0) {
            this.f2313f = ItemTouchHelper.Callback.DEFAULT_SWIPE_ANIMATION_DURATION;
        } else {
            this.f2313f = cVar.f2321g;
        }
    }

    public static c f() {
        return new c();
    }

    private boolean g(String str) {
        ResolveInfo m;
        int i2 = this.f2313f;
        if (i2 != 250) {
            if (i2 != 1001) {
                return false;
            }
            l(str);
            return true;
        }
        Activity activity = this.c.get();
        if (activity == null || (m = m(str)) == null) {
            return false;
        }
        ActivityInfo activityInfo = m.activityInfo;
        n0.a(p, "resolve package:" + m.activityInfo.packageName + " app package:" + activity.getPackageName());
        if (activityInfo != null && !TextUtils.isEmpty(activityInfo.packageName) && activityInfo.packageName.equals(activity.getPackageName())) {
            return l(str);
        }
        if (this.f2315h.get() != null) {
            e eVar = this.f2315h.get();
            WebView webView = this.f2316i;
            eVar.l(webView, webView.getUrl(), h(str));
        }
        return true;
    }

    private Handler.Callback h(String str) {
        Handler.Callback callback = this.f2317j;
        if (callback != null) {
            return callback;
        }
        b bVar = new b(str);
        this.f2317j = bVar;
        return bVar;
    }

    private boolean i(String str) {
        if (!str.startsWith("tel:") && !str.startsWith("sms:") && !str.startsWith("mailto:") && !str.startsWith("geo:0,0?q=")) {
            return false;
        }
        try {
            Activity activity = this.c.get();
            if (activity == null) {
                return false;
            }
            Intent intent = new Intent("android.intent.action.VIEW");
            intent.setData(Uri.parse(str));
            activity.startActivity(intent);
            return true;
        } catch (ActivityNotFoundException e2) {
            if (!g.c) {
                return true;
            }
            e2.printStackTrace();
            return true;
        }
    }

    private void j(String str) {
        try {
            if (!TextUtils.isEmpty(str) && str.startsWith("intent://")) {
                if (l(str)) {
                }
            }
        } catch (Throwable th) {
            if (n0.d()) {
                th.printStackTrace();
            }
        }
    }

    private boolean k(WebView webView, String str) {
        try {
            Activity activity = this.c.get();
            if (activity == null) {
                return false;
            }
            if (this.l == null) {
                this.l = new e.a.f.a.d(activity);
            }
            boolean j2 = ((e.a.f.a.d) this.l).j(str, true, new a(webView));
            if (j2) {
                n0.c(p, "alipay-isIntercepted:" + j2 + "  url:" + str);
            }
            return j2;
        } catch (Throwable th) {
            if (g.c) {
                th.printStackTrace();
            }
            return false;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public boolean l(String str) {
        try {
            Activity activity = this.c.get();
            if (activity == null) {
                return true;
            }
            PackageManager packageManager = activity.getPackageManager();
            Intent parseUri = Intent.parseUri(str, 1);
            if (packageManager.resolveActivity(parseUri, 65536) == null) {
                return false;
            }
            activity.startActivity(parseUri);
            return true;
        } catch (Throwable th) {
            if (!n0.d()) {
                return false;
            }
            th.printStackTrace();
            return false;
        }
    }

    private ResolveInfo m(String str) {
        try {
            Activity activity = this.c.get();
            if (activity == null) {
                return null;
            }
            return activity.getPackageManager().resolveActivity(Intent.parseUri(str, 1), 65536);
        } catch (Throwable th) {
            if (n0.d()) {
                th.printStackTrace();
            }
            return null;
        }
    }

    /* JADX WARN: Code restructure failed: missing block: B:8:0x0033, code lost:
    
        if (r2 != null) goto L21;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private void n(android.webkit.WebView r11, int r12, java.lang.String r13, java.lang.String r14) {
        /*
            r10 = this;
            java.lang.Class<java.lang.String> r0 = java.lang.String.class
            java.util.Set<java.lang.String> r1 = r10.m
            r1.add(r14)
            android.webkit.WebViewClient r1 = r10.d
            if (r1 == 0) goto L5c
            boolean r2 = r10.f2312e
            if (r2 == 0) goto L5c
            java.lang.reflect.Method r2 = r10.f2318k
            r3 = 4
            r4 = 3
            r5 = 2
            r6 = 1
            r7 = 0
            r8 = 5
            if (r2 != 0) goto L35
            java.lang.Class[] r2 = new java.lang.Class[r8]
            java.lang.Class<net.fusionapp.core.webcore.e> r9 = net.fusionapp.core.webcore.e.class
            r2[r7] = r9
            java.lang.Class<android.webkit.WebView> r9 = android.webkit.WebView.class
            r2[r6] = r9
            java.lang.Class r9 = java.lang.Integer.TYPE
            r2[r5] = r9
            r2[r4] = r0
            r2[r3] = r0
            java.lang.String r0 = "onMainFrameError"
            java.lang.reflect.Method r2 = net.fusionapp.core.webcore.n.C(r1, r0, r2)
            r10.f2318k = r2
            if (r2 == 0) goto L5c
        L35:
            android.webkit.WebViewClient r0 = r10.d     // Catch: java.lang.Throwable -> L51
            java.lang.Object[] r1 = new java.lang.Object[r8]     // Catch: java.lang.Throwable -> L51
            java.lang.ref.WeakReference<net.fusionapp.core.webcore.e> r8 = r10.f2315h     // Catch: java.lang.Throwable -> L51
            java.lang.Object r8 = r8.get()     // Catch: java.lang.Throwable -> L51
            r1[r7] = r8     // Catch: java.lang.Throwable -> L51
            r1[r6] = r11     // Catch: java.lang.Throwable -> L51
            java.lang.Integer r11 = java.lang.Integer.valueOf(r12)     // Catch: java.lang.Throwable -> L51
            r1[r5] = r11     // Catch: java.lang.Throwable -> L51
            r1[r4] = r13     // Catch: java.lang.Throwable -> L51
            r1[r3] = r14     // Catch: java.lang.Throwable -> L51
            r2.invoke(r0, r1)     // Catch: java.lang.Throwable -> L51
            goto L5b
        L51:
            r11 = move-exception
            boolean r12 = net.fusionapp.core.webcore.n0.d()
            if (r12 == 0) goto L5b
            r11.printStackTrace()
        L5b:
            return
        L5c:
            java.lang.ref.WeakReference<net.fusionapp.core.webcore.e> r0 = r10.f2315h
            java.lang.Object r0 = r0.get()
            if (r0 == 0) goto L6f
            java.lang.ref.WeakReference<net.fusionapp.core.webcore.e> r0 = r10.f2315h
            java.lang.Object r0 = r0.get()
            net.fusionapp.core.webcore.e r0 = (net.fusionapp.core.webcore.e) r0
            r0.k(r11, r12, r13, r14)
        L6f:
            return
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.core.webcore.s.n(android.webkit.WebView, int, java.lang.String, java.lang.String):void");
    }

    private int o(String str) {
        try {
            if (this.c.get() == null) {
                return 0;
            }
            List<ResolveInfo> queryIntentActivities = this.c.get().getPackageManager().queryIntentActivities(Intent.parseUri(str, 1), 65536);
            if (queryIntentActivities == null) {
                return 0;
            }
            return queryIntentActivities.size();
        } catch (URISyntaxException e2) {
            if (n0.d()) {
                e2.printStackTrace();
            }
            return 0;
        }
    }

    private void p(String str) {
        try {
            if (this.c.get() == null) {
                return;
            }
            Intent intent = new Intent();
            intent.setAction("android.intent.action.VIEW");
            intent.setData(Uri.parse(str));
            this.c.get().startActivity(intent);
        } catch (Exception e2) {
            if (n0.d()) {
                e2.printStackTrace();
            }
        }
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onPageFinished(WebView webView, String str) {
        if (this.m.contains(str) || !this.n.contains(str)) {
            webView.setVisibility(0);
        } else if (this.f2315h.get() != null) {
            this.f2315h.get().o();
        }
        if (this.n.contains(str)) {
            this.n.remove(str);
        }
        if (!this.m.isEmpty()) {
            this.m.clear();
        }
        super.onPageFinished(webView, str);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
        if (!this.n.contains(str)) {
            this.n.add(str);
        }
        super.onPageStarted(webView, str, bitmap);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onReceivedError(WebView webView, WebResourceRequest webResourceRequest, WebResourceError webResourceError) {
        if (webResourceRequest.isForMainFrame() && webResourceRequest.getUrl().toString().equals(webView.getUrl())) {
            n(webView, webResourceError.getErrorCode(), webResourceError.getDescription().toString(), webResourceRequest.getUrl().toString());
        }
        n0.c(p, "onReceivedError:" + ((Object) webResourceError.getDescription()) + " code:" + webResourceError.getErrorCode());
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onReceivedHttpAuthRequest(WebView webView, HttpAuthHandler httpAuthHandler, String str, String str2) {
        super.onReceivedHttpAuthRequest(webView, httpAuthHandler, str, str2);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onReceivedHttpError(WebView webView, WebResourceRequest webResourceRequest, WebResourceResponse webResourceResponse) {
        super.onReceivedHttpError(webView, webResourceRequest, webResourceResponse);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public void onScaleChanged(WebView webView, float f2, float f3) {
        n0.c(p, "onScaleChanged:" + f2 + "   n:" + f3);
        if (f3 - f2 > 7.0f) {
            webView.setInitialScale((int) ((f2 / f3) * 100.0f));
        }
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public WebResourceResponse shouldInterceptRequest(WebView webView, String str) {
        return super.shouldInterceptRequest(webView, str);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public boolean shouldOverrideKeyEvent(WebView webView, KeyEvent keyEvent) {
        return super.shouldOverrideKeyEvent(webView, keyEvent);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    @RequiresApi(api = 21)
    public boolean shouldOverrideUrlLoading(WebView webView, WebResourceRequest webResourceRequest) {
        String uri = webResourceRequest.getUrl().toString();
        if (uri.startsWith("http://") || uri.startsWith("https://")) {
            return this.f2312e && o && k(webView, uri);
        }
        if (!this.f2312e) {
            return super.shouldOverrideUrlLoading(webView, webResourceRequest);
        }
        if (i(uri)) {
            return true;
        }
        if (uri.startsWith("intent://")) {
            j(uri);
            n0.c(p, "intent url ");
            return true;
        }
        if (uri.startsWith("weixin://wap/pay?")) {
            n0.c(p, "lookup wechat to pay ~~");
            p(uri);
            return true;
        }
        if (uri.startsWith("alipays://") && l(uri)) {
            n0.c(p, "alipays url lookup alipay ~~ ");
            return true;
        }
        if (o(uri) > 0 && g(uri)) {
            n0.c(p, "intercept url:" + uri);
            return true;
        }
        if (!this.f2314g) {
            return super.shouldOverrideUrlLoading(webView, webResourceRequest);
        }
        n0.c(p, "intercept UnkownUrl :" + webResourceRequest.getUrl());
        return true;
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public WebResourceResponse shouldInterceptRequest(WebView webView, WebResourceRequest webResourceRequest) {
        return super.shouldInterceptRequest(webView, webResourceRequest);
    }

    @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
    public boolean shouldOverrideUrlLoading(WebView webView, String str) {
        if (str.startsWith("http://") || str.startsWith("https://")) {
            return this.f2312e && o && k(webView, str);
        }
        if (!this.f2312e) {
            return false;
        }
        if (i(str)) {
            return true;
        }
        if (str.startsWith("intent://")) {
            j(str);
            return true;
        }
        if (str.startsWith("weixin://wap/pay?")) {
            p(str);
            return true;
        }
        if (str.startsWith("alipays://") && l(str)) {
            return true;
        }
        if (o(str) > 0 && g(str)) {
            n0.c(p, "intercept OtherAppScheme");
            return true;
        }
        if (this.f2314g) {
            n0.c(p, "intercept InterceptUnkownScheme : " + str);
            return true;
        }
        return super.shouldOverrideUrlLoading(webView, str);
    }
}
