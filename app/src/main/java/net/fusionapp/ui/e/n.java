package net.fusionapp.ui.e;

import android.app.Activity;
import net.fusionapp.R;

/* compiled from: DialogUtil.java */
/* loaded from: classes2.dex */
public class n {
    public static void a(Activity activity, String str, String str2) {
        m mVar = new m(activity);
        if (str != null) {
            mVar.G(str);
        }
        mVar.A(str2);
        mVar.E(R.string.button_ok, null);
        mVar.show();
    }
}
