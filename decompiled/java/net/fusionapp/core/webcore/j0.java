package net.fusionapp.core.webcore;

import android.os.Build;
import android.webkit.JavascriptInterface;
import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import net.fusionapp.core.webcore.AgentWeb;

/* compiled from: JsBaseInterfaceHolder.java */
/* loaded from: classes2.dex */
public abstract class j0 implements k0 {
    private AgentWeb.g a;
    private y0 b;

    protected j0(y0 y0Var, AgentWeb.g gVar) {
        this.a = gVar;
        this.b = y0Var;
    }

    public boolean b(Object obj) {
        if (Build.VERSION.SDK_INT < 17 || this.b.b() == 2) {
            return true;
        }
        boolean z = false;
        for (Method method : obj.getClass().getMethods()) {
            Annotation[] annotations = method.getAnnotations();
            int length = annotations.length;
            int i2 = 0;
            while (true) {
                if (i2 >= length) {
                    break;
                }
                if (annotations[i2] instanceof JavascriptInterface) {
                    z = true;
                    break;
                }
                i2++;
            }
            if (z) {
                break;
            }
        }
        return z;
    }

    protected boolean c() {
        return this.a != AgentWeb.g.STRICT_CHECK || this.b.b() == 2 || Build.VERSION.SDK_INT > 17;
    }
}
