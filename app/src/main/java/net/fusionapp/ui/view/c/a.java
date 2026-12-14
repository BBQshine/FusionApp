package net.fusionapp.ui.view.c;

import android.graphics.Color;

/* compiled from: ColorCircle.java */
/* loaded from: classes2.dex */
public class a {
    private float a;
    private float b;
    private float[] c = new float[3];
    private float[] d;

    /* renamed from: e, reason: collision with root package name */
    private int e;

    public a(float f2, float f3, float[] fArr) {
        f(f2, f3, fArr);
    }

    public int a() {
        return this.e;
    }

    public float[] b() {
        return this.c;
    }

    public float[] c(float f2) {
        if (this.d == null) {
            this.d = (float[]) this.c.clone();
        }
        float[] fArr = this.d;
        float[] fArr2 = this.c;
        fArr[0] = fArr2[0];
        fArr[1] = fArr2[1];
        fArr[2] = f2;
        return fArr;
    }

    public float d() {
        return this.a;
    }

    public float e() {
        return this.b;
    }

    public void f(float f2, float f3, float[] fArr) {
        this.a = f2;
        this.b = f3;
        float[] fArr2 = this.c;
        fArr2[0] = fArr[0];
        fArr2[1] = fArr[1];
        fArr2[2] = fArr[2];
        this.e = Color.HSVToColor(fArr2);
    }

    public double g(float f2, float f3) {
        double d = this.a - f2;
        double d2 = this.b - f3;
        return (d * d) + (d2 * d2);
    }
}
