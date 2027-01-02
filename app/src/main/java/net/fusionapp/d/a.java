package net.fusionapp.d;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.fragment.app.Fragment;

import com.icon.designer.IconLibraryActivity;

import java.io.File;
import java.util.Objects;

/**
 * Icon-picker launch helper, restored from fusionapp-libs.jar (net.fusionapp.d.a)
 * so it no longer calls the legacy com.icon.designer replacement through the
 * obfuscated jar class. The legacy class loaded kotlinx.coroutines.a0, which is
 * not present after the MD3 dependency strip, causing NoClassDefFoundError.
 *
 * <p>Public API and intent contract (EXTRA "choice_mode_enabled" = true,
 * result key "icon_file_key") are unchanged; requests now target
 * {@link IconLibraryActivity} directly.</p>
 */
public class a {

    private Activity a;
    private Fragment b;
    private int c = -1;

    private a(Activity activity) {
        this.a = activity;
    }

    private a(Fragment fragment) {
        this.b = fragment;
    }

    public static boolean a(File file) {
        return file.getAbsolutePath().contains(
                net.fusionapp.devutil.library.f.f().h().getAbsolutePath());
    }

    public static Intent b(File file) {
        Intent intent = new Intent();
        intent.putExtra("icon_file_key", file.getAbsolutePath());
        return intent;
    }

    public static File c(Intent intent) {
        String path = intent.getStringExtra("icon_file_key");
        Objects.requireNonNull(path);
        return new File(path);
    }

    public static a f(Activity activity) {
        return new a(activity);
    }

    public static a g(Fragment fragment) {
        return new a(fragment);
    }

    public a d(int requestCode) {
        this.c = requestCode;
        return this;
    }

    public void e() {
        if (c == -1) {
            return;
        }
        if (b != null) {
            b.startActivityForResult(iconLibraryIntent(b.getContext()), c);
            return;
        }
        a.startActivityForResult(iconLibraryIntent(a), c);
    }

    private static Intent iconLibraryIntent(Context context) {
        return new Intent(context, IconLibraryActivity.class)
                .putExtra(IconLibraryActivity.EXTRA_CHOICE_MODE, true);
    }
}
