package net.fusionapp.ui.fragment.manual;

import android.annotation.SuppressLint;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extracts the bundled Lua manual zip and parses the text format inside it.
 *
 * <p>The zip is stored at {@code assets/manual/code.zip}. It contains one text file per category
 * (for example {@code 基础}, {@code 布局}, {@code FAS}). Every article uses:</p>
 *
 * <pre>
 * 《《标题》》
 * 【【正文】】
 * </pre>
 *
 * <p>Some legacy entries have a missing title closer or a stray opener; the parser tolerates those
 * and recovers the article instead of discarding it.</p>
 */
public final class LuaManualRepository {

    private static final String TAG = "FA2Manual";
    private static final String ASSET_ZIP = "manual/code.zip";
    private static final String[] CATEGORY_ORDER = {
            "基础", "布局", "界面", "笔记", "网络", "文件", "实用", "其他", "androlua", "lntent", "FAS"
    };
    private static final Object LOCK = new Object();

    private LuaManualRepository() {
    }

    public static List<ManualEntry> load(Context context, File targetDir) throws IOException {
        synchronized (LOCK) {
            deleteRecursively(targetDir);
            if (!targetDir.mkdirs() && !targetDir.isDirectory()) {
                throw new IOException("无法创建手册解压目录: " + targetDir);
            }
            extract(context, targetDir);
            List<ManualEntry> entries = readEntries(targetDir);
            Log.d(TAG, "loaded " + entries.size() + " entries from " + targetDir);
            return entries;
        }
    }

    @SuppressLint("NewApi")
    private static void extract(Context context, File targetDir) throws IOException {
        // The zip was created on Windows with GBK file names. The ZipInputStream charset
        // constructor is available from Android 7.0 (API 24); older devices fall back to the
        // platform default. Article contents themselves are UTF-8.
        Charset nameCharset = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                ? Charset.forName("GBK") : Charset.defaultCharset();
        String basePath = targetDir.getCanonicalPath() + File.separator;
        try (InputStream raw = context.getAssets().open(ASSET_ZIP);
             ZipInputStream zip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N
                     ? new ZipInputStream(raw, nameCharset)
                     : new ZipInputStream(raw)) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    zip.closeEntry();
                    continue;
                }
                String name = entry.getName().replace('\\', '/');
                File out = new File(targetDir, name);
                String canonical = out.getCanonicalPath();
                if (!canonical.startsWith(basePath)) {
                    zip.closeEntry();
                    throw new IOException("非法压缩条目: " + name);
                }
                File parent = out.getParentFile();
                if (parent != null && !parent.exists() && !parent.mkdirs()) {
                    zip.closeEntry();
                    throw new IOException("无法创建目录: " + parent);
                }
                try (FileOutputStream fos = new FileOutputStream(out)) {
                    int read;
                    while ((read = zip.read(buffer)) > 0) {
                        fos.write(buffer, 0, read);
                    }
                }
                zip.closeEntry();
            }
        }
    }

    private static List<ManualEntry> readEntries(File root) throws IOException {
        List<File> files = new ArrayList<>();
        collectFiles(root, files);
        Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                int ra = categoryRank(a.getName());
                int rb = categoryRank(b.getName());
                if (ra != rb) {
                    return ra < rb ? -1 : 1;
                }
                return a.getName().compareTo(b.getName());
            }
        });

        List<ManualEntry> entries = new ArrayList<>();
        for (File file : files) {
            String category = file.getName();
            String categoryLabel = categoryLabel(category);
            parseFile(category, categoryLabel, file, entries);
        }
        return entries;
    }

    private static void collectFiles(File dir, List<File> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child.isDirectory()) {
                collectFiles(child, out);
            } else if (!child.getName().startsWith(".")) {
                out.add(child);
            }
        }
    }

    private static int categoryRank(String name) {
        for (int i = 0; i < CATEGORY_ORDER.length; i++) {
            if (CATEGORY_ORDER[i].equalsIgnoreCase(name)) {
                return i;
            }
        }
        return CATEGORY_ORDER.length;
    }

    public static String categoryLabel(String category) {
        if ("androlua".equalsIgnoreCase(category)) {
            return "AndroLua";
        }
        if ("lntent".equalsIgnoreCase(category) || "intent".equalsIgnoreCase(category)) {
            return "Intent";
        }
        return category;
    }

    private static void parseFile(String category, String categoryLabel, File file,
                                  List<ManualEntry> out) throws IOException {
        String currentTitle = null;
        StringBuilder body = new StringBuilder();
        boolean bodyClosed = false;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.startsWith("《《")) {
                    String rest = trimmed.substring(2);
                    String title;
                    if (rest.endsWith("》》")) {
                        title = rest.substring(0, rest.length() - 2);
                    } else if (rest.endsWith("】】")) {
                        // Some old entries use the body closer on the title line.
                        title = rest.substring(0, rest.length() - 2);
                    } else {
                        title = rest;
                    }
                    title = title.trim();
                    if (!title.isEmpty()) {
                        addEntry(out, category, categoryLabel, currentTitle, body);
                        currentTitle = title;
                        body.setLength(0);
                        bodyClosed = false;
                    } else {
                        // A stray opener in an old entry; keep attaching following lines to
                        // the current article.
                    }
                    continue;
                }
                if (currentTitle == null) {
                    continue;
                }
                if (trimmed.startsWith("【【")) {
                    String rest = trimmed.substring(2);
                    if (rest.endsWith("】】")) {
                        appendBody(body, rest.substring(0, rest.length() - 2));
                        bodyClosed = true;
                    } else {
                        appendBody(body, rest);
                    }
                } else if (trimmed.endsWith("】】")) {
                    int end = line.lastIndexOf("】】");
                    appendBody(body, end < 0 ? line : line.substring(0, end));
                    bodyClosed = true;
                } else if (!bodyClosed) {
                    body.append(line).append('\n');
                }
            }
        }
        addEntry(out, category, categoryLabel, currentTitle, body);
    }

    private static void appendBody(StringBuilder body, String line) {
        body.append(line).append('\n');
    }

    private static void addEntry(List<ManualEntry> out, String category, String categoryLabel,
                                 String title, StringBuilder body) {
        if (title == null) {
            return;
        }
        String content = body.toString().trim();
        if (content.isEmpty()) {
            return;
        }
        out.add(new ManualEntry(category, categoryLabel, title, content));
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
        file.delete();
    }

    public static final class ManualEntry {
        public final String category;
        public final String categoryLabel;
        public final String title;
        public final String content;
        public final String searchText;

        ManualEntry(String category, String categoryLabel, String title, String content) {
            this.category = category;
            this.categoryLabel = categoryLabel;
            this.title = title;
            this.content = content;
            String haystack = category + "\n" + categoryLabel + "\n" + title + "\n" + content;
            this.searchText = haystack.toLowerCase(Locale.ROOT);
        }
    }
}
