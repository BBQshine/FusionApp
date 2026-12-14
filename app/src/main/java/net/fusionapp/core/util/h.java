package net.fusionapp.core.util;

import android.util.Log;
import java.math.BigDecimal;

/* compiled from: MathUtils.java */
/* loaded from: classes2.dex */
public class h {
    public static double a(int i2, int i3) {
        double b = b(Double.parseDouble(String.valueOf(i3)), 100.0d, 2);
        double d = i2 * b;
        Log.d("fa2", "source:" + i2);
        Log.d("fa2", "percent:" + i3);
        Log.d("fa2", "result:" + d);
        Log.d("fa2", "percentDecimal:" + b);
        return d;
    }

    public static double b(double d, double d2, int i2) {
        if (i2 >= 0) {
            return new BigDecimal(Double.toString(d)).divide(new BigDecimal(Double.toString(d2)), i2, 4).doubleValue();
        }
        throw new IllegalArgumentException("The scale must be a positive integer or zero");
    }
}
