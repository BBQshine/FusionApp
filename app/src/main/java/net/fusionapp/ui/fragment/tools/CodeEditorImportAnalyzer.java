package net.fusionapp.ui.fragment.tools;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dalvik.system.DexFile;

/**
 * Works out which Java classes referenced by Lua code still need an import.
 *
 * <p>The same idea as the project editor's "导入分析": collect candidate Java
 * identifiers from the Lua source, look their simple names up in the runtime
 * class index, then discard anything already covered by an import or wildcard
 * import.  The project editor only indexes the built-in Android/Java API list;
 * the standalone editor additionally includes classes from the bundled DEX
 * repository (Jsoup, FastJson, OkHttp, ...).</p>
 */
final class CodeEditorImportAnalyzer {

    private static final String TAG = "FA2ImportAnalysis";
    private static final Object INDEX_LOCK = new Object();
    private static volatile Map<String, Set<String>> cachedIndex;

    private static final Pattern IMPORT_LINE = Pattern.compile(
            "^import\\b\\s*(?:\\(\\s*)?[\"']([^\"']+)[\"']");

    private static final Set<String> KEYWORDS = new HashSet<>(Arrays.asList(
            "and", "break", "do", "else", "elseif", "end", "false", "for",
            "function", "goto", "if", "in", "local", "nil", "not", "or",
            "repeat", "return", "then", "true", "until", "while"));
    private static final String[] DEFAULT_IMPORT_PACKAGES = {
            "java.lang.", "java.util.", "com.androlua."
    };

    private CodeEditorImportAnalyzer() {
    }

    /**
     * @return fully qualified class names that are referenced by {@code source}
     *         but not covered by its existing import statements, sorted and deduplicated.
     */
    static List<String> analyze(Context context, String source) {
        Map<String, Set<String>> index = getIndex(context);
        String text = source == null ? "" : source;
        Set<String> importedExact = new HashSet<>();
        Set<String> importedWildcards = new HashSet<>();
        Set<String> importedSimple = new HashSet<>();
        collectExistingImports(text, importedExact, importedWildcards, importedSimple);

        Set<String> usedNames = new HashSet<>();
        collectIdentifiers(text, usedNames);

        TreeSet<String> candidates = new TreeSet<>();
        for (String simple : usedNames) {
            Set<String> choices = index.get(simple);
            if (choices == null) {
                continue;
            }
            for (String fullName : choices) {
                if (!isCovered(fullName, importedExact, importedWildcards)
                        && !importedSimple.contains(simpleNameOf(fullName))
                        && !isDefaultImportResolvable(fullName)) {
                    candidates.add(fullName);
                }
            }
        }
        return new ArrayList<>(candidates);
    }

    private static void collectExistingImports(String source,
                                                Set<String> exact, Set<String> wildcards,
                                                Set<String> simpleNames) {
        for (String line : source.split("\n", -1)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("\uFEFF")) {
                trimmed = trimmed.substring(1).trim();
            }
            if (!trimmed.startsWith("import")) {
                continue;
            }
            Matcher matcher = IMPORT_LINE.matcher(trimmed);
            if (!matcher.find()) {
                continue;
            }
            String path = matcher.group(1).trim();
            if (path.endsWith(".*")) {
                wildcards.add(path.substring(0, path.length() - 1));
            } else {
                exact.add(path);
                simpleNames.add(simpleNameOf(path));
            }
        }
    }

    private static String simpleNameOf(String fullName) {
        int sep = Math.max(fullName.lastIndexOf('.'), fullName.lastIndexOf('$'));
        return sep < 0 ? fullName : fullName.substring(sep + 1);
    }

    private static boolean isCovered(String fullName, Set<String> exact,
                                     Set<String> wildcards) {
        if (exact.contains(fullName)) {
            return true;
        }
        for (String prefix : wildcards) {
            if (fullName.startsWith(prefix)
                    && fullName.indexOf('.', prefix.length()) < 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * import.lua's global lookup already tries java.lang / java.util / com.androlua,
     * so importing a direct member of those packages would be redundant.
     */
    private static boolean isDefaultImportResolvable(String fullName) {
        for (String prefix : DEFAULT_IMPORT_PACKAGES) {
            if (fullName.startsWith(prefix)
                    && fullName.indexOf('.', prefix.length()) < 0
                    && fullName.indexOf('$', prefix.length()) < 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Tokenises enough of Lua to ignore comments/strings and names that are
     * only right-hand members of a dotted or colon expression.
     */
    private static void collectIdentifiers(String source, Set<String> names) {
        int length = source.length();
        int i = 0;
        boolean afterMemberAccess = false;
        while (i < length) {
            char c = source.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '-' && i + 1 < length && source.charAt(i + 1) == '-') {
                int start = i + 2;
                int level = longBracketLevel(source, start);
                if (level >= 0) {
                    i = skipLongBracket(source, start, level);
                } else {
                    int newline = source.indexOf('\n', start);
                    i = newline < 0 ? length : newline;
                }
                afterMemberAccess = false;
                continue;
            }
            if (c == '\'' || c == '"') {
                i = skipQuoted(source, i, c);
                afterMemberAccess = false;
                continue;
            }
            if (c == '[') {
                int level = longBracketLevel(source, i);
                if (level >= 0) {
                    i = skipLongBracket(source, i, level);
                    afterMemberAccess = false;
                    continue;
                }
            }
            if (Character.isDigit(c)
                    || (c == '.' && i + 1 < length
                    && Character.isDigit(source.charAt(i + 1)))) {
                i++;
                while (i < length) {
                    char next = source.charAt(i);
                    if (Character.isLetterOrDigit(next) || next == '_' || next == '.') {
                        i++;
                    } else {
                        break;
                    }
                }
                afterMemberAccess = false;
                continue;
            }
            if (Character.isJavaIdentifierStart(c)) {
                int start = i;
                i++;
                while (i < length && Character.isJavaIdentifierPart(source.charAt(i))) {
                    i++;
                }
                String word = source.substring(start, i);
                if (!afterMemberAccess && !KEYWORDS.contains(word)) {
                    names.add(word);
                }
                afterMemberAccess = false;
                continue;
            }
            if (c == '.' && i + 2 < length
                    && source.charAt(i + 1) == '.' && source.charAt(i + 2) == '.') {
                i += 3;
                afterMemberAccess = false;
                continue;
            }
            i++;
            afterMemberAccess = c == '.' || c == ':';
        }
    }

    private static int longBracketLevel(String source, int start) {
        if (start >= source.length() || source.charAt(start) != '[') {
            return -1;
        }
        int i = start + 1;
        while (i < source.length() && source.charAt(i) == '=') {
            i++;
        }
        return i < source.length() && source.charAt(i) == '[' ? i - start - 1 : -1;
    }

    private static int skipLongBracket(String source, int start, int level) {
        int i = start + level + 2;
        while (i < source.length()) {
            if (source.charAt(i) == ']') {
                int j = i + 1;
                int equals = 0;
                while (j < source.length() && source.charAt(j) == '=' && equals < level) {
                    j++;
                    equals++;
                }
                if (equals == level && j < source.length() && source.charAt(j) == ']') {
                    return j + 1;
                }
            }
            i++;
        }
        return source.length();
    }

    private static int skipQuoted(String source, int start, char quote) {
        int i = start + 1;
        while (i < source.length()) {
            char c = source.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == quote) {
                return i + 1;
            } else if (c == '\n' || c == '\r') {
                // Lua short strings cannot span raw line breaks.
                return i;
            } else {
                i++;
            }
        }
        return source.length();
    }

    private static Map<String, Set<String>> getIndex(Context context) {
        Map<String, Set<String>> current = cachedIndex;
        if (current != null) {
            return current;
        }
        synchronized (INDEX_LOCK) {
            if (cachedIndex != null) {
                return cachedIndex;
            }
            Map<String, Set<String>> index = new HashMap<>();
            int baseCount = 0;
            try {
                String[] names = net.fusionapp.g.n.h().e();
                if (names != null) {
                    for (String name : names) {
                        if (addName(index, name)) {
                            baseCount++;
                        }
                    }
                }
            } catch (Throwable error) {
                Log.w(TAG, "base class index unavailable", error);
            }

            int dexCount = 0;
            try {
                CodeEditorWorkspace.ensureDexLibrary(context);
                File[] files = CodeEditorWorkspace.getLibsDir(context).listFiles();
                if (files != null) {
                    for (File file : files) {
                        if (!file.isFile()
                                || !file.getName().toLowerCase().endsWith(".dex")) {
                            continue;
                        }
                        DexFile dexFile = null;
                        try {
                            dexFile = new DexFile(file);
                            Enumeration<String> entries = dexFile.entries();
                            while (entries.hasMoreElements()) {
                                String name = normalizeDexName(entries.nextElement());
                                if (name != null && isDexCandidate(name)
                                        && addName(index, name)) {
                                    dexCount++;
                                }
                            }
                        } catch (Throwable error) {
                            Log.w(TAG, "cannot index " + file.getName(), error);
                        } finally {
                            if (dexFile != null) {
                                try {
                                    dexFile.close();
                                } catch (IOException ignored) {
                                }
                            }
                        }
                    }
                }
            } catch (Throwable error) {
                Log.w(TAG, "DEX class index unavailable", error);
            }

            Log.d(TAG, "class index: base=" + baseCount + " dex=" + dexCount
                    + " simpleNames=" + index.size());
            cachedIndex = index;
            return index;
        }
    }

    private static String normalizeDexName(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.trim();
        if (name.startsWith("L") && name.endsWith(";")) {
            name = name.substring(1, name.length() - 1);
        }
        name = name.replace('/', '.');
        return name.indexOf('.') < 0 ? null : name;
    }

    private static boolean isDexCandidate(String name) {
        int sep = Math.max(name.lastIndexOf('.'), name.lastIndexOf('$'));
        if (sep < 0 || sep + 1 >= name.length()) {
            return false;
        }
        String simple = name.substring(sep + 1);
        return simple.length() >= 3 && Character.isUpperCase(simple.charAt(0));
    }

    private static boolean addName(Map<String, Set<String>> index, String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        if (name.endsWith(".R") || name.contains("R$")) {
            return false;
        }
        int sep = Math.max(name.lastIndexOf('.'), name.lastIndexOf('$'));
        if (sep < 0 || sep + 1 >= name.length()) {
            return false;
        }
        String simple = name.substring(sep + 1);
        if (simple.isEmpty() || !Character.isJavaIdentifierStart(simple.charAt(0))) {
            return false;
        }
        Set<String> names = index.get(simple);
        if (names == null) {
            names = new HashSet<>();
            index.put(simple, names);
        }
        return names.add(name);
    }
}
