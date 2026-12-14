package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import java.util.ArrayList;
import java.util.HashMap;

/* compiled from: Language.java */
/* loaded from: classes2.dex */
public abstract class h {

    /* renamed from: j, reason: collision with root package name */
    private static final char[] f2819j = {'(', ')', '{', '}', '.', ',', ';', '=', '+', '-', '/', '*', '&', '!', '|', ':', '[', ']', '<', '>', '?', '~', '%', '^'};
    protected HashMap<String, Integer> a = new HashMap<>(0);
    protected HashMap<String, Integer> b = new HashMap<>(0);
    protected HashMap<String, String[]> c = new HashMap<>(0);
    protected HashMap<String, Integer> d = new HashMap<>(0);

    /* renamed from: e, reason: collision with root package name */
    protected HashMap<Character, Integer> f2820e = d(f2819j);

    /* renamed from: f, reason: collision with root package name */
    private ArrayList<String> f2821f = new ArrayList<>();

    /* renamed from: g, reason: collision with root package name */
    private String[] f2822g = new String[0];

    /* renamed from: h, reason: collision with root package name */
    private String[] f2823h;

    /* renamed from: i, reason: collision with root package name */
    private String[] f2824i;

    private HashMap<Character, Integer> d(char[] cArr) {
        HashMap<Character, Integer> hashMap = new HashMap<>(cArr.length);
        for (char c : cArr) {
            hashMap.put(Character.valueOf(c), 2);
        }
        return hashMap;
    }

    public void A(String[] strArr) {
        this.f2823h = strArr;
        this.a = new HashMap<>(strArr.length);
        for (String str : strArr) {
            this.a.put(str, 1);
        }
    }

    public void B(String[] strArr) {
        this.f2824i = strArr;
        ArrayList arrayList = new ArrayList();
        this.b = new HashMap<>(strArr.length);
        for (int i2 = 0; i2 < strArr.length; i2++) {
            if (!arrayList.contains(strArr[i2])) {
                arrayList.add(strArr[i2]);
            }
            this.b.put(strArr[i2], 3);
        }
        String[] strArr2 = new String[arrayList.size()];
        this.f2824i = strArr2;
        arrayList.toArray(strArr2);
    }

    protected void C(char[] cArr) {
        this.f2820e = d(cArr);
    }

    public void D() {
        this.f2822g = (String[]) this.f2821f.toArray(new String[this.f2821f.size()]);
    }

    public void a(String str, String[] strArr) {
        this.c.put(str, strArr);
    }

    public void b(String str) {
        if (!this.f2821f.contains(str) && !this.b.containsKey(str)) {
            this.f2821f.add(str);
        }
        this.d.put(str, 3);
    }

    public void c() {
        this.f2821f.clear();
        this.d.clear();
    }

    public String[] e(String str) {
        return this.c.get(str);
    }

    public String[] f() {
        return this.f2823h;
    }

    public String[] g() {
        return this.f2824i;
    }

    public String[] h() {
        return this.f2822g;
    }

    public final boolean i(String str) {
        return this.c.containsKey(str);
    }

    public final boolean j(String str, String str2) {
        for (String str3 : this.c.get(str)) {
            if (str3.equals(str2)) {
                return true;
            }
        }
        return false;
    }

    public boolean k(char c) {
        return c == '\"';
    }

    public boolean l(char c) {
        return c == '\'';
    }

    public boolean m(char c) {
        return c == '\\';
    }

    public final boolean n(String str) {
        return this.a.containsKey(str);
    }

    public abstract boolean o(char c);

    public boolean p(char c) {
        return false;
    }

    public abstract boolean q(char c, char c2);

    public abstract boolean r(char c, char c2);

    public abstract boolean s(char c, char c2);

    public final boolean t(String str) {
        return this.b.containsKey(str);
    }

    public final boolean u(char c) {
        return this.f2820e.containsKey(Character.valueOf(c));
    }

    public boolean v() {
        return true;
    }

    public boolean w(char c) {
        return c == '.';
    }

    public final boolean x(String str) {
        return this.d.containsKey(str);
    }

    public boolean y(char c) {
        return c == ' ' || c == '\n' || c == '\t' || c == '\r' || c == '\f' || c == 65535;
    }

    public boolean z(char c) {
        return false;
    }
}
