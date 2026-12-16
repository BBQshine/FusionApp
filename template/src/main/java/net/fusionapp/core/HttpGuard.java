package net.fusionapp.core;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;

import java.io.ByteArrayInputStream;
import java.lang.ref.WeakReference;
import java.net.NetworkInterface;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Internal network guard used by the patched Http task and WebView entry points.
 *
 * When a capture tool / TLS MITM is detected, the process enters a sticky blocked state:
 * no further Lua Http requests are opened and all known WebView instances stop loading and
 * reject further network requests. Nothing is redirected to a third-party URL, and the
 * original request headers/body are never sent by this guard.
 */
public final class HttpGuard {

    private static final String TAG = "HttpGuard";
    private static final String DEFAULT_PROBE_URL = "https://www.baidu.com";
    private static final int PROBE_TIMEOUT_MS = 3000;
    private static final long VPN_CACHE_MS = 5000L;
    private static final long MITM_CACHE_MS = 10000L;

    private static final Object LOCK = new Object();
    private static final Object WEBVIEWS_LOCK = new Object();
    private static final List<WeakReference<WebView>> WEBVIEWS =
            new ArrayList<WeakReference<WebView>>();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());
    private static volatile String probeUrl = DEFAULT_PROBE_URL;
    private static X509TrustManager systemTrustManager;
    private static SSLSocketFactory probeSocketFactory;
    private static boolean vpnCached;
    private static boolean vpnValue;
    private static long vpnExpiresAt;
    private static boolean mitmCached;
    private static boolean mitmValue;
    private static long mitmExpiresAt;
    private static volatile boolean blocked;

    private static final String[] CA_KEYWORDS = {
            "charles", "fiddler", "burp", "proxyman", "mitmproxy",
            "packet capture", "capture", "debug", "reqable", "proxypin",
            "httpcanary"
    };
    private static final String[] VPN_KEYWORDS = {"httpcanary", "canary"};
    private static final String[] TRUST_FAILURE_MESSAGES = {
            "Trust anchor for certification path not found",
            "Unable to find valid certification path to requested target",
            "PKIX path building failed"
    };

    private HttpGuard() {
    }

    /**
     * Returns the URL only while the network is allowed. Once capture is detected this
     * returns null, causing HttpTask to fail before it creates a connection.
     */
    public static String rewrite(String url) {
        if (url == null) {
            return null;
        }
        return isBlockedOrDetect() ? null : url;
    }

    /**
     * Used by the patched HttpTask catch block. After capture is detected, hide all
     * network/certificate exceptions from the Lua callback (content becomes nil).
     */
    public static String errorMessage(Throwable error) {
        if (blocked) {
            return null;
        }
        return error == null ? null : error.getMessage();
    }

    public static boolean isBlocked() {
        return blocked;
    }

    /**
     * Called by every guarded WebView request before the request is handed to Chromium.
     * Returns a local 503 response when capture has been detected, otherwise null so the
     * normal WebView request can proceed.
     */
    public static WebResourceResponse blockedResponse() {
        if (!isBlockedOrDetect()) {
            return null;
        }
        return new WebResourceResponse(
                "text/plain", "utf-8", 503, "Blocked", null,
                new ByteArrayInputStream(new byte[0]));
    }

    /**
     * Registered from the template WebView constructors. Existing WebViews are stopped when
     * capture is detected; a WebView constructed after that point is blocked immediately.
     */
    public static void registerWebView(WebView webView) {
        if (webView == null) {
            return;
        }
        boolean blockNow;
        synchronized (WEBVIEWS_LOCK) {
            if (blocked) {
                blockNow = true;
            } else {
                removeDeadWebViews();
                for (WeakReference<WebView> reference : WEBVIEWS) {
                    if (reference.get() == webView) {
                        return;
                    }
                }
                WEBVIEWS.add(new WeakReference<WebView>(webView));
                blockNow = false;
            }
        }
        if (blockNow) {
            postBlockWebView(webView);
        }
    }

    private static boolean isBlockedOrDetect() {
        if (blocked) {
            return true;
        }
        if (isCaptured()) {
            markBlocked();
            return true;
        }
        return blocked;
    }

    private static void markBlocked() {
        synchronized (LOCK) {
            if (blocked) {
                return;
            }
            blocked = true;
        }
        Log.i(TAG, "capture detected, blocking guarded network");
        blockAllWebViews();
    }

    private static void removeDeadWebViews() {
        Iterator<WeakReference<WebView>> iterator = WEBVIEWS.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().get() == null) {
                iterator.remove();
            }
        }
    }

    private static void blockAllWebViews() {
        final List<WebView> views = new ArrayList<WebView>();
        synchronized (WEBVIEWS_LOCK) {
            Iterator<WeakReference<WebView>> iterator = WEBVIEWS.iterator();
            while (iterator.hasNext()) {
                WebView view = iterator.next().get();
                if (view != null) {
                    views.add(view);
                }
                iterator.remove();
            }
        }
        if (views.isEmpty()) {
            return;
        }
        MAIN_HANDLER.post(new Runnable() {
            @Override
            public void run() {
                for (WebView view : views) {
                    blockWebView(view);
                }
            }
        });
    }

    private static void postBlockWebView(final WebView webView) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            blockWebView(webView);
        } else {
            MAIN_HANDLER.post(new Runnable() {
                @Override
                public void run() {
                    blockWebView(webView);
                }
            });
        }
    }

    // Package-private: referenced from the anonymous Runnables below. Java 11 nestmate
    // access is not preserved by the template's D8 --no-desugaring path.
    static void blockWebView(WebView webView) {
        try {
            webView.stopLoading();
            WebSettings settings = webView.getSettings();
            if (settings != null) {
                settings.setBlockNetworkLoads(true);
            }
        } catch (Throwable ignored) {
            // WebView may already be destroyed.
        }
    }

    private static boolean isCaptured() {
        synchronized (LOCK) {
            long now = SystemClock.elapsedRealtime();
            if (!vpnCached || now >= vpnExpiresAt) {
                vpnValue = detectVpn();
                vpnExpiresAt = now + VPN_CACHE_MS;
                vpnCached = true;
            }
            if (vpnValue) {
                return true;
            }
            if (!mitmCached || now >= mitmExpiresAt) {
                mitmValue = detectMitm();
                mitmExpiresAt = now + MITM_CACHE_MS;
                mitmCached = true;
            }
            return mitmValue;
        }
    }

    private static boolean detectVpn() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            if (interfaces == null) {
                return false;
            }
            while (interfaces.hasMoreElements()) {
                NetworkInterface ni = interfaces.nextElement();
                String name = ni.getName();
                String display = ni.getDisplayName();
                name = name == null ? "" : name.toLowerCase(Locale.ROOT);
                display = display == null ? "" : display.toLowerCase(Locale.ROOT);
                for (String keyword : VPN_KEYWORDS) {
                    if (name.contains(keyword) || display.contains(keyword)) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean detectMitm() {
        HttpsURLConnection conn = null;
        try {
            String urlString = probeUrl;
            if (urlString == null || urlString.isEmpty()) {
                urlString = DEFAULT_PROBE_URL;
            }
            URL url = new URL(urlString);
            conn = (HttpsURLConnection) url.openConnection();
            conn.setConnectTimeout(PROBE_TIMEOUT_MS);
            conn.setReadTimeout(PROBE_TIMEOUT_MS);
            conn.setSSLSocketFactory(getProbeSocketFactory());
            conn.connect();
            Certificate[] certs = conn.getServerCertificates();
            return isMitmChain(certs);
        } catch (Throwable t) {
            return hasTrustFailureMessage(t);
        } finally {
            if (conn != null) {
                try {
                    conn.disconnect();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private static boolean isMitmChain(Certificate[] certs) {
        if (certs == null || certs.length == 0) {
            return false;
        }
        try {
            X509Certificate leaf = (X509Certificate) certs[0];
            if (leaf.getSubjectX500Principal().equals(leaf.getIssuerX500Principal())) {
                return true;
            }
            if (certs.length < 2) {
                return true;
            }
            String issuer = leaf.getIssuerX500Principal().getName().toLowerCase(Locale.ROOT);
            for (String keyword : CA_KEYWORDS) {
                if (issuer.contains(keyword)) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static boolean hasTrustFailureMessage(Throwable error) {
        Throwable current = error;
        for (int i = 0; current != null && i < 20; i++) {
            String message = current.getMessage();
            if (message != null) {
                for (String keyword : TRUST_FAILURE_MESSAGES) {
                    if (message.contains(keyword)) {
                        return true;
                    }
                }
            }
            current = current.getCause();
        }
        return false;
    }

    private static X509TrustManager getSystemTrustManager() throws Exception {
        X509TrustManager manager = systemTrustManager;
        if (manager != null) {
            return manager;
        }
        TrustManagerFactory factory = TrustManagerFactory.getInstance(
                TrustManagerFactory.getDefaultAlgorithm());
        factory.init((KeyStore) null);
        for (TrustManager candidate : factory.getTrustManagers()) {
            if (candidate instanceof X509TrustManager) {
                systemTrustManager = (X509TrustManager) candidate;
                break;
            }
        }
        if (systemTrustManager == null) {
            throw new IllegalStateException("No X509TrustManager");
        }
        return systemTrustManager;
    }

    private static SSLSocketFactory getProbeSocketFactory() throws Exception {
        SSLSocketFactory factory = probeSocketFactory;
        if (factory != null) {
            return factory;
        }
        SSLContext context = SSLContext.getInstance("TLS");
        context.init(null, new TrustManager[]{getSystemTrustManager()}, null);
        probeSocketFactory = context.getSocketFactory();
        return probeSocketFactory;
    }
}
