package net.fusionapp.data;

import kotlin.e0.p;
import kotlin.z.c.i;

/* compiled from: Retrospect.kt */
/* loaded from: classes2.dex */
public final class c {
    public static final String a(String str) {
        String u;
        String u2;
        i.e(str, "$this$removeSpaceMD5");
        u = p.u(str, "\n", "", false, 4, null);
        u2 = p.u(u, " ", "", false, 4, null);
        String g2 = a.g(u2);
        i.d(g2, "DataUtil.stringToMD5(thi…\"\\n\",\"\").replace(\" \",\"\"))");
        return g2;
    }
}
