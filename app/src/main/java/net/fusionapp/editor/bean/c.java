package net.fusionapp.editor.bean;

/* compiled from: ThemeItemBean.java */
/* loaded from: classes2.dex */
public class c implements com.chad.library.a.a.e.a {
    private int a;
    private String b;
    private String c;

    public c(int i2) {
        this.a = i2;
    }

    public String a() {
        return this.b;
    }

    public String b() {
        return this.c;
    }

    public void c(String str) {
        this.b = str;
    }

    public void d(String str) {
        this.c = str;
    }

    @Override // com.chad.library.a.a.e.a
    public int getItemType() {
        return this.a;
    }
}
