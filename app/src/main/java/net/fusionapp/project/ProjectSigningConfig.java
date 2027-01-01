package net.fusionapp.project;

import android.util.Log;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Per-project signing selection. Stored in the project directory only:
 *   .signing/signing.json   mode, encrypted passwords, alias, scheme
 *   .signing/key.jks        imported keystore (kept inside the project root)
 *
 * The store / key passwords are never written in plain text: they are sealed
 * with an app-scoped Android Keystore AES-GCM key (see {@link SigningSecretCipher}).
 * Legacy plaintext configs are still accepted and are re-written encrypted on load.
 *
 * These files are intentionally NOT part of app.json and the packaging patch removes
 * the whole .signing directory from the temporary assets copy, so neither the key nor
 * its passwords ever enter the generated APK.
 */
public final class ProjectSigningConfig {

    public static final String SIGNING_DIR = ".signing";
    public static final String CONFIG_FILE = "signing.json";
    public static final String KEY_FILE = "key.jks";
    private static final String TAG = "FusionBuild";
    private static final int VERSION = 2;
    public static final String MODE_DEFAULT = "default";
    public static final String MODE_JKS = "jks";

    private ProjectSigningConfig() {
    }

    /** Signature schemes offered by the selector, in the screenshot's order. */
    public enum Scheme {
        V1_V2_V3("v1_v2_v3", "V1 + V2 + V3", true, true, true),
        V1_V2("v1_v2", "V1 + V2", true, true, false),
        V1_V3("v1_v3", "V1 + V3", true, false, true),
        V1("v1", "V1", true, false, false),
        V2_V3("v2_v3", "V2 + V3 (Android 7.0+)", false, true, true),
        V2("v2", "V2 (Android 7.0+)", false, true, false),
        V3("v3", "V3 (Android 9.0+)", false, false, true);

        public final String id;
        public final String label;
        public final boolean v1;
        public final boolean v2;
        public final boolean v3;

        Scheme(String id, String label, boolean v1, boolean v2, boolean v3) {
            this.id = id;
            this.label = label;
            this.v1 = v1;
            this.v2 = v2;
            this.v3 = v3;
        }

        public static Scheme fromId(String id) {
            if (id != null) {
                for (Scheme scheme : values()) {
                    if (scheme.id.equals(id)) {
                        return scheme;
                    }
                }
            }
            return V1_V2_V3;
        }
    }

    public static final class Data {
        public String mode = MODE_DEFAULT;
        public String scheme = Scheme.V1_V2_V3.id;
        public String originalName = "";
        public String storePassword = "";
        public String keyAlias = "";
        public String keyPassword = "";

        public boolean isJks() {
            return MODE_JKS.equals(mode);
        }

        public Scheme schemeEnum() {
            return Scheme.fromId(scheme);
        }
    }

    public static File directoryFor(File projectDir) {
        return new File(projectDir, SIGNING_DIR);
    }

    public static File configFileFor(File projectDir) {
        return new File(directoryFor(projectDir), CONFIG_FILE);
    }

    public static File keyFileFor(File projectDir) {
        return new File(directoryFor(projectDir), KEY_FILE);
    }

    public static Data load(File projectDir) throws IOException {
        Data data = new Data();
        if (projectDir == null) {
            return data;
        }
        File file = configFileFor(projectDir);
        if (!file.isFile()) {
            return data;
        }
        JSONObject json;
        try {
            json = new JSONObject(readText(file));
        } catch (Throwable t) {
            throw new IOException("项目签名配置损坏: " + t.getMessage(), t);
        }
        String mode = json.optString("mode", MODE_DEFAULT);
        data.mode = MODE_JKS.equals(mode) ? MODE_JKS : MODE_DEFAULT;
        data.scheme = Scheme.fromId(json.optString("scheme", data.scheme)).id;
        data.originalName = json.optString("originalName", "");
        data.keyAlias = json.optString("alias", "");
        String rawStorePassword = json.optString("storePassword", "");
        String rawKeyPassword = json.optString("keyPassword", "");
        boolean legacyPlaintext = false;
        try {
            if (SigningSecretCipher.isEncrypted(rawStorePassword)) {
                data.storePassword = SigningSecretCipher.decrypt(rawStorePassword);
            } else {
                data.storePassword = rawStorePassword;
                legacyPlaintext = !rawStorePassword.isEmpty();
            }
            if (SigningSecretCipher.isEncrypted(rawKeyPassword)) {
                data.keyPassword = SigningSecretCipher.decrypt(rawKeyPassword);
            } else {
                data.keyPassword = rawKeyPassword;
                legacyPlaintext = legacyPlaintext || !rawKeyPassword.isEmpty();
            }
        } catch (Throwable t) {
            throw new IOException("无法解密项目签名密码（工程 .signing 可能来自其他设备或"
                    + "应用数据已被清除），请在签名密钥页重新填写密码: " + t.getMessage(), t);
        }
        if (legacyPlaintext) {
            // Migrate old plaintext config in place; failures (e.g. read-only
            // storage) must not stop the caller from using the loaded values.
            try {
                save(projectDir, data);
            } catch (Throwable ignored) {
            }
        }
        return data;
    }

    public static void save(File projectDir, Data data) throws IOException {
        if (projectDir == null || data == null) {
            throw new IOException("无法保存签名配置");
        }
        String encryptedStorePassword;
        String encryptedKeyPassword;
        try {
            encryptedStorePassword = SigningSecretCipher.encrypt(
                    data.storePassword == null ? "" : data.storePassword);
            encryptedKeyPassword = SigningSecretCipher.encrypt(
                    data.keyPassword == null ? "" : data.keyPassword);
        } catch (Throwable t) {
            throw new IOException("无法加密签名密码: " + t.getMessage(), t);
        }
        JSONObject json = new JSONObject();
        String encoded;
        try {
            json.put("version", VERSION);
            json.put("mode", data.isJks() ? MODE_JKS : MODE_DEFAULT);
            json.put("keystore", KEY_FILE);
            json.put("scheme", data.schemeEnum().id);
            json.put("originalName", data.originalName == null ? "" : data.originalName);
            json.put("secretCipher", SigningSecretCipher.ALGORITHM_ID);
            json.put("storePassword", encryptedStorePassword);
            json.put("alias", data.keyAlias == null ? "" : data.keyAlias);
            json.put("keyPassword", encryptedKeyPassword);
            encoded = json.toString(2);
        } catch (Throwable t) {
            throw new IOException("无法编码签名配置: " + t.getMessage(), t);
        }
        File dir = directoryFor(projectDir);
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("无法创建项目签名目录: " + dir);
        }
        writeAtomic(configFileFor(projectDir), encoded.getBytes(StandardCharsets.UTF_8));
    }

    /** Replace the project-local keystore after its credentials were validated. */
    public static void saveKeystore(File projectDir, byte[] bytes, String originalName)
            throws IOException {
        if (bytes == null || bytes.length == 0) {
            throw new IOException("JKS 文件为空");
        }
        File dir = directoryFor(projectDir);
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("无法创建项目签名目录: " + dir);
        }
        writeAtomic(keyFileFor(projectDir), bytes);
    }

    public static byte[] readKeystore(File projectDir) throws IOException {
        File file = keyFileFor(projectDir);
        if (!file.isFile()) {
            throw new IOException("项目缺少导入的签名密钥 .signing/" + KEY_FILE
                    + "，请重新选择 JKS 文件");
        }
        return readAll(file);
    }

    /**
     * Called from patched ProjectBuilder.h() right after the project directory is copied
     * into the temporary assets directory. The source project keeps .signing intact.
     */
    public static void removeFromPackagedAssets(File assetsDir) {
        if (assetsDir == null) {
            return;
        }
        deleteRecursively(new File(assetsDir, SIGNING_DIR));
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteRecursively(child);
                }
            }
        }
        if (!file.delete()) {
            Log.w(TAG, "could not remove signing staging file: " + file);
        }
    }

    private static void writeAtomic(File file, byte[] bytes) throws IOException {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory()
                && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IOException("无法创建目录: " + parent);
        }
        File temp = new File(file.getParentFile(), file.getName() + ".tmp");
        try (FileOutputStream out = new FileOutputStream(temp)) {
            out.write(bytes);
            out.flush();
        }
        if (file.exists() && !file.delete()) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw new IOException("无法替换签名文件: " + file);
        }
        if (!temp.renameTo(file)) {
            try (FileOutputStream out = new FileOutputStream(file)) {
                out.write(bytes);
                out.flush();
            }
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
        }
    }

    private static byte[] readAll(File file) throws IOException {
        try (FileInputStream in = new FileInputStream(file);
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return out.toByteArray();
        }
    }

    private static String readText(File file) throws IOException {
        return new String(readAll(file), StandardCharsets.UTF_8);
    }
}
