package net.fusionapp.update;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;

import androidx.preference.PreferenceManager;

/** Persistent settings and release bookkeeping for the IDE GitHub updater. */
public final class UpdatePreferences {

    public static final String KEY_AUTO_CHECK = "check_updates";
    public static final String KEY_SKIPPED_TAG = "update_skipped_tag";

    // Only honoured by debuggable builds so the update UI can be exercised
    // against the real GitHub release before the next public release exists.
    private static final String KEY_DEBUG_VERSION_CODE = "debug_update_version_code";
    private static final String KEY_DEBUG_VERSION_NAME = "debug_update_version_name";
    private static final String KEY_DEBUG_ASSET_URL = "debug_update_asset_url";
    private static final String KEY_DEBUG_ASSET_NAME = "debug_update_asset_name";
    private static final String KEY_DEBUG_ASSET_SIZE = "debug_update_asset_size";

    private UpdatePreferences() {
    }

    public static SharedPreferences prefs(Context context) {
        return PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean isAutoCheckEnabled(Context context) {
        try {
            return prefs(context).getBoolean(KEY_AUTO_CHECK, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static String skippedTag(Context context) {
        try {
            String value = prefs(context).getString(KEY_SKIPPED_TAG, "");
            return value == null ? "" : value;
        } catch (Throwable ignored) {
            return "";
        }
    }

    public static void skipTag(Context context, String tag) {
        if (tag == null) {
            return;
        }
        prefs(context).edit().putString(KEY_SKIPPED_TAG, tag).apply();
    }

    static boolean isDebuggable(Context context) {
        return (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0;
    }

    static int currentVersionCode(Context context) {
        int real = 0;
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            real = info.versionCode;
        } catch (Throwable ignored) {
        }
        if (isDebuggable(context)) {
            int override = prefs(context).getInt(KEY_DEBUG_VERSION_CODE, 0);
            if (override > 0) {
                return override;
            }
        }
        return real;
    }

    static String currentVersionName(Context context) {
        String real = "";
        try {
            PackageInfo info = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            real = info.versionName == null ? "" : info.versionName;
        } catch (Throwable ignored) {
        }
        if (isDebuggable(context)) {
            String override = prefs(context).getString(KEY_DEBUG_VERSION_NAME, "");
            if (override != null && !override.isEmpty()) {
                return override;
            }
        }
        return real;
    }

    static String debugAssetUrl(Context context) {
        if (!isDebuggable(context)) {
            return "";
        }
        String value = prefs(context).getString(KEY_DEBUG_ASSET_URL, "");
        return value == null ? "" : value.trim();
    }

    static String debugAssetName(Context context) {
        if (!isDebuggable(context)) {
            return "";
        }
        String value = prefs(context).getString(KEY_DEBUG_ASSET_NAME, "");
        return value == null ? "" : value.trim();
    }

    static long debugAssetSize(Context context) {
        if (!isDebuggable(context)) {
            return 0L;
        }
        return prefs(context).getLong(KEY_DEBUG_ASSET_SIZE, 0L);
    }
}
