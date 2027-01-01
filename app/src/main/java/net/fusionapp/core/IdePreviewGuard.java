package net.fusionapp.core;

import android.content.Context;
import android.content.Intent;

import androidx.preference.PreferenceManager;

import net.fusionapp.core.util.FileUtil;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Safety net for projects executed in the IDE's FusionActivity preview.
 *
 * <p>The preview runs in the IDE process (package net.fusionapp), so a script
 * that clears the app's data would also delete the user's source projects. This
 * guard is inert in a packaged app. It blocks the common data-clearing idioms
 * before Lua starts and installs runtime guards around os.execute/os.remove in
 * the preview Lua state as a second line of defence.</p>
 *
 * <p>The whole guard can be turned off from Settings (preference
 * {@link #PREF_KEY}); it is enabled by default.</p>
 */
public final class IdePreviewGuard {

    public static final String TITLE = "IDE 预览已阻止";
    public static final String PREF_KEY = "ide_preview_guard";
    private static final String IDE_PACKAGE = "net.fusionapp";
    private static final int MAX_SCAN_FILE_BYTES = 8 * 1024 * 1024;
    private static final Pattern PM_CLEAR =
            Pattern.compile("\\bpm[^a-z0-9]{0,24}clear\\b");
    private static final Pattern CMD_PACKAGE_CLEAR =
            Pattern.compile("\\bcmd[^a-z0-9]{0,24}package[^a-z0-9]{0,24}clear\\b");
    private static final Pattern CLEAR_API = Pattern.compile(
            "\\b(clearapplicationuserdata|deletesharedpreferences|deletedatabase)\\b");
    private static final Pattern RM_DIR_CALL = Pattern.compile(
            "(\\bluautil\\s*\\.\\s*rmdir\\s*\\(|\\brmdir\\s*\\()");
    private static final Pattern FILE_DELETE_CALL = Pattern.compile(
            "(\\.delete\\s*\\(|\\bos\\.remove\\s*\\()");
    private static final Pattern DELETE_RECURSIVE_CALL = Pattern.compile(
            "\\bdeleterecursively\\s*\\(");
    private static final Pattern ASSIGNMENT = Pattern.compile(
            "^\\s*(?:local\\s+)?([a-z_][a-z0-9_]*(?:\\s*,\\s*[a-z_][a-z0-9_]*)*)\\s*=(?!=)(.*)$");

    /** Paths under the IDE's own data dir / project storage: never delete. */
    private static final String[] PROTECTED_MARKERS = {
            "getfilesdir", "getexternalfilesdir", "getdatadir", "getcachedir",
            "getexternalcachedir", "files/projects", ".recycle", "android/data",
            "/data/data/", "/data/user/", "net.fusionapp"
    };
    /** Project root accessors: only whole-directory deletes are blocked for these. */
    private static final String[] PROJECT_ROOT_MARKERS = {
            "getprojectdir", "projectdir", "getfusiondir", "fusiondir",
            "getluadir", "luadir"
    };
    /** Too common to gate a whole file: only matters on the deleting line itself. */
    private static final String[] WEAK_MARKERS = {
            "getpackagename", "packagename"
    };
    /** Source files/folders inside a project that a single-file delete must not remove. */
    private static final String[] CRITICAL_TARGET_MARKERS = {
            "app.json", ".signing", "androidmanifest.xml", "files/projects",
            ".recycle", "pages/", "theme/"
    };

    private IdePreviewGuard() {
    }

    /**
     * True only while the IDE itself is the running application and the user
     * has not turned the preview guard off in Settings.
     */
    public static boolean isEnabled(Context context) {
        if (context == null || !IDE_PACKAGE.equals(context.getPackageName())) {
            return false;
        }
        try {
            return PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(PREF_KEY, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    /**
     * Scans the project or Lua file referenced by a preview Intent.
     *
     * @return null when safe, otherwise a user-facing violation description.
     */
    public static String checkIntent(Context context, Intent intent) {
        if (!isEnabled(context) || intent == null) {
            return null;
        }
        File luaFile = null;
        String filePath = intent.getStringExtra("file_lua_key");
        if (!isEmpty(filePath)) {
            luaFile = new File(filePath);
        }
        File projectDir = null;
        String projectKey = intent.getStringExtra("project_key");
        if (!isEmpty(projectKey)) {
            File specified = new File(projectKey);
            if (specified.isDirectory()) {
                projectDir = specified;
            }
        }
        if (projectDir == null && luaFile != null) {
            projectDir = findProjectRoot(luaFile);
        }
        if (projectDir != null) {
            String violation = checkDirectory(projectDir);
            if (violation != null) {
                return violation;
            }
        }
        if (luaFile != null && luaFile.isFile()) {
            return checkFile(luaFile);
        }
        return null;
    }

    /** Scans every Lua source file under a project directory. */
    public static String checkDirectory(File projectDir) {
        if (projectDir == null || !projectDir.isDirectory()) {
            return null;
        }
        List<File> files = new ArrayList<>();
        collectLuaFiles(projectDir, files, 0);
        Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getAbsolutePath().compareToIgnoreCase(right.getAbsolutePath());
            }
        });
        String base = projectDir.getAbsolutePath();
        for (File file : files) {
            String source = readSource(file);
            if (isEmpty(source)) {
                continue;
            }
            String path = file.getAbsolutePath();
            String label = path.startsWith(base + File.separator)
                    ? path.substring(base.length() + 1) : file.getName();
            String violation = checkSource(source, label);
            if (violation != null) {
                return violation;
            }
        }
        return null;
    }

    public static String checkFile(File file) {
        if (file == null || !file.isFile()) {
            return null;
        }
        String source = readSource(file);
        if (isEmpty(source)) {
            return null;
        }
        return checkSource(source, file.getName());
    }

    private static void collectLuaFiles(File directory, List<File> out, int depth) {
        if (directory == null || !directory.isDirectory() || depth > 24) {
            return;
        }
        File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        for (File child : children) {
            if (child == null) {
                continue;
            }
            if (child.isDirectory()) {
                String name = child.getName();
                if (".build".equals(name) || ".git".equals(name)) {
                    continue;
                }
                collectLuaFiles(child, out, depth + 1);
            } else if (isLuaFile(child)) {
                out.add(child);
            }
        }
    }

    private static boolean isLuaFile(File file) {
        String name = file.getName().toLowerCase(Locale.ROOT);
        return name.endsWith(".lua") || name.endsWith(".aly");
    }

    private static String readSource(File file) {
        try {
            if (!file.isFile() || file.length() > MAX_SCAN_FILE_BYTES) {
                return null;
            }
            return FileUtil.read(file);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static File findProjectRoot(File file) {
        File current = file.isDirectory() ? file : file.getParentFile();
        for (int depth = 0; current != null && depth < 24; depth++) {
            if (new File(current, "app.json").isFile()) {
                return current;
            }
            current = current.getParentFile();
        }
        return null;
    }

    /**
     * Static scan used before a preview starts. Unambiguous destructive calls
     * (pm clear / cmd package clear / clear-data APIs) are blocked anywhere in
     * the code. File and directory deletes are only blocked when the deleting
     * statement (or a simple variable assignment feeding it) actually refers
     * to app data / project source; an ordinary {@code file.delete()} on a
     * temporary file is allowed instead of failing the whole file because some
     * unrelated line mentions {@code packageName}.
     */
    static String checkSource(String source, String label) {
        if (source == null) {
            return null;
        }
        // Comments are ignored so documentation or commented-out examples do
        // not trigger the guard; string literals are preserved for pm/rm checks.
        String code = stripLuaComments(source);
        String lower = code.toLowerCase(Locale.ROOT);
        String violation = findPatternViolation(code, lower, label, PM_CLEAR,
                "检测到 pm clear 命令");
        if (violation != null) {
            return violation;
        }
        violation = findPatternViolation(code, lower, label, CMD_PACKAGE_CLEAR,
                "检测到 cmd package clear 命令");
        if (violation != null) {
            return violation;
        }
        violation = findPatternViolation(code, lower, label, CLEAR_API,
                "检测到清空应用数据的 API");
        if (violation != null) {
            return violation;
        }
        String[] codeLines = code.split("\\r?\\n", -1);
        String[] sourceLines = source.split("\\r?\\n", -1);
        Set<String> protectedVars = new HashSet<>();
        Set<String> projectVars = new HashSet<>();
        for (int i = 0; i < codeLines.length; i++) {
            String line = codeLines[i].toLowerCase(Locale.ROOT);
            if (line.trim().isEmpty()) {
                continue;
            }
            boolean strong = containsAny(line, PROTECTED_MARKERS);
            boolean projectRoot = containsAny(line, PROJECT_ROOT_MARKERS);
            boolean protectedVar = containsAnyVar(line, protectedVars);
            boolean projectVar = containsAnyVar(line, projectVars);
            boolean weak = containsAny(line, WEAK_MARKERS);
            boolean critical = containsAny(line, CRITICAL_TARGET_MARKERS);
            boolean protectedContext = strong || protectedVar;
            boolean projectContext = projectRoot || projectVar;
            boolean recursiveRm = containsRecursiveRm(line);
            boolean rmDirCall = RM_DIR_CALL.matcher(line).find();
            boolean recursiveDelete = DELETE_RECURSIVE_CALL.matcher(line).find();
            boolean fileDelete = FILE_DELETE_CALL.matcher(line).find();
            String originalLine = i < sourceLines.length ? sourceLines[i] : codeLines[i];
            if (recursiveRm && (protectedContext || projectContext || critical || weak)) {
                return describe(label, i + 1, "检测到递归删除 rm 命令", originalLine);
            }
            if (rmDirCall && (protectedContext || projectContext || critical || weak)) {
                return describe(label, i + 1, "检测到 rmDir 删除目录", originalLine);
            }
            if (recursiveDelete && (protectedContext || projectContext || critical || weak)) {
                return describe(label, i + 1, "检测到递归删除目录", originalLine);
            }
            // Single-file delete: project root temp files are allowed; app data
            // roots and project source files/folders stay protected.
            if (fileDelete && (protectedContext || critical || weak)) {
                return describe(label, i + 1, "检测到删除文件操作", originalLine);
            }
            propagateTaint(line, protectedContext, projectContext,
                    protectedVars, projectVars);
        }
        return null;
    }

    private static void propagateTaint(String line, boolean protectedSource,
            boolean projectSource, Set<String> protectedVars, Set<String> projectVars) {
        if (!protectedSource && !projectSource) {
            return;
        }
        Matcher matcher = ASSIGNMENT.matcher(line);
        if (!matcher.find()) {
            return;
        }
        String[] names = matcher.group(1).split(",");
        for (String raw : names) {
            String name = raw.trim();
            if (name.isEmpty()) {
                continue;
            }
            if (protectedSource) {
                protectedVars.add(name);
            }
            if (projectSource) {
                projectVars.add(name);
            }
        }
    }

    private static boolean containsAny(String line, String[] markers) {
        for (String marker : markers) {
            if (line.contains(marker)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsAnyVar(String line, Set<String> names) {
        if (names.isEmpty()) {
            return false;
        }
        for (String name : names) {
            if (containsIdentifier(line, name)) {
                return true;
            }
        }
        return false;
    }

    private static boolean containsIdentifier(String text, String identifier) {
        int from = 0;
        while (true) {
            int index = text.indexOf(identifier, from);
            if (index < 0) {
                return false;
            }
            boolean startOk = index == 0 || !isIdentChar(text.charAt(index - 1));
            int end = index + identifier.length();
            boolean endOk = end >= text.length() || !isIdentChar(text.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            from = index + 1;
        }
    }

    private static boolean isIdentChar(char c) {
        return c == '_' || Character.isLetterOrDigit(c);
    }

    /**
     * Removes Lua line and block comments while keeping newlines and string
     * literals intact, so line numbers stay accurate and strings used in shell
     * commands are still scanned.
     */
    static String stripLuaComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int length = source.length();
        int i = 0;
        while (i < length) {
            char c = source.charAt(i);
            if (c == '\'' || c == '"') {
                out.append(c);
                i++;
                while (i < length) {
                    char ch = source.charAt(i);
                    out.append(ch);
                    i++;
                    if (ch == '\\' && i < length) {
                        out.append(source.charAt(i));
                        i++;
                        continue;
                    }
                    if (ch == c || ch == '\n') {
                        break;
                    }
                }
                continue;
            }
            if (c == '-' && i + 1 < length && source.charAt(i + 1) == '-') {
                int level = longBracketLevel(source, i + 2);
                if (level >= 0) {
                    int contentStart = i + 2 + level + 2;
                    int end = findLongBracketEnd(source, contentStart, level);
                    int stop = end < 0 ? length : end;
                    appendNewlines(out, source, i, stop);
                    i = stop;
                } else {
                    while (i < length && source.charAt(i) != '\n') {
                        i++;
                    }
                }
                continue;
            }
            if (c == '[') {
                int level = longBracketLevel(source, i);
                if (level >= 0) {
                    int contentStart = i + level + 2;
                    int end = findLongBracketEnd(source, contentStart, level);
                    if (end >= 0) {
                        out.append(source, i, end);
                        i = end;
                        continue;
                    }
                }
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static void appendNewlines(StringBuilder out, String source, int start, int end) {
        for (int i = start; i < end; i++) {
            if (source.charAt(i) == '\n') {
                out.append('\n');
            }
        }
    }

    private static int longBracketLevel(String source, int pos) {
        if (pos >= source.length() || source.charAt(pos) != '[') {
            return -1;
        }
        int i = pos + 1;
        int level = 0;
        while (i < source.length() && source.charAt(i) == '=') {
            level++;
            i++;
        }
        return i < source.length() && source.charAt(i) == '[' ? level : -1;
    }

    private static int findLongBracketEnd(String source, int from, int level) {
        int i = from;
        while (true) {
            int close = source.indexOf(']', i);
            if (close < 0) {
                return -1;
            }
            int j = close + 1;
            int equals = 0;
            while (j < source.length() && equals < level && source.charAt(j) == '=') {
                equals++;
                j++;
            }
            if (equals == level && j < source.length() && source.charAt(j) == ']') {
                return j + 1;
            }
            i = close + 1;
        }
    }

    private static boolean isEmpty(CharSequence value) {
        return value == null || value.length() == 0;
    }

    private static String findPatternViolation(String source, String lower, String label,
                                               Pattern pattern, String rule) {
        Matcher matcher = pattern.matcher(lower);
        if (!matcher.find()) {
            return null;
        }
        return describe(label, lineNumber(source, matcher.start()), rule,
                lineText(source, matcher.start()));
    }

    /**
     * Detects shell "rm -r", "rm -rf", "rm -r -f" and long-option equivalents.
     */
    private static boolean containsRecursiveRm(String text) {
        int from = 0;
        while (true) {
            int index = indexOfWord(text, "rm", from);
            if (index < 0) {
                return false;
            }
            int cursor = index + 2;
            boolean recursive = false;
            int flags = 0;
            while (cursor < text.length()) {
                while (cursor < text.length()
                        && Character.isWhitespace(text.charAt(cursor))) {
                    cursor++;
                }
                if (cursor >= text.length() || text.charAt(cursor) != '-') {
                    break;
                }
                int start = cursor;
                while (cursor < text.length()
                        && !Character.isWhitespace(text.charAt(cursor))
                        && ";|&'\"".indexOf(text.charAt(cursor)) < 0) {
                    cursor++;
                }
                String flag = text.substring(start, cursor);
                if (flag.startsWith("--")) {
                    if (flag.contains("recursive")) {
                        recursive = true;
                    }
                } else if (flag.indexOf('r') >= 0) {
                    recursive = true;
                }
                flags++;
                if (flags > 8) {
                    break;
                }
            }
            if (recursive) {
                return true;
            }
            from = index + 2;
        }
    }

    private static int indexOfWord(String text, String word, int from) {
        int index = text.indexOf(word, from);
        while (index >= 0) {
            boolean start = index == 0
                    || !Character.isLetterOrDigit(text.charAt(index - 1));
            int end = index + word.length();
            boolean finish = end >= text.length()
                    || !Character.isLetterOrDigit(text.charAt(end));
            if (start && finish) {
                return index;
            }
            index = text.indexOf(word, index + 1);
        }
        return -1;
    }

    private static int lineNumber(String source, int index) {
        int line = 1;
        int limit = Math.min(index, source.length());
        for (int i = 0; i < limit; i++) {
            if (source.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static String lineText(String source, int index) {
        int start = source.lastIndexOf('\n', Math.max(0, index - 1)) + 1;
        int end = source.indexOf('\n', index);
        if (end < 0) {
            end = source.length();
        }
        String line = source.substring(start, end).trim();
        if (line.length() > 180) {
            line = line.substring(0, 177) + "...";
        }
        return line;
    }

    private static String describe(String label, int line, String rule, String code) {
        StringBuilder out = new StringBuilder();
        out.append("检测到可能清空应用数据的代码，已阻止 IDE 预览。\n\n");
        out.append("文件：").append(label).append('\n');
        out.append("行号：").append(line).append('\n');
        out.append("规则：").append(rule).append('\n');
        if (!isEmpty(code)) {
            out.append("代码：").append(code).append('\n');
        }
        out.append("\n打包后的应用不受此限制。");
        return out.toString();
    }

    /**
     * Runtime guard for os.execute/io.popen in the IDE preview. Dynamic command
     * construction that bypasses the source scan is still stopped here.
     */
    public static String blockedCommandReason(Context context, String command) {
        if (command == null || !isEnabled(context)) {
            return null;
        }
        String lower = command.toLowerCase(Locale.ROOT);
        if (PM_CLEAR.matcher(lower).find()) {
            return "IDE 预览已阻止执行 pm clear 命令（会清空 FusionApp 的数据）";
        }
        if (CMD_PACKAGE_CLEAR.matcher(lower).find()) {
            return "IDE 预览已阻止执行清空应用数据的命令";
        }
        if (CLEAR_API.matcher(lower).find()) {
            return "IDE 预览已阻止执行清空应用数据的 API";
        }
        if (containsRecursiveRm(lower)
                && containsProtectedCommandTarget(context, lower)) {
            return "IDE 预览已阻止递归删除应用数据目录";
        }
        return null;
    }

    /** Runtime guard for os.remove/os.rename in the IDE preview. */
    public static String blockedRemoveReason(Context context, String path) {
        if (context == null || isEmpty(path) || !isEnabled(context)) {
            return null;
        }
        if (isProtectedPath(context, path)) {
            return "IDE 预览已阻止修改应用数据目录：" + path;
        }
        return null;
    }

    private static boolean containsProtectedCommandTarget(Context context, String lower) {
        if (lower.contains("net.fusionapp")
                || lower.contains("/android/data")
                || lower.contains("/data/data/")
                || lower.contains("/data/user/")
                || lower.contains("files/projects")
                || lower.contains(".recycle")) {
            return true;
        }
        for (File root : protectedRoots(context)) {
            String path = root.getAbsolutePath().toLowerCase(Locale.ROOT);
            if (!path.isEmpty() && lower.contains(path)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isProtectedPath(Context context, String path) {
        String trimmed = path.trim();
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (lower.contains("files/projects") || lower.contains(".recycle")
                || lower.contains("android/data/net.fusionapp")) {
            return true;
        }
        File target = new File(trimmed);
        String targetPath;
        try {
            targetPath = target.getCanonicalPath();
        } catch (Throwable ignored) {
            targetPath = target.getAbsolutePath();
        }
        for (File root : protectedRoots(context)) {
            String rootPath;
            try {
                rootPath = root.getCanonicalPath();
            } catch (Throwable ignored) {
                rootPath = root.getAbsolutePath();
            }
            if (targetPath.equals(rootPath)
                    || targetPath.startsWith(rootPath + File.separator)) {
                return true;
            }
        }
        return false;
    }

    private static List<File> protectedRoots(Context context) {
        List<File> roots = new ArrayList<>();
        if (context == null) {
            return roots;
        }
        addRoot(roots, context.getFilesDir());
        File files = context.getFilesDir();
        addRoot(roots, files == null ? null : files.getParentFile());
        addRoot(roots, context.getExternalFilesDir(null));
        File externalFiles = context.getExternalFilesDir(null);
        addRoot(roots, externalFiles == null ? null : externalFiles.getParentFile());
        addRoot(roots, context.getExternalCacheDir());
        File externalCache = context.getExternalCacheDir();
        addRoot(roots, externalCache == null ? null : externalCache.getParentFile());
        addRoot(roots, new File("/data/data/net.fusionapp"));
        addRoot(roots, new File("/data/user/0/net.fusionapp"));
        addRoot(roots, new File("/sdcard/Android/data/net.fusionapp"));
        addRoot(roots, new File("/storage/emulated/0/Android/data/net.fusionapp"));
        return roots;
    }

    private static void addRoot(List<File> roots, File root) {
        if (root != null) {
            roots.add(root);
        }
    }
}
