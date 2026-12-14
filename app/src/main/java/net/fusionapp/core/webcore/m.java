package net.fusionapp.core.webcore;

import android.os.Build;
import android.webkit.ValueCallback;
import android.webkit.WebView;

/* compiled from: BaseJsAccessEntrace.java */
/* loaded from: classes2.dex */
public abstract class m implements h0 {
    private WebView a;

    /* compiled from: BaseJsAccessEntrace.java */
    class a implements ValueCallback<String> {
        final /* synthetic */ ValueCallback a;

        a(m mVar, ValueCallback valueCallback) {
            this.a = valueCallback;
        }

        @Override // android.webkit.ValueCallback
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public void onReceiveValue(String str) {
            ValueCallback valueCallback = this.a;
            if (valueCallback != null) {
                valueCallback.onReceiveValue(str);
            }
        }
    }

    m(WebView webView) {
        this.a = webView;
    }

    private String c(String... strArr) {
        StringBuilder sb = new StringBuilder();
        for (int i2 = 0; i2 < strArr.length; i2++) {
            String str = strArr[i2];
            if (n.F(str)) {
                sb.append(str);
            } else {
                sb.append("\"");
                sb.append(str);
                sb.append("\"");
            }
            if (i2 != strArr.length - 1) {
                sb.append(" , ");
            }
        }
        return sb.toString();
    }

    private void d(String str, ValueCallback<String> valueCallback) {
        this.a.evaluateJavascript(str, new a(this, valueCallback));
    }

    private void e(String str) {
        this.a.loadUrl(str);
    }

    @Override // net.fusionapp.core.webcore.u0
    public void a(String str, String... strArr) {
        f(str, null, strArr);
    }

    public void b(String str, ValueCallback<String> valueCallback) {
        if (Build.VERSION.SDK_INT >= 19) {
            d(str, valueCallback);
        } else {
            e(str);
        }
    }

    public void f(String str, ValueCallback<String> valueCallback, String... strArr) {
        StringBuilder sb = new StringBuilder();
        sb.append("javascript:" + str);
        if (strArr == null || strArr.length == 0) {
            sb.append("()");
        } else {
            sb.append("(");
            sb.append(c(strArr));
            sb.append(")");
        }
        b(sb.toString(), valueCallback);
    }
}
