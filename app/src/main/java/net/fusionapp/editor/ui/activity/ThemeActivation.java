package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.util.Log;

import net.fusionapp.core.util.FileUtil;

import java.io.File;

/**
 * Called from the theme editor's theme-switch handler. The theme editor used
 * to switch only the file being edited while app.json kept the old active
 * theme, so preview and packaging appeared to ignore the switch.
 */
public final class ThemeActivation {
    private static final String TAG = "ThemeActivation";

    private ThemeActivation() {
    }

    public static void onThemeSelected(Activity activity, File themeDir, String themeName) {
        if (themeName == null || themeName.isEmpty()) {
            return;
        }
        try {
            if (activity instanceof EditorActivity) {
                ((EditorActivity) activity).applyThemeFromEditor(themeName);
                return;
            }
            updateAppJson(themeDir, themeName);
        } catch (Throwable error) {
            Log.w(TAG, "could not activate theme " + themeName, error);
        }
    }

    private static void updateAppJson(File themeDir, String themeName) {
        File projectDir = themeDir == null ? null : themeDir.getParentFile();
        if (projectDir == null) {
            return;
        }
        File appJson = new File(projectDir, "app.json");
        if (!appJson.isFile()) {
            return;
        }
        try {
            org.json.JSONObject json = new org.json.JSONObject(FileUtil.read(appJson));
            json.put("theme", themeName);
            FileUtil.write(appJson, json.toString());
        } catch (Throwable error) {
            Log.w(TAG, "app.json theme update failed", error);
        }
    }
}
