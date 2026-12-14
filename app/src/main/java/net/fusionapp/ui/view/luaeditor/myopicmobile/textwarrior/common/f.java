package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import java.util.List;
import net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.e;

/* compiled from: DocumentProvider.java */
/* loaded from: classes2.dex */
public class f implements CharSequence {
    private int d = 0;

    /* renamed from: e, reason: collision with root package name */
    private final e e;

    public f(e.a aVar) {
        this.e = new e(aVar);
    }

    public void a() {
        this.e.H();
    }

    public void b() {
        this.e.a();
    }

    public void c(int i2, int i3, long j2) {
        if (!this.e.t(i2) || i3 <= 0) {
            return;
        }
        this.e.c(i2, Math.min(i3, this.e.n() - i2), j2, true);
    }

    @Override // java.lang.CharSequence
    public char charAt(int i2) {
        if (this.e.t(i2)) {
            return this.e.charAt(i2);
        }
        return (char) 0;
    }

    public void clearSpans() {
        this.e.clearSpans();
    }

    public void d(int i2, long j2) {
        if (this.e.t(i2)) {
            this.e.c(i2, 1, j2, true);
        }
    }

    public int e() {
        return this.e.n();
    }

    public void f() {
        this.e.d();
    }

    public int g(int i2) {
        return this.e.g(i2);
    }

    public int h(int i2) {
        return this.e.K(i2);
    }

    public int i(int i2) {
        return this.e.l(i2);
    }

    public String j(int i2) {
        return this.e.L(i2);
    }

    public int k() {
        return this.e.M();
    }

    public int l(int i2) {
        return this.e.N(i2);
    }

    @Override // java.lang.CharSequence
    public int length() {
        return this.e.length();
    }

    public int m(int i2) {
        return this.e.O(i2);
    }

    public List<m> n() {
        return this.e.m();
    }

    public boolean o() {
        int i2 = this.d;
        return i2 >= 0 && i2 < this.e.n();
    }

    public void p(char c, int i2, long j2) {
        if (this.e.t(i2)) {
            this.e.q(new char[]{c}, i2, j2, true);
        }
    }

    public void q(char[] cArr, int i2, long j2) {
        if (!this.e.t(i2) || cArr.length == 0) {
            return;
        }
        this.e.q(cArr, i2, j2, true);
    }

    public boolean r() {
        return this.e.r();
    }

    public boolean s() {
        return this.e.R();
    }

    @Override // java.lang.CharSequence
    public CharSequence subSequence(int i2, int i3) {
        return this.e.subSequence(i2, i3);
    }

    public char t() {
        char charAt = this.e.charAt(this.d);
        this.d++;
        return charAt;
    }

    @Override // java.lang.CharSequence
    public String toString() {
        return this.e.toString();
    }

    public int u() {
        return this.e.z();
    }

    public int v(int i2) {
        if (this.e.t(i2)) {
            this.d = i2;
        } else {
            this.d = -1;
        }
        return this.d;
    }

    public void w(List<m> list) {
        this.e.B(list);
    }

    public void x(boolean z) {
        this.e.V(z);
    }

    public int y() {
        return this.e.F();
    }

    public f(e eVar) {
        this.e = eVar;
    }

    public f(f fVar) {
        this.e = fVar.e;
    }
}
