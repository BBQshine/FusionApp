package net.fusionapp.project;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.preference.PreferenceManager;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Per-project packaging options stored inside the project itself:
 * {@code <project>/.build/build_config.json}.
 *
 * <p>Packaging runs on a worker thread; {@link #activate(ProjectBuildConfig)} publishes
 * one immutable snapshot for that run so the existing packaging passes can consult
 * the project that owns the build instead of the IDE's old global build settings.</p>
 */
public final class ProjectBuildConfig {

    public static final String DIR_NAME = ".build";
    public static final String FILE_NAME = "build_config.json";
    public static final String KEY_ENCRYPT_LUA = "encryption_lua";
    public static final String KEY_PAGE_GUARD = "page_package_guard";
    public static final String KEY_CONFIG_BASE64 = "config_json_base64";
    public static final String KEY_PROJECT_BASE64 = "app_theme_json_base64";
    public static final String KEY_RESOURCE_CLEANUP = "resource_cleanup";
    public static final String KEY_APK_PERFORMANCE = "apk_performance_optimize";
    public static final String KEY_DEX_MIGRATION = "dex_migration";
    public static final String KEY_DEX_REPARTITION = "dex_repartition";
    public static final String KEY_LUA_TO_SO = "lua_to_so";
    public static final String KEY_AUTO_INSTALL = "auto_install";

    private static final String TAG = "FusionBuildConfig";
    private static final int VERSION = 1;
    private static volatile ProjectBuildConfig active;

    public boolean encryptionLua = true;
    public boolean pagePackageGuard = true;
    public boolean configJsonBase64 = false;
    public boolean appThemeJsonBase64 = false;
    public boolean resourceCleanup = true;
    public boolean apkPerformanceOptimize = false;
    public boolean dexMigration = false;
    public boolean dexRepartition = false;
    public boolean luaToSo = false;
    public boolean autoInstall = false;

    public ProjectBuildConfig copy() {
        ProjectBuildConfig out = new ProjectBuildConfig();
        out.encryptionLua = encryptionLua;
        out.pagePackageGuard = pagePackageGuard;
        out.configJsonBase64 = configJsonBase64;
        out.appThemeJsonBase64 = appThemeJsonBase64;
        out.resourceCleanup = resourceCleanup;
        out.apkPerformanceOptimize = apkPerformanceOptimize;
        out.dexMigration = dexMigration;
        out.dexRepartition = dexRepartition;
        out.luaToSo = luaToSo;
        out.autoInstall = autoInstall;
        return out;
    }

    public boolean get(String key) {
        if (KEY_ENCRYPT_LUA.equals(key)) {
            return encryptionLua;
        }
        if (KEY_PAGE_GUARD.equals(key)) {
            return pagePackageGuard;
        }
        if (KEY_CONFIG_BASE64.equals(key)) {
            return configJsonBase64;
        }
        if (KEY_PROJECT_BASE64.equals(key)) {
            return appThemeJsonBase64;
        }
        if (KEY_RESOURCE_CLEANUP.equals(key)) {
            return resourceCleanup;
        }
        if (KEY_APK_PERFORMANCE.equals(key)) {
            return apkPerformanceOptimize;
        }
        if (KEY_DEX_MIGRATION.equals(key)) {
            return dexMigration;
        }
        if (KEY_DEX_REPARTITION.equals(key)) {
            return dexRepartition;
        }
        if (KEY_LUA_TO_SO.equals(key)) {
            return luaToSo;
        }
        if (KEY_AUTO_INSTALL.equals(key)) {
            return autoInstall;
        }
        return false;
    }

    public void set(String key, boolean value) {
        if (KEY_ENCRYPT_LUA.equals(key)) {
            encryptionLua = value;
        } else if (KEY_PAGE_GUARD.equals(key)) {
            pagePackageGuard = value;
        } else if (KEY_CONFIG_BASE64.equals(key)) {
            configJsonBase64 = value;
        } else if (KEY_PROJECT_BASE64.equals(key)) {
            appThemeJsonBase64 = value;
        } else if (KEY_RESOURCE_CLEANUP.equals(key)) {
            resourceCleanup = value;
        } else if (KEY_APK_PERFORMANCE.equals(key)) {
            apkPerformanceOptimize = value;
        } else if (KEY_DEX_MIGRATION.equals(key)) {
            dexMigration = value;
            if (!value) {
                // DEX 重新划分 requires DEX 迁移.
                dexRepartition = false;
            }
        } else if (KEY_DEX_REPARTITION.equals(key)) {
            dexRepartition = value && dexMigration;
        } else if (KEY_LUA_TO_SO.equals(key)) {
            luaToSo = value;
        } else if (KEY_AUTO_INSTALL.equals(key)) {
            autoInstall = value;
        }
    }

    public static File directoryFor(File projectDir) {
        return new File(projectDir, DIR_NAME);
    }

    public static File fileFor(File projectDir) {
        return new File(directoryFor(projectDir), FILE_NAME);
    }

    /**
     * Loads this project's options. The first time a project is opened for packaging,
     * the legacy global switches are used as one-time seeds, then saved in the project.
     */
    public static ProjectBuildConfig loadOrCreate(Context context, File projectDir) {
        File file = fileFor(projectDir);
        if (file.isFile()) {
            try {
                return fromJson(new JSONObject(readText(file)));
            } catch (Throwable error) {
                Log.w(TAG, "project build config is invalid; using defaults: " + file, error);
                return new ProjectBuildConfig();
            }
        }
        ProjectBuildConfig config = fromLegacy(context);
        config.save(projectDir);
        return config;
    }

    private static ProjectBuildConfig fromLegacy(Context context) {
        ProjectBuildConfig config = new ProjectBuildConfig();
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            config.encryptionLua = prefs.getBoolean(KEY_ENCRYPT_LUA, true);
            config.pagePackageGuard = prefs.getBoolean(KEY_PAGE_GUARD, true);
            config.configJsonBase64 = prefs.getBoolean(KEY_CONFIG_BASE64, false);
            config.appThemeJsonBase64 = prefs.getBoolean(KEY_PROJECT_BASE64, false);
            config.resourceCleanup = prefs.getBoolean(KEY_RESOURCE_CLEANUP, true);
            config.apkPerformanceOptimize = prefs.getBoolean(KEY_APK_PERFORMANCE, false);
            config.dexMigration = prefs.getBoolean(KEY_DEX_MIGRATION, false);
            config.dexRepartition = prefs.getBoolean(KEY_DEX_REPARTITION, false);
            config.normalizeDependencies();
            config.luaToSo = prefs.getBoolean(KEY_LUA_TO_SO, false);
            config.autoInstall = prefs.getBoolean(KEY_AUTO_INSTALL, false);
        } catch (Throwable error) {
            Log.w(TAG, "could not read legacy build preferences; using defaults", error);
        }
        return config;
    }

    private static ProjectBuildConfig fromJson(JSONObject json) {
        ProjectBuildConfig config = new ProjectBuildConfig();
        config.encryptionLua = json.optBoolean(KEY_ENCRYPT_LUA, config.encryptionLua);
        config.pagePackageGuard = json.optBoolean(KEY_PAGE_GUARD, config.pagePackageGuard);
        config.configJsonBase64 = json.optBoolean(KEY_CONFIG_BASE64, config.configJsonBase64);
        config.appThemeJsonBase64 = json.optBoolean(KEY_PROJECT_BASE64,
                config.appThemeJsonBase64);
        config.resourceCleanup = json.optBoolean(KEY_RESOURCE_CLEANUP, config.resourceCleanup);
        config.apkPerformanceOptimize = json.optBoolean(KEY_APK_PERFORMANCE,
                config.apkPerformanceOptimize);
        config.dexMigration = json.optBoolean(KEY_DEX_MIGRATION, config.dexMigration);
        config.dexRepartition = json.optBoolean(KEY_DEX_REPARTITION, config.dexRepartition);
        config.normalizeDependencies();
        config.luaToSo = json.optBoolean(KEY_LUA_TO_SO, config.luaToSo);
        config.autoInstall = json.optBoolean(KEY_AUTO_INSTALL, config.autoInstall);
        return config;
    }

    public boolean save(File projectDir) {
        if (projectDir == null) {
            return false;
        }
        File dir = directoryFor(projectDir);
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            Log.w(TAG, "cannot create project build config directory: " + dir);
            return false;
        }
        File target = fileFor(projectDir);
        File temp = new File(dir, FILE_NAME + ".tmp");
        try {
            JSONObject json = new JSONObject();
            json.put("version", VERSION);
            json.put(KEY_ENCRYPT_LUA, encryptionLua);
            json.put(KEY_PAGE_GUARD, pagePackageGuard);
            json.put(KEY_CONFIG_BASE64, configJsonBase64);
            json.put(KEY_PROJECT_BASE64, appThemeJsonBase64);
            json.put(KEY_RESOURCE_CLEANUP, resourceCleanup);
            json.put(KEY_APK_PERFORMANCE, apkPerformanceOptimize);
            json.put(KEY_DEX_MIGRATION, dexMigration);
            json.put(KEY_DEX_REPARTITION, dexRepartition);
            json.put(KEY_LUA_TO_SO, luaToSo);
            json.put(KEY_AUTO_INSTALL, autoInstall);
            byte[] data = (json.toString(2) + "\n").getBytes(StandardCharsets.UTF_8);
            try (FileOutputStream out = new FileOutputStream(temp, false)) {
                out.write(data);
                out.flush();
            }
            if (target.exists() && !target.delete()) {
                throw new IllegalStateException("cannot replace " + target);
            }
            if (!temp.renameTo(target)) {
                throw new IllegalStateException("cannot move " + temp + " to " + target);
            }
            return true;
        } catch (Throwable error) {
            Log.e(TAG, "cannot save project build config: " + target, error);
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            return false;
        }
    }

    /** Cross-option rules that must also hold after loading old saved configs. */
    void normalizeDependencies() {
        if (!dexMigration) {
            // DEX 重新划分 requires DEX 迁移.
            dexRepartition = false;
        }
    }

    private static String readText(File file) throws Exception {
        try (FileInputStream in = new FileInputStream(file)) {
            byte[] data = new byte[(int) file.length()];
            int offset = 0;
            while (offset < data.length) {
                int read = in.read(data, offset, data.length - offset);
                if (read < 0) {
                    break;
                }
                offset += read;
            }
            return new String(data, 0, offset, StandardCharsets.UTF_8);
        }
    }

    /** Freezes the project's options for the packaging run that is about to start. */
    public static void activate(ProjectBuildConfig config) {
        active = config == null ? null : config.copy();
    }

    public static void clearActive() {
        active = null;
    }

    public static boolean isActive(String key) {
        ProjectBuildConfig config = active;
        return config != null && config.get(key);
    }

    /** Private build metadata must never be copied into the generated app. */
    public static void removeFromPackagedAssets(File assetsDir) {
        if (assetsDir != null) {
            deleteTree(new File(assetsDir, DIR_NAME));
        }
    }

    private static void deleteTree(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteTree(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
