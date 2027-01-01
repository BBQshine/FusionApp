package net.fusionapp.ui.fragment.tools;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.fusionapp.project.ProjectSigningConfig;

/**
 * Restores source backups written by {@link SourceBackup}.
 *
 * A backup can be either the outer .zip containing several &lt;project&gt;.fap
 * entries (the normal "备份源码" result) or one standalone .fap archive.
 * New .fap archives contain the project contents directly at the archive root.
 * For compatibility, an old .fap which wraps everything in one directory named
 * after the project is also accepted and that redundant wrapper is stripped.
 */
final class SourceRestore {
    interface Progress {
        void onProgress(int filesDone, long bytesDone, String current);
    }

    static final class Plan {
        final String name;
        final File fapFile;

        Plan(String name, File fapFile) {
            this.name = name;
            this.fapFile = fapFile;
        }
    }

    static final class Result {
        int projects;
        int files;
        long bytes;
    }

    private SourceRestore() {
    }

    /**
     * Reads the selected backup and turns every contained project archive into a
     * Plan. Nested .fap files are copied into workDir so the source URI stream
     * only has to be read once.
     */
    static List<Plan> prepare(File selectedArchive, String displayName, File workDir)
            throws IOException {
        if (selectedArchive == null || !selectedArchive.isFile()) {
            throw new IOException("无法读取所选备份文件");
        }
        if (workDir == null || (!workDir.isDirectory() && !workDir.mkdirs())) {
            throw new IOException("无法创建还原临时目录");
        }
        try (ZipFile outer = openZip(selectedArchive)) {
            List<ZipEntry> fapEntries = new ArrayList<>();
            Enumeration<? extends ZipEntry> all = outer.entries();
            while (all.hasMoreElements()) {
                ZipEntry entry = all.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String name = entry.getName().replace('\\', '/');
                if (name.toLowerCase(Locale.ROOT).endsWith(".fap")) {
                    fapEntries.add(entry);
                }
            }
            if (!fapEntries.isEmpty()) {
                if (fapEntries.size() > 500) {
                    throw new IOException("备份内的工程数量过多");
                }
                List<Plan> plans = new ArrayList<>();
                Set<String> names = new HashSet<>();
                int index = 0;
                for (ZipEntry entry : fapEntries) {
                    String archiveName = basename(entry.getName().replace('\\', '/'));
                    String projectName = stripExtension(archiveName, ".fap");
                    validateProjectName(projectName);
                    if (!names.add(projectName)) {
                        throw new IOException("备份中存在重名工程：" + projectName);
                    }
                    File fapFile = new File(workDir, "project_" + (index++) + ".fap");
                    try (InputStream in = outer.getInputStream(entry);
                         OutputStream out = new BufferedOutputStream(new FileOutputStream(fapFile))) {
                        copy(in, out);
                    }
                    plans.add(new Plan(projectName, fapFile));
                }
                return plans;
            }
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            throw new IOException("不是可还原的源码备份（" + t.getMessage() + "）", t);
        }

        // No nested .fap: treat the picked file as one standalone project archive.
        String label = displayName == null ? "" : basename(displayName.replace('\\', '/'));
        if (label.isEmpty()) {
            label = selectedArchive.getName();
        }
        String projectName = stripExtension(label, ".fap");
        if (projectName.equals(label)) {
            projectName = stripExtension(projectName, ".zip");
        }
        validateProjectName(projectName);
        List<Plan> one = new ArrayList<>();
        one.add(new Plan(projectName, selectedArchive));
        return one;
    }

    private static ZipFile openZip(File archive) throws IOException {
        try {
            return new ZipFile(archive);
        } catch (IOException e) {
            throw new IOException("不是有效的 ZIP / .fap 备份文件", e);
        }
    }

    /**
     * Extracts all archives into staging directories inside the projects root,
     * validates app.json, then swaps them into place. Existing projects are
     * replaced only after every archive was successfully staged; on an I/O error
     * already-swapped projects are rolled back to their previous directories.
     */
    static Result restore(File projectsDir, List<Plan> plans, Progress progress)
            throws IOException {
        if (projectsDir == null) {
            throw new IOException("找不到工程目录");
        }
        if (!projectsDir.isDirectory() && !projectsDir.mkdirs() && !projectsDir.isDirectory()) {
            throw new IOException("无法创建工程目录：" + projectsDir);
        }
        if (plans == null || plans.isEmpty()) {
            throw new IOException("备份中没有可还原的工程");
        }
        final File root = projectsDir.getCanonicalFile();
        File stageRoot = new File(root, ".fa2_restore_stage_" + Long.toHexString(System.nanoTime()));
        if (!stageRoot.mkdirs()) {
            throw new IOException("无法创建还原暂存目录");
        }
        Result result = new Result();
        List<File> staged = new ArrayList<>();
        List<File> destinations = new ArrayList<>();
        List<File> oldDirs = new ArrayList<>();
        List<Integer> appliedCount = new ArrayList<>();
        try {
            for (int i = 0; i < plans.size(); i++) {
                Plan plan = plans.get(i);
                File stage = new File(stageRoot, "new_" + i);
                if (!stage.mkdirs()) {
                    throw new IOException("无法创建暂存工程目录");
                }
                extractFap(plan, stage, root, result, progress);
                if (!new File(stage, "app.json").isFile()) {
                    throw new IOException("工程“" + plan.name + "”不是有效的源码备份（缺少 app.json）");
                }
                File destination = new File(root, plan.name).getCanonicalFile();
                if (!root.equals(destination.getParentFile())) {
                    throw new IOException("工程名不安全：" + plan.name);
                }
                staged.add(stage);
                destinations.add(destination);
            }

            for (int i = 0; i < staged.size(); i++) {
                File stage = staged.get(i);
                File destination = destinations.get(i);
                File old = null;
                if (destination.exists()) {
                    old = new File(stageRoot, "old_" + i);
                    if (!destination.renameTo(old)) {
                        throw new IOException("无法备份同名工程：" + destination.getName());
                    }
                }
                if (!stage.renameTo(destination)) {
                    if (old != null && old.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        old.renameTo(destination);
                    }
                    throw new IOException("无法写入还原工程：" + destination.getName());
                }
                oldDirs.add(old);
                appliedCount.add(i);
            }
            // All swaps succeeded. Carry an existing project's own .signing
            // directory over to the restored project before deleting the old
            // one: backups intentionally exclude signing credentials, but
            // restoring source must not wipe the project's signing setup.
            for (int i = 0; i < oldDirs.size(); i++) {
                File old = oldDirs.get(i);
                if (old == null) {
                    continue;
                }
                File oldSigning = new File(old, ProjectSigningConfig.SIGNING_DIR);
                File destination = destinations.get(i);
                File newSigning = new File(destination, ProjectSigningConfig.SIGNING_DIR);
                if (oldSigning.isDirectory() && !newSigning.exists()) {
                    // Copy (not move) so a rollback can still delete the new
                    // project and restore the old directory including .signing.
                    if (!copyTree(oldSigning, newSigning)) {
                        throw new IOException("无法保留工程签名配置："
                                + destination.getName());
                    }
                }
            }
            // Old same-name projects are no longer needed.
            for (File old : oldDirs) {
                if (old != null) {
                    deleteTree(old);
                }
            }
            result.projects = plans.size();
            return result;
        } catch (IOException e) {
            // Roll back projects already swapped in this run. The staging/new_i
            // dirs still remaining are cleaned by the finally block below.
            for (int k = appliedCount.size() - 1; k >= 0; k--) {
                int i = appliedCount.get(k);
                File destination = destinations.get(i);
                deleteTree(destination);
                File old = oldDirs.size() > k ? oldDirs.get(k) : null;
                if (old != null && old.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    old.renameTo(destination);
                }
            }
            throw e;
        } finally {
            deleteTree(stageRoot);
        }
    }

    private static void extractFap(final Plan plan, final File stage, final File projectsRoot,
                                   final Result result, final Progress progress) throws IOException {
        try (ZipFile zip = openZip(plan.fapFile)) {
            List<ZipEntry> entries = new ArrayList<>();
            Enumeration<? extends ZipEntry> enumeration = zip.entries();
            while (enumeration.hasMoreElements()) {
                entries.add(enumeration.nextElement());
            }
            String legacyRoot = plan.name;
            boolean legacy = true;
            boolean sawAny = false;
            for (ZipEntry entry : entries) {
                String name = normalizedZipName(entry.getName());
                String noSlash = trimTrailingSlash(name);
                if (noSlash.isEmpty()) {
                    continue;
                }
                sawAny = true;
                if (!noSlash.equals(legacyRoot) && !noSlash.startsWith(legacyRoot + "/")) {
                    legacy = false;
                    break;
                }
            }
            legacy = legacy && sawAny;
            long lastReport = 0L;
            final String stagePath = stage.getCanonicalPath();
            for (ZipEntry entry : entries) {
                String name = normalizedZipName(entry.getName());
                if (legacy) {
                    if (name.equals(legacyRoot)) {
                        continue;
                    }
                    if (name.startsWith(legacyRoot + "/")) {
                        name = name.substring(legacyRoot.length() + 1);
                    }
                }
                if (name.isEmpty()) {
                    continue;
                }
                if (name.startsWith("/") || name.indexOf('\0') >= 0) {
                    throw new IOException("备份包含不安全路径：" + entry.getName());
                }
                String[] parts = name.split("/");
                StringBuilder clean = new StringBuilder();
                for (String part : parts) {
                    if (part.isEmpty() || ".".equals(part) || "..".equals(part)) {
                        throw new IOException("备份包含不安全路径：" + entry.getName());
                    }
                    if (clean.length() > 0) {
                        clean.append('/');
                    }
                    clean.append(part);
                }
                String relative = clean.toString();
                // Old backups may still contain .signing; never restore signing
                // keys or password files from an archive into a project.
                if (relative.equals(ProjectSigningConfig.SIGNING_DIR)
                        || relative.startsWith(ProjectSigningConfig.SIGNING_DIR + "/")) {
                    continue;
                }
                File target = new File(stage, relative);
                String targetPath = target.getCanonicalPath();
                if (!targetPath.startsWith(stagePath + File.separator)) {
                    throw new IOException("备份路径越出工程目录：" + entry.getName());
                }
                if (entry.isDirectory()) {
                    if (!target.isDirectory() && !target.mkdirs() && !target.isDirectory()) {
                        throw new IOException("无法创建还原目录：" + relative);
                    }
                    continue;
                }
                File parent = target.getParentFile();
                if (parent != null && !parent.isDirectory()
                        && !parent.mkdirs() && !parent.isDirectory()) {
                    throw new IOException("无法创建还原目录：" + parent.getName());
                }
                long written = 0L;
                try (InputStream in = zip.getInputStream(entry);
                     OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                        written += read;
                    }
                }
                result.files++;
                result.bytes += written;
                long now = System.currentTimeMillis();
                if (progress != null && (result.files <= 1 || now - lastReport >= 120L)) {
                    lastReport = now;
                    progress.onProgress(result.files, result.bytes, plan.name + "/" + relative);
                }
            }
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            throw new IOException("解压工程“" + plan.name + "”失败：" + t.getMessage(), t);
        }
    }

    private static String normalizedZipName(String raw) {
        if (raw == null) {
            return "";
        }
        String name = raw.replace('\\', '/');
        while (name.startsWith("./")) {
            name = name.substring(2);
        }
        return name;
    }

    private static String trimTrailingSlash(String value) {
        while (value.endsWith("/") && value.length() > 0) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private static void validateProjectName(String name) throws IOException {
        if (name == null || name.isEmpty() || name.length() > 180
                || ".".equals(name) || "..".equals(name) || name.startsWith(".")
                || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                || name.indexOf('\0') >= 0) {
            throw new IOException("备份中的工程名无效：" + name);
        }
        if (name.indexOf(':') >= 0) {
            throw new IOException("备份中的工程名无效：" + name);
        }
    }

    private static String basename(String path) {
        if (path == null) {
            return "";
        }
        int slash = path.lastIndexOf('/');
        return slash >= 0 ? path.substring(slash + 1) : path;
    }

    private static String stripExtension(String name, String lowerSuffix) {
        if (name != null && name.toLowerCase(Locale.ROOT).endsWith(lowerSuffix)) {
            return name.substring(0, name.length() - lowerSuffix.length());
        }
        return name == null ? "" : name;
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        out.flush();
    }

    private static boolean copyTree(File source, File target) {
        if (source == null || !source.exists()) {
            return false;
        }
        if (source.isDirectory()) {
            if (!target.isDirectory() && !target.mkdirs() && !target.isDirectory()) {
                return false;
            }
            File[] children = source.listFiles();
            if (children == null) {
                return true;
            }
            for (File child : children) {
                if (!copyTree(child, new File(target, child.getName()))) {
                    return false;
                }
            }
            return true;
        }
        if (!source.isFile()) {
            return true;
        }
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory()
                && !parent.mkdirs() && !parent.isDirectory()) {
            return false;
        }
        try (InputStream in = new java.io.FileInputStream(source);
             OutputStream out = new BufferedOutputStream(new FileOutputStream(target))) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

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
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }
}
