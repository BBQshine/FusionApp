package net.fusionapp.project;

import android.content.Context;
import android.util.Log;

import net.fusionapp.core.config.AppConfig;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/**
 * Injects a package-name guard into the page Lua files copied into a temporary packaging
 * directory. The source project must never be modified: ProjectBuilder calls this only after
 * copying the project into its build_temp assets directory.
 */
public final class ProjectPageGuard {

    private static final String TAG = "FusionBuild";
    private static final String PREF_ENCRYPTION_LUA = "encryption_lua";
    private static final String PREF_PACKAGE_GUARD = "page_package_guard";
    private static final String MARKER = "-- FusionApp package guard";
    private static final byte[] MARKER_BYTES = MARKER.getBytes(java.nio.charset.StandardCharsets.UTF_8);

    private ProjectPageGuard() {
    }

    public static void injectPages(Context context, File assetsDir, AppConfig config) {
        if (context == null || config == null) {
            Log.w(TAG, "skip package guard: missing context or app config");
            return;
        }
        // .build only contains this IDE's packaging metadata, never app content.
        ProjectBuildConfig.removeFromPackagedAssets(assetsDir);
        // Independent build switch: encode copied config JSONs before any Lua
        // guard/encryption pass. The source project directory is never touched.
        ConfigJsonBase64.encodeBuildAssets(context, assetsDir);
        // Independent project-level switch: app.json + theme/*.json.
        ConfigJsonBase64.encodeProjectBuildAssets(context, assetsDir);
        boolean encryptionEnabled = ProjectBuildConfig.isActive(PREF_ENCRYPTION_LUA);
        boolean guardEnabled = ProjectBuildConfig.isActive(PREF_PACKAGE_GUARD);
        if (!encryptionEnabled || !guardEnabled) {
            Log.i(TAG, "package guard skipped (encryption_lua=" + encryptionEnabled
                    + ", page_package_guard=" + guardEnabled + ")");
            ProjectBuildEvents.log("页面安全校验：已跳过（加密Lua="
                    + (encryptionEnabled ? "开启" : "关闭") + "，页面校验="
                    + (guardEnabled ? "开启" : "关闭") + "）");
            return;
        }
        injectPages(assetsDir, config.getPackageName());
    }

    /**
     * Target only each page directory's main.lua ({@code assets/pages/<page>/main.lua}).
     * Helper Lua in a page, top-level entry Lua, built-in app_lua files and modules are not
     * touched.
     */
    public static void injectPages(File assetsDir, String packageName) {
        if (assetsDir == null || packageName == null || packageName.isEmpty()) {
            Log.w(TAG, "skip package guard: missing assets dir or package name");
            return;
        }
        try {
            File root = assetsDir.getCanonicalFile();
            if (!root.isDirectory()) {
                return;
            }
            int count = 0;
            File pages = new File(root, "pages");
            if (pages.isDirectory() && isInside(root, pages)) {
                File[] pageDirs = pages.listFiles();
                if (pageDirs != null) {
                    for (File pageDir : pageDirs) {
                        if (!pageDir.isDirectory() || !isInside(root, pageDir)) {
                            continue;
                        }
                        File mainLua = new File(pageDir, "main.lua");
                        if (mainLua.isFile() && isInside(root, mainLua)) {
                            count += injectFile(mainLua, packageName);
                        }
                    }
                }
            }
            Log.i(TAG, "package guard injected into " + count + " Lua file(s)");
            ProjectBuildEvents.log("页面安全校验：已保护 " + count + " 个页面入口");
        } catch (Throwable error) {
            Log.w(TAG, "package guard injection failed", error);
        }
    }

    private static int injectFile(File file, String packageName) {
        try {
            byte[] data = readAll(file);
            int markerOffset = hasBom(data) ? 3 : 0;
            if (startsWith(data, markerOffset, MARKER_BYTES)) {
                return 0;
            }
            String guard = MARKER + "\n"
                    + "pcall(function()\n"
                    + "  if activity.getPackageName() ~= \""
                    + escapeLua(packageName) + "\" then\n"
                    + "    activity.finish()\n"
                    + "    os.exit()\n"
                    + "    return\n"
                    + "  end\n"
                    + "end)\n";
            byte[] guardBytes = guard.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            ByteArrayOutputStream output = new ByteArrayOutputStream(
                    data.length + guardBytes.length);
            if (hasBom(data)) {
                output.write(data, 0, 3);
            }
            output.write(guardBytes);
            output.write(data, markerOffset, data.length - markerOffset);
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(output.toByteArray());
            }
            return 1;
        } catch (Throwable error) {
            Log.w(TAG, "package guard failed for " + file, error);
            return 0;
        }
    }

    private static boolean isInside(File root, File file) throws Exception {
        String rootPath = root.getCanonicalPath();
        String filePath = file.getCanonicalPath();
        return filePath.equals(rootPath)
                || filePath.startsWith(rootPath + File.separator);
    }

    private static boolean hasBom(byte[] data) {
        return data.length >= 3
                && (data[0] & 0xFF) == 0xEF
                && (data[1] & 0xFF) == 0xBB
                && (data[2] & 0xFF) == 0xBF;
    }

    private static boolean startsWith(byte[] data, int offset, byte[] prefix) {
        if (data.length - offset < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[offset + i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static String escapeLua(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n");
    }

    private static byte[] readAll(File file) throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[16384];
        try (FileInputStream input = new FileInputStream(file)) {
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return output.toByteArray();
    }
}
