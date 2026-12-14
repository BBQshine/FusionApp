package net.fusionapp.core.util;

/* compiled from: DataUtils.java */
/* loaded from: classes2.dex */
public class e {
    public static boolean a(Object... objArr) {
        for (Object obj : objArr) {
            if (obj != null) {
                return false;
            }
        }
        return true;
    }
}
