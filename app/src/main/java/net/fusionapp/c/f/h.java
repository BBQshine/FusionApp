package net.fusionapp.c.f;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.util.TypedValue;
import com.androlua.LuaApplication;
import net.fusionapp.R;
import net.fusionapp.g.v;

/* compiled from: UIExt.kt */
/* loaded from: classes2.dex */
public final class h {
    public static final int a(Activity activity) {
        kotlin.z.c.i.e(activity, "$this$colorAccent");
        TypedArray obtainStyledAttributes = activity.obtainStyledAttributes(new TypedValue().data, new int[]{R.attr.colorAccent});
        kotlin.z.c.i.d(obtainStyledAttributes, "this.obtainStyledAttribu…ayOf(R.attr.colorAccent))");
        int color = obtainStyledAttributes.getColor(0, 0);
        obtainStyledAttributes.recycle();
        return color;
    }

    public static final ColorStateList b(int i2) {
        ColorStateList valueOf = ColorStateList.valueOf(i2);
        kotlin.z.c.i.d(valueOf, "ColorStateList.valueOf(this)");
        return valueOf;
    }

    public static final int c(int i2) {
        return v.b(LuaApplication.getInstance(), i2);
    }
}
