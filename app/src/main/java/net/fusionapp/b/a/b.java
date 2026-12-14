package net.fusionapp.b.a;

import java.io.Serializable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* compiled from: EmailValidator.java */
/* loaded from: classes2.dex */
public class b implements Serializable {
    private static final Pattern d = Pattern.compile("^(.+)@(\\S+)$");

    /* renamed from: e, reason: collision with root package name */
    private static final Pattern e = Pattern.compile("^\\[(.*)\\]$");

    /* renamed from: f, reason: collision with root package name */
    private static final Pattern f = Pattern.compile("^(((\\\\.)|[^\\s\\p{Cntrl}\\(\\)<>@,;:'\\\\\\\"\\.\\[\\]]|')+|(\"(\\\\\"|[^\"])*\"))(\\.(((\\\\.)|[^\\s\\p{Cntrl}\\(\\)<>@,;:'\\\\\\\"\\.\\[\\]]|')+|(\"(\\\\\"|[^\"])*\")))*$");

    /* renamed from: g, reason: collision with root package name */
    private static final b g = new b(false, false);
    private static final long serialVersionUID = 1705927040799295880L;
    private final boolean allowTld;
    private final a domainValidator;

    static {
        new b(false, true);
        new b(true, false);
        new b(true, true);
    }

    protected b(boolean z, boolean z2) {
        this.allowTld = z2;
        this.domainValidator = a.c(z);
    }

    public static b a() {
        return g;
    }

    public boolean b(String str) {
        if (str == null || str.endsWith(".")) {
            return false;
        }
        Matcher matcher = d.matcher(str);
        return matcher.matches() && d(matcher.group(1)) && c(matcher.group(2));
    }

    protected boolean c(String str) {
        Matcher matcher = e.matcher(str);
        if (matcher.matches()) {
            return c.a().b(matcher.group(1));
        }
        if (!this.allowTld) {
            return this.domainValidator.e(str);
        }
        if (this.domainValidator.e(str)) {
            return true;
        }
        return !str.startsWith(".") && this.domainValidator.j(str);
    }

    protected boolean d(String str) {
        if (str == null || str.length() > 64) {
            return false;
        }
        return f.matcher(str).matches();
    }
}
