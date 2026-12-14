package net.fusionapp.ui.view.c;

import android.graphics.Color;
import androidx.core.view.ViewCompat;

/* compiled from: Utils.java */
/* loaded from: classes2.dex */
public class f {
    public static int a(float f2, int i2) {
        return (b(f2) << 24) | (i2 & ViewCompat.MEASURED_SIZE_MASK);
    }

    public static int b(float f2) {
        return Math.round(f2 * 255.0f);
    }

    public static int c(int i2, float f2) {
        float[] fArr = {0.0f, 0.0f, f2};
        Color.colorToHSV(i2, fArr);
        return Color.HSVToColor(fArr);
    }

    public static float d(int i2) {
        return Color.alpha(i2) / 255.0f;
    }

    public static String e(int i2, boolean z) {
        return String.format(z ? "#%08X" : "#%06X", Integer.valueOf(i2 & (z ? -1 : ViewCompat.MEASURED_SIZE_MASK))).toUpperCase();
    }

    public static float f(int i2) {
        float[] fArr = new float[3];
        Color.colorToHSV(i2, fArr);
        return fArr[2];
    }
}
