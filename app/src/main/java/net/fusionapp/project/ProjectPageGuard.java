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
    private static final String MARKER = PageGuardScript.MARKER;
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
            int encryptedSkipped = 0;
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
                            int result = injectFile(mainLua, packageName);
                            if (result > 0) {
                                count++;
                            } else if (result < 0) {
                                encryptedSkipped++;
                            }
                        }
                    }
                }
            }
            Log.i(TAG, "package guard injected into " + count + " Lua file(s), skipped "
                    + encryptedSkipped + " already encrypted");
            ProjectBuildEvents.log("页面安全校验：已保护 " + count + " 个页面入口");
            if (encryptedSkipped > 0) {
                ProjectBuildEvents.log("页面安全校验：已加密页面入口已跳过 "
                        + encryptedSkipped + " 个（不再叠加明文校验）");
            }
        } catch (Throwable error) {
            Log.w(TAG, "package guard injection failed", error);
        }
    }

    /**
     * Returns 1 when the guard was injected, 0 when the file already carries the
     * guard marker, and -1 when the file is already encrypted / compiled and must
     * be left byte-for-byte untouched (prepending plaintext Lua would corrupt it).
     */
    private static int injectFile(File file, String packageName) {
        try {
            byte[] data = readAll(file);
            int markerOffset = hasBom(data) ? 3 : 0;
            if (startsWith(data, markerOffset, MARKER_BYTES)) {
                return 0;
            }
            if (isEncryptedLua(data)) {
                return -1;
            }
            // Fail-closed guard: only an explicit, successful package-name match lets
            // the page continue. Missing activity / any exception / unexpected value
            // all fall into the block branch. The script text lives in the pure
            // PageGuardScript helper so it can be host-tested without Android.
            String guard = PageGuardScript.build(packageName);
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

    /**
     * Detects Lua files that are already encrypted / compiled and therefore must not
     * be guard-injected or re-encrypted at packaging time:
     * <ul>
     *   <li>binary chunks: standard Lua ({@code 0x1b}), engine bytecode ({@code 0x1a} /
     *       {@code 0x1c}) or LuaJIT ({@code 0x1b "LJ"});</li>
     *   <li>the runtime's patched {@code string.dump} output: a single-line, text-safe
     *       base64-like payload (e.g. {@code =IAPYthk...}) using only
     *       {@code A-Z a-z 0-9 + / =};</li>
     *   <li>any file containing NUL / binary control characters.</li>
     * </ul>
     */
    public static boolean isEncryptedLua(byte[] data) {
        if (data == null || data.length == 0) {
            return false;
        }
        int offset = 0;
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF
                && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        int length = data.length - offset;
        if (length <= 0) {
            return false;
        }
        int first = data[offset] & 0xFF;
        if (first == 0x1B || first == 0x1A || first == 0x1C) {
            return true;
        }
        boolean base64Like = true;
        boolean hasBase64Char = false;
        int base64Count = 0;
        for (int i = offset; i < data.length; i++) {
            int value = data[i] & 0xFF;
            if (value == 0 || (value < 0x09) || (value > 0x0D && value < 0x20)) {
                return true;
            }
            boolean base64Char = (value >= 'A' && value <= 'Z')
                    || (value >= 'a' && value <= 'z')
                    || (value >= '0' && value <= '9')
                    || value == '+' || value == '/' || value == '=';
            if (base64Char) {
                base64Count++;
                if (value != '=') {
                    hasBase64Char = true;
                }
            } else {
                base64Like = false;
            }
        }
        // Text-safe encrypted chunks are one continuous base64-like line (no Lua syntax,
        // no whitespace, no newlines) and long enough that plain Lua cannot match it.
        return base64Like && hasBase64Char && base64Count == length && length >= 32;
    }

    public static boolean isEncryptedLuaFile(File file) {
        if (file == null || !file.isFile()) {
            return false;
        }
        try {
            return isEncryptedLua(readAll(file));
        } catch (Throwable error) {
            Log.w(TAG, "failed to inspect Lua file: " + file, error);
            return false;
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
