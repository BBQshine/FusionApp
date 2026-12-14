package net.fusionapp.project.i.d;

/* compiled from: CentralEnd.java */
/* loaded from: classes2.dex */
public class a {
    public int a = 101010256;
    public short b = 0;
    public short c = 0;
    public short d;

    /* renamed from: e, reason: collision with root package name */
    public short e;

    /* renamed from: f, reason: collision with root package name */
    public int f;

    /* renamed from: g, reason: collision with root package name */
    public int g;

    /* renamed from: h, reason: collision with root package name */
    public String h;

    private void a(e eVar) {
        this.b = eVar.h();
        this.c = eVar.h();
        this.d = eVar.h();
        this.e = eVar.h();
        this.f = eVar.g();
        this.g = eVar.g();
        this.h = eVar.i(eVar.h());
    }

    public static a b(e eVar) {
        if (eVar.g() != 101010256) {
            eVar.k(eVar.d() - 4);
            return null;
        }
        a aVar = new a();
        aVar.a(eVar);
        return aVar;
    }

    public void c(f fVar) {
        fVar.f(this.a);
        fVar.g(this.b);
        fVar.g(this.c);
        fVar.g(this.d);
        fVar.g(this.e);
        fVar.f(this.f);
        fVar.f(this.g);
        fVar.g((short) this.h.length());
        fVar.h(this.h);
    }
}
