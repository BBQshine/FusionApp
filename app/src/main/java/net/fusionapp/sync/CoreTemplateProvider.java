package net.fusionapp.sync;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.database.Cursor;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Re-extracts the IDE's bundled resources (template apk, lua runtime, templates, modules,
 * material icons, fusionproject) whenever the installed IDE changes.
 *
 * <p>The stock IDE only extracts these on FIRST_INSTALL / UPDATED, where "updated" compares the
 * stored versionCode with the current one. Reinstalling the same version (or rebuilding during
 * development without bumping versionCode) leaves stale copies in place forever, which is why a
 * freshly installed IDE kept packaging with an old template. This provider runs before the IDE
 * UI, compares versionCode + versionName + lastUpdateTime + asset sizes against a marker file and
 * refreshes everything when they differ. Never throws into app startup.</p>
 */
public class CoreTemplateProvider extends ContentProvider {

    private static final String ASSET_APK = "app.apk";
    private static final String CORE_APK = "core.apk";
    private static final String MARKER = ".ide-assets";
    private static final String[] ZIP_ASSETS = {"templates.zip", "modules.zip"};
    private static final String[] ZIP_DIRS = {"templates", "modules"};

    @Override
    public boolean onCreate() {
        final Context context = getContext();
        if (context == null) {
            return true;
        }
        // Preview-only debug console (IDE process only; never part of packaged apps).
        net.fusionapp.debug.DebugConsole.install(context);
        File ext = context.getExternalFilesDir(null);
        if (ext != null) {
            cleanupLegacyKeyDirs(ext);
        }
        try {
            sync(context);
        } catch (Throwable ignored) {
            // Never break IDE startup because of resource maintenance.
        }
        return true;
    }

    /**
     * AndroLua's dead RSASecurity class used to create empty PublicKey/PrivateKey dirs in the
     * external files dir on every start (its static initializer called
     * getLuaExtDir("PublicKey")/("PrivateKey"), and that overload did mkdirs()). The class is
     * patched now so it no longer creates them; this removes leftovers from older installs.
     */
    private static void cleanupLegacyKeyDirs(File ext) {
        for (String name : new String[]{"PublicKey", "PrivateKey"}) {
            try {
                File dir = new File(ext, name);
                String[] children = dir.list();
                if (dir.isDirectory() && children != null && children.length == 0) {
                    dir.delete();
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static void sync(Context context) {
        File ext = context.getExternalFilesDir(null);
        if (ext == null) {
            return;
        }
        File marker = new File(ext, MARKER);
        File core = new File(ext, CORE_APK);
        File luaDir = context.getDir("lua", Context.MODE_PRIVATE);
        File fusionDir = context.getDir("fusionproject", Context.MODE_PRIVATE);
        File[] zipDirs = new File[ZIP_DIRS.length];
        for (int i = 0; i < ZIP_DIRS.length; i++) {
            zipDirs[i] = new File(ext, ZIP_DIRS[i]);
        }

        String signature = signature(context);
        boolean current = signature.equals(readMarker(marker))
                && core.isFile()
                && core.length() > 0
                && luaDir.isDirectory()
                && fusionDir.isDirectory();
        if (current) {
            for (File dir : zipDirs) {
                current = current && dir.isDirectory();
            }
        }
        if (current) {
            return;
        }

        try {
            copyAssetFile(context, ASSET_APK, core);
            // Runtime scripts live at the APK root (lua/…) and in assets/lua; both feed app_lua.
            copyZipPrefix(context, "lua/", luaDir);
            copyAssetTree(context, "lua", luaDir);
            deleteTree(fusionDir);
            copyZipPrefix(context, "assets/fusionproject/", fusionDir);
            deleteTree(zipDirs[0]);
            for (int i = 0; i < ZIP_ASSETS.length; i++) {
                unzipAsset(context, ZIP_ASSETS[i], zipDirs[i]);
            }
            writeMarker(marker, signature);
        } catch (Throwable ignored) {
            // Marker is written last, so a partial update is retried on next launch.
        }
    }

    /** Removes an app-managed resource tree before a full template refresh. */
    private static void deleteTree(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        file.delete();
    }

    /** Copies every {@code prefix}… entry of the installed APK into {@code target}. */
    private static void copyZipPrefix(Context context, String prefix, File target) throws Exception {
        java.util.zip.ZipFile zip = new java.util.zip.ZipFile(context.getPackageCodePath());
        try {
            java.util.Enumeration<? extends ZipEntry> entries = zip.entries();
            byte[] buffer = new byte[64 * 1024];
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (!name.startsWith(prefix)) {
                    continue;
                }
                String relative = name.substring(prefix.length());
                if (relative.length() == 0) {
                    continue;
                }
                File file = new File(target, relative);
                if (!file.getCanonicalPath().startsWith(target.getCanonicalPath() + File.separator)) {
                    continue;
                }
                if (entry.isDirectory()) {
                    file.mkdirs();
                    continue;
                }
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                InputStream in = zip.getInputStream(entry);
                try {
                    OutputStream out = new FileOutputStream(file);
                    try {
                        int read;
                        while ((read = in.read(buffer)) != -1) {
                            out.write(buffer, 0, read);
                        }
                        out.flush();
                    } finally {
                        out.close();
                    }
                } finally {
                    in.close();
                }
            }
        } finally {
            zip.close();
        }
    }

    private static String signature(Context context) {
        long apkLength = 0;
        long apkModified = 0;
        try {
            File apk = new File(context.getPackageCodePath());
            apkLength = apk.length();
            apkModified = apk.lastModified();
        } catch (Throwable ignored) {
            // Keep zeros; version/lastUpdateTime still identify the install.
        }
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(context.getPackageName(), 0);
            return info.versionCode + "|" + info.versionName + "|" + info.lastUpdateTime
                    + "|" + apkLength + "|" + apkModified;
        } catch (Throwable ignored) {
            return "0|0|0|" + apkLength + "|" + apkModified;
        }
    }

    private static void copyAssetFile(Context context, String asset, File target) throws Exception {
        File temp = new File(target.getParentFile(), target.getName() + ".sync");
        InputStream in = context.getAssets().open(asset);
        try {
            OutputStream out = new FileOutputStream(temp);
            try {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    out.write(buffer, 0, read);
                }
                out.flush();
            } finally {
                out.close();
            }
        } finally {
            in.close();
        }
        if (!temp.renameTo(target) && target.exists()) {
            target.delete();
            temp.renameTo(target);
        }
    }

    private static void copyAssetTree(Context context, String asset, File target) throws Exception {
        String[] children = context.getAssets().list(asset);
        if (children == null || children.length == 0) {
            if (!target.getParentFile().exists() && !target.getParentFile().mkdirs()) {
                throw new IllegalStateException("mkdirs " + target.getParentFile());
            }
            copyAssetFile(context, asset, target);
            return;
        }
        if (!target.exists() && !target.mkdirs()) {
            throw new IllegalStateException("mkdirs " + target);
        }
        for (String child : children) {
            copyAssetTree(context, asset + "/" + child, new File(target, child));
        }
    }

    private static void unzipAsset(Context context, String asset, File target) throws Exception {
        if (!target.exists() && !target.mkdirs()) {
            throw new IllegalStateException("mkdirs " + target);
        }
        ZipInputStream zip = new ZipInputStream(context.getAssets().open(asset));
        try {
            ZipEntry entry;
            byte[] buffer = new byte[64 * 1024];
            while ((entry = zip.getNextEntry()) != null) {
                File file = new File(target, entry.getName());
                if (!file.getCanonicalPath().startsWith(target.getCanonicalPath() + File.separator)) {
                    continue;
                }
                if (entry.isDirectory()) {
                    file.mkdirs();
                    continue;
                }
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                OutputStream out = new FileOutputStream(file);
                try {
                    int read;
                    while ((read = zip.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                    out.flush();
                } finally {
                    out.close();
                }
            }
        } finally {
            zip.close();
        }
    }

    private static String readMarker(File marker) {
        try {
            InputStream in = new FileInputStream(marker);
            try {
                byte[] buffer = new byte[(int) marker.length()];
                int read = in.read(buffer);
                return read <= 0 ? "" : new String(buffer, 0, read, "UTF-8");
            } finally {
                in.close();
            }
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static void writeMarker(File marker, String value) {
        try {
            OutputStream out = new FileOutputStream(marker);
            try {
                out.write(value.getBytes("UTF-8"));
                out.flush();
            } finally {
                out.close();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
