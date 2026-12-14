package net.fusionapp.core.webcore;

import android.os.Build;
import android.webkit.WebView;
import androidx.collection.ArrayMap;
import net.fusionapp.core.webcore.AgentWeb;

/* compiled from: WebSecurityControllerImpl.java */
/* loaded from: classes2.dex */
public class e1 implements d1<c1> {
    private WebView a;
    private ArrayMap<String, Object> b;
    private AgentWeb.g c;

    public e1(WebView webView, ArrayMap<String, Object> arrayMap, AgentWeb.g gVar) {
        this.a = webView;
        this.b = arrayMap;
        this.c = gVar;
    }

    @Override // net.fusionapp.core.webcore.d1
    /* renamed from: b, reason: merged with bridge method [inline-methods] */
    public void a(c1 c1Var) {
        if (Build.VERSION.SDK_INT > 11) {
            c1Var.a(this.a);
        }
        ArrayMap<String, Object> arrayMap = this.b;
        if (arrayMap == null || this.c != AgentWeb.g.STRICT_CHECK || arrayMap.isEmpty()) {
            return;
        }
        c1Var.b(this.b, this.c);
    }
}
