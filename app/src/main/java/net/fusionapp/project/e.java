package net.fusionapp.project;

import android.app.Activity;
import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.loader.Loader;

/* compiled from: ProjectHelper.java */
/* loaded from: classes2.dex */
public class e {
    public static void a(Activity activity, String str) {
        b(activity, str, Loader.LAUNCH_PAGE);
    }

    public static void b(Activity activity, String str, String str2) {
        activity.startActivity(FusionActivity.getIntent(activity, str, str2));
    }
}
