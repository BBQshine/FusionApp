package net.fusionapp.core;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.Settings;
import android.widget.Toast;

import net.fusionapp.R;

/**
 * Storage compatibility for targetSdk 34.
 *
 * <p>On Android 11+, READ_EXTERNAL_STORAGE / WRITE_EXTERNAL_STORAGE cannot
 * grant the broad shared-storage access this app used to rely on. Request the
 * system's "All files access" special permission instead. On Android 10 and
 * below the legacy AndPermission runtime request is still used.</p>
 */
public final class StorageAccessCompat {
    private StorageAccessCompat() {
    }

    /**
     * @return true if this method already handled (or superseded) the storage
     * permission request for this device; false means MainActivity should
     * continue with its original legacy AndPermission flow.
     */
    public static boolean requestIfNeeded(Activity activity) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            return false;
        }
        if (Environment.isExternalStorageManager()) {
            // Legacy READ/WRITE is obsolete on API 30+ and would report denied.
            return true;
        }
        Intent appSettings = new Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION);
        appSettings.setData(Uri.parse("package:" + activity.getPackageName()));
        try {
            activity.startActivity(appSettings);
        } catch (Throwable first) {
            try {
                activity.startActivity(new Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION));
            } catch (Throwable second) {
                Toast.makeText(activity, R.string.storage_all_files_permission_unavailable,
                        Toast.LENGTH_LONG).show();
                // Let the old path try (it will at least surface the original
                // rationale/denied dialog on unusual devices without Settings).
                return false;
            }
        }
        Toast.makeText(activity, R.string.storage_all_files_permission_hint,
                Toast.LENGTH_LONG).show();
        return true;
    }

    /**
     * Replacement for AndPermission.isAllGranted(activity, READ/WRITE) used by
     * MainActivity's startup gate. On Android 11+ READ/WRITE report denied even
     * after the user granted All Files Access, so the gate must query the
     * special access state instead. On older Android versions keep the normal
     * runtime-permission check.
     */
    public static boolean hasStorageAccess(Activity activity, String[][] permissions) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return Environment.isExternalStorageManager();
        }
        return com.yanzhenjie.permission.b.c(activity, permissions);
    }
}
