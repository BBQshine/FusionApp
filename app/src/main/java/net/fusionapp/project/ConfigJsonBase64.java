package net.fusionapp.project;

import android.content.Context;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Optional packaging transforms for page, application and theme JSON files.
 * Works only on the copied build_temp assets, never on the user's project directory.
 */
public final class ConfigJsonBase64 {

    public static final String PREF_KEY = "config_json_base64";
    public static final String PREF_KEY_PROJECT = ProjectBuildConfig.KEY_PROJECT_BASE64;
    private static final String TAG = "FusionBuild";
    private static final String CONTROL_JSON = "control.json";
    private static final String VIEW_JSON = "view.json";
    private static final String APP_JSON = "app.json";
    private static final String THEME_DIR = "theme";

    private ConfigJsonBase64() {
    }

    /**
     * When the build switch is enabled, Base64-encode every control.json and
     * view.json below the copied assets directory. Plain JSON is encoded as raw
     * bytes so decoding reproduces the original UTF-8 content exactly.
     */
    public static int encodeBuildAssets(Context context, File assetsDir) {
        if (context == null || assetsDir == null) {
            return 0;
        }
        if (!ProjectBuildConfig.isActive(PREF_KEY)) {
            return 0;
        }
        try {
            int count = encodeTree(assetsDir.getCanonicalFile());
            Log.i(TAG, "config_json_base64: encoded " + count + " config file(s) for packaging");
            ProjectBuildEvents.log("配置 Base64 编码：已处理 " + count + " 个配置文件");
            return count;
        } catch (Throwable error) {
            Log.e(TAG, "config_json_base64: packaging encode failed", error);
            return 0;
        }
    }

    /**
     * Independent switch for project-level JSON: only the root app.json and
     * JSON files below the theme directory. Theme files are Base64-encoded as
     * raw bytes so decoding restores the original text exactly.
     */
    public static int encodeProjectBuildAssets(Context context, File assetsDir) {
        if (context == null || assetsDir == null) {
            return 0;
        }
        if (!ProjectBuildConfig.isActive(PREF_KEY_PROJECT)) {
            return 0;
        }
        try {
            File root = assetsDir.getCanonicalFile();
            int count = 0;
            File appConfig = new File(root, APP_JSON);
            if (appConfig.isFile()) {
                count += encodeFile(appConfig);
            }
            count += encodeThemeJson(new File(root, THEME_DIR));
            Log.i(TAG, "app_theme_json_base64: encoded " + count
                    + " project config file(s) for packaging");
            ProjectBuildEvents.log("应用与主题 Base64 编码：已处理 " + count
                    + " 个 JSON 文件（app.json、theme）");
            return count;
        } catch (Throwable error) {
            Log.e(TAG, "app_theme_json_base64: packaging encode failed", error);
            return 0;
        }
    }

    private static int encodeThemeJson(File dir) throws IOException {
        if (!dir.isDirectory()) {
            return 0;
        }
        int count = 0;
        File[] children = dir.listFiles();
        if (children == null) {
            return 0;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                count += encodeThemeJson(child);
            } else if (child.getName().endsWith(".json")) {
                count += encodeFile(child);
            }
        }
        return count;
    }

    private static int encodeTree(File dir) throws IOException {
        if (!dir.isDirectory()) {
            return 0;
        }
        int count = 0;
        File[] children = dir.listFiles();
        if (children == null) {
            return 0;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                count += encodeTree(child);
            } else if (isConfigName(child.getName())) {
                count += encodeFile(child);
            }
        }
        return count;
    }

    private static boolean isConfigName(String name) {
        return CONTROL_JSON.equals(name) || VIEW_JSON.equals(name);
    }

    private static int encodeFile(File file) throws IOException {
        byte[] raw = readAll(file);
        if (!looksLikePlainJson(raw)) {
            // Already encoded (or not a JSON object/array): keep it single-pass.
            return 0;
        }
        String encoded = Base64.encodeToString(raw, Base64.NO_WRAP);
        try (FileOutputStream out = new FileOutputStream(file, false)) {
            out.write(encoded.getBytes(StandardCharsets.US_ASCII));
        }
        return 1;
    }

    private static boolean looksLikePlainJson(byte[] data) {
        int i = 0;
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF
                && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            i = 3;
        }
        while (i < data.length && (data[i] == ' ' || data[i] == '\t'
                || data[i] == '\r' || data[i] == '\n')) {
            i++;
        }
        return i < data.length && (data[i] == '{' || data[i] == '[');
    }

    private static byte[] readAll(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        }
    }
}
