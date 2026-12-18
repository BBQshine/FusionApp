package net.fusionapp.core;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;

/**
 * Android 14+ (targetSdk 34) refuses to load DEX/JAR/APK files that are writable.
 * Project libs usually live on app-specific external storage, so copy them to an
 * internal cache file and make that copy read-only before handing it to DexClassLoader.
 */
public final class DexReadOnlyCompat {
    private static final String TAG = "FA2DexCompat";
    private static final String CACHE_DIR = "dex_readonly";
    private static final Object LOCK = new Object();

    private DexReadOnlyCompat() {
    }

    public static String prepare(Context context, String path) {
        if (context == null || path == null || path.isEmpty()) {
            return path;
        }
        File source = new File(path);
        if (!source.isFile()) {
            return path;
        }
        try {
            File dir = new File(context.getCodeCacheDir(), CACHE_DIR);
            String extension = extensionOf(source.getName());
            String key = Integer.toHexString(path.hashCode()) + "_"
                    + source.length() + "_" + source.lastModified();
            synchronized (LOCK) {
                if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
                    throw new IllegalStateException("cannot create " + dir);
                }
                File target = new File(dir, key + extension);
                if (target.isFile() && target.length() == source.length()
                        && target.setReadOnly()) {
                    return target.getAbsolutePath();
                }
                File temp = new File(dir, key + ".tmp");
                copy(source, temp);
                if (target.exists() && !target.delete()) {
                    throw new IllegalStateException("cannot replace " + target);
                }
                if (!temp.renameTo(target)) {
                    throw new IllegalStateException("cannot move " + temp + " to " + target);
                }
                if (!target.setReadOnly()) {
                    throw new IllegalStateException("cannot set read-only: " + target);
                }
                Log.d(TAG, "loading read-only copy " + target.getAbsolutePath());
                return target.getAbsolutePath();
            }
        } catch (Throwable error) {
            Log.w(TAG, "cannot prepare read-only copy for " + path, error);
            return path;
        }
    }

    private static String extensionOf(String name) {
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(".jar")) {
            return ".jar";
        }
        if (lower.endsWith(".apk")) {
            return ".apk";
        }
        return ".dex";
    }

    private static void copy(File source, File target) throws Exception {
        try (InputStream in = new FileInputStream(source);
             OutputStream out = new FileOutputStream(target, false)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
    }
}
