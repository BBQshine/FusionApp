package net.fusionapp.crash;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;

import net.fusionapp.core.ConfigJsonBase64;
import net.fusionapp.core.ui.M3ThemeColors;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Applies the project's theme JSON palette to the Material 3 color roles of the
 * generated app before FusionActivity creates its views.
 */
public final class ThemeJsonInitializer {

    private static final String TAG = "FusionThemeJson";
    private static final Object LOCK = new Object();
    private static boolean sInstalled;

    private ThemeJsonInitializer() {
    }

    public static void install(Context context) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        if (!(appContext instanceof Application)) {
            return;
        }
        synchronized (LOCK) {
            if (sInstalled) {
                return;
            }
            sInstalled = true;
            ((Application) appContext).registerActivityLifecycleCallbacks(new Lifecycle());
        }
    }

    public static final class Lifecycle implements Application.ActivityLifecycleCallbacks {
        @Override
        public void onActivityPreCreated(Activity activity, Bundle savedInstanceState) {
            applyTheme(activity);
        }

        @Override
        public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            // Re-apply after the engine's runtime setTheme(AppTheme / NightAppTheme):
            // setTheme() does not refresh the navigation bar attributes that were
            // resolved from the manifest's light AppTheme.
            applyTheme(activity);
        }

        @Override
        public void onActivityStarted(Activity activity) {
        }

        @Override
        public void onActivityResumed(Activity activity) {
        }

        @Override
        public void onActivityPaused(Activity activity) {
        }

        @Override
        public void onActivityStopped(Activity activity) {
        }

        @Override
        public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
        }

        @Override
        public void onActivityDestroyed(Activity activity) {
        }
    }

    private static void applyTheme(Activity activity) {
            if (activity == null || !ConfigJsonBase64.isFusionActivity(activity)) {
                return;
            }
            try {
                Context appContext = activity.getApplicationContext();
                ConfigJsonBase64.decode(appContext);
                File root = appContext.getDir("fusion", Context.MODE_PRIVATE);
                String appText = readText(appContext, root, "app.json");
                if (appText == null) {
                    return;
                }
                String themeName = new JSONObject(appText).optString(
                        "theme", "Default_Light.json");
                if (themeName.startsWith("theme/")) {
                    themeName = themeName.substring("theme/".length());
                }
                String themeText = readText(appContext, root, "theme/" + themeName);
                if (themeText == null) {
                    themeText = readText(appContext, root, themeName);
                }
                if (themeText == null) {
                    Log.w(TAG, "theme file missing: " + themeName);
                    return;
                }
                JSONObject theme = new JSONObject(themeText);
                JSONObject colors = theme.optJSONObject("colors");
                if (colors == null) {
                    return;
                }
                String windowBackground = colors.optString("windowBackground", null);
                int background = parseColor(windowBackground,
                        theme.optBoolean("nightMode", false) ? 0xFF131318 : 0xFFFBF8FF);
                M3ThemeColors.applyNavigationBar(activity, background);
                M3ThemeColors.applyToActivity(activity,
                        colors.optString("colorAccent", null),
                        colors.optString("textColorPrimary", null),
                        colors.optString("textColorSecondary", null),
                        windowBackground,
                        theme.optBoolean("nightMode", false));
            } catch (Throwable error) {
                Log.w(TAG, "theme JSON palette skipped", error);
            }
    }

    private static int parseColor(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return android.graphics.Color.parseColor(value.trim()) | 0xFF000000;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    private static String readText(Context context, File root, String name) {
        try {
            if (root != null) {
                File file = new File(root, name);
                if (file.isFile()) {
                    try (InputStream in = new FileInputStream(file)) {
                        return new String(readAll(in), StandardCharsets.UTF_8);
                    }
                }
            }
            String asset = name.replace('\\', '/');
            if (asset.startsWith("theme/")) {
                String text = ConfigJsonBase64.readAssetText(context, asset);
                if (text != null) {
                    return text;
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "read theme JSON failed: " + name, error);
        }
        return null;
    }

    private static byte[] readAll(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }
}
