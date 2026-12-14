package net.fusionapp.editor.bean;

import com.androlua.LuaApplication;

/* compiled from: ConfigItemBean.java */
/* loaded from: classes2.dex */
public class a implements com.chad.library.a.a.e.a {
    private int a;
    private String b;
    private int c;
    private String d;

    /* renamed from: e, reason: collision with root package name */
    private String e;

    /* renamed from: f, reason: collision with root package name */
    private boolean f;

    /* renamed from: g, reason: collision with root package name */
    private int g;

    /* renamed from: h, reason: collision with root package name */
    private String h;

    /* renamed from: i, reason: collision with root package name */
    private int i;

    public a(int i2) {
        this.a = i2;
    }

    public String a() {
        return this.h;
    }

    public String b() {
        return this.d;
    }

    public int c() {
        return this.c;
    }

    public int d() {
        return this.g;
    }

    public String e() {
        return this.b;
    }

    public int f() {
        return this.i;
    }

    public String g() {
        return this.e;
    }

    @Override // com.chad.library.a.a.e.a
    public int getItemType() {
        return this.a;
    }

    public boolean h() {
        return this.f;
    }

    public void i(boolean z) {
        this.f = z;
    }

    public void j(String str) {
        this.h = str;
    }

    public void k(String str) {
        this.d = str;
    }

    public void l(int i2) {
        this.c = i2;
    }

    public void m(int i2) {
        this.g = i2;
    }

    public void n(int i2) {
        this.i = i2;
        this.b = LuaApplication.getInstance().getResources().getString(i2);
    }

    public void o(String str) {
        this.b = str;
    }

    public void p(String str) {
        this.e = str;
    }
}
