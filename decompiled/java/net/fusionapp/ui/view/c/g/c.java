package net.fusionapp.ui.view.c.g;

import net.fusionapp.ui.view.c.c;
import net.fusionapp.ui.view.c.h.e;

/* compiled from: ColorWheelRendererBuilder.java */
/* loaded from: classes2.dex */
public class c {

    /* compiled from: ColorWheelRendererBuilder.java */
    static /* synthetic */ class a {
        static final /* synthetic */ int[] a;

        static {
            int[] iArr = new int[c.EnumC0161c.values().length];
            a = iArr;
            try {
                iArr[c.EnumC0161c.CIRCLE.ordinal()] = 1;
            } catch (NoSuchFieldError unused) {
            }
            try {
                a[c.EnumC0161c.FLOWER.ordinal()] = 2;
            } catch (NoSuchFieldError unused2) {
            }
        }
    }

    public static net.fusionapp.ui.view.c.h.c a(c.EnumC0161c enumC0161c) {
        int i2 = a.a[enumC0161c.ordinal()];
        if (i2 == 1) {
            return new e();
        }
        if (i2 == 2) {
            return new net.fusionapp.ui.view.c.h.d();
        }
        throw new IllegalArgumentException("wrong WHEEL_TYPE");
    }
}
