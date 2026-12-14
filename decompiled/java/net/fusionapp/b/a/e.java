package net.fusionapp.b.a;

import androidx.webkit.ProxyConfig;
import java.io.Serializable;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* compiled from: UrlValidator.java */
/* loaded from: classes2.dex */
public class e implements Serializable {
    private static final Pattern d = Pattern.compile("^(([^:/?#]+):)?(//([^/?#]*))?([^?#]*)(\\?([^#]*))?(#(.*))?");

    /* renamed from: e, reason: collision with root package name */
    private static final Pattern f2095e = Pattern.compile("^\\p{Alpha}[\\p{Alnum}\\+\\-\\.]*");

    /* renamed from: f, reason: collision with root package name */
    private static final Pattern f2096f = Pattern.compile("(?:\\[([0-9a-fA-F:]+)\\]|(?:(?:[a-zA-Z0-9%-._~!$&'()*+,;=]+(?::[a-zA-Z0-9%-._~!$&'()*+,;=]*)?@)?([\\p{Alnum}\\-\\.]*)))(?::(\\d*))?(.*)?");

    /* renamed from: g, reason: collision with root package name */
    private static final Pattern f2097g = Pattern.compile("^(/[-\\w:@&?=+,.!/~*'%$_;\\(\\)]*)?$");

    /* renamed from: h, reason: collision with root package name */
    private static final Pattern f2098h = Pattern.compile("^(\\S*)$");

    /* renamed from: i, reason: collision with root package name */
    private static final String[] f2099i = {ProxyConfig.MATCH_HTTP, ProxyConfig.MATCH_HTTPS, "ftp"};

    /* renamed from: j, reason: collision with root package name */
    private static final e f2100j = new e();
    private static final long serialVersionUID = 7557161713937335013L;
    private final Set<String> allowedSchemes;
    private final d authorityValidator;
    private final long options;

    public e() {
        this(null);
    }

    public static e b() {
        return f2100j;
    }

    private boolean c(long j2) {
        return (j2 & this.options) == 0;
    }

    private boolean d(long j2) {
        return (j2 & this.options) > 0;
    }

    protected int a(String str, String str2) {
        int i2 = 0;
        int i3 = 0;
        while (i2 != -1) {
            i2 = str2.indexOf(str, i2);
            if (i2 > -1) {
                i2++;
                i3++;
            }
        }
        return i3;
    }

    public boolean e(String str) {
        if (str == null) {
            return false;
        }
        Matcher matcher = d.matcher(str);
        if (!matcher.matches()) {
            return false;
        }
        String group = matcher.group(2);
        if (!j(group)) {
            return false;
        }
        String group2 = matcher.group(4);
        if ("file".equals(group) && (group2 == null || "".equals(group2))) {
            return true;
        }
        return !("file".equals(group) && group2 != null && group2.contains(":")) && f(group2) && h(matcher.group(5)) && i(matcher.group(7)) && g(matcher.group(9));
    }

    /* JADX WARN: Code restructure failed: missing block: B:37:0x0068, code lost:
    
        if (r1 <= 65535) goto L32;
     */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    protected boolean f(java.lang.String r6) {
        /*
            r5 = this;
            r0 = 0
            if (r6 != 0) goto L4
            return r0
        L4:
            net.fusionapp.b.a.d r1 = r5.authorityValidator
            r2 = 1
            if (r1 == 0) goto L10
            boolean r1 = r1.a(r6)
            if (r1 == 0) goto L10
            return r2
        L10:
            java.lang.String r6 = net.fusionapp.b.a.a.k(r6)
            java.util.regex.Pattern r1 = net.fusionapp.b.a.e.f2096f
            java.util.regex.Matcher r6 = r1.matcher(r6)
            boolean r1 = r6.matches()
            if (r1 != 0) goto L21
            return r0
        L21:
            java.lang.String r1 = r6.group(r2)
            if (r1 == 0) goto L32
            net.fusionapp.b.a.c r3 = net.fusionapp.b.a.c.a()
            boolean r1 = r3.d(r1)
            if (r1 != 0) goto L6b
            return r0
        L32:
            r1 = 2
            java.lang.String r1 = r6.group(r1)
            r3 = 8
            boolean r3 = r5.d(r3)
            net.fusionapp.b.a.a r3 = net.fusionapp.b.a.a.c(r3)
            boolean r3 = r3.e(r1)
            if (r3 != 0) goto L52
            net.fusionapp.b.a.c r3 = net.fusionapp.b.a.c.a()
            boolean r1 = r3.c(r1)
            if (r1 != 0) goto L52
            return r0
        L52:
            r1 = 3
            java.lang.String r1 = r6.group(r1)
            if (r1 == 0) goto L6b
            int r3 = r1.length()
            if (r3 <= 0) goto L6b
            int r1 = java.lang.Integer.parseInt(r1)     // Catch: java.lang.NumberFormatException -> L6a
            if (r1 < 0) goto L6a
            r3 = 65535(0xffff, float:9.1834E-41)
            if (r1 <= r3) goto L6b
        L6a:
            return r0
        L6b:
            r1 = 4
            java.lang.String r6 = r6.group(r1)
            if (r6 == 0) goto L7d
            java.lang.String r6 = r6.trim()
            int r6 = r6.length()
            if (r6 <= 0) goto L7d
            return r0
        L7d:
            return r2
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.b.a.e.f(java.lang.String):boolean");
    }

    protected boolean g(String str) {
        if (str == null) {
            return true;
        }
        return c(4L);
    }

    protected boolean h(String str) {
        if (str == null || !f2097g.matcher(str).matches()) {
            return false;
        }
        try {
            String path = new URI(null, "localhost", str, null).normalize().getPath();
            if (!path.startsWith("/../")) {
                if (!path.equals("/..")) {
                    return !c(2L) || a("//", str) <= 0;
                }
            }
        } catch (URISyntaxException unused) {
        }
        return false;
    }

    protected boolean i(String str) {
        if (str == null) {
            return true;
        }
        return f2098h.matcher(str).matches();
    }

    protected boolean j(String str) {
        if (str != null && f2095e.matcher(str).matches()) {
            return !c(1L) || this.allowedSchemes.contains(str.toLowerCase(Locale.ENGLISH));
        }
        return false;
    }

    public e(String[] strArr) {
        this(strArr, 0L);
    }

    public e(String[] strArr, long j2) {
        this(strArr, null, j2);
    }

    public e(String[] strArr, d dVar, long j2) {
        this.options = j2;
        if (d(1L)) {
            this.allowedSchemes = Collections.emptySet();
        } else {
            strArr = strArr == null ? f2099i : strArr;
            this.allowedSchemes = new HashSet(strArr.length);
            for (String str : strArr) {
                this.allowedSchemes.add(str.toLowerCase(Locale.ENGLISH));
            }
        }
        this.authorityValidator = dVar;
    }
}
