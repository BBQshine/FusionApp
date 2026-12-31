package net.fusionapp.project;

import android.content.Context;
import android.text.TextUtils;

import com.androlua.LuaUtil;

import net.fusionapp.core.util.FileUtil;

import org.json.JSONObject;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Imports a shared FusionApp module package (.fam/.zip, or a module directory)
 * into the IDE's global modules directory.
 */
public final class ModuleImporter {

    private static final Pattern MODULE_NAME = Pattern.compile("[A-Za-z0-9_]+");
    private static final int MAX_ZIP_ENTRY_PATH = 512;

    private ModuleImporter() {
    }

    public static final class Module {
        public final File directory;
        public final String name;
        public final String displayName;
        public final String author;
        public final String version;
        public final String description;

        Module(File directory, String name, String displayName, String author,
               String version, String description) {
            this.directory = directory;
            this.name = name;
            this.displayName = displayName;
            this.author = author;
            this.version = version;
            this.description = description;
        }
    }

    public static final class InstallResult {
        public final int imported;
        public final int failed;

        InstallResult(int imported, int failed) {
            this.imported = imported;
            this.failed = failed;
        }
    }

    /**
     * Finds module directories in a .fam/.zip archive or a selected directory.
     * A module is a directory containing config.json; both a root-level module
     * and a zip wrapping one or more module folders are supported.
     */
    public static List<Module> inspect(Context context, File source, File tempDir)
            throws IOException {
        List<Module> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        File root;
        if (source.isDirectory()) {
            root = source;
        } else if (source.isFile()) {
            if (tempDir == null) {
                throw new IOException("无法创建临时目录");
            }
            validateZip(source, tempDir);
            try {
                LuaUtil.unZip(source.getAbsolutePath(), tempDir.getAbsolutePath());
            } catch (Throwable error) {
                throw new IOException("模块压缩包解压失败", error);
            }
            root = tempDir;
        } else {
            return result;
        }
        List<File> moduleDirectories = new ArrayList<>();
        findModuleDirectories(root, moduleDirectories, 0);
        for (File directory : moduleDirectories) {
            Module module = readModule(directory);
            if (module != null) {
                result.add(module);
            }
        }
        return result;
    }

    /** Installs all inspected modules, replacing same-name modules safely. */
    public static InstallResult install(Context context, List<Module> modules) {
        int imported = 0;
        int failed = 0;
        if (context == null || modules == null) {
            return new InstallResult(0, 0);
        }
        File modulesDir = net.fusionapp.core.config.a.b(context);
        for (Module module : modules) {
            if (installOne(modulesDir, module)) {
                imported++;
            } else {
                failed++;
            }
        }
        return new InstallResult(imported, failed);
    }

    /** Removes a temporary extraction directory. */
    public static void cleanup(File directory) {
        if (directory != null && directory.exists()) {
            try {
                LuaUtil.rmDir(directory);
            } catch (Throwable ignored) {
                // Cache files can be cleaned up by the system later.
            }
        }
    }

    public static boolean isModulePackage(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.endsWith(".fam")
                || lower.endsWith(".zip")
                || lower.endsWith(".module");
    }

    private static void findModuleDirectories(File directory, List<File> out, int depth) {
        if (directory == null || !directory.isDirectory() || depth > 3) {
            return;
        }
        if (new File(directory, "config.json").isFile()) {
            out.add(directory);
            return;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child == null || !child.isDirectory()) {
                continue;
            }
            String name = child.getName();
            if (".build".equals(name) || ".git".equals(name)
                    || "__MACOSX".equals(name)) {
                continue;
            }
            findModuleDirectories(child, out, depth + 1);
        }
    }

    private static Module readModule(File directory) {
        try {
            String text = FileUtil.read(new File(directory, "config.json"));
            if (text == null) {
                return null;
            }
            if (text.length() > 0 && text.charAt(0) == '\uFEFF') {
                text = text.substring(1);
            }
            JSONObject json = new JSONObject(text);
            String name = json.optString("name", "").trim();
            if (!MODULE_NAME.matcher(name).matches()) {
                return null;
            }
            String displayName = json.optString("displayName", "").trim();
            if (TextUtils.isEmpty(displayName)) {
                displayName = name;
            }
            Object version = json.opt("version");
            String versionText = version == null ? "" : String.valueOf(version);
            return new Module(directory, name, displayName,
                    json.optString("author", "").trim(),
                    versionText,
                    json.optString("description", "").trim());
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean installOne(File modulesDir, Module module) {
        if (modulesDir == null || module == null || module.directory == null
                || !module.directory.isDirectory()) {
            return false;
        }
        if (!modulesDir.isDirectory() && !modulesDir.mkdirs()) {
            return false;
        }
        String stamp = String.valueOf(System.nanoTime());
        File target = new File(modulesDir, module.name);
        File staging = new File(modulesDir, ".import_" + module.name + "_" + stamp);
        if (!LuaUtil.copyDir(module.directory, staging)) {
            cleanup(staging);
            return false;
        }
        File backup = new File(modulesDir, ".backup_" + module.name + "_" + stamp);
        boolean movedOld = false;
        try {
            if (target.exists()) {
                if (!target.renameTo(backup)) {
                    cleanup(staging);
                    return false;
                }
                movedOld = true;
            }
            if (!staging.renameTo(target)) {
                if (movedOld && !target.exists()) {
                    backup.renameTo(target);
                }
                cleanup(staging);
                return false;
            }
            if (movedOld) {
                cleanup(backup);
            }
            return true;
        } catch (Throwable error) {
            if (movedOld && !target.exists()) {
                backup.renameTo(target);
            }
            cleanup(staging);
            return false;
        }
    }

    /** Rejects zip-slip entries before handing the archive to LuaUtil.unZip. */
    private static void validateZip(File archive, File tempDir) throws IOException {
        File canonicalRoot;
        try {
            canonicalRoot = tempDir.getCanonicalFile();
        } catch (Throwable error) {
            throw new IOException("临时目录不可用", error);
        }
        try (ZipFile zip = new ZipFile(archive)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name == null || name.isEmpty()) {
                    continue;
                }
                if (name.length() > MAX_ZIP_ENTRY_PATH || name.indexOf('\0') >= 0
                        || name.startsWith("/") || name.startsWith("\\")
                        || name.contains("..")) {
                    throw new IOException("模块压缩包包含不安全的路径：" + name);
                }
                File target = new File(canonicalRoot, name);
                String targetPath = target.getCanonicalPath();
                if (!targetPath.equals(canonicalRoot.getPath())
                        && !targetPath.startsWith(canonicalRoot.getPath()
                        + File.separator)) {
                    throw new IOException("模块压缩包包含不安全的路径：" + name);
                }
            }
        } catch (IOException error) {
            throw error;
        } catch (Throwable error) {
            throw new IOException("模块压缩包无法读取", error);
        }
    }
}
