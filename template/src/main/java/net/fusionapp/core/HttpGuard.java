package net.fusionapp.core;

import android.os.SystemClock;

import java.net.NetworkInterface;
import java.net.URL;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.util.Enumeration;
import java.util.Locale;

import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/**
 * Internal guard used by the patched com.androlua.Http$HttpTask.
 *
 * When a capture tool / TLS MITM is detected, every Http.get/post/put/delete/download
 * request is redirected to Baidu before the connection is created, so the URL written in
 * the Lua source is not exposed to the capture tool.
 */
public final class HttpGuard {

    private static final String BAIDU_URL = "https://www.baidu.com/";
    private static final String DEFAULT_PROBE_URL = "https://www.baidu.com";
    private static final int PROBE_TIMEOUT_MS = 3000;
    private static final long VPN_CACHE_MS = 5000L;
    private static final long MITM_CACHE_MS = 10000L;

    private static final Object LOCK = new Object();
    private static final ThreadLocal<Boolean> CAPTURED_FOR_REQUEST =
            new ThreadLocal<Boolean>();
    private static volatile String probeUrl = DEFAULT_PROBE_URL;
    private static volatile String redirectUrl = BAIDU_URL;
    private static X509TrustManager systemTrustManager;
    private static SSLSocketFactory probeSocketFactory;
    private static boolean vpnCached;
    private static boolean vpnValue;
    private static long vpnExpiresAt;
    private static boolean mitmCached;
    private static boolean mitmValue;
    private static long mitmExpiresAt;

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
     * Returns Baidu when capture is detected, otherwise the original URL.
     * Called from Http$HttpTask.doInBackground before any URL is opened.
     */
    public static String rewrite(String url) {
        if (url == null) {
            CAPTURED_FOR_REQUEST.remove();
            return null;
        }
        try {
            boolean captured = isCaptured();
            CAPTURED_FOR_REQUEST.set(captured);
            return captured ? redirectUrl : url;
        } catch (Throwable ignored) {
            CAPTURED_FOR_REQUEST.set(Boolean.FALSE);
            return url;
        }
    }

    /**
     * Used by the patched HttpTask catch block. When this request was redirected to Baidu,
     * hide the raw certificate/network exception from the Lua callback (content becomes nil).
     */
    public static String errorMessage(Throwable error) {
        boolean captured = Boolean.TRUE.equals(CAPTURED_FOR_REQUEST.get());
        CAPTURED_FOR_REQUEST.remove();
        if (captured) {
            return null;
        }
        return error == null ? null : error.getMessage();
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
