package net.fusionapp.core.webcore;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.text.TextUtils;
import android.util.AttributeSet;
import android.util.Log;
import android.util.Pair;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityManager;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.WebBackForwardList;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;
import androidx.annotation.Keep;
import androidx.webkit.WebSettingsCompat;
import androidx.webkit.WebViewFeature;
import java.lang.reflect.Method;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/* loaded from: classes2.dex */
public class FusionCoreWebView extends x {

    /* renamed from: j, reason: collision with root package name */
    private static final String f2217j = FusionCoreWebView.class.getSimpleName();
    private Map<String, List<String>> d;

    /* renamed from: e, reason: collision with root package name */
    private Map<String, String> f2218e;

    /* renamed from: f, reason: collision with root package name */
    private final d f2219f;

    /* renamed from: g, reason: collision with root package name */
    private final boolean f2220g;

    /* renamed from: h, reason: collision with root package name */
    private Boolean f2221h;

    /* renamed from: i, reason: collision with root package name */
    private r0 f2222i;

    @Keep
    private static class LuaJavaScriptInterface {
        private final net.fusionapp.core.h mLuaSupport;

        public LuaJavaScriptInterface(net.fusionapp.core.h hVar) {
            this.mLuaSupport = hVar;
        }

        @JavascriptInterface
        public Object callLuaFunction(String str) {
            return this.mLuaSupport.runFunction(str, new Object[0]);
        }

        @JavascriptInterface
        public Object callLuaFunction(String str, String str2) {
            return this.mLuaSupport.runFunction(str, str2);
        }
    }

    public static class b extends o0 {
        private final FusionCoreWebView c;

        @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
        public boolean onJsPrompt(WebView webView, String str, String str2, String str3, JsPromptResult jsPromptResult) {
            Log.i(FusionCoreWebView.f2217j, "onJsPrompt:" + str + "  message:" + str2 + "  d:" + str3 + "  ");
            return super.onJsPrompt(webView, str, str2, str3, jsPromptResult);
        }

        @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
        public void onProgressChanged(WebView webView, int i2) {
            if (this.c.f2218e != null) {
                this.c.l();
            }
            this.c.k(webView.getUrl());
            super.onProgressChanged(webView, i2);
        }

        @Override // net.fusionapp.core.webcore.x0, android.webkit.WebChromeClient
        public void onReceivedTitle(WebView webView, String str) {
            this.c.f2219f.c();
            super.onReceivedTitle(webView, str);
        }

        private b(FusionCoreWebView fusionCoreWebView) {
            this.c = fusionCoreWebView;
        }
    }

    public static class c extends p0 {
        private final FusionCoreWebView c;

        @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
        public void onPageFinished(WebView webView, String str) {
            super.onPageFinished(webView, str);
            this.c.f2219f.a(webView);
            if (n0.d()) {
                Log.d(FusionCoreWebView.f2217j, "onPageFinished.url = " + webView.getUrl());
            }
        }

        @Override // net.fusionapp.core.webcore.h1, android.webkit.WebViewClient
        public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
            super.onPageStarted(webView, str, bitmap);
            if (this.c.f2218e != null) {
                this.c.l();
            }
            this.c.k(str);
            this.c.f2219f.b();
        }

        private c(FusionCoreWebView fusionCoreWebView) {
            this.c = fusionCoreWebView;
        }
    }

    private static class d {
        private WebChromeClient a;
        private boolean b;

        private d() {
        }

        public void a(WebView webView) {
            if (this.b || this.a == null) {
                return;
            }
            WebBackForwardList webBackForwardList = null;
            try {
                webBackForwardList = webView.copyBackForwardList();
            } catch (NullPointerException e2) {
                if (n0.d()) {
                    e2.printStackTrace();
                }
            }
            if (webBackForwardList == null || webBackForwardList.getSize() <= 0 || webBackForwardList.getCurrentIndex() < 0 || webBackForwardList.getItemAtIndex(webBackForwardList.getCurrentIndex()) == null) {
                return;
            }
            this.a.onReceivedTitle(webView, webBackForwardList.getItemAtIndex(webBackForwardList.getCurrentIndex()).getTitle());
        }

        public void b() {
            this.b = false;
        }

        public void c() {
            this.b = true;
        }

        public void d(WebChromeClient webChromeClient) {
            this.a = webChromeClient;
        }
    }

    public FusionCoreWebView(Context context) {
        this(context, null);
    }

    private void h() {
        if (getParent() instanceof ViewGroup) {
            ((ViewGroup) getParent()).removeAllViewsInLayout();
        }
    }

    private void j(String str) {
        Log.d("fa2", "domain:" + str);
        if (str == null || str.isEmpty()) {
            return;
        }
        for (String str2 : this.d.keySet()) {
            boolean z = false;
            try {
                z = Pattern.matches(str2, str);
            } catch (Exception e2) {
                Toast.makeText(getContext(), e2.toString(), 0).show();
            }
            if (z || str.contains(str2)) {
                for (String str3 : this.d.get(str2)) {
                    if (!TextUtils.isEmpty(str3.trim())) {
                        evaluateJavascript(str3, null);
                    }
                }
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void l() {
        Iterator<Map.Entry<String, String>> it2 = this.f2218e.entrySet().iterator();
        while (it2.hasNext()) {
            evaluateJavascript(it2.next().getValue(), null);
        }
    }

    public static Pair<Boolean, String> m(Throwable th) {
        String th2 = th.getCause() == null ? th.toString() : th.getCause().toString();
        String stackTraceString = Log.getStackTraceString(th);
        if (!stackTraceString.contains("android.content.pm.PackageManager$NameNotFoundException") && !stackTraceString.contains("java.lang.RuntimeException: Cannot load WebView") && !stackTraceString.contains("android.webkit.WebViewFactory$MissingWebViewPackageException: Failed to load WebView provider: No WebView installed")) {
            return new Pair<>(Boolean.FALSE, th2);
        }
        n0.e(f2217j, "isWebViewPackageException", th);
        return new Pair<>(Boolean.TRUE, "WebView load failed, " + th2);
    }

    private void n() {
        Boolean bool = this.f2221h;
        if (bool != null) {
            setAccessibilityEnabled(bool.booleanValue());
        }
    }

    private void setAccessibilityEnabled(boolean z) {
        AccessibilityManager accessibilityManager = (AccessibilityManager) getContext().getSystemService("accessibility");
        try {
            Method declaredMethod = accessibilityManager.getClass().getDeclaredMethod("setAccessibilityState", Boolean.TYPE);
            declaredMethod.setAccessible(true);
            declaredMethod.invoke(accessibilityManager, Boolean.valueOf(z));
            declaredMethod.setAccessible(false);
        } catch (Throwable th) {
            if (n0.d()) {
                n0.b(f2217j, "setAccessibilityEnabled", th);
            }
        }
    }

    @Override // android.webkit.WebView
    @SuppressLint({"JavascriptInterface"})
    public final void addJavascriptInterface(Object obj, String str) {
        super.addJavascriptInterface(obj, str);
        Log.i(f2217j, "注入");
    }

    @Override // android.webkit.WebView
    public void clearHistory() {
        if (this.f2220g) {
            super.clearHistory();
        }
    }

    @Override // android.webkit.WebView
    public void destroy() {
        setVisibility(8);
        Map<String, String> map = this.f2218e;
        if (map != null) {
            map.clear();
        }
        removeAllViewsInLayout();
        h();
        if (this.f2220g) {
            n();
            n0.c(f2217j, "destroy web");
            super.destroy();
        }
    }

    public void f(String str, String str2) {
        if (this.d == null) {
            this.d = new HashMap();
        }
        if (!this.d.containsKey(str)) {
            ArrayList arrayList = new ArrayList();
            arrayList.add(str2);
            this.d.put(str, arrayList);
        } else {
            List<String> list = this.d.get(str);
            if (list != null) {
                list.add(str2);
            }
        }
    }

    public void g(String str) {
        if (this.f2218e == null) {
            this.f2218e = new HashMap();
        }
        this.f2218e.put(String.valueOf(str.hashCode()), str);
        l();
    }

    public void i(net.fusionapp.core.h hVar) {
        addJavascriptInterface(new LuaJavaScriptInterface(hVar), "androlua");
    }

    public void k(String str) {
        if (this.d != null) {
            j(str);
            String str2 = null;
            try {
                str2 = new URL(str).getHost();
            } catch (MalformedURLException e2) {
                e2.printStackTrace();
            }
            j(str2);
        }
    }

    @Override // android.webkit.WebView
    public void loadUrl(String str, Map<String, String> map) {
        r0 r0Var = this.f2222i;
        if (r0Var == null || !r0Var.a(str)) {
            super.loadUrl(str, map);
        } else {
            stopLoading();
        }
    }

    public void setDarkMode(boolean z) {
        if (WebViewFeature.isFeatureSupported(WebViewFeature.FORCE_DARK)) {
            WebSettingsCompat.setForceDark(getSettings(), z ? 2 : 0);
        }
    }

    public void setOnUrlLoadListener(r0 r0Var) {
        this.f2222i = r0Var;
    }

    @Override // android.webkit.WebView, android.view.View
    public void setOverScrollMode(int i2) {
        try {
            super.setOverScrollMode(i2);
        } catch (Throwable th) {
            Pair<Boolean, String> m = m(th);
            if (!((Boolean) m.first).booleanValue()) {
                throw th;
            }
            Toast.makeText(getContext(), (CharSequence) m.second, 0).show();
            destroy();
        }
    }

    @Override // android.webkit.WebView
    public final void setWebChromeClient(WebChromeClient webChromeClient) {
        b bVar = new b();
        bVar.a(webChromeClient);
        this.f2219f.d(webChromeClient);
        super.setWebChromeClient(bVar);
    }

    @Override // android.webkit.WebView
    public final void setWebViewClient(WebViewClient webViewClient) {
        c cVar = new c();
        cVar.a(webViewClient);
        super.setWebViewClient(cVar);
    }

    public FusionCoreWebView(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
        this.f2220g = true;
        this.f2219f = new d();
    }

    @Override // android.webkit.WebView
    public void loadUrl(String str) {
        r0 r0Var = this.f2222i;
        if (r0Var != null && r0Var.a(str)) {
            stopLoading();
        } else {
            super.loadUrl(str);
        }
    }
}
