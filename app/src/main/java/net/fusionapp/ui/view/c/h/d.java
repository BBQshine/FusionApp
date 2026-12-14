package net.fusionapp.ui.view.c.h;

import android.graphics.Color;
import android.graphics.Paint;

/* compiled from: FlowerColorWheelRenderer.java */
/* loaded from: classes2.dex */
public class d extends a {
    private Paint c = net.fusionapp.ui.view.c.g.d.c().a();
    private float[] d = new float[3];

    /* renamed from: e, reason: collision with root package name */
    private float e = 1.2f;

    @Override // net.fusionapp.ui.view.c.h.c
    public void d() {
        int size = this.b.size();
        float f2 = 2.0f;
        float width = this.a.g.getWidth() / 2.0f;
        b bVar = this.a;
        int i2 = bVar.a;
        float f3 = bVar.d;
        float f4 = bVar.b;
        float f5 = bVar.c;
        int i3 = 0;
        int i4 = 0;
        while (i3 < i2) {
            float f6 = i3;
            float f7 = i2;
            float f8 = (f6 / (i2 - 1)) * f4;
            float max = Math.max(1.5f + f3, (i3 == 0 ? 0.0f : ((f6 - (f7 / f2)) / f7) * this.e * f5) + f5);
            int min = Math.min(e(f8, max), i2 * 2);
            int i5 = 0;
            while (i5 < min) {
                float f9 = f5;
                int i6 = i3;
                double d = min;
                int i7 = min;
                int i8 = i5;
                double d2 = ((i5 * 6.283185307179586d) / d) + ((3.141592653589793d / d) * ((i6 + 1) % 2));
                double d3 = f8;
                float cos = ((float) (Math.cos(d2) * d3)) + width;
                float sin = ((float) (d3 * Math.sin(d2))) + width;
                float[] fArr = this.d;
                fArr[0] = (float) ((d2 * 180.0d) / 3.141592653589793d);
                fArr[1] = f8 / f4;
                fArr[2] = this.a.f;
                this.c.setColor(Color.HSVToColor(fArr));
                this.c.setAlpha(f());
                this.a.g.drawCircle(cos, sin, max - f3, this.c);
                if (i4 >= size) {
                    this.b.add(new net.fusionapp.ui.view.c.a(cos, sin, this.d));
                } else {
                    this.b.get(i4).f(cos, sin, this.d);
                }
                i4++;
                i5 = i8 + 1;
                i3 = i6;
                f5 = f9;
                min = i7;
            }
            i3++;
            f5 = f5;
            f2 = 2.0f;
        }
    }
}
