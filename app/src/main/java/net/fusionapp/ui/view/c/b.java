package net.fusionapp.ui.view.c;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.ColorDrawable;
import net.fusionapp.ui.view.c.g.d;

/* compiled from: ColorCircleDrawable.java */
/* loaded from: classes2.dex */
public class b extends ColorDrawable {
    private float a;
    private Paint b;
    private Paint c;
    private Paint d;

    public b(int i2) {
        super(i2);
        d.b c = net.fusionapp.ui.view.c.g.d.c();
        c.e(Paint.Style.STROKE);
        c.d(this.a);
        c.b(-6381922);
        this.b = c.a();
        d.b c2 = net.fusionapp.ui.view.c.g.d.c();
        c2.e(Paint.Style.FILL);
        c2.b(0);
        this.c = c2.a();
        d.b c3 = net.fusionapp.ui.view.c.g.d.c();
        c3.c(net.fusionapp.ui.view.c.g.d.b(26));
        this.d = c3.a();
    }

    @Override // android.graphics.drawable.ColorDrawable, android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        canvas.drawColor(0);
        float width = canvas.getWidth() / 2.0f;
        float f2 = width / 8.0f;
        this.a = f2;
        this.b.setStrokeWidth(f2);
        this.c.setColor(getColor());
        canvas.drawCircle(width, width, width - this.a, this.d);
        canvas.drawCircle(width, width, width - this.a, this.c);
        canvas.drawCircle(width, width, width - this.a, this.b);
    }

    @Override // android.graphics.drawable.ColorDrawable
    public void setColor(int i2) {
        super.setColor(i2);
        invalidateSelf();
    }
}
