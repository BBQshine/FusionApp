package net.fusionapp.core;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * Template-side decoder for packages built with either of the IDE's Base64
 * switches. Page control.json/view.json, the project app.json and theme/*.json
 * may be Base64-encoded. FusionActivity's normal readers still expect plain
 * JSON, so the runtime decodes those files back in place just before its
 * onCreate begins.
 */
public final class ConfigJsonBase64 {

    private static final String TAG = "FusionConfigCodec";
    private static final Object LOCK = new Object();
    private static boolean sRegistered;

    private ConfigJsonBase64() {
    }

    public static void install(Context context) {
        if (context == null) {
            return;
        }
        Context appContext = context.getApplicationContext();
        if (appContext instanceof Application) {
            synchronized (LOCK) {
                if (!sRegistered) {
                    ((Application) appContext).registerActivityLifecycleCallbacks(
                            new Lifecycle());
                    sRegistered = true;
                }
            }
        }
        decode(appContext == null ? context : appContext);
    }

    /**
     * Transparent text reader for the engine's package-asset utility.
     * FusionApplication reads app.json and its selected theme straight from
     * the APK before any Activity exists. Those two kinds of asset may be
     * Base64 in the package, so decode them in memory; all other text assets
     * keep the engine's original UTF-8 behavior.
     */
    public static String readAssetText(Context context, String name) {
        if (context == null || name == null) {
            return null;
        }
        try (InputStream in = context.getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                out.write(buffer, 0, read);
            }
            byte[] raw = out.toByteArray();
            if ("app.json".equals(name)
                    || name.startsWith("theme/") && name.endsWith(".json")) {
                byte[] decoded = decodeJsonBytes(raw);
                if (decoded != null) {
                    raw = decoded;
                }
            }
            return new String(raw, StandardCharsets.UTF_8);
        } catch (IOException error) {
            error.printStackTrace();
            return null;
        }
    }

    /**
     * Decode only Base64 files whose decoded bytes look like JSON. Plain JSON
     * (packages built with the switch off) is left untouched, making this safe
     * to call repeatedly across activity launches/process restarts.
     */
    public static int decode(Context context) {
        if (context == null) {
            return 0;
        }
        synchronized (LOCK) {
            try {
                File root = context.getDir("fusion", Context.MODE_PRIVATE);
                int count = 0;
                // Project-level app.json and theme files are read even earlier
                // than page configs, so restore them in the same pre-create pass.
                File appConfig = new File(root, "app.json");
                if (appConfig.isFile()) {
                    count += decodeFile(appConfig);
                }
                count += decodeThemeTree(new File(root, "theme"));
                count += decodeTree(root);
                if (count > 0) {
                    Log.i(TAG, "config_json_base64: decoded " + count
                            + " runtime config file(s)");
                }
                return count;
            } catch (Throwable error) {
                Log.w(TAG, "config_json_base64: runtime decode skipped", error);
                return 0;
            }
        }
    }

    private static int decodeTree(File dir) throws IOException {
        if (dir == null || !dir.isDirectory()) {
            return 0;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return 0;
        }
        int count = 0;
        for (File child : children) {
            if (child.isDirectory()) {
                count += decodeTree(child);
            } else if ("control.json".equals(child.getName())
                    || "view.json".equals(child.getName())) {
                count += decodeFile(child);
            }
        }
        return count;
    }

    private static int decodeThemeTree(File dir) throws IOException {
        if (dir == null || !dir.isDirectory()) {
            return 0;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return 0;
        }
        int count = 0;
        for (File child : children) {
            if (child.isDirectory()) {
                count += decodeThemeTree(child);
            } else if (child.getName().endsWith(".json")) {
                count += decodeFile(child);
            }
        }
        return count;
    }

    private static int decodeFile(File file) throws IOException {
        byte[] raw = readAll(file);
        byte[] decoded = decodeJsonBytes(raw);
        if (decoded == null) {
            return 0;
        }
        try (FileOutputStream out = new FileOutputStream(file, false)) {
            out.write(decoded);
        }
        return 1;
    }

    private static byte[] decodeJsonBytes(byte[] raw) {
        if (looksLikeJson(raw)) {
            return null;
        }
        byte[] decoded;
        try {
            decoded = Base64.decode(raw, Base64.DEFAULT);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
        if (!looksLikeJson(decoded)) {
            return null;
        }
        return decoded;
    }

    private static boolean looksLikeJson(byte[] data) {
        if (data == null) {
            return false;
        }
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

    public static boolean isFusionActivity(Activity activity) {
        return activity != null
                && "net.fusionapp.core.FusionActivity".equals(activity.getClass().getName());
    }

    public static final class Lifecycle implements Application.ActivityLifecycleCallbacks {
        public Lifecycle() {
        }

        @Override
        public void onActivityPreCreated(Activity activity, Bundle savedInstanceState) {
            if (isFusionActivity(activity)) {
                decode(activity.getApplicationContext());
            }
        }

        @Override
        public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            // onActivityPreCreated is API 29+. On older releases the engine has
            // already read the encoded file by the time this callback fires;
            // decode it and recreate once so the normal config loads on retry.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q
                    && isFusionActivity(activity)) {
                if (decode(activity.getApplicationContext()) > 0) {
                    activity.recreate();
                }
            }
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
}
