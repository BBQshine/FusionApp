package net.fusionapp.ui.fragment.tools;

import android.content.Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Built-in DEX repository backed by {@code assets/dexmod.zip}.
 *
 * <p>The zip is copied to the private cache once per operation before it is read with
 * ZipFile (the asset is stored with a data descriptor, so ZipInputStream cannot report
 * reliable entry sizes). Only root-level .dex entries are exposed.</p>
 */
public final class DexRepository {

    private static final String ASSET_NAME = "dexmod.zip";

    private DexRepository() {
    }

    public static final class Entry {
        public final String name;
        public final long size;

        Entry(String name, long size) {
            this.name = name;
            this.size = size;
        }
    }

    public static final class Result {
        public int added;
        public int overwritten;
        public int failed;
        public final List<String> failedNames = new ArrayList<>();

        public int totalOk() {
            return added + overwritten;
        }
    }

    /** List all root-level DEX entries shipped inside the asset zip. */
    public static List<Entry> loadEntries(Context context) throws IOException {
        File zip = ensureZip(context);
        List<Entry> result = new ArrayList<>();
        ZipFile zipFile = new ZipFile(zip);
        try {
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                if (!isDexEntry(entry)) {
                    continue;
                }
                result.add(new Entry(entry.getName(), entry.getSize()));
            }
        } finally {
            zipFile.close();
        }
        Collections.sort(result, new Comparator<Entry>() {
            @Override
            public int compare(Entry a, Entry b) {
                return a.name.toLowerCase(Locale.US)
                        .compareTo(b.name.toLowerCase(Locale.US));
            }
        });
        return result;
    }

    /**
     * Copy selected DEX entries into the project's top-level libs directory.
     * Writes go through a temporary file so an interrupted copy never leaves a partial
     * target DEX in place.
     */
    public static Result add(Context context, File projectDir, List<String> names)
            throws IOException {
        Result result = new Result();
        if (names == null || names.isEmpty()) {
            return result;
        }
        File zipFile = ensureZip(context);
        File libs = new File(projectDir, "libs");
        if (!libs.exists() && !libs.mkdirs() && !libs.isDirectory()) {
            throw new IOException("cannot create project libs directory: " + libs);
        }
        ZipFile zip = new ZipFile(zipFile);
        try {
            for (String name : names) {
                if (!isSafeDexName(name)) {
                    result.failed++;
                    result.failedNames.add(name);
                    continue;
                }
                ZipEntry entry = zip.getEntry(name);
                if (!isDexEntry(entry)) {
                    result.failed++;
                    result.failedNames.add(name);
                    continue;
                }
                File target = new File(libs, name);
                File temp = new File(libs, "." + name + ".tmp");
                boolean existed = target.isFile();
                InputStream in = null;
                OutputStream out = null;
                try {
                    if (temp.exists() && !temp.delete()) {
                        throw new IOException("cannot replace temporary file " + temp);
                    }
                    in = zip.getInputStream(entry);
                    out = new FileOutputStream(temp);
                    copy(in, out);
                    out.flush();
                    out.close();
                    out = null;
                    in.close();
                    in = null;
                    if (temp.length() != entry.getSize()) {
                        throw new IOException("size mismatch for " + name);
                    }
                    if (existed && !target.delete()) {
                        throw new IOException("cannot overwrite " + target);
                    }
                    if (!temp.renameTo(target)) {
                        throw new IOException("cannot write " + target);
                    }
                    if (existed) {
                        result.overwritten++;
                    } else {
                        result.added++;
                    }
                } catch (IOException error) {
                    result.failed++;
                    result.failedNames.add(name);
                    if (temp.exists()) {
                        //noinspection ResultOfMethodCallIgnored
                        temp.delete();
                    }
                } finally {
                    closeQuietly(in);
                    closeQuietly(out);
                }
            }
        } finally {
            zip.close();
        }
        return result;
    }

    private static File ensureZip(Context context) throws IOException {
        File cache = new File(context.getCacheDir(), ASSET_NAME);
        File temp = new File(context.getCacheDir(), ASSET_NAME + ".tmp");
        InputStream in = context.getAssets().open(ASSET_NAME);
        OutputStream out = new FileOutputStream(temp);
        try {
            copy(in, out);
            out.flush();
        } finally {
            closeQuietly(out);
            closeQuietly(in);
        }
        if (cache.exists() && !cache.delete()) {
            throw new IOException("cannot replace cached dex repository");
        }
        if (!temp.renameTo(cache)) {
            throw new IOException("cannot cache dex repository");
        }
        return cache;
    }

    private static boolean isDexEntry(ZipEntry entry) {
        if (entry == null || entry.isDirectory()) {
            return false;
        }
        String name = entry.getName();
        if (name == null || name.length() <= 4 || name.indexOf('/') >= 0
                || name.indexOf('\\') >= 0 || name.equals("..")) {
            return false;
        }
        return name.toLowerCase(Locale.US).endsWith(".dex");
    }

    private static boolean isSafeDexName(String name) {
        return name != null && name.length() > 4 && name.indexOf('/') < 0
                && name.indexOf('\\') < 0
                && name.toLowerCase(Locale.US).endsWith(".dex");
    }

    private static void copy(InputStream in, OutputStream out) throws IOException {
        byte[] buffer = new byte[64 * 1024];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
    }

    private static void closeQuietly(java.io.Closeable closeable) {
        if (closeable == null) {
            return;
        }
        try {
            closeable.close();
        } catch (IOException ignored) {
        }
    }
}
