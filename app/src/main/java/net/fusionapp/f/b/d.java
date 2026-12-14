package net.fusionapp.f.b;

import android.text.TextUtils;
import net.fusionapp.R;

/* compiled from: Checker.java */
/* loaded from: classes2.dex */
public class d {

    /* compiled from: Checker.java */
    public enum a {
        EMAIL,
        USER_NAME;

        /* 原始 dex 中的混淆字段名，供保留的 jar 类引用 */
        public static final a d = EMAIL;
        public static final a e = USER_NAME;
    }

    public static int a(String str) {
        if (c(str)) {
            return 0;
        }
        return R.string.invaild_email;
    }

    public static int b(String str) {
        if (e(str)) {
            return 0;
        }
        return R.string.error_signup_username_format;
    }

    public static boolean c(String str) {
        if (TextUtils.isEmpty(str)) {
            return false;
        }
        return net.fusionapp.b.a.b.a().b(str);
    }

    public static boolean d(String str) {
        return str != null && str.trim().length() > 5 && str.trim().length() < 16;
    }

    public static boolean e(String str) {
        if (TextUtils.isEmpty(str)) {
            return false;
        }
        return str.matches("^(?![0-9]+$)[a-zA-Z0-9]{4,15}$");
    }

    public static boolean f(String str) {
        return !TextUtils.isEmpty(str) && str.length() >= 3;
    }

    public static a g(String str) {
        return str.contains("@") ? a.EMAIL : a.USER_NAME;
    }
}
