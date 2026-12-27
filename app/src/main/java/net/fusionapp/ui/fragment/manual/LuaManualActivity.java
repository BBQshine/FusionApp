package net.fusionapp.ui.fragment.manual;

import android.content.res.Configuration;
import android.graphics.Color;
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
 * The Mine page still routes its 教学手册 item to this legacy class name through
 * the prebuilt jar patch. It now displays the offline, self-contained IDE manual
 * (assets/manual/ide_manual.html) in a local WebView. The Lua reference archive is
 * still available to MCP through LuaManualRepository and its lua_manual_* tools.
 */
public class LuaManualActivity extends net.fusionapp.a {

    private static final String MANUAL_URL =
            "file:///android_asset/manual/ide_manual.html";
    private static final int LIGHT_BACKGROUND = 0xFFF2F5FA;
    private static final int DARK_BACKGROUND = 0xFF101620;

    private WebView manualView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        setContentView(R.layout.activity_ide_manual);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle("IDE 教学手册");
        toolbar.setSubtitle("FusionApp · 离线版");
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
        }

        boolean dark = isDarkMode();
        manualView = findViewById(R.id.ide_manual_webview);
        manualView.setBackgroundColor(dark ? DARK_BACKGROUND : LIGHT_BACKGROUND);
        manualView.setOverScrollMode(android.view.View.OVER_SCROLL_IF_CONTENT_SCROLLS);

        WebSettings settings = manualView.getSettings();
        // Only a bundled, trusted file is loaded. JavaScript powers the in-page
        // search, contents jumps and reading progress; network loads stay blocked.
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(false);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        settings.setBlockNetworkLoads(true);
        settings.setBuiltInZoomControls(false);
        settings.setDisplayZoomControls(false);
        settings.setSupportZoom(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // The manual supplies both palettes itself via ?theme=dark|light.
            settings.setForceDark(WebSettings.FORCE_DARK_OFF);
        }

        manualView.setWebChromeClient(new WebChromeClient());
        manualView.setWebViewClient(new WebViewClient() {
            private boolean isLocalManual(Uri uri) {
                return uri != null && "file".equals(uri.getScheme())
                        && uri.getPath() != null
                        && uri.getPath().startsWith("/android_asset/manual/ide_manual.html");
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return !isLocalManual(Uri.parse(url));
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return !isLocalManual(request.getUrl());
            }
        });

        if (savedInstanceState != null && manualView.restoreState(savedInstanceState) != null) {
            return;
        }
        manualView.loadUrl(MANUAL_URL + "?theme=" + (dark ? "dark" : "light"));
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
        if (manualView != null) {
            manualView.saveState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        if (manualView != null) {
            manualView.stopLoading();
            manualView.setWebChromeClient(null);
            manualView.setWebViewClient(null);
            manualView.loadUrl("about:blank");
            manualView.removeAllViews();
            manualView.destroy();
            manualView = null;
        }
        super.onDestroy();
    }
}
