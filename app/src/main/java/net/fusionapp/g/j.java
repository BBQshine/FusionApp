package net.fusionapp.g;

import android.content.Context;
import android.content.res.Resources;
import androidx.appcompat.app.AppCompatDelegate;

/* compiled from: DarkModeHelper.kt */
/* loaded from: classes2.dex */
public final class j {
    public static final j a = new j();

    private j() {
    }

    private final com.afollestad.rxkprefs.a<Integer> a() {
        return r.b.a().b("night_mode_key", -1);
    }

    private final int b(Context context) {
        return a().get().intValue();
    }

    private final boolean d(Context context) {
        Resources resources = context.getResources();
        kotlin.z.c.i.d(resources, "context.resources");
        return (resources.getConfiguration().uiMode & 48) == 32;
    }

    public final boolean c(Context context) {
        kotlin.z.c.i.e(context, "context");
        // 1 = explicit dark, 0 = explicit light, anything else (-1) = follow system.
        // Light stays light even when the system is dark.
        int mode = b(context);
        if (mode == 1) {
            return true;
        }
        if (mode == 0) {
            return false;
        }
        return d(context);
    }

    /** Saved mode: 1 dark, 0 light, -1 follow system. */
    public final int f() {
        return a().get().intValue();
    }

    /** Applies and persists a mode: 1 dark, 0 light, anything else follows system. */
    public final void g(int mode) {
        int saved = mode == 1 ? 1 : (mode == 0 ? 0 : -1);
        apply(saved);
        a().set(saved);
    }

    /** Applies the saved mode to AppCompat at process start. */
    public final void h() {
        apply(b(null));
    }

    private void apply(int saved) {
        if (saved == 1) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (saved == 0) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        } else {
            AppCompatDelegate.setDefaultNightMode(
                    AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        }
    }

    public final void e(boolean z) {
        // Legacy Mine-page switch entry point: keep it on the same single path as
        // the Settings page "主题模式" choice.
        g(z ? 1 : 0);
    }
}
