package net.fusionapp.devutil.apireader;

/* compiled from: ClassDetailsActivity.kt */
/* loaded from: classes2.dex */
public final class j {
    private CharSequence b;
    private CharSequence a = "";
    private int c = -1;
    private m d = m.NORMAL;

    public final CharSequence a() {
        return this.b;
    }

    public final int b() {
        return this.c;
    }

    public final m c() {
        return this.d;
    }

    public final CharSequence d() {
        return this.a;
    }

    public final void e(CharSequence charSequence) {
        this.b = charSequence;
    }

    public final void f(int i2) {
        this.c = i2;
    }

    public final void g(m mVar) {
        kotlin.z.c.i.e(mVar, "<set-?>");
        this.d = mVar;
    }

    public final void h(CharSequence charSequence) {
        kotlin.z.c.i.e(charSequence, "<set-?>");
        this.a = charSequence;
    }
}
