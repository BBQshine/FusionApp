package net.fusionapp.ui.fragment.tools;

import android.os.SystemClock;

import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import net.fusionapp.project.ProjectSigningConfig;

/**
 * Creates a source backup in two ZIP layers. Each selected project directory
 * is first written to its own {@code <project>.fap} ZIP file. The .fap archive
 * contains the project's files and subdirectories directly at its root (there
 * is NO enclosing project-name directory); all of those {@code .fap} files are
 * then compressed together into the final outer ZIP.
 */
final class SourceBackup {
    interface Progress {
        void onProgress(int filesDone, long bytesDone, String current);
    }

    static final class Result {
        int files;
        long bytes;
    }

    private SourceBackup() {
    }

    static Result writeZip(OutputStream raw, List<File> projects, File workDir,
                           Progress progress)
            throws IOException {
        if (workDir == null || (!workDir.isDirectory() && !workDir.mkdirs())) {
            throw new IOException("无法创建临时目录");
        }
        ZipOutputStream outer = new ZipOutputStream(new BufferedOutputStream(raw));
        Result result = new Result();
        try {
            for (File project : projects) {
                if (!project.isDirectory()) {
                    continue;
                }
                String fapName = project.getName() + ".fap";
                File fap = new File(workDir, fapName);
                writeProjectArchive(fap, project, result, progress);
                ZipEntry fapEntry = new ZipEntry(fapName);
                fapEntry.setTime(fap.lastModified());
                outer.putNextEntry(fapEntry);
                try (InputStream input = new FileInputStream(fap)) {
                    byte[] buffer = new byte[64 * 1024];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        outer.write(buffer, 0, read);
                    }
                } finally {
                    outer.closeEntry();
                }
                if (!fap.delete()) {
                    fap.deleteOnExit();
                }
                if (progress != null) {
                    progress.onProgress(result.files, result.bytes, fapName);
                }
            }
            outer.finish();
            outer.flush();
        } finally {
            outer.close();
        }
        return result;
    }

    private static void writeProjectArchive(File fap, File project, Result result,
                                            Progress progress) throws IOException {
        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(
                new FileOutputStream(fap)))) {
            // Keep the project directory itself out of the archive. Its contents
            // (app.json, pages/, images/, ...) are the archive root entries.
            zipDirectory(zip, project, "", result, progress);
            zip.finish();
        }
    }

    private static void zipDirectory(ZipOutputStream zip, File directory, String zipPrefix,
                                     Result result, Progress progress) throws IOException {
        File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareToIgnoreCase(right.getName());
            }
        });
        long lastUpdate = 0L;
        for (File child : children) {
            // Signing credentials (key.jks + encrypted passwords) must never
            // leave the project with a shareable .fap source backup.
            if (zipPrefix.isEmpty() && ProjectSigningConfig.SIGNING_DIR.equals(child.getName())) {
                continue;
            }
            String entryName = zipPrefix.isEmpty()
                    ? child.getName() : zipPrefix + "/" + child.getName();
            if (child.isDirectory()) {
                zip.putNextEntry(new ZipEntry(entryName.replace('\\', '/') + "/"));
                zip.closeEntry();
                zipDirectory(zip, child, entryName, result, progress);
                continue;
            }
            if (!child.isFile()) {
                continue;
            }
            ZipEntry entry = new ZipEntry(entryName.replace('\\', '/'));
            entry.setTime(child.lastModified());
            zip.putNextEntry(entry);
            long written = 0L;
            try (InputStream input = new FileInputStream(child)) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = input.read(buffer)) != -1) {
                    zip.write(buffer, 0, read);
                    written += read;
                }
            } finally {
                zip.closeEntry();
            }
            result.files++;
            result.bytes += written;
            long now = SystemClock.uptimeMillis();
            if (progress != null && (result.files <= 1 || now - lastUpdate >= 120L)) {
                lastUpdate = now;
                progress.onProgress(result.files, result.bytes, entryName);
            }
        }
    }
}
