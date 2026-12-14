package net.fusionapp.ui.view.c.h;

import android.graphics.Color;
import android.graphics.Paint;

/* compiled from: SimpleColorWheelRenderer.java */
/* loaded from: classes2.dex */
public class e extends a {
    private Paint c = net.fusionapp.ui.view.c.g.d.c().a();
    private float[] d = new float[3];

    @Override // net.fusionapp.ui.view.c.h.c
    public void d() {
        int size = this.b.size();
        float width = this.a.g.getWidth() / 2.0f;
        b bVar = this.a;
        int i2 = bVar.a;
        float f2 = bVar.b;
        int i3 = 0;
        for (int i4 = 0; i4 < i2; i4++) {
            float f3 = (i4 / (i2 - 1)) * f2;
            float f4 = this.a.c;
            int e2 = e(f3, f4);
            int i5 = 0;
            while (i5 < e2) {
                double d = e2;
                int i6 = i2;
                double d2 = ((i5 * 6.283185307179586d) / d) + ((3.141592653589793d / d) * ((i4 + 1) % 2));
                double d3 = f3;
                float cos = ((float) (Math.cos(d2) * d3)) + width;
                float sin = ((float) (d3 * Math.sin(d2))) + width;
                float[] fArr = this.d;
                fArr[0] = (float) ((d2 * 180.0d) / 3.141592653589793d);
                fArr[1] = f3 / f2;
                fArr[2] = this.a.f;
                this.c.setColor(Color.HSVToColor(fArr));
                this.c.setAlpha(f());
                b bVar2 = this.a;
                bVar2.g.drawCircle(cos, sin, f4 - bVar2.d, this.c);
                if (i3 >= size) {
                    this.b.add(new net.fusionapp.ui.view.c.a(cos, sin, this.d));
                } else {
                    this.b.get(i3).f(cos, sin, this.d);
                }
                i3++;
                i5++;
                i2 = i6;
            }
        }
    }
}
