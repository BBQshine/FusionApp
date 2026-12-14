package net.fusionapp.ui.view.c.g;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Shader;

/* compiled from: PaintBuilder.java */
/* loaded from: classes2.dex */
public class d {

    /* compiled from: PaintBuilder.java */
    public static class b {
        private Paint a;

        public Paint a() {
            return this.a;
        }

        public b b(int i2) {
            this.a.setColor(i2);
            return this;
        }

        public b c(Shader shader) {
            this.a.setShader(shader);
            return this;
        }

        public b d(float f2) {
            this.a.setStrokeWidth(f2);
            return this;
        }

        public b e(Paint.Style style) {
            this.a.setStyle(style);
            return this;
        }

        public b f(PorterDuff.Mode mode) {
            this.a.setXfermode(new PorterDuffXfermode(mode));
            return this;
        }

        private b() {
            this.a = new Paint(1);
        }
    }

    private static Bitmap a(int i2) {
        Paint a2 = c().a();
        Bitmap createBitmap = Bitmap.createBitmap(i2, i2, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(createBitmap);
        int round = Math.round(i2 / 2.0f);
        for (int i3 = 0; i3 < 2; i3++) {
            for (int i4 = 0; i4 < 2; i4++) {
                if ((i3 + i4) % 2 == 0) {
                    a2.setColor(-1);
                } else {
                    a2.setColor(-3092272);
                }
                canvas.drawRect(i3 * round, i4 * round, (i3 + 1) * round, r12 * round, a2);
            }
        }
        return createBitmap;
    }

    public static Shader b(int i2) {
        Bitmap a2 = a(Math.max(8, (i2 / 2) * 2));
        Shader.TileMode tileMode = Shader.TileMode.REPEAT;
        return new BitmapShader(a2, tileMode, tileMode);
    }

    public static b c() {
        return new b();
    }
}
