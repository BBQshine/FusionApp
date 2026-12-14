package net.fusionapp.core.webcore;

import android.app.Activity;
import android.os.Handler;
import android.os.Message;
import android.webkit.JavascriptInterface;
import java.lang.ref.WeakReference;

/* compiled from: AgentWebJsInterfaceCompat.java */
/* loaded from: classes2.dex */
public class h {
    private WeakReference<AgentWeb> a;
    private WeakReference<Activity> b;
    private String c = getClass().getSimpleName();

    /* compiled from: AgentWebJsInterfaceCompat.java */
    class a implements Handler.Callback {
        a() {
        }

        @Override // android.os.Handler.Callback
        public boolean handleMessage(Message message) {
            if (h.this.a.get() != null) {
                h0 jsAccessEntrace = ((AgentWeb) h.this.a.get()).getJsAccessEntrace();
                String[] strArr = new String[1];
                Object obj = message.obj;
                strArr[0] = obj instanceof String ? (String) obj : null;
                jsAccessEntrace.a("uploadFileResult", strArr);
            }
            return true;
        }
    }

    h(AgentWeb agentWeb, Activity activity) {
        this.a = null;
        this.b = null;
        this.a = new WeakReference<>(agentWeb);
        this.b = new WeakReference<>(activity);
    }

    @JavascriptInterface
    public void uploadFile() {
        uploadFile("*/*");
    }

    @JavascriptInterface
    public void uploadFile(String str) {
        n0.c(this.c, str + "  " + this.b.get() + "  " + this.a.get());
        if (this.b.get() == null || this.a.get() == null) {
            return;
        }
        n.K(this.b.get(), this.a.get().getWebCreator().getWebView(), null, null, this.a.get().getPermissionInterceptor(), null, str, new a());
    }
}
