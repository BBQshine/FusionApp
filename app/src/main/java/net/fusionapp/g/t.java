package net.fusionapp.g;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* compiled from: TextUtils.java */
/* loaded from: classes2.dex */
public class t {
    public static boolean a(String str) {
        return Character.isUpperCase(str.charAt(0));
    }

    public static String b(String str) {
        Matcher matcher = Pattern.compile("[a-zA-Z]+").matcher(str);
        StringBuilder sb = new StringBuilder();
        while (matcher.find()) {
            sb.append(matcher.group());
        }
        return sb.toString();
    }
}
