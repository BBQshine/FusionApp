package com.androlua;

import android.R;
import android.annotation.SuppressLint;
import android.app.Dialog;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.net.http.SslError;
import android.os.Build;
import android.os.Message;
import android.support.v4.media.session.PlaybackStateCompat;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.View;
import android.webkit.ClientCertRequest;
import android.webkit.DownloadListener;
import android.webkit.HttpAuthHandler;
import android.webkit.JavascriptInterface;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.SslErrorHandler;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.AbsoluteLayout;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.webkit.ProxyConfig;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.h;

/* loaded from: classes.dex */
public class LuaWebView extends WebView implements LuaGcable {
    private static final String DOWNLOAD = "Download";
    private DisplayMetrics dm;
    private LuaFunction<Boolean> mAdsFilter;
    private FusionActivity mContext;
    private String mDir;
    private HashMap<Long, String[]> mDownload;
    private DownloadBroadcastReceiver mDownloadBroadcastReceiver;
    private boolean mGc;
    private OnDownloadCompleteListener mOnDownloadCompleteListener;
    private OnReceivedIconListener mOnReceivedIconListener;
    private OnReceivedTitleListener mOnReceivedTitleListener;
    private ProgressBar mProgressbar;
    private ValueCallback<Uri> mUploadMessage;
    private Dialog open_dlg;
    private ListView open_list;

    private class Download implements DownloadListener {
        EditText file_input_field;
        private String mContentDisposition;
        private long mContentLength;
        private String mFilename;
        private String mMimetype;
        private String mUrl;
        private String mUserAgent;

        private Download() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        public long download(boolean z) {
            if (LuaWebView.this.mDownloadBroadcastReceiver == null) {
                IntentFilter intentFilter = new IntentFilter();
                intentFilter.addAction("android.intent.action.DOWNLOAD_COMPLETE");
                LuaWebView.this.mDownloadBroadcastReceiver = new DownloadBroadcastReceiver();
                LuaWebView.this.mContext.registerReceiver(LuaWebView.this.mDownloadBroadcastReceiver, intentFilter);
            }
            DownloadManager downloadManager = (DownloadManager) LuaWebView.this.mContext.getSystemService("download");
            Uri parse = Uri.parse(this.mUrl);
            parse.getLastPathSegment();
            DownloadManager.Request request = new DownloadManager.Request(parse);
            String luaExtDir = LuaWebView.this.mContext.getLuaSupport().getLuaExtDir(LuaWebView.DOWNLOAD);
            request.setDestinationInExternalPublicDir(String.valueOf(new File(LuaWebView.this.mContext.getLoader().getPageName() + "/" + LuaWebView.DOWNLOAD)), this.mFilename);
            request.setTitle(this.mFilename);
            request.setDescription(this.mUrl);
            if (z) {
                request.setAllowedNetworkTypes(2);
            }
            File file = new File(luaExtDir, this.mFilename);
            if (file.exists()) {
                file.delete();
            }
            request.setMimeType(this.mMimetype);
            long enqueue = downloadManager.enqueue(request);
            LuaWebView.this.mDownload.put(Long.valueOf(enqueue), new String[]{new File(luaExtDir, this.mFilename).getAbsolutePath(), this.mMimetype});
            return enqueue;
        }

        @Override // android.webkit.DownloadListener
        @SuppressLint({"DefaultLocale"})
        public void onDownloadStart(String str, String str2, String str3, String str4, long j2) {
            int indexOf;
            int i2;
            int indexOf2;
            this.mUrl = str;
            this.mUserAgent = str2;
            this.mContentDisposition = str3;
            this.mMimetype = str4;
            this.mContentLength = j2;
            this.mFilename = Uri.parse(str).getLastPathSegment();
            if (str3 != null && (indexOf = str3.indexOf("filename=\"")) != -1 && (indexOf2 = str3.indexOf(34, (i2 = indexOf + 10))) > i2) {
                this.mFilename = str3.substring(i2, indexOf2);
            }
            EditText editText = new EditText(LuaWebView.this.mContext);
            this.file_input_field = editText;
            editText.setText(this.mFilename);
            String str5 = String.valueOf(j2) + "B";
            if (j2 > PlaybackStateCompat.ACTION_SET_CAPTIONING_ENABLED) {
                str5 = String.format("%.2f MB", Double.valueOf(Long.valueOf(j2).doubleValue() / 1048576.0d));
            } else if (j2 > PlaybackStateCompat.ACTION_PLAY_FROM_MEDIA_ID) {
                str5 = String.format("%.2f KB", Double.valueOf(Long.valueOf(j2).doubleValue() / 1024.0d));
            }
            new AlertDialog.Builder(LuaWebView.this.mContext).setTitle(LuaWebView.DOWNLOAD).setMessage("Type: " + str4 + "\nSize: " + str5).setView(this.file_input_field).setPositiveButton(LuaWebView.DOWNLOAD, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.Download.2
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i3) {
                    Download download = Download.this;
                    download.mFilename = download.file_input_field.getText().toString();
                    Download.this.download(false);
                }
            }).setNegativeButton(R.string.cancel, (DialogInterface.OnClickListener) null).setNeutralButton("Only Wifi", new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.Download.1
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i3) {
                    Download download = Download.this;
                    download.mFilename = download.file_input_field.getText().toString();
                    Download.this.download(true);
                }
            }).create().show();
        }
    }

    private class DownloadBroadcastReceiver extends BroadcastReceiver {
        private DownloadBroadcastReceiver() {
        }

        @Override // android.content.BroadcastReceiver
        public void onReceive(Context context, Intent intent) {
            long longExtra = intent.getLongExtra("extra_download_id", 0L);
            intent.getExtras();
            if (!LuaWebView.this.mDownload.containsKey(Long.valueOf(longExtra)) || LuaWebView.this.mOnDownloadCompleteListener == null) {
                return;
            }
            String[] strArr = (String[]) LuaWebView.this.mDownload.get(Long.valueOf(longExtra));
            LuaWebView.this.mOnDownloadCompleteListener.onDownloadComplete(strArr[0], strArr[1]);
        }
    }

    public interface JsInterface {
        @JavascriptInterface
        String execute(String str);
    }

    static class JsObject {
        private final JsInterface mJs;

        public JsObject(JsInterface jsInterface) {
            this.mJs = jsInterface;
        }

        @JavascriptInterface
        public String execute(String str) {
            return this.mJs.execute(str);
        }
    }

    private static class LuaJavaScriptInterface {
        private h mMain;

        public LuaJavaScriptInterface(h hVar) {
            this.mMain = hVar;
        }

        @JavascriptInterface
        public Object callLuaFunction(String str) {
            return this.mMain.runFunction(str, new Object[0]);
        }

        @JavascriptInterface
        public Object doLuaString(String str) {
            return this.mMain.e(str, new Object[0]);
        }

        @JavascriptInterface
        public Object callLuaFunction(String str, String str2) {
            return this.mMain.runFunction(str, str2);
        }
    }

    public interface LuaWebViewClient {
        public static final int ERROR_AUTHENTICATION = -4;
        public static final int ERROR_BAD_URL = -12;
        public static final int ERROR_CONNECT = -6;
        public static final int ERROR_FAILED_SSL_HANDSHAKE = -11;
        public static final int ERROR_FILE = -13;
        public static final int ERROR_FILE_NOT_FOUND = -14;
        public static final int ERROR_HOST_LOOKUP = -2;
        public static final int ERROR_IO = -7;
        public static final int ERROR_PROXY_AUTHENTICATION = -5;
        public static final int ERROR_REDIRECT_LOOP = -9;
        public static final int ERROR_TIMEOUT = -8;
        public static final int ERROR_TOO_MANY_REQUESTS = -15;
        public static final int ERROR_UNKNOWN = -1;
        public static final int ERROR_UNSUPPORTED_AUTH_SCHEME = -3;
        public static final int ERROR_UNSUPPORTED_SCHEME = -10;

        void doUpdateVisitedHistory(WebView webView, String str, boolean z);

        void onFormResubmission(WebView webView, Message message, Message message2);

        void onLoadResource(WebView webView, String str);

        void onPageFinished(WebView webView, String str);

        void onPageStarted(WebView webView, String str, Bitmap bitmap);

        void onProceededAfterSslError(WebView webView, SslError sslError);

        void onReceivedClientCertRequest(WebView webView, ClientCertRequest clientCertRequest, String str);

        void onReceivedError(WebView webView, int i2, String str, String str2);

        void onReceivedHttpAuthRequest(WebView webView, HttpAuthHandler httpAuthHandler, String str, String str2);

        void onReceivedLoginRequest(WebView webView, String str, String str2, String str3);

        void onReceivedSslError(WebView webView, SslErrorHandler sslErrorHandler, SslError sslError);

        void onScaleChanged(WebView webView, float f2, float f3);

        @Deprecated
        void onTooManyRedirects(WebView webView, Message message, Message message2);

        void onUnhandledKeyEvent(WebView webView, KeyEvent keyEvent);

        WebResourceResponse shouldInterceptRequest(WebView webView, String str);

        boolean shouldOverrideKeyEvent(WebView webView, KeyEvent keyEvent);

        boolean shouldOverrideUrlLoading(WebView webView, String str);
    }

    public interface OnDownloadCompleteListener {
        void onDownloadComplete(String str, String str2);
    }

    public interface OnDownloadStartListener {
        void onDownloadStart(String str, String str2, String str3, String str4, long j2);
    }

    public interface OnReceivedIconListener {
        void onReceivedIcon(Bitmap bitmap);
    }

    public interface OnReceivedTitleListener {
        void onReceivedTitle(String str);
    }

    @SuppressLint({"AddJavascriptInterface", "SetJavaScriptEnabled"})
    public LuaWebView(FusionActivity fusionActivity) {
        super(fusionActivity);
        this.mDownload = new HashMap<>();
        this.mDir = "/";
        this.mContext = fusionActivity;
        getSettings().setJavaScriptEnabled(true);
        getSettings().setJavaScriptCanOpenWindowsAutomatically(true);
        getSettings().setDisplayZoomControls(true);
        getSettings().setSupportZoom(true);
        getSettings().setDomStorageEnabled(true);
        if (Build.VERSION.SDK_INT >= 21) {
            getSettings().setMixedContentMode(0);
        }
        addJavascriptInterface(new LuaJavaScriptInterface((h) fusionActivity.getLuaSupport()), "androlua");
        setWebViewClient(new WebViewClient() { // from class: com.androlua.LuaWebView.1
            @Override // android.webkit.WebViewClient
            public void onReceivedSslError(WebView webView, final SslErrorHandler sslErrorHandler, SslError sslError) {
                AlertDialog.Builder builder = new AlertDialog.Builder(LuaWebView.this.mContext);
                builder.setTitle("SslError");
                builder.setMessage(sslError.toString());
                builder.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.1.1
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialogInterface, int i2) {
                        sslErrorHandler.proceed();
                    }
                });
                builder.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.1.2
                    @Override // android.content.DialogInterface.OnClickListener
                    public void onClick(DialogInterface dialogInterface, int i2) {
                        sslErrorHandler.cancel();
                    }
                });
                builder.setCancelable(false);
                builder.create();
                builder.show();
            }

            @Override // android.webkit.WebViewClient
            public WebResourceResponse shouldInterceptRequest(WebView webView, String str) {
                if (LuaWebView.this.mAdsFilter != null) {
                    try {
                        Boolean bool = (Boolean) LuaWebView.this.mAdsFilter.call(str);
                        if (bool != null && bool.booleanValue()) {
                            return new WebResourceResponse(null, null, null);
                        }
                    } catch (LuaException e2) {
                        e2.printStackTrace();
                    }
                }
                return null;
            }

            @Override // android.webkit.WebViewClient
            public boolean shouldOverrideUrlLoading(WebView webView, String str) {
                if (LuaWebView.this.mAdsFilter != null) {
                    try {
                        Boolean bool = (Boolean) LuaWebView.this.mAdsFilter.call(str);
                        if (bool != null) {
                            if (bool.booleanValue()) {
                                return true;
                            }
                        }
                    } catch (LuaException e2) {
                        e2.printStackTrace();
                    }
                }
                if (str.startsWith(ProxyConfig.MATCH_HTTP) || str.startsWith("file")) {
                    webView.loadUrl(str);
                    return true;
                }
                try {
                    LuaWebView.this.mContext.startActivityForResult(new Intent("android.intent.action.VIEW", Uri.parse(str)), 0);
                } catch (Exception e3) {
                    LuaWebView.this.mContext.getLuaSupport().sendError("LuaWebView", e3);
                }
                return true;
            }
        });
        DisplayMetrics displayMetrics = fusionActivity.getResources().getDisplayMetrics();
        this.dm = displayMetrics;
        int applyDimension = (int) TypedValue.applyDimension(1, 2.0f, displayMetrics);
        ProgressBar progressBar = new ProgressBar(fusionActivity, null, R.attr.progressBarStyleHorizontal);
        this.mProgressbar = progressBar;
        progressBar.setLayoutParams(new AbsoluteLayout.LayoutParams(-1, applyDimension, 0, 0));
        addView(this.mProgressbar);
        setWebChromeClient(new LuaWebChromeClient());
        setDownloadListener(new Download());
    }

    @SuppressLint({"AddJavascriptInterface"})
    public void addJSInterface(JsInterface jsInterface, String str) {
        super.addJavascriptInterface(new JsObject(jsInterface), str);
    }

    @SuppressLint({"AddJavascriptInterface"})
    public void addJsInterface(JsInterface jsInterface, String str) {
        super.addJavascriptInterface(new JsObject(jsInterface), str);
    }

    @Override // android.webkit.WebView
    public void destroy() {
        DownloadBroadcastReceiver downloadBroadcastReceiver = this.mDownloadBroadcastReceiver;
        if (downloadBroadcastReceiver != null) {
            this.mContext.unregisterReceiver(downloadBroadcastReceiver);
        }
        super.destroy();
    }

    @Override // com.androlua.LuaGcable
    public void gc() {
        destroy();
        this.mGc = true;
    }

    @Override // com.androlua.LuaGcable
    public boolean isGc() {
        return this.mGc;
    }

    @Override // android.webkit.WebView, android.view.View, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i2, KeyEvent keyEvent) {
        if (i2 != 4 || !canGoBack()) {
            return super.onKeyDown(i2, keyEvent);
        }
        goBack();
        return true;
    }

    @Override // android.webkit.WebView, android.view.View
    protected void onScrollChanged(int i2, int i3, int i4, int i5) {
        AbsoluteLayout.LayoutParams layoutParams = (AbsoluteLayout.LayoutParams) this.mProgressbar.getLayoutParams();
        layoutParams.x = i2;
        layoutParams.y = i3;
        this.mProgressbar.setLayoutParams(layoutParams);
        super.onScrollChanged(i2, i3, i4, i5);
    }

    public void openFile(String str) {
        if (this.open_dlg == null) {
            this.open_dlg = new Dialog(getContext());
            ListView listView = new ListView(getContext());
            this.open_list = listView;
            listView.setFastScrollEnabled(true);
            this.open_list.setFastScrollAlwaysVisible(true);
            this.open_dlg.setContentView(this.open_list);
            this.open_list.setOnItemClickListener(new AdapterView.OnItemClickListener() { // from class: com.androlua.LuaWebView.3
                @Override // android.widget.AdapterView.OnItemClickListener
                public void onItemClick(AdapterView<?> adapterView, View view, int i2, long j2) {
                    String charSequence = ((TextView) view).getText().toString();
                    if (charSequence.equals("../")) {
                        LuaWebView.this.mDir = new File(LuaWebView.this.mDir).getParent() + "/";
                        LuaWebView luaWebView = LuaWebView.this;
                        luaWebView.openFile(luaWebView.mDir);
                        return;
                    }
                    String str2 = LuaWebView.this.mDir + charSequence;
                    if (!new File(str2).isDirectory()) {
                        LuaWebView.this.mUploadMessage.onReceiveValue(Uri.parse(str2));
                        return;
                    }
                    LuaWebView.this.mDir = str2;
                    LuaWebView luaWebView2 = LuaWebView.this;
                    luaWebView2.openFile(luaWebView2.mDir);
                }
            });
        }
        File file = new File(str);
        ArrayList arrayList = new ArrayList();
        arrayList.add("../");
        String[] list = file.list();
        if (list != null) {
            Arrays.sort(list);
            for (String str2 : list) {
                if (new File(this.mDir + str2).isDirectory()) {
                    arrayList.add(str2 + "/");
                }
            }
            for (String str3 : list) {
                if (new File(this.mDir + str3).isFile()) {
                    arrayList.add(str3);
                }
            }
        }
        this.open_list.setAdapter((ListAdapter) new ArrayAdapter(getContext(), R.layout.simple_list_item_1, arrayList));
        this.open_dlg.setTitle(this.mDir);
        this.open_dlg.show();
    }

    public void setAdsFilter(LuaFunction<Boolean> luaFunction) {
        this.mAdsFilter = luaFunction;
    }

    @Override // android.webkit.WebView
    public void setDownloadListener(DownloadListener downloadListener) {
        super.setDownloadListener(downloadListener);
    }

    public void setOnDownloadCompleteListener(OnDownloadCompleteListener onDownloadCompleteListener) {
        this.mOnDownloadCompleteListener = onDownloadCompleteListener;
    }

    public void setOnDownloadStartListener(final OnDownloadStartListener onDownloadStartListener) {
        setDownloadListener(new DownloadListener() { // from class: com.androlua.LuaWebView.2
            @Override // android.webkit.DownloadListener
            public void onDownloadStart(String str, String str2, String str3, String str4, long j2) {
                onDownloadStartListener.onDownloadStart(str, str2, str3, str4, j2);
            }
        });
    }

    @Override // android.view.View
    public void setOnKeyListener(View.OnKeyListener onKeyListener) {
        super.setOnKeyListener(onKeyListener);
    }

    public void setOnReceivedIconListener(OnReceivedIconListener onReceivedIconListener) {
        this.mOnReceivedIconListener = onReceivedIconListener;
    }

    public void setOnReceivedTitleListener(OnReceivedTitleListener onReceivedTitleListener) {
        this.mOnReceivedTitleListener = onReceivedTitleListener;
    }

    public void setProgressBar(ProgressBar progressBar) {
        this.mProgressbar = progressBar;
    }

    public void setProgressBarEnabled(boolean z) {
        if (z) {
            this.mProgressbar.setVisibility(0);
        } else {
            this.mProgressbar.setVisibility(8);
        }
    }

    public void setWebViewClient(LuaWebViewClient luaWebViewClient) {
        super.setWebViewClient(new SimpleLuaWebViewClient(luaWebViewClient));
    }

    class LuaWebChromeClient extends WebChromeClient {
        LuaWebChromeClient() {
        }

        @Override // android.webkit.WebChromeClient
        public Bitmap getDefaultVideoPoster() {
            return BitmapFactory.decodeResource(LuaWebView.this.mContext.getResources(), net.fusionapp.core.R.drawable.icon);
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsAlert(WebView webView, String str, String str2, final JsResult jsResult) {
            new AlertDialog.Builder(LuaWebView.this.mContext).setTitle(str).setMessage(str2).setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.1
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i2) {
                    jsResult.confirm();
                }
            }).setCancelable(false).create().show();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsConfirm(WebView webView, String str, String str2, final JsResult jsResult) {
            AlertDialog.Builder builder = new AlertDialog.Builder(LuaWebView.this.mContext);
            builder.setTitle(str);
            builder.setMessage(str2);
            builder.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.2
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i2) {
                    jsResult.confirm();
                }
            });
            builder.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.3
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i2) {
                    jsResult.cancel();
                }
            });
            builder.setCancelable(false);
            builder.create();
            builder.show();
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public boolean onJsPrompt(WebView webView, String str, String str2, String str3, final JsPromptResult jsPromptResult) {
            final AppCompatEditText appCompatEditText = new AppCompatEditText(LuaWebView.this.mContext);
            appCompatEditText.setText(str3);
            AlertDialog.Builder builder = new AlertDialog.Builder(LuaWebView.this.mContext);
            builder.setTitle(str);
            builder.setMessage(str2);
            builder.setView(appCompatEditText);
            builder.setPositiveButton(R.string.ok, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.4
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i2) {
                    jsPromptResult.confirm(appCompatEditText.getText().toString());
                }
            });
            builder.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.5
                @Override // android.content.DialogInterface.OnClickListener
                public void onClick(DialogInterface dialogInterface, int i2) {
                    jsPromptResult.cancel();
                }
            });
            builder.setOnCancelListener(new DialogInterface.OnCancelListener() { // from class: com.androlua.LuaWebView.LuaWebChromeClient.6
                @Override // android.content.DialogInterface.OnCancelListener
                public void onCancel(DialogInterface dialogInterface) {
                    jsPromptResult.cancel();
                }
            });
            return true;
        }

        @Override // android.webkit.WebChromeClient
        public void onProgressChanged(WebView webView, int i2) {
            if (i2 == 100) {
                LuaWebView.this.mProgressbar.setVisibility(8);
            } else {
                LuaWebView.this.mProgressbar.setVisibility(0);
                LuaWebView.this.mProgressbar.setProgress(i2);
            }
            super.onProgressChanged(webView, i2);
        }

        @Override // android.webkit.WebChromeClient
        public void onReceivedIcon(WebView webView, Bitmap bitmap) {
            super.onReceivedIcon(webView, bitmap);
            if (LuaWebView.this.mOnReceivedIconListener != null) {
                LuaWebView.this.mOnReceivedIconListener.onReceivedIcon(bitmap);
            }
        }

        @Override // android.webkit.WebChromeClient
        public void onReceivedTitle(WebView webView, String str) {
            super.onReceivedTitle(webView, str);
            if (LuaWebView.this.mOnReceivedTitleListener != null) {
                LuaWebView.this.mOnReceivedTitleListener.onReceivedTitle(str);
            }
        }

        public void openFileChooser(ValueCallback<Uri> valueCallback, String str) {
            if (LuaWebView.this.mUploadMessage != null) {
                return;
            }
            LuaWebView.this.mUploadMessage = valueCallback;
            LuaWebView luaWebView = LuaWebView.this;
            luaWebView.openFile(luaWebView.mDir);
        }

        public void openFileChooser(ValueCallback<Uri> valueCallback) {
            openFileChooser(valueCallback, "");
        }

        public void openFileChooser(ValueCallback<Uri> valueCallback, String str, String str2) {
            openFileChooser(valueCallback, str);
        }
    }

    private class SimpleLuaWebViewClient extends WebViewClient {
        private LuaWebViewClient mLuaWebViewClient;

        public SimpleLuaWebViewClient(LuaWebViewClient luaWebViewClient) {
            this.mLuaWebViewClient = luaWebViewClient;
        }

        @Override // android.webkit.WebViewClient
        public void doUpdateVisitedHistory(WebView webView, String str, boolean z) {
            this.mLuaWebViewClient.doUpdateVisitedHistory(webView, str, z);
        }

        @Override // android.webkit.WebViewClient
        public void onFormResubmission(WebView webView, Message message, Message message2) {
            message.sendToTarget();
        }

        @Override // android.webkit.WebViewClient
        public void onLoadResource(WebView webView, String str) {
            this.mLuaWebViewClient.onLoadResource(webView, str);
        }

        @Override // android.webkit.WebViewClient
        public void onPageFinished(WebView webView, String str) {
            this.mLuaWebViewClient.onPageFinished(webView, str);
        }

        @Override // android.webkit.WebViewClient
        public void onPageStarted(WebView webView, String str, Bitmap bitmap) {
            this.mLuaWebViewClient.onPageStarted(webView, str, bitmap);
        }

        public void onProceededAfterSslError(WebView webView, SslError sslError) {
            this.mLuaWebViewClient.onProceededAfterSslError(webView, sslError);
        }

        public void onReceivedClientCertRequest(WebView webView, ClientCertRequest clientCertRequest, String str) {
            this.mLuaWebViewClient.onReceivedClientCertRequest(webView, clientCertRequest, str);
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedError(WebView webView, int i2, String str, String str2) {
            this.mLuaWebViewClient.onReceivedError(webView, i2, str, str2);
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedHttpAuthRequest(WebView webView, HttpAuthHandler httpAuthHandler, String str, String str2) {
            this.mLuaWebViewClient.onReceivedHttpAuthRequest(webView, httpAuthHandler, str, str2);
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedLoginRequest(WebView webView, String str, String str2, String str3) {
            this.mLuaWebViewClient.onReceivedLoginRequest(webView, str, str2, str3);
        }

        @Override // android.webkit.WebViewClient
        public void onReceivedSslError(WebView webView, SslErrorHandler sslErrorHandler, SslError sslError) {
            this.mLuaWebViewClient.onReceivedSslError(webView, sslErrorHandler, sslError);
        }

        @Override // android.webkit.WebViewClient
        public void onScaleChanged(WebView webView, float f2, float f3) {
            this.mLuaWebViewClient.onScaleChanged(webView, f2, f3);
        }

        @Override // android.webkit.WebViewClient
        @Deprecated
        public void onTooManyRedirects(WebView webView, Message message, Message message2) {
            message.sendToTarget();
        }

        @Override // android.webkit.WebViewClient
        public void onUnhandledKeyEvent(WebView webView, KeyEvent keyEvent) {
            this.mLuaWebViewClient.onUnhandledKeyEvent(webView, keyEvent);
        }

        @Override // android.webkit.WebViewClient
        public WebResourceResponse shouldInterceptRequest(WebView webView, String str) {
            if (LuaWebView.this.mAdsFilter != null) {
                try {
                    if (((Boolean) LuaWebView.this.mAdsFilter.call(str)).booleanValue()) {
                        return new WebResourceResponse(null, null, null);
                    }
                } catch (LuaException e2) {
                    e2.printStackTrace();
                }
            }
            return this.mLuaWebViewClient.shouldInterceptRequest(webView, str);
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideKeyEvent(WebView webView, KeyEvent keyEvent) {
            return this.mLuaWebViewClient.shouldOverrideKeyEvent(webView, keyEvent);
        }

        @Override // android.webkit.WebViewClient
        public boolean shouldOverrideUrlLoading(WebView webView, String str) {
            return this.mLuaWebViewClient.shouldOverrideUrlLoading(webView, str);
        }

        @Override // android.webkit.WebViewClient
        public WebResourceResponse shouldInterceptRequest(WebView webView, WebResourceRequest webResourceRequest) {
            return super.shouldInterceptRequest(webView, webResourceRequest);
        }
    }
}
