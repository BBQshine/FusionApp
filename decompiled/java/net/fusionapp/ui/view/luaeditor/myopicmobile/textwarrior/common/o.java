package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import java.util.List;
import java.util.Vector;

/* compiled from: TextBuffer.java */
/* loaded from: classes2.dex */
public class o implements CharSequence {
    protected char[] d;

    /* renamed from: e, reason: collision with root package name */
    protected int f2832e;

    /* renamed from: f, reason: collision with root package name */
    protected int f2833f;

    /* renamed from: g, reason: collision with root package name */
    protected int f2834g;

    /* renamed from: h, reason: collision with root package name */
    private int f2835h;

    /* renamed from: i, reason: collision with root package name */
    private p f2836i;

    /* renamed from: j, reason: collision with root package name */
    private q f2837j;

    /* renamed from: k, reason: collision with root package name */
    protected List<m> f2838k;

    public o() {
        char[] cArr = new char[51];
        this.d = cArr;
        cArr[50] = 65535;
        this.f2835h = 1;
        this.f2832e = 0;
        this.f2833f = 50;
        this.f2834g = 1;
        this.f2836i = new p();
        this.f2837j = new q(this);
    }

    private int b(int i2, int i3) {
        int i4 = 0;
        for (int i5 = i2; i5 < i2 + i3; i5++) {
            if (this.d[i5] == '\n') {
                i4++;
            }
        }
        return i4;
    }

    private int e(int i2, int i3, int i4) {
        int u = u(i4);
        TextWarriorException.a(t(i4), "findCharOffsetBackward: Invalid startingOffset given");
        while (i3 < i2) {
            char[] cArr = this.d;
            if (u >= cArr.length) {
                break;
            }
            if (cArr[u] == '\n') {
                i3++;
            }
            u++;
            if (u == this.f2832e) {
                u = this.f2833f;
            }
        }
        if (i3 != i2) {
            return -1;
        }
        return y(u);
    }

    private int f(int i2, int i3, int i4) {
        if (i2 == 0) {
            return 0;
        }
        TextWarriorException.a(t(i4), "findCharOffsetBackward: Invalid startOffset given");
        int u = u(i4);
        while (i3 > i2 - 1 && u >= 0) {
            if (u == this.f2833f) {
                u = this.f2832e;
            }
            u--;
            if (this.d[u] == '\n') {
                i3--;
            }
        }
        if (u >= 0) {
            return y(u) + 1;
        }
        TextWarriorException.a(false, "findCharOffsetBackward: Invalid cache entry or line arguments");
        return -1;
    }

    private m h(int i2) {
        int size = this.f2838k.size();
        int i3 = 0;
        for (int i4 = 0; i4 < size; i4++) {
            int a = this.f2838k.get(i4).a();
            i3 += a;
            if (i3 >= i2) {
                return new m(i4, i3 - a);
            }
        }
        return new m(0, 0);
    }

    private m i(int i2) {
        int size = this.f2838k.size();
        int i3 = 0;
        for (int i4 = 0; i4 < size; i4++) {
            int a = this.f2838k.get(i4).a();
            i3 += a;
            if (i3 > i2) {
                return new m(i4, i3 - a);
            }
        }
        return new m(0, 0);
    }

    public static int v(int i2) {
        long j2 = i2 + 50 + 1;
        if (j2 < 2147483647L) {
            return (int) j2;
        }
        return -1;
    }

    private void w(int i2, int i3) {
        m mVar = this.f2838k.get(h(i2).a());
        mVar.c(mVar.a() + i3);
    }

    private void x(int i2, int i3) {
        if (length() == 0) {
            clearSpans();
            return;
        }
        m i4 = i(i2);
        if (i3 == 1) {
            m mVar = this.f2838k.get(i4.a());
            if (mVar.a() > 1) {
                mVar.c(mVar.a() - 1);
                return;
            } else {
                this.f2838k.remove(i4.a());
                return;
            }
        }
        int b = i2 - i4.b();
        m mVar2 = this.f2838k.get(i4.a());
        if (mVar2.a() > b) {
            mVar2.c(mVar2.a() - b);
        } else {
            this.f2838k.remove(i4.a());
        }
        int i5 = i3 - b;
        if (i5 > 0) {
            for (int a = i4.a(); a >= 0; a--) {
                m mVar3 = this.f2838k.get(a);
                int a2 = mVar3.a();
                if (i5 <= a2) {
                    mVar3.c(mVar3.a() - i5);
                    return;
                } else {
                    i5 -= a2;
                    this.f2838k.remove(a);
                }
            }
        }
    }

    public synchronized void A(char[] cArr, int i2, int i3) {
        this.d = cArr;
        p(i2);
        this.f2834g = i3;
        this.f2835h = 1;
    }

    public void B(List<m> list) {
        this.f2838k = list;
    }

    protected final void C(int i2) {
        while (true) {
            int i3 = this.f2832e;
            if (i3 <= i2) {
                return;
            }
            int i4 = this.f2833f - 1;
            this.f2833f = i4;
            int i5 = i3 - 1;
            this.f2832e = i5;
            char[] cArr = this.d;
            cArr[i4] = cArr[i5];
        }
    }

    protected final void D(int i2) {
        while (true) {
            int i3 = this.f2833f;
            if (i3 >= i2) {
                return;
            }
            char[] cArr = this.d;
            int i4 = this.f2832e;
            cArr[i4] = cArr[i3];
            this.f2832e = i4 + 1;
            this.f2833f = i3 + 1;
        }
    }

    synchronized void E(int i2) {
        if (i2 >= 0) {
            w(this.f2832e, i2);
            this.f2834g += b(this.f2832e, i2);
        } else {
            x(this.f2832e, 0 - i2);
            this.f2834g -= b(this.f2832e + i2, -i2);
        }
        int i3 = this.f2832e + i2;
        this.f2832e = i3;
        this.f2836i.d(y(i3 - 1) + 1);
    }

    public int F() {
        return this.f2837j.m();
    }

    public void a() {
        this.f2837j.c();
    }

    public synchronized void c(int i2, int i3, long j2, boolean z) {
        if (z) {
            this.f2837j.f(i2, i3, j2);
        }
        int i4 = i2 + i3;
        if (i4 != this.f2832e) {
            if (s(i4)) {
                C(i4);
            } else {
                D(i4 + j());
            }
        }
        for (int i5 = 0; i5 < i3; i5++) {
            int i6 = this.f2832e - 1;
            this.f2832e = i6;
            if (this.d[i6] == '\n') {
                this.f2834g--;
            }
        }
        this.f2836i.d(i2);
        x(i2, i3);
    }

    @Override // java.lang.CharSequence
    public synchronized char charAt(int i2) {
        return this.d[u(i2)];
    }

    public void clearSpans() {
        Vector vector = new Vector();
        this.f2838k = vector;
        vector.add(new m(length(), 0));
    }

    public void d() {
        this.f2837j.h();
    }

    public synchronized int g(int i2) {
        int i3;
        int i4;
        if (!t(i2)) {
            return -1;
        }
        m a = this.f2836i.a(i2);
        int a2 = a.a();
        int u = u(a.b());
        int u2 = u(i2);
        if (u2 > u) {
            i3 = -1;
            i4 = -1;
            while (u < u2) {
                char[] cArr = this.d;
                if (u >= cArr.length) {
                    break;
                }
                if (cArr[u] == '\n') {
                    a2++;
                    i4 = y(u) + 1;
                    i3 = a2;
                }
                u++;
                if (u == this.f2832e) {
                    u = this.f2833f;
                }
            }
        } else {
            i3 = -1;
            i4 = -1;
            if (u2 < u) {
                while (u > u2 && u > 0) {
                    if (u == this.f2833f) {
                        u = this.f2832e;
                    }
                    u--;
                    if (this.d[u] == '\n') {
                        i4 = y(u) + 1;
                        i3 = a2;
                        a2--;
                    }
                }
            }
        }
        if (u != u2) {
            return -1;
        }
        if (i3 != -1) {
            this.f2836i.g(i3, i4);
        }
        return a2;
    }

    protected final int j() {
        return this.f2833f - this.f2832e;
    }

    char[] k(int i2) {
        char[] cArr = new char[i2];
        for (int i3 = 0; i3 < i2; i3++) {
            cArr[i3] = this.d[this.f2832e + i3];
        }
        return cArr;
    }

    public synchronized int l(int i2) {
        if (i2 < 0) {
            return -1;
        }
        m b = this.f2836i.b(i2);
        int a = b.a();
        int b2 = b.b();
        if (i2 > a) {
            b2 = e(i2, a, b2);
        } else if (i2 < a) {
            b2 = f(i2, a, b2);
        }
        if (b2 >= 0) {
            this.f2836i.g(i2, b2);
        }
        return b2;
    }

    @Override // java.lang.CharSequence
    public int length() {
        return n() - 1;
    }

    public List<m> m() {
        return this.f2838k;
    }

    public final synchronized int n() {
        return this.d.length - j();
    }

    protected void o(int i2) {
        int i3 = i2 + (this.f2835h * 50);
        char[] cArr = new char[this.d.length + i3];
        for (int i4 = 0; i4 < this.f2832e; i4++) {
            cArr[i4] = this.d[i4];
        }
        int i5 = this.f2833f;
        while (true) {
            char[] cArr2 = this.d;
            if (i5 >= cArr2.length) {
                this.f2833f += i3;
                this.d = cArr;
                this.f2835h <<= 1;
                return;
            }
            cArr[i5 + i3] = cArr2[i5];
            i5++;
        }
    }

    protected void p(int i2) {
        char[] cArr = this.d;
        int length = cArr.length - 1;
        int i3 = length - 1;
        cArr[length] = 65535;
        for (int i4 = i2 - 1; i4 >= 0; i4--) {
            char[] cArr2 = this.d;
            cArr2[i3] = cArr2[i4];
            i3--;
        }
        this.f2832e = 0;
        this.f2833f = i3 + 1;
    }

    public synchronized void q(char[] cArr, int i2, long j2, boolean z) {
        if (z) {
            this.f2837j.g(i2, cArr.length, j2);
        }
        int u = u(i2);
        if (u != this.f2833f) {
            if (s(u)) {
                C(u);
            } else {
                D(u);
            }
        }
        if (cArr.length >= j()) {
            o(cArr.length - j());
        }
        for (int i3 = 0; i3 < cArr.length; i3++) {
            if (cArr[i3] == '\n') {
                this.f2834g++;
            }
            char[] cArr2 = this.d;
            int i4 = this.f2832e;
            cArr2[i4] = cArr[i3];
            this.f2832e = i4 + 1;
        }
        this.f2836i.d(i2);
        w(i2, cArr.length);
    }

    public boolean r() {
        return this.f2837j.i();
    }

    protected final boolean s(int i2) {
        return i2 < this.f2832e;
    }

    @Override // java.lang.CharSequence
    public synchronized CharSequence subSequence(int i2, int i3) {
        if (t(i2) && i3 > 0) {
            if (i2 + i3 > n()) {
                i3 = n() - i2;
            }
            int u = u(i2);
            char[] cArr = new char[i3];
            for (int i4 = 0; i4 < i3; i4++) {
                cArr[i4] = this.d[u];
                u++;
                if (u == this.f2832e) {
                    u = this.f2833f;
                }
            }
            return new String(cArr);
        }
        return new String();
    }

    public final synchronized boolean t(int i2) {
        boolean z;
        if (i2 >= 0) {
            z = i2 < n();
        }
        return z;
    }

    @Override // java.lang.CharSequence
    public String toString() {
        int n = n();
        StringBuffer stringBuffer = new StringBuffer();
        for (int i2 = 0; i2 < n; i2++) {
            char charAt = charAt(i2);
            if (charAt == 65535) {
                break;
            }
            stringBuffer.append(charAt);
        }
        return new String(stringBuffer);
    }

    protected final int u(int i2) {
        return s(i2) ? i2 : i2 + j();
    }

    protected final int y(int i2) {
        return s(i2) ? i2 : i2 - j();
    }

    public int z() {
        return this.f2837j.k();
    }
}
