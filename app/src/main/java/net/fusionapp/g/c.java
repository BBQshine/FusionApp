package net.fusionapp.g;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.os.Looper;
import androidx.core.app.ShareCompat;
import androidx.webkit.internal.AssetHelper;
import java.text.SimpleDateFormat;
import java.util.Date;

/* compiled from: AppUtil.kt */
/* loaded from: classes2.dex */
public final class c {
    public static final c a = new c();

    private c() {
    }

    @SuppressLint({"SimpleDateFormat"})
    public final String a(long j2) {
        String format = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").format(new Date(j2));
        kotlin.z.c.i.d(format, "date");
        return format;
    }

    public final boolean b() {
        return kotlin.z.c.i.a(Looper.getMainLooper(), Looper.myLooper());
    }

    public final void c(Activity activity, String str) {
        kotlin.z.c.i.e(activity, "context");
        kotlin.z.c.i.e(str, "string");
        ShareCompat.IntentBuilder.from(activity).setText(str).setType(AssetHelper.DEFAULT_MIME_TYPE).startChooser();
    }
}
