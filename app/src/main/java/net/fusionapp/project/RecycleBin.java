package net.fusionapp.project;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;

import androidx.preference.PreferenceManager;

import net.fusionapp.core.util.FileUtil;

import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Project recycle bin.
 *
 * <p>Deleting a project only moves its directory into the configured recycle
 * directory. The default is {@code <app external files>/files/.recycle}; users
 * can choose another folder with the SAF picker handled by
 * {@link RecycleBinFolder}. Each item is stored as
 * {@code <deleted-at-millis>__<original-project-dir-name>} and keeps the whole
 * project directory intact, so restoring it needs no intermediate archive.</p>
 */
public final class RecycleBin {

    public static final String PREF_KEY = "recycle_bin_dir";
    public static final String DEFAULT_DIR_NAME = ".recycle";
    private static final String SEPARATOR = "__";

    private RecycleBin() {
    }

    public static final class Entry {
        public final File directory;
        public final String originalName;
        public final long deletedAt;
        public final String appName;
        public final String packageName;
        public final String versionName;

        Entry(File directory, String originalName, long deletedAt,
             String appName, String packageName, String versionName) {
            this.directory = directory;
            this.originalName = originalName;
            this.deletedAt = deletedAt;
            this.appName = appName;
            this.packageName = packageName;
            this.versionName = versionName;
        }

        public String label() {
            String name = appName == null || appName.trim().isEmpty()
                    ? originalName : appName.trim();
            String version = versionName == null ? "" : versionName.trim();
            return version.isEmpty() ? name : name + " " + version;
        }
    }

    public static File defaultDirectory(Context context) {
        File base = context == null ? null : context.getExternalFilesDir(null);
        if (base == null && context != null) {
            base = context.getFilesDir();
        }
        if (base == null) {
            base = new File(System.getProperty("java.io.tmpdir", "."));
        }
        return new File(base, DEFAULT_DIR_NAME);
    }

    public static File getDirectory(Context context) {
        if (context == null) {
            return new File(System.getProperty("java.io.tmpdir", "."), DEFAULT_DIR_NAME);
        }
        try {
            Uri treeUri = RecycleBinFolder.getTreeUri(context);
            if (treeUri != null) {
                File selected = RecycleBinFolder.resolveLocalDirectory(context, treeUri);
                if (selected != null && isSafeRecycleDirectory(selected)) {
                    return selected.getCanonicalFile();
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            String path = prefs.getString(PREF_KEY, null);
            if (path != null && !path.trim().isEmpty()) {
                File configured = new File(path.trim());
                if (isSafeRecycleDirectory(configured)) {
                    return configured.getCanonicalFile();
                }
            }
        } catch (Throwable ignored) {
        }
        try {
            return defaultDirectory(context).getCanonicalFile();
        } catch (Throwable ignored) {
            return defaultDirectory(context);
        }
    }

    public static boolean isSafeRecycleDirectory(File directory) {
        if (directory == null || !directory.isAbsolute()) {
            return false;
        }
        try {
            File candidate = directory.getCanonicalFile();
            File projects = projectRoot().getCanonicalFile();
            if (candidate.equals(projects)) {
                return false;
            }
            if (isInside(projects, candidate) || isInside(candidate, projects)) {
                return false;
            }
            return !candidate.exists() || candidate.isDirectory();
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Moves all existing recycle items into {@code directory}. Preferences are
     * left untouched; the caller decides whether the new location was selected
     * via SAF and whether to persist it. On failure, already-moved items are
     * rolled back so callers can keep using the old location.
     */
    public static void migrateItemsTo(Context context, File directory) throws IOException {
        if (!isSafeRecycleDirectory(directory)) {
            throw new IllegalArgumentException(
                    "回收站位置不能位于工程目录内，也不能包含工程目录");
        }
        File target = directory.getCanonicalFile();
        if (!target.isDirectory() && !target.mkdirs()) {
            throw new IOException("无法创建回收站目录：" + target.getAbsolutePath());
        }
        File old = getDirectory(context);
        if (sameFile(old, target)) {
            return;
        }
        File oldCanonical = old.getCanonicalFile();
        if (isInside(oldCanonical, target) || isInside(target, oldCanonical)) {
            throw new IllegalArgumentException("新位置不能位于当前回收站内或包含当前回收站");
        }
        List<Entry> entries = listInternal(oldCanonical);
        for (Entry entry : entries) {
            if (new File(target, entry.directory.getName()).exists()) {
                throw new IOException("新位置已有同名回收站项目："
                        + entry.directory.getName());
            }
        }
        List<File[]> moved = new ArrayList<>();
        try {
            for (Entry entry : entries) {
                File destination = new File(target, entry.directory.getName());
                if (!moveDirectory(entry.directory, destination)) {
                    throw new IOException("无法迁移回收站项目：" + entry.directory.getName());
                }
                moved.add(new File[]{entry.directory, destination});
            }
        } catch (Exception error) {
            Collections.reverse(moved);
            for (File[] pair : moved) {
                moveDirectory(pair[1], pair[0]);
            }
            if (error instanceof IOException) {
                throw (IOException) error;
            }
            throw new IOException("无法迁移回收站", error);
        }
        if (sameFile(oldCanonical, defaultDirectory(context))) {
            File[] leftovers = oldCanonical.listFiles();
            if (leftovers != null && leftovers.length == 0) {
                oldCanonical.delete();
            }
        }
    }

    public static Entry moveToRecycleBin(Context context, File projectDirectory)
            throws IOException {
        if (projectDirectory == null || !projectDirectory.isDirectory()) {
            throw new IOException("工程目录不存在");
        }
        File project = projectDirectory.getCanonicalFile();
        File projects = projectRoot().getCanonicalFile();
        if (!sameFile(project.getParentFile(), projects)) {
            throw new IOException("只能回收 projects 目录下的工程");
        }
        String originalName = project.getName();
        if (originalName.isEmpty()) {
            throw new IOException("工程名称为空");
        }
        File recycle = getDirectory(context);
        if (!isSafeRecycleDirectory(recycle)) {
            throw new IOException("回收站位置不安全");
        }
        if (isInside(project, recycle) || isInside(recycle, project)) {
            throw new IOException("回收站不能位于工程目录内");
        }
        if (!recycle.isDirectory() && !recycle.mkdirs()) {
            throw new IOException("无法创建回收站目录：" + recycle.getAbsolutePath());
        }
        long timestamp = System.currentTimeMillis();
        File target = new File(recycle, timestamp + SEPARATOR + originalName);
        while (target.exists()) {
            timestamp++;
            target = new File(recycle, timestamp + SEPARATOR + originalName);
        }
        if (!moveDirectory(project, target)) {
            throw new IOException("无法把工程移动到回收站");
        }
        return readEntry(target, originalName, timestamp);
    }

    public static List<Entry> list(Context context) {
        return listInternal(getDirectory(context));
    }

    private static List<Entry> listInternal(File directory) {
        List<Entry> entries = new ArrayList<>();
        if (directory == null || !directory.isDirectory()) {
            return entries;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return entries;
        }
        for (File child : children) {
            if (child == null || !child.isDirectory()) {
                continue;
            }
            String name = child.getName();
            int separator = name.indexOf(SEPARATOR);
            if (separator <= 0 || separator + SEPARATOR.length() >= name.length()) {
                continue;
            }
            long timestamp;
            try {
                timestamp = Long.parseLong(name.substring(0, separator));
            } catch (NumberFormatException ignored) {
                continue;
            }
            String original = name.substring(separator + SEPARATOR.length());
            entries.add(readEntry(child, original, timestamp));
        }
        Collections.sort(entries, new Comparator<Entry>() {
            @Override
            public int compare(Entry left, Entry right) {
                return Long.compare(right.deletedAt, left.deletedAt);
            }
        });
        return entries;
    }

    private static Entry readEntry(File directory, String originalName, long timestamp) {
        String appName = null;
        String packageName = null;
        String versionName = null;
        try {
            JSONObject json = new JSONObject(FileUtil.read(new File(directory, "app.json")));
            appName = json.optString("name", null);
            packageName = json.optString("packageName", null);
            versionName = json.optString("versionName", null);
        } catch (Throwable ignored) {
        }
        return new Entry(directory, originalName, timestamp,
                appName, packageName, versionName);
    }

    public static boolean deletePermanently(Entry entry) {
        if (entry == null || entry.directory == null) {
            return false;
        }
        return deleteTree(entry.directory);
    }

    /**
     * Restores the project to projects/. The original directory name is used
     * when free; otherwise a stable suffix is appended.
     *
     * @return the restored project directory name, or null on failure.
     */
    public static String restore(Context context, Entry entry) {
        if (context == null || entry == null || entry.directory == null
                || !entry.directory.isDirectory()) {
            return null;
        }
        File root = projectRoot();
        if (!root.isDirectory() && !root.mkdirs()) {
            return null;
        }
        String base = entry.originalName == null || entry.originalName.trim().isEmpty()
                ? "recovered" : entry.originalName;
        String name = base;
        if (new File(root, name).exists()) {
            name = base + "_restored";
        }
        int suffix = 2;
        while (new File(root, name).exists()) {
            name = base + "_restored_" + suffix;
            suffix++;
        }
        File target = new File(root, name);
        if (!moveDirectory(entry.directory, target)) {
            return null;
        }
        return name;
    }

    private static File projectRoot() {
        return d.b();
    }

    private static boolean sameFile(File left, File right) {
        if (left == null || right == null) {
            return false;
        }
        try {
            return left.getCanonicalFile().equals(right.getCanonicalFile());
        } catch (Throwable ignored) {
            return left.getAbsoluteFile().equals(right.getAbsoluteFile());
        }
    }

    private static boolean isInside(File parent, File child) {
        if (parent == null || child == null) {
            return false;
        }
        try {
            String p = parent.getCanonicalPath();
            String c = child.getCanonicalPath();
            return c.startsWith(p + File.separator);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean moveDirectory(File source, File target) {
        if (source == null || target == null || !source.exists() || target.exists()) {
            return false;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            return false;
        }
        try {
            if (source.renameTo(target)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        if (!copyDirectory(source, target)) {
            deleteTree(target);
            return false;
        }
        if (!deleteTree(source)) {
            return false;
        }
        return true;
    }

    private static boolean copyDirectory(File source, File target) {
        if (source == null || target == null || !source.isDirectory()) {
            return false;
        }
        if (!target.isDirectory() && !target.mkdirs()) {
            return false;
        }
        File[] children = source.listFiles();
        if (children == null) {
            return false;
        }
        for (File child : children) {
            if (child == null) {
                continue;
            }
            File destination = new File(target, child.getName());
            if (child.isDirectory()) {
                if (!copyDirectory(child, destination)) {
                    return false;
                }
            } else if (!copyFile(child, destination)) {
                return false;
            }
        }
        return true;
    }

    private static boolean copyFile(File source, File target) {
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                output.write(buffer, 0, read);
            }
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean deleteTree(File file) {
        if (file == null || !file.exists()) {
            return true;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteTree(child)) {
                        return false;
                    }
                }
            }
        }
        return file.delete();
    }
}
