package net.fusionapp.ui.view.c.h;

import java.util.ArrayList;
import java.util.List;

/* compiled from: AbsColorWheelRenderer.java */
/* loaded from: classes2.dex */
public abstract class a implements c {
    protected b a;
    protected List<net.fusionapp.ui.view.c.a> b = new ArrayList();

    @Override // net.fusionapp.ui.view.c.h.c
    public b a() {
        if (this.a == null) {
            this.a = new b();
        }
        return this.a;
    }

    @Override // net.fusionapp.ui.view.c.h.c
    public List<net.fusionapp.ui.view.c.a> b() {
        return this.b;
    }

    @Override // net.fusionapp.ui.view.c.h.c
    public void c(b bVar) {
        this.a = bVar;
        this.b.clear();
    }

    protected int e(float f2, float f3) {
        return Math.max(1, (int) ((3.063052912151454d / Math.asin(f3 / f2)) + 0.5d));
    }

    protected int f() {
        return Math.round(this.a.e * 255.0f);
    }
}
