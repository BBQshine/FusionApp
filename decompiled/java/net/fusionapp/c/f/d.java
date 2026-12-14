package net.fusionapp.c.f;

import android.text.TextUtils;

/* compiled from: DataExt.kt */
/* loaded from: classes2.dex */
public final class d {
    public static final CharSequence a(CharSequence charSequence, CharSequence charSequence2) {
        kotlin.z.c.i.e(charSequence, "$this$append");
        kotlin.z.c.i.e(charSequence2, "s");
        CharSequence concat = TextUtils.concat(charSequence, charSequence2);
        kotlin.z.c.i.d(concat, "TextUtils.concat(this,s)");
        return concat;
    }

    public static final String b(Object obj) {
        kotlin.z.c.i.e(obj, "$this$json");
        String r = new com.google.gson.e().r(obj);
        kotlin.z.c.i.d(r, "Gson().toJson(this)");
        return r;
    }

    public static final String c(String str) {
        kotlin.z.c.i.e(str, "$this$md5");
        String g2 = net.fusionapp.data.a.g(str);
        kotlin.z.c.i.d(g2, "DataUtil.stringToMD5(this)");
        return g2;
    }

    public static final boolean d(String str) {
        return str != null;
    }

    public static final <T> T e(String str, Class<T> cls) {
        kotlin.z.c.i.e(str, "$this$of");
        kotlin.z.c.i.e(cls, "classOfT");
        return (T) new com.google.gson.e().i(str, cls);
    }

    /* JADX WARN: Removed duplicated region for block: B:6:0x000e  */
    /* JADX WARN: Removed duplicated region for block: B:9:? A[RETURN, SYNTHETIC] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public static final java.lang.String f(java.lang.String r1, java.lang.String r2) {
        /*
            if (r1 == 0) goto Lb
            boolean r0 = kotlin.e0.g.n(r1)
            if (r0 == 0) goto L9
            goto Lb
        L9:
            r0 = 0
            goto Lc
        Lb:
            r0 = 1
        Lc:
            if (r0 == 0) goto Lf
            r1 = r2
        Lf:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.c.f.d.f(java.lang.String, java.lang.String):java.lang.String");
    }
}
