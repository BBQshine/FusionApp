package net.fusionapp.editor.ui.fragment;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.util.Log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/**
 * Copies documents chosen by the system picker into one project directory.
 * Content is streamed to a temporary sibling file and renamed only when the
 * complete copy succeeded, so a cancelled/failed provider read never leaves a
 * half-written project file behind. Existing names are never overwritten.
 */
final class ProjectFileImporter {

    private static final String TAG = "FusionFileImport";

    static final class Result {
        final List<File> imported = new ArrayList<>();
        final List<String> failed = new ArrayList<>();
        int renamed;
    }

    private ProjectFileImporter() {
    }

    static Result importUris(Context context, File folder, List<Uri> uris) {
        Result result = new Result();
        if (context == null || folder == null || !folder.isDirectory() || uris == null) {
            return result;
        }
        ContentResolver resolver = context.getApplicationContext().getContentResolver();
        for (Uri uri : uris) {
            if (uri == null) {
                continue;
            }
            String preferredName = displayName(resolver, uri);
            File temp = null;
            try (InputStream in = resolver.openInputStream(uri)) {
                if (in == null) {
                    throw new IOException("provider returned no stream");
                }
                temp = File.createTempFile(".fa_import_", ".tmp", folder);
                try (FileOutputStream out = new FileOutputStream(temp)) {
                    byte[] buffer = new byte[16 * 1024];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        out.write(buffer, 0, read);
                    }
                    out.flush();
                }
                File target = uniqueTarget(folder, preferredName);
                if (!temp.renameTo(target)) {
                    // A name may have appeared between exists() and rename();
                    // retry a few alternative names without touching that file.
                    File renamed = null;
                    for (int i = 0; i < 20 && renamed == null; i++) {
                        File next = uniqueTarget(folder, preferredName);
                        if (!next.exists() && temp.renameTo(next)) {
                            renamed = next;
                        }
                    }
                    if (renamed == null) {
                        throw new IOException("cannot move imported file into place");
                    }
                    target = renamed;
                }
                temp = null;
                result.imported.add(target);
                if (!target.getName().equals(preferredName)) {
                    result.renamed++;
                }
            } catch (Throwable error) {
                Log.w(TAG, "import failed: " + uri, error);
                result.failed.add(preferredName);
                if (temp != null) {
                    //noinspection ResultOfMethodCallIgnored
                    temp.delete();
                }
            }
        }
        return result;
    }

    private static String displayName(ContentResolver resolver, Uri uri) {
        String name = null;
        try (Cursor cursor = resolver.query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (column >= 0) {
                    name = cursor.getString(column);
                }
            }
        } catch (Throwable ignored) {
        }
        if (name == null || name.trim().isEmpty()) {
            String last = uri.getLastPathSegment();
            name = last == null ? "imported_file" : Uri.decode(last);
        }
        // Providers may supply path-like labels. Keep only one safe leaf name.
        int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
        if (slash >= 0) {
            name = name.substring(slash + 1);
        }
        name = name.replace("\0", "").trim();
        if (name.isEmpty() || ".".equals(name) || "..".equals(name)) {
            name = "imported_file";
        }
        // Avoid filesystem ENAMETOOLONG while retaining the extension.
        if (name.length() > 180) {
            int dot = name.lastIndexOf('.');
            String extension = dot > 0 && name.length() - dot <= 24
                    ? name.substring(dot) : "";
            name = name.substring(0, 180 - extension.length()) + extension;
        }
        return name;
    }

    private static File uniqueTarget(File folder, String name) {
        File first = new File(folder, name);
        if (!first.exists()) {
            return first;
        }
        int dot = name.lastIndexOf('.');
        String stem = dot > 0 ? name.substring(0, dot) : name;
        String extension = dot > 0 ? name.substring(dot) : "";
        for (int i = 1; i < 10000; i++) {
            File candidate = new File(folder, stem + " (" + i + ")" + extension);
            if (!candidate.exists()) {
                return candidate;
            }
        }
        return new File(folder, stem + " (" + System.currentTimeMillis() + ")" + extension);
    }
}
