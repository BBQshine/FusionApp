package net.fusionapp.core.ui.fragment;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.DownloadListener;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;

import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.FusionApp;
import net.fusionapp.core.R;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.config.WebControlBean;
import net.fusionapp.core.webcore.AgentWeb;
import net.fusionapp.core.webcore.FusionCoreWebView;
import net.fusionapp.core.webcore.IUrlLoader;
import net.fusionapp.core.webcore.WebIndicator;
import net.fusionapp.core.webcore.a0;
import net.fusionapp.core.webcore.a1;
import net.fusionapp.core.webcore.g1;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;

/**
 * AgentWeb page fragment, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.ui.fragment.m, m$b and m$c).
 *
 * <p>m$b stays named because the still-compiled helper
 * net.fusionapp.core.ui.fragment.a takes it, and m$c stays named because
 * fragment.b/c call its static d/e SSL handlers. All other anonymous
 * listeners (URL loading, permission interception, title updates) are
 * implemented directly.</p>
 *
 * <p>The SSL dialog converts SslError.getPrimaryError() with String.valueOf
 * before setMessage, which is the former PatchSslErrorMessage behavior.</p>
 */
public class m extends k implements IFusionPage {

    public static final String r = m.class.getSimpleName();
    private FusionApp e;
    protected AgentWeb f;
    private String g;
    private com.google.gson.e h = new com.google.gson.e();
    private l i;
    private ViewPager j;
    private WebInterface k;
    private WebViewMenuSupport.Interface l;
    private ViewConfig.WebViewBean m;
    private WebViewMenuSupport n;
    protected net.fusionapp.core.webcore.s0 o =
            (url, permissions, action) -> q(url, permissions, action);
    private String p = "";
    protected g1 q = new c();

    public m() {
    }

    public m(FusionApp fusionApp, String url, l pageConfig,
             ViewConfig.WebViewBean webViewConfig) {
        this.i = pageConfig;
        this.g = url;
        this.e = fusionApp;
        this.m = webViewConfig;
    }

    public static m m(FusionApp fusionApp, String url, l pageConfig,
                      ViewConfig.WebViewBean webViewConfig) {
        return new m(fusionApp, url, pageConfig, webViewConfig);
    }

    private String n() {
        if (!TextUtils.isEmpty(this.p)) {
            return this.p;
        }
        try (InputStream input = getContext().getAssets()
                .open("preloadjs/vconsole.js");
             BufferedReader reader = new BufferedReader(
                     new InputStreamReader(input))) {
            StringBuilder script = new StringBuilder();
            String line = reader.readLine();
            while (line != null) {
                script.append(line);
                line = reader.readLine();
            }
            return script.toString();
        } catch (IOException error) {
            error.printStackTrace();
            return "(function() {})";
        }
    }

    private boolean q(String url, String[] permissions, String action) {
        Log.i(r, "mUrl:" + url + "  permission:"
                + this.h.r(permissions) + " action:" + action);
        return false;
    }

    private boolean s(FusionCoreWebView webView, String url) {
        WebInterface callback = this.k;
        if (callback != null) {
            return callback.onUrlLoad(webView, url);
        }
        if (url.equals("about:empty")) {
            webView.stopLoading();
            webView.goBack();
            return true;
        }
        return false;
    }

    private void u(String title) {
        ((FusionActivity) getActivity()).setTitle(title);
    }

    @Override
    public net.fusionapp.core.webcore.s.d getOpenOtherPageWays(int way) {
        if (way == 0) {
            return net.fusionapp.core.webcore.s.d.e;
        }
        if (way == 1) {
            return net.fusionapp.core.webcore.s.d.d;
        }
        return net.fusionapp.core.webcore.s.d.f;
    }

    @Override
    public a0 getSettings() {
        b settings = new b();
        settings.j(this.m.getUserAgent());
        return settings;
    }

    @Override
    public String getUrl() {
        String url = this.g;
        if (TextUtils.isEmpty(url)) {
            url = "http://www.fusionapp.net/";
        }
        return url;
    }

    @Override
    public IUrlLoader getUrlLoader() {
        return this.f.getUrlLoader();
    }

    @Override
    public ViewPager getViewPager() {
        return this.j;
    }

    @Override
    public WebIndicator getWebIndicator() {
        return this.f.getWebIndicator();
    }

    @Override
    public WebView getWebView() {
        return this.f.getWebCreator().getWebView();
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setRetainInstance(true);
    }

    @Override
    @Nullable
    public View onCreateView(LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_agentweb, container, false);
    }

    @Override
    public void onDestroyView() {
        AgentWeb agentWeb = this.f;
        if (agentWeb != null) {
            agentWeb.getWebLifeCycle().onDestroy();
        }
        super.onDestroyView();
    }

    @Override
    public boolean onFragmentKeyDown(int keyCode, KeyEvent event) {
        AgentWeb agentWeb = this.f;
        if (agentWeb == null) {
            return false;
        }
        return agentWeb.handleKeyEvent(keyCode, event);
    }

    @Override
    public void onPause() {
        AgentWeb agentWeb = this.f;
        if (agentWeb != null) {
            agentWeb.getWebLifeCycle().onPause();
        }
        super.onPause();
    }

    @Override
    public void onResume() {
        AgentWeb agentWeb = this.f;
        if (agentWeb != null) {
            agentWeb.getWebLifeCycle().onResume();
        }
        super.onResume();
    }

    @SuppressLint({"ClickableViewAccessibility"})
    @Override
    public void onViewCreated(View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (!isAdded()) {
            return;
        }
        if (getUrl().equals("about:none")) {
            return;
        }
        final FusionCoreWebView web = new FusionCoreWebView(getActivity());
        web.i((net.fusionapp.core.h) this.e.getLuaSupport());
        web.setOnUrlLoadListener(url -> s(web, url));
        l pageConfig = this.i;
        if (pageConfig == null) {
            return;
        }
        if (pageConfig.b() != null && !pageConfig.b().isEmpty()) {
            for (WebControlBean control : pageConfig.b()) {
                String removes = net.fusionapp.core.util.j.a(control.getRemoves());
                if (removes != null) {
                    web.f(control.getHost(), removes);
                }
                String script = control.getScript();
                if (TextUtils.isEmpty(script) || script.trim().equals("")) {
                    continue;
                }
                web.f(control.getHost(), "\n" + script);
            }
        }
        web.setDarkMode(pageConfig.c());
        AgentWeb.c builder = AgentWeb.with(this)
                .S((ViewGroup) ((LinearLayout) view), -1,
                        new LinearLayout.LayoutParams(-1, -1))
                .a(pageConfig.a(), 3);
        builder.i(web);
        builder.d(getSettings());
        builder.j(this.q);
        builder.h(new net.fusionapp.core.webcore.i1.a() {
            @Override
            public void onReceivedTitle(WebView webView, String title) {
                super.onReceivedTitle(webView, title);
                m.this.u(title);
                if (m.this.k != null) {
                    m.this.k.onReceivedTitle(webView, title);
                }
            }
        });
        builder.g(this.o);
        builder.c(new net.fusionapp.core.webcore.i1.b(getActivity()));
        builder.e(R.layout.web_error_page, -1);
        builder.f(getOpenOtherPageWays(this.m.getOpenOtherPageWays()));
        builder.b();
        AgentWeb.f loader = builder.a();
        loader.b();
        this.f = loader.a(getUrl());
        this.f.getWebCreator().getWebView()
                .setOverScrollMode(View.OVER_SCROLL_NEVER);
        if (this.m.isPcMode()) {
            web.setScrollBarStyle(0x2000000);
            web.setScrollbarFadingEnabled(false);
            web.g("if(document&&!document.getElementById('var_inject')){"
                    + "var meta=document.createElement('meta');meta.id='var_inject';"
                    + "meta.setAttribute('name','viewport');"
                    + "meta.setAttribute('content','minimum-scale=0.1, initial-scale=0.1, "
                    + "maximum-scale=10, user-scalable=yes');"
                    + "var o=document.getElementsByTagName('head');"
                    + "if(o.length>0&&o[0].appendChild(meta)){document.body.style.zoom=1}}");
        }
        this.n = new WebViewMenuSupport(this, web);
        web.setOnTouchListener(this.n.w());
        web.setOnLongClickListener(this.n.v());
        if (this.l != null) {
            this.n.B(this.l);
        }
        if (this.e.isDevMode()) {
            web.g(net.fusionapp.core.util.j.b("vconsolejs", n()));
        }
        WebView.setWebContentsDebuggingEnabled(true);
    }

    public boolean r(String url, String[] permissions, String action) {
        return q(url, permissions, action);
    }

    @Override
    public void setMenuInterface(WebViewMenuSupport.Interface menuInterface) {
        WebViewMenuSupport support = this.n;
        if (support == null) {
            this.l = menuInterface;
        } else {
            support.B(menuInterface);
        }
    }

    @Override
    public void setViewPager(ViewPager viewPager) {
        this.j = viewPager;
    }

    @Override
    public void setWebInterface(WebInterface webInterface) {
        this.k = webInterface;
    }

    public boolean t(FusionCoreWebView webView, String url) {
        return s(webView, url);
    }

    @Override
    public void toCleanWebCache() {
        AgentWeb agentWeb = this.f;
        if (agentWeb != null) {
            agentWeb.clearWebCache();
        }
    }

    /**
     * Download settings helper. Named b to preserve the net.fusionapp.core.ui.fragment.m$b
     * binary name used by the package's DownloadListener helper.
     */
    class b extends net.fusionapp.core.webcore.d {
        private void l(WebView webView, String url, String userAgent,
                       String contentDisposition, String mimeType, long contentLength) {
            CoordinatorLayout coordinator = m.this.requireActivity()
                    .findViewById(R.id.coordinator_content);
            String fileName = URLUtil.guessFileName(url, null, null);
            final FusionApp fusionApp = m.this.e;
            Snackbar snackbar = Snackbar.make(coordinator,
                    m.this.requireActivity().getString(
                            R.string.web_download_confirm_message, fileName), -2);
            snackbar.setAnimationMode(1);
            snackbar.setAction(R.string.agentweb_download, view ->
                    new net.fusionapp.core.webcore.q(m.this.getActivity(), webView,
                            m.this.f.getPermissionInterceptor()) {
                        @Override
                        protected com.download.library.n e(String path) {
                            com.download.library.n downloader =
                                    com.download.library.c.d().g(
                                            m.this.getActivity().getApplicationContext());
                            downloader.k(path);
                            downloader.e();
                            downloader.h(true);
                            downloader.b();
                            downloader.j(5);
                            downloader.f(100000L);
                            return downloader;
                        }

                        @Override
                        protected void m(com.download.library.n downloader) {
                            downloader.c(new com.download.library.e() {
                                @Override
                                public void a(String name, long total, long current,
                                              long speed) {
                                    super.a(name, total, current, speed);
                                }

                                @Override
                                public boolean b(Throwable throwable, Uri uri,
                                                 String path,
                                                 com.download.library.l callback) {
                                    Toast.makeText(m.this.requireActivity(),
                                            R.string.web_download_success,
                                            Toast.LENGTH_SHORT).show();
                                    return super.b(throwable, uri, path, callback);
                                }

                                @Override
                                public void c(String url, String path, String name,
                                              String status, long length,
                                              com.download.library.l callback) {
                                    super.c(url, path, name, status, length, callback);
                                    Toast.makeText(m.this.requireActivity(),
                                            R.string.web_download_started,
                                            Toast.LENGTH_SHORT).show();
                                }
                            });
                        }
                    }.onDownloadStart(url, userAgent, contentDisposition,
                            mimeType, contentLength));
            net.fusionapp.core.webcore.n.N(fusionApp, snackbar);
            snackbar.show();
        }

        @Override
        public a1 c(WebView webView, DownloadListener downloadListener) {
            super.c(webView, (url, userAgent, contentDisposition, mimeType,
                             contentLength) -> l(webView, url, userAgent,
                    contentDisposition, mimeType, contentLength));
            return this;
        }

        @Override
        protected void f(AgentWeb agentWeb) {
        }

        @Override
        public void k(WebView webView) {
            super.k(webView);
            i().setLoadWithOverviewMode(m.this.m.isPcMode());
            i().setUseWideViewPort(m.this.m.isPcMode());
            i().setBuiltInZoomControls(true);
            i().setDisplayZoomControls(false);
            i().setJavaScriptEnabled(m.this.m.isJavaScriptEnabled());
        }

        public void m(WebView webView, String url, String userAgent,
                      String contentDisposition, String mimeType, long contentLength) {
            l(webView, url, userAgent, contentDisposition, mimeType, contentLength);
        }
    }

    /**
     * WebView client. Named c to preserve the net.fusionapp.core.ui.fragment.m$c
     * binary name; fragment.b/c call its static SSL handlers.
     */
    class c extends g1 {
        private HashMap<String, Long> c = new HashMap<>();

        static void d(SslErrorHandler handler, DialogInterface dialog, int which) {
            handler.proceed();
        }

        static void e(SslErrorHandler handler, DialogInterface dialog, int which) {
            handler.cancel();
        }

        @Override
        public void onLoadResource(WebView webView, String url) {
            super.onLoadResource(webView, url);
            if (m.this.k != null) {
                m.this.k.onLoadResource(webView, url);
            }
        }

        @Override
        public void onPageFinished(WebView webView, String url) {
            super.onPageFinished(webView, url);
            if (m.this.k != null) {
                m.this.k.onPageFinished(webView, url);
            }
            ViewPager pager = m.this.getViewPager();
            if (pager != null && pager.getAdapter() != null
                    && ((net.fusionapp.core.ui.adapter.c) pager.getAdapter())
                    .b().indexOf(m.this) != pager.getCurrentItem()) {
                return;
            }
            net.fusionapp.core.ui.m colorChanger =
                    m.this.e.getUiManager().getUiColorChanger();
            if (colorChanger != null) {
                Integer color = net.fusionapp.core.ui.m.h(webView);
                if (color != null) {
                    colorChanger.e(color);
                }
            }
        }

        @Override
        public void onPageStarted(WebView webView, String url, Bitmap favicon) {
            super.onPageStarted(webView, url, favicon);
            if (m.this.k != null) {
                m.this.k.onPageStarted(webView, url, favicon);
            }
            Log.i(r, "mUrl:" + url + " onPageStarted  target:"
                    + m.this.getUrl());
            this.c.put(url, System.currentTimeMillis());
            url.equals(m.this.getUrl());
        }

        @Override
        public void onReceivedError(WebView webView, int errorCode,
                                    String description, String failingUrl) {
            super.onReceivedError(webView, errorCode, description, failingUrl);
        }

        @Override
        public void onReceivedError(WebView webView,
                                    WebResourceRequest request,
                                    WebResourceError error) {
            super.onReceivedError(webView, request, error);
        }

        @Override
        public void onReceivedHttpError(WebView webView,
                                        WebResourceRequest request,
                                        WebResourceResponse response) {
            super.onReceivedHttpError(webView, request, response);
        }

        @Override
        public void onReceivedSslError(WebView webView,
                                       final SslErrorHandler handler,
                                       SslError error) {
            super.onReceivedSslError(webView, handler, error);
            if (m.this.k != null
                    && m.this.k.onReceivedSslError(webView, handler, error)) {
                return;
            }
            new MaterialAlertDialogBuilder(m.this.requireActivity())
                    .setTitle("SSL Error")
                    .setMessage(String.valueOf(error.getPrimaryError()))
                    .setPositiveButton("ignore",
                            (dialog, which) -> handler.proceed())
                    .setNegativeButton("stop",
                            (dialog, which) -> handler.cancel())
                    .show();
        }

        @Override
        public boolean onRenderProcessGone(WebView webView,
                                           RenderProcessGoneDetail detail) {
            if (Build.VERSION.SDK_INT >= 26 && !detail.didCrash()) {
                Log.e("MY_APP_TAG",
                        "System killed the WebView rendering process to reclaim memory. "
                                + "Recreating...");
                if (webView != null) {
                    m.this.f.getWebLifeCycle().onDestroy();
                }
                return true;
            }
            Log.e("MY_APP_TAG", "The WebView rendering process crashed!");
            return false;
        }

        @Nullable
        @Override
        public WebResourceResponse shouldInterceptRequest(
                WebView webView, WebResourceRequest request) {
            WebResourceResponse response = m.this.k != null
                    ? m.this.k.shouldInterceptRequest(webView, request)
                    : null;
            if (response == null) {
                response = super.shouldInterceptRequest(webView, request);
            }
            return response;
        }

        @RequiresApi(api = 21)
        @Override
        public boolean shouldOverrideUrlLoading(WebView webView,
                                                WebResourceRequest request) {
            return super.shouldOverrideUrlLoading(webView, request);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView webView, String url) {
            if (url.startsWith("intent://") && url.contains("com.youku.phone")) {
                return true;
            }
            return super.shouldOverrideUrlLoading(webView, url);
        }
    }
}
