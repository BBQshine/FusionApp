package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Context;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.widget.FrameLayout;

import androidx.core.util.Pair;

import java.util.HashSet;
import java.util.Set;

/**
 * AgentWeb fullscreen video view, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.webcore.v0). b() restores the system UI via
 * WebVideoFullscreenHelper.exit as the final teardown action.
 */
public class v0 implements c0, w {

    private Activity a;
    private WebView b;
    private Set<Pair<Integer, Integer>> c = null;
    private View d = null;
    private ViewGroup e = null;
    private WebChromeClient.CustomViewCallback f;

    public v0(Activity activity, WebView webView) {
        this.a = activity;
        this.b = webView;
        this.c = new HashSet<>();
    }

    @Override
    public boolean a() {
        if (d()) {
            b();
            return true;
        }
        return false;
    }

    @Override
    public void b() {
        if (this.d == null) {
            return;
        }
        Activity activity = this.a;
        if (activity != null && activity.getRequestedOrientation() != 1) {
            this.a.setRequestedOrientation(1);
        }
        if (!this.c.isEmpty()) {
            for (Pair<Integer, Integer> pair : this.c) {
                this.a.getWindow().setFlags(pair.second, pair.first);
            }
            this.c.clear();
        }
        this.d.setVisibility(View.GONE);
        ViewGroup container = this.e;
        if (container != null && this.d != null) {
            container.removeView(this.d);
        }
        if (this.e != null) {
            this.e.setVisibility(View.GONE);
        }
        WebChromeClient.CustomViewCallback callback = this.f;
        if (callback != null) {
            callback.onCustomViewHidden();
        }
        this.d = null;
        WebView webView = this.b;
        if (webView != null) {
            webView.setVisibility(View.VISIBLE);
        }
        WebVideoFullscreenHelper.exit(this.a);
    }

    @Override
    public void c(View view, WebChromeClient.CustomViewCallback callback) {
        Activity activity = this.a;
        if (activity != null && !activity.isFinishing()) {
            activity.setRequestedOrientation(0);
            Window window = activity.getWindow();
            if ((window.getAttributes().flags & 0x80) == 0) {
                this.c.add(new Pair<>(128, 0));
                window.setFlags(128, 128);
            }
            if (Build.VERSION.SDK_INT >= 11
                    && (window.getAttributes().flags & 0x1000000) == 0) {
                this.c.add(new Pair<>(0x1000000, 0));
                window.setFlags(0x1000000, 0x1000000);
            }
            if (this.d != null) {
                callback.onCustomViewHidden();
                return;
            }
            if (this.b != null) {
                this.b.setVisibility(View.GONE);
            }
            if (this.e == null) {
                ViewGroup decorView = (ViewGroup) activity.getWindow().getDecorView();
                Activity context = activity;
                this.e = new FrameLayout(context);
                this.e.setBackgroundColor(0xFF000000);
                decorView.addView(this.e);
            }
            this.f = callback;
            this.d = view;
            this.e.addView(view);
            this.e.setVisibility(View.VISIBLE);
        }
    }

    public boolean d() {
        return this.d != null;
    }
}
