package net.fusionapp.core.util;

import android.graphics.Color;
import androidx.core.graphics.ColorUtils;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/* compiled from: ColorUtil.java */
/* loaded from: classes2.dex */
public class d {
    public static int a(int i2, float f2) {
        return ColorUtils.setAlphaComponent(i2, (int) (f2 * 255.0f));
    }

    public static boolean b(int i2) {
        return ((Color.red(i2) / 2) + (Color.blue(i2) / 2)) + (Color.green(i2) / 2) > 300;
    }

    public static List<Integer> c(List<String> list) {
        ArrayList arrayList = new ArrayList();
        Iterator<String> it2 = list.iterator();
        while (it2.hasNext()) {
            arrayList.add(Integer.valueOf(Color.parseColor(it2.next())));
        }
        return arrayList;
    }
}
