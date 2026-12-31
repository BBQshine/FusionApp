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
import android.webkit.PermissionRequest;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebStorage;
import android.webkit.WebView;

import androidx.annotation.Nullable;
import androidx.annotation.RequiresApi;

import com.google.android.material.snackbar.BaseTransientBottomBar;
import com.google.android.material.snackbar.Snackbar;

import net.fusionapp.core.R;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.List;

/**
 * AgentWeb default chrome client, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.webcore.o).
 *
 * <p>onPermissionRequest forwards getUserMedia requests to
 * WebMediaPermissionHelper (former PatchAgentWebPermission), and
 * onShowCustomView calls WebVideoFullscreenHelper.enter before delegating to
 * the video controller (former PatchAgentWebVideoFullscreen).</p>
 */
public class o extends o0 {

    private WeakReference<Activity> c = null;
    private String d = o.class.getSimpleName();
    private boolean e;
    private c0 f;
    private s0 g;
    private WebView h;
    private String i;
    private GeolocationPermissions.Callback j;
    private WeakReference<e> k;
    private f0 l;
    private ActionActivity.b m;

    o(Activity activity, f0 f02, WebChromeClient webChromeClient,
      @Nullable c0 c02, s0 s02, WebView webView) {
        super(webChromeClient);
        this.e = false;
        this.i = null;
        this.j = null;
        this.k = null;
        this.m = new ActionActivity.b() {
            @Override
            public void a(String[] permissions, int[] grantResults, Bundle bundle) {
                if (bundle.getInt("KEY_FROM_INTENTION") == 96) {
                    boolean granted = n.z(o.this.c.get(), permissions);
                    if (o.this.j != null) {
                        if (granted) {
                            o.this.j.invoke(o.this.i, true, false);
                        } else {
                            o.this.j.invoke(o.this.i, false, true);
                        }
                        o.this.j = null;
                        o.this.i = null;
                    }
                    if (!granted && o.this.k.get() != null) {
                        o.this.k.get().m(net.fusionapp.core.webcore.i.b,
                                "Location", "Location");
                    }
                }
            }
        };
        this.l = f02;
        this.e = webChromeClient != null;
        this.c = new WeakReference<>(activity);
        this.f = c02;
        this.g = s02;
        this.h = webView;
        this.k = new WeakReference<>(n.m(webView));
    }

    private void l(String origin, GeolocationPermissions.Callback callback) {
        s0 permission = this.g;
        if (permission != null
                && permission.a(this.h.getUrl(),
                net.fusionapp.core.webcore.i.b, "location")) {
            callback.invoke(origin, false, false);
            return;
        }
        final Activity activity = this.c.get();
        if (activity == null) {
            callback.invoke(origin, false, false);
            return;
        }
        final String permissionOrigin = origin;
        final GeolocationPermissions.Callback geolocationCallback = callback;
        final List<String> permissions = n.o(activity,
                net.fusionapp.core.webcore.i.b);
        if (permissions.isEmpty()) {
            n0.c(this.d, "onGeolocationPermissionsShowPromptInternal:true");
            callback.invoke(origin, true, false);
        } else {
            View container = activity.findViewById(R.id.coordinator_content);
            if (container == null) {
                container = activity.findViewById(android.R.id.content);
            }
            final Activity targetActivity = activity;
            String appName = n.q(origin);
            final List<String> requestedPermissions = permissions;
            Snackbar snackbar = Snackbar.make(container,
                    activity.getString(R.string.web_request_geolocation_permission,
                            appName), 0)
                    .addCallback(new BaseTransientBottomBar.BaseCallback<Snackbar>() {
                        @Override
                        public void onDismissed(Snackbar bottomBar, int event) {
                            if (event == 0) {
                                geolocationCallback.invoke(permissionOrigin,
                                        false, true);
                            }
                            super.onDismissed(bottomBar, event);
                        }
                    })
                    .setAction(R.string.action_authorize, view ->
                            k(geolocationCallback, permissionOrigin,
                                    requestedPermissions, targetActivity, view));
            n.M(activity, snackbar);
            snackbar.show();
        }
    }

    @RequiresApi(api = 21)
    private boolean m(WebView webView, ValueCallback<Uri[]> valueCallback,
                      WebChromeClient.FileChooserParams fileChooserParams) {
        String log = "fileChooserParams:" + fileChooserParams.getAcceptTypes()
                + "  getTitle:" + fileChooserParams.getTitle()
                + " accept:" + Arrays.toString(fileChooserParams.getAcceptTypes())
                + " length:" + fileChooserParams.getAcceptTypes().length
                + "  :" + fileChooserParams.isCaptureEnabled()
                + "  " + fileChooserParams.getFilenameHint()
                + "  intent:" + fileChooserParams.createIntent().toString()
                + "   mode:" + fileChooserParams.getMode();
        n0.c(this.d, log);
        Activity activity = this.c.get();
        if (activity != null && !activity.isFinishing()) {
            return n.K(activity, webView, valueCallback, fileChooserParams,
                    this.g, null, null, null);
        }
        return false;
    }

    private void n(GeolocationPermissions.Callback callback, String origin,
                   List<String> permissions, Activity activity) {
        net.fusionapp.core.webcore.f request =
                net.fusionapp.core.webcore.f.a(permissions.toArray(new String[0]));
        request.f(96);
        ActionActivity.i(this.m);
        this.j = callback;
        this.i = origin;
        ActionActivity.j(activity, request);
    }

    public void k(GeolocationPermissions.Callback callback, String origin,
                  List permissions, Activity activity, View view) {
        n(callback, origin, permissions, activity);
    }

    @Override
    public boolean onConsoleMessage(ConsoleMessage consoleMessage) {
        super.onConsoleMessage(consoleMessage);
        return true;
    }

    @Override
    public void onExceededDatabaseQuota(String url, String databaseIdentifier,
                                         long currentQuota, long estimatedSize,
                                         long requiredQuota,
                                         WebStorage.QuotaUpdater quotaUpdater) {
        quotaUpdater.updateQuota(requiredQuota * 2L);
    }

    @Override
    public void onGeolocationPermissionsHidePrompt() {
        super.onGeolocationPermissionsHidePrompt();
    }

    @Override
    public void onGeolocationPermissionsShowPrompt(
            String origin, GeolocationPermissions.Callback callback) {
        l(origin, callback);
    }

    @Override
    public void onHideCustomView() {
        c0 video = this.f;
        if (video != null) {
            video.b();
        }
    }

    @Override
    public boolean onJsAlert(WebView webView, String url, String message,
                             JsResult result) {
        if (this.k.get() != null) {
            this.k.get().g(webView, url, message);
        }
        result.confirm();
        return true;
    }

    @Override
    public boolean onJsConfirm(WebView webView, String url, String message,
                               JsResult result) {
        if (this.k.get() != null) {
            this.k.get().h(webView, url, message, result);
        }
        return true;
    }

    @Override
    public boolean onJsPrompt(WebView webView, String url, String message,
                              String defaultValue, JsPromptResult result) {
        try {
            if (this.k.get() != null) {
                this.k.get().i(this.h, url, message, defaultValue, result);
            }
        } catch (Exception error) {
            if (n0.d()) {
                error.printStackTrace();
            }
        }
        return true;
    }

    @Override
    public void onProgressChanged(WebView webView, int newProgress) {
        super.onProgressChanged(webView, newProgress);
        f0 listener = this.l;
        if (listener != null) {
            listener.a(webView, newProgress);
        }
    }

    @Override
    public void onReachedMaxAppCacheSize(long requiredStorage, long quota,
                                         WebStorage.QuotaUpdater quotaUpdater) {
        quotaUpdater.updateQuota(requiredStorage * 2L);
    }

    @Override
    public void onReceivedIcon(WebView webView, Bitmap icon) {
        super.onReceivedIcon(webView, icon);
    }

    @Override
    public void onReceivedTitle(WebView webView, String title) {
        if (this.e) {
            super.onReceivedTitle(webView, title);
        }
    }

    @Override
    public void onShowCustomView(View view,
                                 WebChromeClient.CustomViewCallback callback) {
        c0 video = this.f;
        if (video != null) {
            WebVideoFullscreenHelper.enter(this.c.get());
            video.c(view, callback);
        }
    }

    @RequiresApi(api = 21)
    @Override
    public boolean onShowFileChooser(WebView webView,
                                     ValueCallback<Uri[]> valueCallback,
                                     WebChromeClient.FileChooserParams params) {
        n0.c(this.d, "openFileChooser>=5.0");
        return m(webView, valueCallback, params);
    }

    @Override
    public void onPermissionRequest(PermissionRequest request) {
        WebMediaPermissionHelper.request(this.c.get(), request);
    }
}
