package net.fusionapp.ui.fragment.about;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.widget.Toolbar;

import net.fusionapp.R;

/**
 * Displays one of the bundled About documents (user agreement / privacy policy /
 * open-source notices) in an offline WebView.
 */
public class AboutHtmlActivity extends net.fusionapp.a {

    private static final String EXTRA_ASSET = "about_asset";
    private static final String EXTRA_TITLE = "about_title";
    private static final int LIGHT_BACKGROUND = 0xFFF6F8FB;
    private static final int DARK_BACKGROUND = 0xFF12161C;

    private WebView webView;

    public static void open(Context context, String assetPath, String title) {
        if (context == null || assetPath == null) {
            return;
        }
        Intent intent = new Intent(context, AboutHtmlActivity.class);
        intent.putExtra(EXTRA_ASSET, assetPath);
        intent.putExtra(EXTRA_TITLE, title);
        if (!(context instanceof android.app.Activity)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }
        context.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(R.layout.activity_about_html);

        final String assetPath = normalizeAsset(getIntent().getStringExtra(EXTRA_ASSET));
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title == null || title.isEmpty()) {
            title = getString(R.string.title_about);
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(title);
        toolbar.setSubtitle("FusionApp");
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        boolean dark = isDarkMode();
        webView = findViewById(R.id.about_html_webview);
        webView.setBackgroundColor(dark ? DARK_BACKGROUND : LIGHT_BACKGROUND);

        WebSettings settings = webView.getSettings();
        // Only bundled, trusted local documents are loaded; network loads stay
        // blocked and external http(s) links are handed to the system browser.
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            settings.setForceDark(WebSettings.FORCE_DARK_OFF);
        }

        final String prefix = "/android_asset/" + assetPath;
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return routeUrl(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return routeUrl(request.getUrl() == null ? null : request.getUrl().toString());
            }

            private boolean routeUrl(String url) {
                if (url == null) {
                    return true;
                }
                Uri uri = Uri.parse(url);
                String path = uri.getPath();
                if ("file".equals(uri.getScheme()) && path != null && path.startsWith(prefix)) {
                    return false;
                }
                String scheme = uri.getScheme();
                if ("http".equals(scheme) || "https".equals(scheme)) {
                    try {
                        Intent intent = new Intent(Intent.ACTION_VIEW, uri);
                        intent.addCategory(Intent.CATEGORY_BROWSABLE);
                        startActivity(intent);
                    } catch (ActivityNotFoundException ignored) {
                    }
                }
                return true;
            }
        });

        if (savedInstanceState != null && webView.restoreState(savedInstanceState) != null) {
            return;
        }
        webView.loadUrl("file:///android_asset/" + assetPath
                + "?theme=" + (dark ? "dark" : "light"));
    }

    private static String normalizeAsset(String asset) {
        if (asset == null || asset.isEmpty()) {
            return "about/terms.html";
        }
        String value = asset;
        while (value.startsWith("/")) {
            value = value.substring(1);
        }
        return value;
    }

    private boolean isDarkMode() {
        try {
            return net.fusionapp.g.j.a.c(this);
        } catch (Throwable ignored) {
            return (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onBackPressed() {
        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        if (webView != null) {
            webView.saveState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.stopLoading();
            webView.setWebChromeClient(null);
            webView.setWebViewClient(null);
            webView.loadUrl("about:blank");
            webView.removeAllViews();
            webView.destroy();
            webView = null;
        }
        super.onDestroy();
    }
}
