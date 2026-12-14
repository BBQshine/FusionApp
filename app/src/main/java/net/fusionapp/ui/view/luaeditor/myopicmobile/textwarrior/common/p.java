package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

/* compiled from: TextBufferCache.java */
/* loaded from: classes2.dex */
public class p {
    private m[] a;

    public p() {
        m[] mVarArr = new m[4];
        this.a = mVarArr;
        mVarArr[0] = new m(0, 0);
        for (int i2 = 1; i2 < 4; i2++) {
            this.a[i2] = new m(-1, -1);
        }
    }

    private void c(int i2, int i3) {
        e(3);
        this.a[1] = new m(i2, i3);
    }

    private void e(int i2) {
        if (i2 == 0) {
            return;
        }
        m mVar = this.a[i2];
        while (i2 > 1) {
            m[] mVarArr = this.a;
            mVarArr[i2] = mVarArr[i2 - 1];
            i2--;
        }
        this.a[1] = mVar;
    }

    private boolean f(int i2, int i3) {
        for (int i4 = 1; i4 < 4; i4++) {
            if (this.a[i4].a() == i2) {
                this.a[i4].d(i3);
                return true;
            }
        }
        return false;
    }

    public m a(int i2) {
        int i3 = Integer.MAX_VALUE;
        int i4 = 0;
        for (int i5 = 0; i5 < 4; i5++) {
            int abs = Math.abs(i2 - this.a[i5].b());
            if (abs < i3) {
                i4 = i5;
                i3 = abs;
            }
        }
        m mVar = this.a[i4];
        e(i4);
        return mVar;
    }

    public m b(int i2) {
        int i3 = Integer.MAX_VALUE;
        int i4 = 0;
        for (int i5 = 0; i5 < 4; i5++) {
            int abs = Math.abs(i2 - this.a[i5].a());
            if (abs < i3) {
                i4 = i5;
                i3 = abs;
            }
        }
        m mVar = this.a[i4];
        e(i4);
        return mVar;
    }

    protected final void d(int i2) {
        for (int i3 = 1; i3 < 4; i3++) {
            if (this.a[i3].b() >= i2) {
                this.a[i3] = new m(-1, -1);
            }
        }
    }

    public void g(int i2, int i3) {
        if (i2 > 0 && !f(i2, i3)) {
            c(i2, i3);
        }
    }
}
