package net.fusionapp.ui.view.luaeditor;

import android.util.Log;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.github.rosemoe.sora.lang.completion.CompletionItem;
import io.github.rosemoe.sora.lang.completion.CompletionItemKind;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.completion.CompletionCancelledException;
import io.github.rosemoe.sora.lang.completion.SimpleCompletionItem;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.CodeEditor;

/**
 * Lua 代码补全：关键字、标准库、FusionApp/AndroLua 内置库、Android/Java
 * 类与方法、当前文件及项目内 Lua 函数。
 *
 * 该类的所有方法都运行在 sora 的补全线程上，不触碰 View。
 */
final class LuaCompletionEngine {

    private static final String TAG = "LuaCompletion";

    private static final int MAX_TOTAL_ITEMS = 260;
    private static final int MAX_CLASS_ITEMS = 110;
    private static final int MAX_MEMBER_ITEMS = 220;
    private static final int MAX_IMPORTED_FILES = 24;
    // Lower weight sorts first. Other categories keep their old relative order.
    private static final int WEIGHT_LUA_BUILTIN = 0;
    private static final int WEIGHT_LUA_STDLIB_VALUE = 20;
    private static final int WEIGHT_USER_CURRENT = 100;
    private static final int WEIGHT_USER_IMPORTED = 200;
    private static final int WEIGHT_OTHER_MODULE = 100;
    private static final int WEIGHT_USER_TABLE_MEMBER = 200;
    private static final int WEIGHT_DEFAULT = 300;

    private static final String IDENT =
            "[\\p{L}_][\\p{L}\\p{N}_]*";
    private static final String IDENT_PATH =
            IDENT + "(?:\\s*[.:]\\s*" + IDENT + ")*";

    private static final Pattern PAT_IMPORT = Pattern.compile(
            "\\b(?:import|require)\\s*\\(?\\s*[\"']([^\"']+)[\"']");
    private static final Pattern PAT_FUNCTION_DECL = Pattern.compile(
            "(?<![\\p{L}\\p{N}_])function\\s+(" + IDENT_PATH + ")\\s*\\(([^)]*)\\)");
    private static final Pattern PAT_LOCAL_FUNC_ASSIGN = Pattern.compile(
            "^\\s*local\\s+(" + IDENT + ")\\s*=(?!=)\\s*function\\b\\s*(?:\\(([^)]*)\\))?");
    private static final Pattern PAT_GLOBAL_FUNC_ASSIGN = Pattern.compile(
            "^\\s*(" + IDENT_PATH + ")\\s*=(?!=)\\s*function\\b\\s*(?:\\(([^)]*)\\))?");
    private static final Pattern PAT_LOCAL_VARS = Pattern.compile(
            "^\\s*local\\s+(" + IDENT + "(?:\\s*,\\s*" + IDENT + ")*)\\s*(?==|$)");
    private static final Pattern PAT_ASSIGN = Pattern.compile(
            "^\\s*(?:local\\s+)?(" + IDENT + ")\\s*=(?!=)\\s*(.*)$");
    private static final Pattern PAT_LUAJAVA_BIND = Pattern.compile(
            "^\\s*luajava\\s*\\.\\s*bindClass\\s*(?:\\(\\s*)?[\"']([^\"']+)[\"']");
    private static final Pattern PAT_LUAJAVA_NEW_INSTANCE = Pattern.compile(
            "^\\s*luajava\\s*\\.\\s*newInstance\\s*\\(\\s*[\"']([^\"']+)[\"']");
    private static final Pattern PAT_LUAJAVA_NEW = Pattern.compile(
            "^\\s*luajava\\s*\\.\\s*new\\s*\\(\\s*(" + IDENT_PATH + ")\\s*[,)]");

    private static final String[] KEYWORDS = {
            "and", "break", "do", "else", "elseif", "end", "false", "for", "function",
            "goto", "if", "in", "local", "nil", "not", "or", "repeat", "return",
            "then", "true", "until", "while", "self"
    };

    private static final String[] BASE_PACKAGE_PREFIXES = {
            "android.widget.", "android.view.", "android.app.", "android.content.",
            "android.os.", "android.graphics.", "android.text.", "android.net.",
            "android.util.", "android.animation.", "android.webkit.", "android.database.",
            "com.androlua.", "java.lang.", "java.util.", "androidx.",
            "com.bumptech.glide.", "net.fusionapp."
    };

    private static final Map<String, List<BuiltinMember>> MODULES = new LinkedHashMap<>();
    private static final Map<String, BuiltinMember> TOP_LEVEL = new LinkedHashMap<>();
    private static final Map<String, String> LOADLAYOUT_ATTRS = new LinkedHashMap<>();
    private static final Set<String> LUA_GLOBAL_BUILTINS = new HashSet<>();
    private static final Set<String> LUA_STDLIB_MODULES = new HashSet<>(Arrays.asList(
            "string", "table", "math", "os", "io", "coroutine", "debug", "package", "utf8"));

    private static final Map<String, TypeValue> KNOWN_GLOBALS = new HashMap<>();

    private static volatile ClassIndex classIndex;
    private static final Object CLASS_INDEX_LOCK = new Object();

    private final ConcurrentHashMap<String, ClassMeta> classMetaCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Class<?>> classCache = new ConcurrentHashMap<>();
    private final Set<String> failedClasses = Collections.newSetFromMap(
            new ConcurrentHashMap<String, Boolean>());
    private final ConcurrentHashMap<String, CachedFile> fileCache = new ConcurrentHashMap<>();

    private volatile String sourceFilePath;
    private volatile File cachedProjectRoot;
    private volatile String cachedProjectPath;

    static {
        initBuiltins();
        initKnownGlobals();
        initLoadlayoutAttributes();
    }

    void setSourceFile(String path) {
        this.sourceFilePath = path;
    }

    // ---------------------------------------------------------------------
    // 补全入口
    // ---------------------------------------------------------------------

    void complete(ContentReference content, CharPosition position,
                  CompletionPublisher publisher) {
        if (content == null || position == null || publisher == null) {
            return;
        }
        try {
            int lineCount = content.getLineCount();
            if (position.line < 0 || position.line >= lineCount) {
                return;
            }
            String line = content.getLine(position.line);
            int column = Math.max(0, Math.min(position.column, line.length()));
            if (isInsideStringOrComment(line, column)) {
                return;
            }

            int tokenStart = column;
            while (tokenStart > 0 && isLuaIdentifierPart(line.charAt(tokenStart - 1))) {
                tokenStart--;
            }
            String token = line.substring(tokenStart, column);
            int separatorIndex = findMemberSeparator(line, tokenStart);

            List<String> lines = new ArrayList<>(lineCount);
            for (int i = 0; i < lineCount; i++) {
                lines.add(content.getLine(i));
            }
            SourceImports imports = parseImports(lines);

            if (separatorIndex >= 0) {
                LineAnalysis analysis = analyzeLine(line);
                int receiverStart = findReceiverStart(line, separatorIndex, analysis.matchOpen);
                String receiver = line.substring(receiverStart, separatorIndex).trim();
                if (receiver.isEmpty()) {
                    return;
                }
                ItemCollector collector = new ItemCollector(publisher, token.length());
                publisher.setComparator(WEIGHTED_ORDER);

                // 内置模块（http / cjson / string / ...）
                List<BuiltinMember> module = MODULES.get(receiver);
                if (module != null) {
                    addModuleMembers(module, token, collector, receiver);
                }

                // 用户在当前文件里定义的表方法
                UserSymbols current = parseUserSymbols(lines, false, null);
                Set<String> tableMembers = current.tableMembers.get(receiver);
                if (tableMembers != null) {
                    for (String member : tableMembers) {
                        if (prefixMatches(member, token)) {
                            collector.add(member, "表成员", CompletionItemKind.Function,
                                    WEIGHT_USER_TABLE_MEMBER, member);
                        }
                    }
                }

                // Java / Android 类型与实例
                TypeValue receiverType = null;
                if (collector.total < MAX_MEMBER_ITEMS) {
                    Map<String, TypeValue> env =
                            buildTypeEnvironment(lines, position.line, receiverStart, imports);
                    receiverType = new ExpressionParser(receiver, env, imports).parseChain();
                    if (receiverType != null) {
                        addJavaMembers(receiverType, token, collector);
                    }
                }
                return;
            }

            if (token.isEmpty()) {
                return;
            }

            ItemCollector collector = new ItemCollector(publisher, token.length());
            publisher.setComparator(WEIGHTED_ORDER);
            UserSymbols current = parseUserSymbols(lines, false, null);

            // Lua standard functions get the highest completion weight. They
            // are inserted first too so a same-name user entry cannot hide them.
            for (BuiltinMember item : TOP_LEVEL.values()) {
                if (LUA_GLOBAL_BUILTINS.contains(item.name)
                        && prefixMatches(item.name, token)) {
                    collector.addLuaBuiltin(item.name, item.desc, item.kind);
                }
            }
            addUserSymbols(current, token, collector, WEIGHT_USER_CURRENT);
            UserSymbols imported = new UserSymbols();
            collectImportedFunctions(imports, imported);
            addUserSymbols(imported, token, collector, WEIGHT_USER_IMPORTED);

            for (BuiltinMember item : TOP_LEVEL.values()) {
                if (!LUA_GLOBAL_BUILTINS.contains(item.name)
                        && prefixMatches(item.name, token)) {
                    collector.add(item.name, item.desc, item.kind);
                }
            }

            if (isInsideTableConstructor(lines, position.line, position.column)) {
                for (Map.Entry<String, String> entry : LOADLAYOUT_ATTRS.entrySet()) {
                    if (prefixMatches(entry.getKey(), token)) {
                        collector.add(entry.getKey(), entry.getValue(), CompletionItemKind.Field);
                    }
                }
            }

            for (String keyword : KEYWORDS) {
                if (prefixMatches(keyword, token)) {
                    collector.add(keyword, "关键字", CompletionItemKind.Keyword);
                }
            }

            if (collector.total < MAX_TOTAL_ITEMS
                    && (Character.isUpperCase(token.codePointAt(0))
                    || collector.total == 0)) {
                addClassSuggestions(token, imports, collector);
            }
        } catch (CompletionCancelledException ignored) {
            // 输入变化导致旧请求取消，不当作错误处理
        } catch (Throwable t) {
            Log.e(TAG, "completion failed", t);
        }
    }

    private void addModuleMembers(List<BuiltinMember> members, String prefix,
                                  ItemCollector collector, String receiver) {
        boolean luaStdlib = LUA_STDLIB_MODULES.contains(receiver);
        for (BuiltinMember member : members) {
            if (prefixMatches(member.name, prefix)) {
                if (luaStdlib && member.kind == CompletionItemKind.Function) {
                    collector.addLuaBuiltin(member.name, member.desc, member.kind);
                } else if (luaStdlib) {
                    collector.add(member.name, member.desc, member.kind,
                            WEIGHT_LUA_STDLIB_VALUE, member.name);
                } else {
                    collector.add(member.name, member.desc, member.kind,
                            WEIGHT_OTHER_MODULE, member.name);
                }
                if (collector.total >= MAX_MEMBER_ITEMS) {
                    return;
                }
            }
        }
    }

    private void addUserSymbols(UserSymbols symbols, String prefix, ItemCollector collector,
                                int weight) {
        for (Map.Entry<String, String> entry : symbols.functions.entrySet()) {
            if (prefixMatches(entry.getKey(), prefix)) {
                collector.add(entry.getKey(), entry.getValue(), CompletionItemKind.Function,
                        weight, entry.getKey());
            }
        }
        for (Map.Entry<String, String> entry : symbols.variables.entrySet()) {
            if (prefixMatches(entry.getKey(), prefix)) {
                collector.add(entry.getKey(), entry.getValue(), CompletionItemKind.Variable,
                        weight, entry.getKey());
            }
        }
    }

    // ---------------------------------------------------------------------
    // 补全项收集
    // ---------------------------------------------------------------------

    private static final class ItemCollector {
        final CompletionPublisher publisher;
        final int prefixLength;
        final Set<String> labels = new HashSet<>();
        int total;
        int nextOrder;

        ItemCollector(CompletionPublisher publisher, int prefixLength) {
            this.publisher = publisher;
            this.prefixLength = prefixLength;
        }

        void add(String label, String desc, CompletionItemKind kind) {
            add(label, desc, kind, WEIGHT_DEFAULT, label);
        }

        void add(String label, String desc, CompletionItemKind kind, int weight,
                 String commitText) {
            if (total >= MAX_TOTAL_ITEMS || !labels.add(label)) {
                return;
            }
            WeightedCompletionItem item = new WeightedCompletionItem(label, desc,
                    prefixLength, commitText, weight, nextOrder++);
            item.sortText = String.format(Locale.ROOT, "%04d-%05d", weight, item.order);
            publisher.addItem(item.kind(kind));
            total++;
        }

        void addLuaBuiltin(String label, String desc, CompletionItemKind kind) {
            add(label, desc, kind, WEIGHT_LUA_BUILTIN, label + "()");
        }
    }

    /** Weight first, then insertion order, so unrelated categories keep their old order. */
    private static final class WeightedCompletionItem extends SimpleCompletionItem {
        final int weight;
        final int order;

        WeightedCompletionItem(String label, String desc, int prefixLength,
                               String commitText, int weight, int order) {
            super(label, desc, prefixLength, commitText);
            this.weight = weight;
            this.order = order;
        }

        @Override
        public void performCompletion(CodeEditor editor, Content content, int line,
                                      int column) {
            String inserted = commitText;
            super.performCompletion(editor, content, line, column);
            if (inserted != null && inserted.endsWith("()")) {
                // The popup commits "name()" but the user normally wants to
                // type arguments next. Leave the caret between the brackets.
                int caretColumn = column - prefixLength + inserted.length() - 1;
                editor.setSelection(line, Math.max(0, caretColumn));
            }
        }
    }

    private static final Comparator<CompletionItem> WEIGHTED_ORDER =
            new Comparator<CompletionItem>() {
                @Override
                public int compare(CompletionItem a, CompletionItem b) {
                    int aw = a instanceof WeightedCompletionItem
                            ? ((WeightedCompletionItem) a).weight : Integer.MAX_VALUE;
                    int bw = b instanceof WeightedCompletionItem
                            ? ((WeightedCompletionItem) b).weight : Integer.MAX_VALUE;
                    if (aw != bw) {
                        return aw < bw ? -1 : 1;
                    }
                    int ao = a instanceof WeightedCompletionItem
                            ? ((WeightedCompletionItem) a).order : Integer.MAX_VALUE;
                    int bo = b instanceof WeightedCompletionItem
                            ? ((WeightedCompletionItem) b).order : Integer.MAX_VALUE;
                    return ao < bo ? -1 : (ao == bo ? 0 : 1);
                }
            };

    // ---------------------------------------------------------------------
    // 用户函数、变量和表成员
    // ---------------------------------------------------------------------

    private static final class UserSymbols {
        final LinkedHashMap<String, String> functions = new LinkedHashMap<>();
        final LinkedHashMap<String, String> variables = new LinkedHashMap<>();
        final LinkedHashMap<String, LinkedHashSet<String>> tableMembers =
                new LinkedHashMap<>();
    }

    private static void addFunction(UserSymbols symbols, String name, String desc) {
        if (name != null && !name.isEmpty()) {
            symbols.functions.putIfAbsent(name, desc);
        }
    }

    private static void addVariable(UserSymbols symbols, String name, String desc) {
        if (name != null && !name.isEmpty()) {
            symbols.variables.putIfAbsent(name, desc);
        }
    }

    private static void addTableMember(UserSymbols symbols, String owner, String member) {
        if (owner == null || owner.isEmpty() || member == null || member.isEmpty()) {
            return;
        }
        LinkedHashSet<String> set = symbols.tableMembers.get(owner);
        if (set == null) {
            set = new LinkedHashSet<>();
            symbols.tableMembers.put(owner, set);
        }
        set.add(member);
    }

    private UserSymbols parseUserSymbols(List<String> lines, boolean importedFile,
                                         String fileLabel) {
        UserSymbols out = new UserSymbols();
        String sourceDesc = "自定义函数";
        if (importedFile && fileLabel != null) {
            sourceDesc = "自定义函数 · " + fileLabel;
        }
        for (String rawLine : lines) {
            if (rawLine == null || rawLine.isEmpty()) {
                continue;
            }
            String withoutComment = stripLineComment(rawLine);
            String masked = maskStrings(withoutComment);

            // function foo(...) / function M.foo(...)
            Matcher fm = PAT_FUNCTION_DECL.matcher(masked);
            while (fm.find()) {
                boolean local = isPrecededByLocal(masked, fm.start());
                if (importedFile && local) {
                    continue;
                }
                String fullName = fm.group(1).replaceAll("\\s+", "");
                int ownerSep = lastOwnerSeparator(fullName);
                if (ownerSep > 0) {
                    if (!importedFile) {
                        addTableMember(out, fullName.substring(0, ownerSep),
                                fullName.substring(ownerSep + 1));
                    }
                } else {
                    addFunction(out, fullName, sourceDesc);
                }
                if (!importedFile) {
                    addParameters(out, fm.group(2), "参数");
                }
            }

            // 按分号拆分语句，识别 x = function(...) 和 local x = function(...)
            String[] statements = masked.split(";");
            for (String statement : statements) {
                Matcher lf = PAT_LOCAL_FUNC_ASSIGN.matcher(statement);
                if (lf.find()) {
                    if (!importedFile) {
                        addFunction(out, lf.group(1), sourceDesc);
                        addParameters(out, lf.group(2), "参数");
                    }
                }

                Matcher gf = PAT_GLOBAL_FUNC_ASSIGN.matcher(statement);
                if (gf.find()) {
                    String fullName = gf.group(1).replaceAll("\\s+", "");
                    int ownerSep = lastOwnerSeparator(fullName);
                    if (ownerSep > 0) {
                        if (!importedFile) {
                            addTableMember(out, fullName.substring(0, ownerSep),
                                    fullName.substring(ownerSep + 1));
                        }
                    } else {
                        addFunction(out, fullName, sourceDesc);
                    }
                    if (!importedFile) {
                        addParameters(out, gf.group(2), "参数");
                    }
                }

                if (!importedFile) {
                    Matcher lv = PAT_LOCAL_VARS.matcher(statement);
                    if (lv.find()) {
                        for (String name : lv.group(1).split(",")) {
                            String n = name.trim();
                            if (isLuaIdentifier(n)) {
                                addVariable(out, n, "局部变量");
                            }
                        }
                    }
                }
            }
        }

        // local x = function() 会被 local 变量规则同时识别，这里只保留函数身份
        if (!importedFile) {
            out.variables.keySet().removeAll(out.functions.keySet());
        }
        return out;
    }

    private static void addParameters(UserSymbols out, String parameterList, String desc) {
        if (parameterList == null || parameterList.isEmpty()) {
            return;
        }
        for (String part : parameterList.split(",")) {
            String p = part.trim();
            if (p.isEmpty() || p.startsWith("...")) {
                continue;
            }
            int i = 0;
            while (i < p.length()) {
                char c = p.charAt(i);
                if (Character.isLetter(c) || c == '_') {
                    i++;
                } else {
                    break;
                }
            }
            if (i > 0) {
                String name = p.substring(0, i);
                if (isLuaIdentifier(name)) {
                    addVariable(out, name, desc);
                }
            }
        }
    }

    private static int lastOwnerSeparator(String name) {
        return Math.max(name.lastIndexOf('.'), name.lastIndexOf(':'));
    }

    private static boolean isLuaIdentifier(String name) {
        if (name == null || name.isEmpty()) {
            return false;
        }
        char first = name.charAt(0);
        if (!(Character.isLetter(first) || first == '_')) {
            return false;
        }
        for (int i = 1; i < name.length(); i++) {
            char c = name.charAt(i);
            if (!(Character.isLetterOrDigit(c) || c == '_')) {
                return false;
            }
        }
        return true;
    }

    private static boolean isPrecededByLocal(String text, int index) {
        int i = index - 1;
        while (i >= 0 && Character.isWhitespace(text.charAt(i))) {
            i--;
        }
        int end = i + 1;
        while (i >= 0 && (Character.isLetterOrDigit(text.charAt(i)) || text.charAt(i) == '_')) {
            i--;
        }
        return text.substring(i + 1, end).equals("local");
    }

    private void collectImportedFunctions(SourceImports imports, UserSymbols out) {
        File projectRoot = getProjectRoot();
        if (projectRoot == null) {
            return;
        }
        Set<String> visited = new HashSet<>();
        if (sourceFilePath != null) {
            visited.add(new File(sourceFilePath).getAbsolutePath());
        }
        collectImportedFunctions(imports.modulePaths, projectRoot, 0, visited, out);
    }

    private void collectImportedFunctions(Collection<String> modulePaths, File projectRoot,
                                          int depth, Set<String> visited, UserSymbols out) {
        if (modulePaths == null || depth > 2) {
            return;
        }
        for (String module : modulePaths) {
            if (visited.size() >= MAX_IMPORTED_FILES) {
                return;
            }
            File file = resolveLocalModuleFile(projectRoot, module);
            if (file == null) {
                continue;
            }
            String path = file.getAbsolutePath();
            if (!visited.add(path)) {
                continue;
            }
            CachedFile cached = loadCachedFile(file);
            if (cached == null) {
                continue;
            }
            for (Map.Entry<String, String> entry : cached.symbols.functions.entrySet()) {
                if (!out.functions.containsKey(entry.getKey())) {
                    out.functions.put(entry.getKey(),
                            "自定义函数 · " + file.getName());
                }
            }
            if (depth < 2) {
                collectImportedFunctions(cached.modulePaths, projectRoot, depth + 1,
                        visited, out);
            }
        }
    }

    private File resolveLocalModuleFile(File projectRoot, String module) {
        if (projectRoot == null || module == null || module.isEmpty()
                || module.indexOf('*') >= 0) {
            return null;
        }
        String normalized = module.replace('\\', '/');
        List<String> candidates = new ArrayList<>();
        if (normalized.endsWith(".lua")) {
            candidates.add(normalized);
        } else {
            candidates.add(normalized + ".lua");
            candidates.add(normalized.replace('.', '/') + ".lua");
            candidates.add(normalized + "/init.lua");
        }
        for (String candidate : candidates) {
            while (candidate.startsWith("/")) {
                candidate = candidate.substring(1);
            }
            File file = new File(projectRoot, candidate);
            if (file.isFile()) {
                return file;
            }
        }
        return null;
    }

    private File getProjectRoot() {
        String path = sourceFilePath;
        if (path == null) {
            return null;
        }
        if (path.equals(cachedProjectPath)) {
            return cachedProjectRoot;
        }
        File file = new File(path).getAbsoluteFile();
        File dir = file.getParentFile();
        File root = null;
        for (int depth = 0; depth < 8 && dir != null; depth++, dir = dir.getParentFile()) {
            if (new File(dir, "app.json").isFile()) {
                root = dir;
                break;
            }
        }
        if (root == null) {
            int marker = path.indexOf("/projects/");
            if (marker >= 0) {
                int nameStart = marker + "/projects/".length();
                int nameEnd = path.indexOf('/', nameStart);
                if (nameEnd > nameStart) {
                    root = new File(path.substring(0, nameEnd));
                }
            }
        }
        cachedProjectPath = path;
        cachedProjectRoot = root;
        return root;
    }

    private CachedFile loadCachedFile(File file) {
        String path = file.getAbsolutePath();
        long modified = file.lastModified();
        long length = file.length();
        CachedFile cached = fileCache.get(path);
        if (cached != null && cached.lastModified == modified && cached.length == length) {
            return cached;
        }
        List<String> lines = readFileLines(file);
        if (lines == null) {
            return null;
        }
        CachedFile result = new CachedFile();
        result.lastModified = modified;
        result.length = length;
        result.symbols = parseUserSymbols(lines, true, file.getName());
        result.modulePaths = new ArrayList<>(parseImports(lines).modulePaths);
        fileCache.put(path, result);
        return result;
    }

    private static final class CachedFile {
        long lastModified;
        long length;
        UserSymbols symbols;
        Collection<String> modulePaths;
    }

    private static List<String> readFileLines(File file) {
        if (file == null || !file.isFile() || file.length() > 1024L * 1024L) {
            return null;
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) {
                    first = false;
                    if (!line.isEmpty() && line.charAt(0) == '\uFEFF') {
                        line = line.substring(1);
                    }
                }
                lines.add(line);
            }
            return lines;
        } catch (Throwable ignored) {
            return null;
        }
    }

    // ---------------------------------------------------------------------
    // import / require 与常量解析
    // ---------------------------------------------------------------------

    private static final class SourceImports {
        final LinkedHashSet<String> packages = new LinkedHashSet<>();
        final LinkedHashMap<String, String> exactClasses = new LinkedHashMap<>();
        final LinkedHashSet<String> modulePaths = new LinkedHashSet<>();

        List<String> searchPrefixes() {
            List<String> result = new ArrayList<>();
            result.add("");
            result.add("java.lang.");
            result.add("java.util.");
            result.add("com.androlua.");
            for (String pkg : packages) {
                if (!result.contains(pkg)) {
                    result.add(pkg);
                }
            }
            return result;
        }
    }

    private static SourceImports parseImports(List<String> lines) {
        SourceImports imports = new SourceImports();
        for (String rawLine : lines) {
            if (rawLine == null || rawLine.isEmpty()) {
                continue;
            }
            String line = stripLineComment(rawLine);
            Matcher m = PAT_IMPORT.matcher(line);
            while (m.find()) {
                String path = m.group(1);
                if (path == null || path.isEmpty()) {
                    continue;
                }
                imports.modulePaths.add(path);
                if (path.endsWith(".*")) {
                    imports.packages.add(path.substring(0, path.length() - 1));
                } else if (path.indexOf('/') < 0) {
                    int sep = Math.max(path.lastIndexOf('.'), path.lastIndexOf('$'));
                    String simple = sep >= 0 ? path.substring(sep + 1) : path;
                    if (!simple.isEmpty()) {
                        imports.exactClasses.putIfAbsent(simple, path);
                    }
                }
            }
        }
        return imports;
    }

    // ---------------------------------------------------------------------
    // 类型推断
    // ---------------------------------------------------------------------

    private static final class TypeValue {
        final String fqn;
        final boolean classContext;

        TypeValue(String fqn, boolean classContext) {
            this.fqn = fqn;
            this.classContext = classContext;
        }
    }

    private Map<String, TypeValue> buildTypeEnvironment(List<String> lines,
                                                         int currentLine,
                                                         int parseEndColumn,
                                                         SourceImports imports) {
        Map<String, TypeValue> env = new HashMap<>(KNOWN_GLOBALS);
        for (int i = 0; i <= currentLine && i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null) {
                continue;
            }
            if (i == currentLine) {
                int end = Math.max(0, Math.min(parseEndColumn, line.length()));
                line = line.substring(0, end);
            }
            inferLineTypes(line, env, imports);
        }
        return env;
    }

    private void inferLineTypes(String line, Map<String, TypeValue> env,
                                SourceImports imports) {
        String code = stripLineComment(line);
        if (code == null || code.isEmpty()) {
            return;
        }
        List<String> statements = splitStatements(code);
        for (String statement : statements) {
            Matcher m = PAT_ASSIGN.matcher(statement);
            if (!m.find()) {
                continue;
            }
            String name = m.group(1);
            String rhs = m.group(2);
            TypeValue type = inferExpressionType(rhs, env, imports);
            if (type != null) {
                env.put(name, type);
            }
        }
    }

    private TypeValue inferExpressionType(String rhs, Map<String, TypeValue> env,
                                          SourceImports imports) {
        if (rhs == null) {
            return null;
        }
        String expr = rhs.trim();
        if (expr.isEmpty()) {
            return null;
        }
        Matcher bind = PAT_LUAJAVA_BIND.matcher(expr);
        if (bind.find()) {
            return new TypeValue(bind.group(1), true);
        }
        Matcher newInstance = PAT_LUAJAVA_NEW_INSTANCE.matcher(expr);
        if (newInstance.find()) {
            return new TypeValue(newInstance.group(1), false);
        }
        Matcher newObj = PAT_LUAJAVA_NEW.matcher(expr);
        if (newObj.find()) {
            String target = newObj.group(1).replaceAll("\\s+", "");
            String fqn = resolveClassOrNested(target, imports);
            if (fqn != null) {
                return new TypeValue(fqn, false);
            }
        }
        return new ExpressionParser(expr, env, imports).parseChain();
    }

    private static List<String> splitStatements(String line) {
        List<String> result = new ArrayList<>();
        boolean single = false;
        boolean dbl = false;
        boolean escape = false;
        int start = 0;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (single || dbl) {
                if (c == '\\') {
                    escape = true;
                } else if (single && c == '\'') {
                    single = false;
                } else if (dbl && c == '"') {
                    dbl = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                dbl = true;
            } else if (c == ';') {
                result.add(line.substring(start, i));
                start = i + 1;
            }
        }
        if (start <= line.length()) {
            result.add(line.substring(start));
        }
        return result;
    }

    /**
     * 解析一个表达式链，例如：
     * activity.getWindow().getDecorView()
     * TextView(activity)
     * WindowManager.LayoutParams
     * R.id.textView
     */
    private final class ExpressionParser {
        private final String text;
        private final Map<String, TypeValue> env;
        private final SourceImports imports;
        private int pos;

        ExpressionParser(String text, Map<String, TypeValue> env, SourceImports imports) {
            this.text = text == null ? "" : text;
            this.env = env;
            this.imports = imports;
        }

        TypeValue parseChain() {
            skipWhitespace();
            if (pos >= text.length()) {
                return null;
            }
            TypeValue type;
            int firstStart = pos;
            String first = readIdentifier();
            if (first != null && env.containsKey(first)) {
                type = env.get(first);
            } else {
                pos = firstStart;
                FqnMatch fqnMatch = matchLongestFqn(firstStart);
                if (fqnMatch != null) {
                    type = new TypeValue(fqnMatch.fqn, true);
                    pos = fqnMatch.end;
                } else if (first != null) {
                    String fqn = resolveSimpleClass(first, imports);
                    if (fqn == null) {
                        return null;
                    }
                    type = new TypeValue(fqn, true);
                    pos = firstStart + first.length();
                } else {
                    return null;
                }
            }

            skipWhitespace();
            if (pos < text.length() && text.charAt(pos) == '(') {
                if (!type.classContext) {
                    return null;
                }
                pos = skipParenthesized(pos);
                type = new TypeValue(type.fqn, false);
            }

            while (true) {
                skipWhitespace();
                if (pos >= text.length()) {
                    return type;
                }
                char sep = text.charAt(pos);
                if (sep != '.' && sep != ':') {
                    return type;
                }
                if (sep == '.' && pos + 1 < text.length()
                        && text.charAt(pos + 1) == '.') {
                    return null;
                }
                pos++;
                skipWhitespace();
                String member = readIdentifier();
                if (member == null) {
                    return null;
                }
                skipWhitespace();
                boolean call = pos < text.length() && text.charAt(pos) == '(';
                if (call) {
                    String nested = type.classContext
                            ? findNestedClass(type.fqn, member) : null;
                    if (nested != null) {
                        pos = skipParenthesized(pos);
                        type = new TypeValue(nested, false);
                        continue;
                    }
                    String returnType = resolveMethodReturnInternal(
                            type.fqn, member, type.classContext);
                    pos = skipParenthesized(pos);
                    if (returnType == null) {
                        return null;
                    }
                    type = new TypeValue(returnType, false);
                } else {
                    if (type.classContext) {
                        String nested = findNestedClass(type.fqn, member);
                        if (nested != null) {
                            type = new TypeValue(nested, true);
                            continue;
                        }
                        String fieldType = resolveFieldType(type.fqn, member, true);
                        if (fieldType == null) {
                            return null;
                        }
                        type = new TypeValue(fieldType, false);
                    } else {
                        String fieldType = resolveFieldType(type.fqn, member, false);
                        if (fieldType == null) {
                            return null;
                        }
                        type = new TypeValue(fieldType, false);
                    }
                }
                skipWhitespace();
                if (pos < text.length() && text.charAt(pos) == '[') {
                    pos = skipBracketed(pos);
                    return null;
                }
            }
        }

        private String readIdentifier() {
            int start = pos;
            if (pos >= text.length()) {
                return null;
            }
            char c = text.charAt(pos);
            if (!(Character.isLetter(c) || c == '_' || c == '$')) {
                return null;
            }
            pos++;
            while (pos < text.length()) {
                char d = text.charAt(pos);
                if (Character.isLetterOrDigit(d) || d == '_' || d == '$') {
                    pos++;
                } else {
                    break;
                }
            }
            return text.substring(start, pos);
        }

        private void skipWhitespace() {
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) {
                pos++;
            }
        }

        private int skipParenthesized(int open) {
            int depth = 0;
            boolean single = false;
            boolean dbl = false;
            boolean escape = false;
            for (int i = open; i < text.length(); i++) {
                char c = text.charAt(i);
                if (escape) {
                    escape = false;
                    continue;
                }
                if (single || dbl) {
                    if (c == '\\') {
                        escape = true;
                    } else if (single && c == '\'') {
                        single = false;
                    } else if (dbl && c == '"') {
                        dbl = false;
                    }
                    continue;
                }
                if (c == '\'') {
                    single = true;
                } else if (c == '"') {
                    dbl = true;
                } else if (c == '(') {
                    depth++;
                } else if (c == ')') {
                    depth--;
                    if (depth == 0) {
                        return i + 1;
                    }
                }
            }
            return text.length();
        }

        private int skipBracketed(int open) {
            int depth = 0;
            boolean single = false;
            boolean dbl = false;
            boolean escape = false;
            for (int i = open; i < text.length(); i++) {
                char c = text.charAt(i);
                if (escape) {
                    escape = false;
                    continue;
                }
                if (single || dbl) {
                    if (c == '\\') {
                        escape = true;
                    } else if (single && c == '\'') {
                        single = false;
                    } else if (dbl && c == '"') {
                        dbl = false;
                    }
                    continue;
                }
                if (c == '\'') {
                    single = true;
                } else if (c == '"') {
                    dbl = true;
                } else if (c == '[') {
                    depth++;
                } else if (c == ']') {
                    depth--;
                    if (depth == 0) {
                        return i + 1;
                    }
                }
            }
            return text.length();
        }

        private FqnMatch matchLongestFqn(int start) {
            ClassIndex index = getClassIndex();
            if (index == null) {
                return null;
            }
            int end = start;
            while (end < text.length()) {
                char c = text.charAt(end);
                if (Character.isLetterOrDigit(c) || c == '_' || c == '$' || c == '.') {
                    end++;
                } else {
                    break;
                }
            }
            for (int i = end; i > start; i--) {
                if (i < end) {
                    char boundary = text.charAt(i);
                    if (boundary != '.' && boundary != '$') {
                        continue;
                    }
                }
                String candidate = text.substring(start, i);
                if (candidate.endsWith(".") || candidate.endsWith("$")) {
                    continue;
                }
                if (index.fqnSet.contains(candidate)) {
                    return new FqnMatch(candidate, i);
                }
            }
            return null;
        }
    }

    private static final class FqnMatch {
        final String fqn;
        final int end;

        FqnMatch(String fqn, int end) {
            this.fqn = fqn;
            this.end = end;
        }
    }

    // ---------------------------------------------------------------------
    // Java / Android 类、方法和字段
    // ---------------------------------------------------------------------

    private static final class ClassIndex {
        String[] allNames = new String[0];
        Set<String> fqnSet = Collections.emptySet();
        List<TopLevelClass> topLevelClasses = new ArrayList<>();
        Map<String, List<String>> simpleFallback = Collections.emptyMap();
    }

    private static final class TopLevelClass {
        final String fqn;
        final String simple;

        TopLevelClass(String fqn, String simple) {
            this.fqn = fqn;
            this.simple = simple;
        }
    }

    private static ClassIndex getClassIndex() {
        ClassIndex local = classIndex;
        if (local != null) {
            return local;
        }
        synchronized (CLASS_INDEX_LOCK) {
            if (classIndex == null) {
                classIndex = buildClassIndex();
            }
            return classIndex;
        }
    }

    private static ClassIndex buildClassIndex() {
        ClassIndex index = new ClassIndex();
        try {
            String[] names = net.fusionapp.g.n.h().e();
            if (names == null) {
                return index;
            }
            index.allNames = names;
            HashSet<String> all = new HashSet<>();
            ArrayList<TopLevelClass> topLevel = new ArrayList<>();
            HashMap<String, List<String>> fallback = new HashMap<>();
            for (String fqn : names) {
                if (fqn == null || fqn.isEmpty()) {
                    continue;
                }
                all.add(fqn);
                int sep = Math.max(fqn.lastIndexOf('.'), fqn.lastIndexOf('$'));
                String simple = sep >= 0 ? fqn.substring(sep + 1) : fqn;
                if (!simple.isEmpty()) {
                    List<String> list = fallback.get(simple);
                    if (list == null) {
                        list = new ArrayList<>(2);
                        fallback.put(simple, list);
                    }
                    list.add(fqn);
                }
                if (fqn.indexOf('$') < 0 && !isRClass(fqn)) {
                    String topSimple = fqn.substring(fqn.lastIndexOf('.') + 1);
                    if (!topSimple.isEmpty()) {
                        topLevel.add(new TopLevelClass(fqn, topSimple));
                    }
                }
            }
            index.fqnSet = all;
            index.topLevelClasses = topLevel;
            index.simpleFallback = fallback;
            return index;
        } catch (Throwable t) {
            Log.e(TAG, "failed to build API class index", t);
            return index;
        }
    }

    private static boolean isRClass(String fqn) {
        return fqn.endsWith(".R") || fqn.contains("R$");
    }

    private static int basePackageRank(String fqn) {
        for (int i = 0; i < BASE_PACKAGE_PREFIXES.length; i++) {
            if (fqn.startsWith(BASE_PACKAGE_PREFIXES[i])) {
                return i;
            }
        }
        return BASE_PACKAGE_PREFIXES.length + 100;
    }

    private static int classScore(String fqn, String simple, SourceImports imports) {
        String exact = imports.exactClasses.get(simple);
        if (fqn.equals(exact)) {
            return -10000;
        }
        int rank = 0;
        for (String prefix : imports.searchPrefixes()) {
            if (prefix.isEmpty()) {
                continue;
            }
            if (fqn.startsWith(prefix)) {
                return rank;
            }
            rank++;
        }
        return 1000 + basePackageRank(fqn);
    }

    private static String resolveSimpleClass(String name, SourceImports imports) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        ClassIndex index = getClassIndex();
        if (index == null) {
            return null;
        }
        String exact = imports.exactClasses.get(name);
        if (exact != null && isClassAvailable(exact)) {
            return exact;
        }
        for (String prefix : imports.searchPrefixes()) {
            String candidate = prefix + name;
            if (index.fqnSet.contains(candidate)) {
                return candidate;
            }
        }
        // import.lua 还会按 import 顺序查找；这里使用同一个排序原则
        List<String> candidates = index.simpleFallback.get(name);
        if (candidates != null) {
            String best = null;
            int bestScore = Integer.MAX_VALUE;
            for (String candidate : candidates) {
                int score = classScore(candidate, name, imports);
                if (score < bestScore) {
                    bestScore = score;
                    best = candidate;
                }
            }
            if (best != null && (bestScore < 2000 || isClassAvailable(best))) {
                return best;
            }
        }
        return null;
    }

    private static String resolveClassOrNested(String raw, SourceImports imports) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        ClassIndex index = getClassIndex();
        if (index != null && index.fqnSet.contains(raw)) {
            return raw;
        }
        String prefixFqn = findLongestClassPrefix(raw, imports, index);
        if (prefixFqn != null) {
            return prefixFqn;
        }
        int firstDot = raw.indexOf('.');
        if (firstDot > 0) {
            String first = raw.substring(0, firstDot);
            String fqn = resolveSimpleClass(first, imports);
            if (fqn != null) {
                String nested = fqn + raw.substring(firstDot).replace('.', '$');
                if (isClassAvailable(nested)) {
                    return nested;
                }
            }
        }
        return resolveSimpleClass(raw, imports);
    }

    private static String findLongestClassPrefix(String raw, SourceImports imports,
                                                 ClassIndex index) {
        if (raw == null) {
            return null;
        }
        for (int i = raw.length(); i > 0; i--) {
            if (i < raw.length()) {
                char c = raw.charAt(i);
                if (c != '.' && c != '$') {
                    continue;
                }
            }
            String candidate = raw.substring(0, i);
            if (candidate.endsWith(".") || candidate.endsWith("$")) {
                continue;
            }
            boolean known = index != null && index.fqnSet.contains(candidate);
            if (known || (candidate.indexOf('.') > 0 && isClassAvailable(candidate))) {
                String rest = raw.substring(i);
                if (rest.isEmpty()) {
                    return candidate;
                }
                String nested = candidate + rest.replace('.', '$');
                if (isClassAvailable(nested)) {
                    return nested;
                }
                return candidate;
            }
        }
        return null;
    }

    private static boolean isClassAvailable(String fqn) {
        if (fqn == null || fqn.isEmpty()) {
            return false;
        }
        ClassIndex index = getClassIndex();
        if (index != null && index.fqnSet.contains(fqn)) {
            return true;
        }
        if (fqn.indexOf('.') < 0) {
            return false;
        }
        try {
            Class.forName(fqn, false, LuaCompletionEngine.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String findNestedClass(String fqn, String member) {
        String nested = fqn + "$" + member;
        if (isClassAvailable(nested)) {
            return nested;
        }
        return null;
    }

    private Class<?> loadClass(String fqn) {
        if (fqn == null || fqn.isEmpty()) {
            return null;
        }
        Class<?> cached = classCache.get(fqn);
        if (cached != null) {
            return cached;
        }
        if (failedClasses.contains(fqn)) {
            return null;
        }
        try {
            Class<?> cls = Class.forName(fqn, false,
                    LuaCompletionEngine.class.getClassLoader());
            if (cls != null) {
                classCache.put(fqn, cls);
            }
            return cls;
        } catch (Throwable t) {
            failedClasses.add(fqn);
            return null;
        }
    }

    private ClassMeta getClassMeta(String fqn) {
        if (fqn == null) {
            return null;
        }
        ClassMeta cached = classMetaCache.get(fqn);
        if (cached != null) {
            return cached;
        }
        Class<?> cls = loadClass(fqn);
        if (cls == null) {
            return null;
        }
        ClassMeta meta = new ClassMeta();
        try {
            for (Method method : cls.getMethods()) {
                if (method == null || method.isSynthetic() || method.isBridge()) {
                    continue;
                }
                List<Method> list = meta.methods.get(method.getName());
                if (list == null) {
                    list = new ArrayList<>(2);
                    meta.methods.put(method.getName(), list);
                }
                list.add(method);
            }
        } catch (Throwable ignored) {
        }
        try {
            for (Field field : cls.getFields()) {
                if (field == null || field.isSynthetic()
                        || field.getName().startsWith("$")) {
                    continue;
                }
                List<Field> list = meta.fields.get(field.getName());
                if (list == null) {
                    list = new ArrayList<>(2);
                    meta.fields.put(field.getName(), list);
                }
                list.add(field);
            }
        } catch (Throwable ignored) {
        }
        try {
            for (Class<?> nested : cls.getClasses()) {
                if (nested != null && Modifier.isStatic(nested.getModifiers())) {
                    meta.nested.put(nested.getSimpleName(), nested.getName());
                }
            }
        } catch (Throwable ignored) {
        }
        classMetaCache.put(fqn, meta);
        return meta;
    }

    private static final class ClassMeta {
        final Map<String, List<Method>> methods = new HashMap<>();
        final Map<String, List<Field>> fields = new HashMap<>();
        final Map<String, String> nested = new HashMap<>();
    }

    private String resolveMethodReturnInternal(String fqn, String name,
                                               boolean classContext) {
        ClassMeta meta = getClassMeta(fqn);
        if (meta == null) {
            return null;
        }
        List<Method> methods = meta.methods.get(name);
        if (methods == null) {
            return null;
        }
        for (Method method : methods) {
            if (method == null || method.isSynthetic() || method.isBridge()) {
                continue;
            }
            boolean isStatic = Modifier.isStatic(method.getModifiers());
            if (classContext != isStatic) {
                continue;
            }
            String returnType = classTypeName(method.getReturnType());
            if (returnType != null) {
                return returnType;
            }
        }
        return null;
    }

    private String resolveFieldType(String fqn, String name, boolean classContext) {
        ClassMeta meta = getClassMeta(fqn);
        if (meta == null) {
            return null;
        }
        List<Field> fields = meta.fields.get(name);
        if (fields == null) {
            return null;
        }
        for (Field field : fields) {
            if (field == null || field.isSynthetic()) {
                continue;
            }
            boolean isStatic = Modifier.isStatic(field.getModifiers());
            if (classContext != isStatic) {
                continue;
            }
            String type = classTypeName(field.getType());
            if (type != null) {
                return type;
            }
        }
        return null;
    }

    private static String classTypeName(Class<?> type) {
        if (type == null || type.isPrimitive() || type.isArray()
                || type == Void.TYPE) {
            return null;
        }
        return type.getName();
    }

    private void addJavaMembers(TypeValue type, String prefix, ItemCollector collector) {
        ClassMeta meta = getClassMeta(type.fqn);
        if (meta == null) {
            return;
        }
        // 方法
        TreeMap<String, List<Method>> methods = new TreeMap<>();
        for (Map.Entry<String, List<Method>> entry : meta.methods.entrySet()) {
            if (!prefixMatches(entry.getKey(), prefix)) {
                continue;
            }
            List<Method> matching = new ArrayList<>();
            for (Method method : entry.getValue()) {
                if (method == null || method.isSynthetic() || method.isBridge()
                        || method.getName().startsWith("access$")) {
                    continue;
                }
                boolean isStatic = Modifier.isStatic(method.getModifiers());
                if (type.classContext != isStatic) {
                    continue;
                }
                if (isUnhelpfulObjectMethod(method)) {
                    continue;
                }
                matching.add(method);
            }
            if (!matching.isEmpty()) {
                methods.put(entry.getKey(), matching);
            }
        }
        for (Map.Entry<String, List<Method>> entry : methods.entrySet()) {
            if (collector.total >= MAX_MEMBER_ITEMS) {
                return;
            }
            List<Method> list = entry.getValue();
            String desc = methodDescription(list);
            collector.add(entry.getKey(), desc, CompletionItemKind.Method);
        }

        // 字段
        TreeMap<String, List<Field>> fields = new TreeMap<>();
        for (Map.Entry<String, List<Field>> entry : meta.fields.entrySet()) {
            if (!prefixMatches(entry.getKey(), prefix)) {
                continue;
            }
            List<Field> matching = new ArrayList<>();
            for (Field field : entry.getValue()) {
                if (field == null || field.isSynthetic()
                        || field.getName().startsWith("$")) {
                    continue;
                }
                boolean isStatic = Modifier.isStatic(field.getModifiers());
                if (type.classContext != isStatic) {
                    continue;
                }
                matching.add(field);
            }
            if (!matching.isEmpty()) {
                fields.put(entry.getKey(), matching);
            }
        }
        for (Map.Entry<String, List<Field>> entry : fields.entrySet()) {
            if (collector.total >= MAX_MEMBER_ITEMS) {
                return;
            }
            Field field = entry.getValue().get(0);
            String typeName = simpleTypeName(field.getType());
            String desc = "字段 · " + typeName;
            if (Modifier.isStatic(field.getModifiers())) {
                desc = "静态字段 · " + typeName;
            }
            collector.add(entry.getKey(), desc, CompletionItemKind.Field);
        }

        // 嵌套类（仅在类上下文）
        if (type.classContext) {
            TreeMap<String, String> nested = new TreeMap<>(meta.nested);
            for (Map.Entry<String, String> entry : nested.entrySet()) {
                if (!prefixMatches(entry.getKey(), prefix)) {
                    continue;
                }
                if (collector.total >= MAX_MEMBER_ITEMS) {
                    return;
                }
                collector.add(entry.getKey(), "嵌套类 · " + entry.getValue(),
                        CompletionItemKind.Class);
            }
        }
    }

    private static boolean isUnhelpfulObjectMethod(Method method) {
        if (method.getDeclaringClass() != Object.class) {
            return false;
        }
        String name = method.getName();
        return !(name.equals("toString") || name.equals("equals")
                || name.equals("hashCode") || name.equals("getClass"));
    }

    private static String methodDescription(List<Method> methods) {
        Method method = methods.get(0);
        StringBuilder builder = new StringBuilder("方法 · ");
        builder.append(method.getName()).append('(');
        Class<?>[] params = method.getParameterTypes();
        for (int i = 0; i < params.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(simpleTypeName(params[i]));
        }
        builder.append(") : ").append(simpleTypeName(method.getReturnType()));
        if (methods.size() > 1) {
            builder.append(" 等 ").append(methods.size()).append(" 个重载");
        }
        return builder.toString();
    }

    private static String simpleTypeName(Class<?> type) {
        if (type == null) {
            return "";
        }
        if (type.isArray()) {
            return simpleTypeName(type.getComponentType()) + "[]";
        }
        String simple = type.getSimpleName();
        if (simple == null || simple.isEmpty()) {
            return type.getName();
        }
        return simple;
    }

    // ---------------------------------------------------------------------
    // Java 类名补全
    // ---------------------------------------------------------------------

    private void addClassSuggestions(String prefix, SourceImports imports,
                                     ItemCollector collector) {
        ClassIndex index = getClassIndex();
        if (index == null || index.topLevelClasses.isEmpty()) {
            return;
        }
        HashMap<String, String> best = new HashMap<>();
        HashMap<String, Integer> bestScore = new HashMap<>();
        for (TopLevelClass entry : index.topLevelClasses) {
            if (!prefixMatches(entry.simple, prefix)) {
                continue;
            }
            int score = classScore(entry.fqn, entry.simple, imports);
            Integer old = bestScore.get(entry.simple);
            if (old == null || score < old) {
                best.put(entry.simple, entry.fqn);
                bestScore.put(entry.simple, score);
            }
        }
        List<String> names = new ArrayList<>(best.keySet());
        Collections.sort(names, (a, b) -> {
            int sa = bestScore.get(a);
            int sb = bestScore.get(b);
            if (sa != sb) {
                return Integer.compare(sa, sb);
            }
            return a.compareTo(b);
        });
        int count = 0;
        for (String simple : names) {
            if (count >= MAX_CLASS_ITEMS || collector.total >= MAX_TOTAL_ITEMS) {
                break;
            }
            String fqn = best.get(simple);
            collector.add(simple, "类 · " + fqn, CompletionItemKind.Class);
            count++;
        }
    }

    // ---------------------------------------------------------------------
    // 当前行分析
    // ---------------------------------------------------------------------

    private static final class LineAnalysis {
        final int[] matchOpen;

        LineAnalysis(int[] matchOpen) {
            this.matchOpen = matchOpen;
        }
    }

    private static LineAnalysis analyzeLine(String line) {
        int n = line.length();
        int[] matchOpen = new int[n];
        Arrays.fill(matchOpen, -1);
        ArrayDeque<Integer> stack = new ArrayDeque<>();
        boolean single = false;
        boolean dbl = false;
        boolean escape = false;
        for (int i = 0; i < n; i++) {
            char c = line.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (single || dbl) {
                if (c == '\\') {
                    escape = true;
                } else if (single && c == '\'') {
                    single = false;
                } else if (dbl && c == '"') {
                    dbl = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
                continue;
            }
            if (c == '"') {
                dbl = true;
                continue;
            }
            if (c == '-' && i + 1 < n && line.charAt(i + 1) == '-') {
                break;
            }
            if (c == '(' || c == '[') {
                stack.push(i);
            } else if (c == ')' || c == ']') {
                if (stack.isEmpty()) {
                    continue;
                }
                int open = stack.pop();
                char openChar = line.charAt(open);
                if ((c == ')' && openChar == '(')
                        || (c == ']' && openChar == '[')) {
                    matchOpen[i] = open;
                }
            }
        }
        return new LineAnalysis(matchOpen);
    }

    private static int findReceiverStart(String line, int end, int[] matchOpen) {
        int p = end;
        while (p > 0) {
            int q = p;
            while (q > 0 && (line.charAt(q - 1) == ' '
                    || line.charAt(q - 1) == '\t')) {
                q--;
            }
            if (q == 0) {
                p = 0;
                break;
            }
            char c = line.charAt(q - 1);
            if (c == ')' || c == ']') {
                int open = (q - 1 < matchOpen.length) ? matchOpen[q - 1] : -1;
                if (open < 0) {
                    break;
                }
                p = open;
                continue;
            }
            if (isLuaIdentifierPart(c)) {
                int idStart = q;
                while (idStart > 0
                        && isLuaIdentifierPart(line.charAt(idStart - 1))) {
                    idStart--;
                }
                int s = idStart;
                while (s > 0 && (line.charAt(s - 1) == ' '
                        || line.charAt(s - 1) == '\t')) {
                    s--;
                }
                if (s > 0 && (line.charAt(s - 1) == '.'
                        || line.charAt(s - 1) == ':')) {
                    p = s - 1;
                    continue;
                }
                p = idStart;
                break;
            }
            break;
        }
        return p;
    }

    private static int findMemberSeparator(String line, int tokenStart) {
        int i = tokenStart - 1;
        while (i >= 0 && (line.charAt(i) == ' ' || line.charAt(i) == '\t')) {
            i--;
        }
        if (i < 0) {
            return -1;
        }
        char sep = line.charAt(i);
        if (sep != '.' && sep != ':') {
            return -1;
        }
        if (i > 0 && line.charAt(i - 1) == sep) {
            return -1;
        }
        return i;
    }

    private static boolean isLuaIdentifierPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static boolean prefixMatches(String name, String prefix) {
        return name != null && prefix != null
                && name.length() >= prefix.length()
                && (prefix.isEmpty()
                || name.regionMatches(true, 0, prefix, 0, prefix.length()));
    }

    private static boolean isInsideStringOrComment(String line, int column) {
        boolean single = false;
        boolean dbl = false;
        boolean escape = false;
        for (int i = 0; i < column && i < line.length(); i++) {
            char c = line.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (single || dbl) {
                if (c == '\\') {
                    escape = true;
                } else if (single && c == '\'') {
                    single = false;
                } else if (dbl && c == '"') {
                    dbl = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                dbl = true;
            } else if (c == '-' && i + 1 < column
                    && line.charAt(i + 1) == '-') {
                return true;
            }
        }
        return single || dbl;
    }

    private static String stripLineComment(String line) {
        boolean single = false;
        boolean dbl = false;
        boolean escape = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (escape) {
                escape = false;
                continue;
            }
            if (single || dbl) {
                if (c == '\\') {
                    escape = true;
                } else if (single && c == '\'') {
                    single = false;
                } else if (dbl && c == '"') {
                    dbl = false;
                }
                continue;
            }
            if (c == '\'') {
                single = true;
            } else if (c == '"') {
                dbl = true;
            } else if (c == '-' && i + 1 < line.length()
                    && line.charAt(i + 1) == '-') {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String maskStrings(String line) {
        char[] chars = line.toCharArray();
        boolean single = false;
        boolean dbl = false;
        boolean escape = false;
        for (int i = 0; i < chars.length; i++) {
            char c = chars[i];
            if (escape) {
                if (single || dbl) {
                    chars[i] = ' ';
                }
                escape = false;
                continue;
            }
            if (single || dbl) {
                if (c == '\\') {
                    escape = true;
                    chars[i] = ' ';
                } else if (single && c == '\'') {
                    single = false;
                    chars[i] = ' ';
                } else if (dbl && c == '"') {
                    dbl = false;
                    chars[i] = ' ';
                } else {
                    chars[i] = ' ';
                }
                continue;
            }
            if (c == '\'') {
                single = true;
                chars[i] = ' ';
            } else if (c == '"') {
                dbl = true;
                chars[i] = ' ';
            }
        }
        return new String(chars);
    }

    // ---------------------------------------------------------------------
    // 内置补全数据
    // ---------------------------------------------------------------------

    private static final class BuiltinMember {
        final String name;
        final String desc;
        final CompletionItemKind kind;

        BuiltinMember(String name, String desc, CompletionItemKind kind) {
            this.name = name;
            this.desc = desc;
            this.kind = kind;
        }
    }

    private static BuiltinMember[] functions(String... names) {
        BuiltinMember[] result = new BuiltinMember[names.length];
        for (int i = 0; i < names.length; i++) {
            result[i] = new BuiltinMember(names[i], null, CompletionItemKind.Function);
        }
        return result;
    }

    private static BuiltinMember field(String name) {
        return new BuiltinMember(name, null, CompletionItemKind.Field);
    }

    private static BuiltinMember[] fields(String... names) {
        BuiltinMember[] result = new BuiltinMember[names.length];
        for (int i = 0; i < names.length; i++) {
            result[i] = field(names[i]);
        }
        return result;
    }

    private static BuiltinMember moduleMember(String name) {
        return new BuiltinMember(name, null, CompletionItemKind.Module);
    }

    private static void addTop(String name, CompletionItemKind kind, String desc) {
        TOP_LEVEL.putIfAbsent(name, new BuiltinMember(name, desc, kind));
    }

    private static void addModule(String name, String desc, BuiltinMember[] members) {
        List<BuiltinMember> list = new ArrayList<>();
        for (BuiltinMember member : members) {
            String memberDesc = member.desc;
            if (memberDesc == null) {
                memberDesc = name + "." + member.name
                        + (member.kind == CompletionItemKind.Function ? "()" : "");
            }
            list.add(new BuiltinMember(member.name, memberDesc, member.kind));
        }
        MODULES.put(name, list);
        addTop(name, CompletionItemKind.Module, desc);
    }

    private static void initBuiltins() {
        // Lua 标准库
        addModule("string", "Lua string 库", functions(
                "byte", "char", "dump", "find", "format", "gmatch", "gsub", "len",
                "lower", "match", "rep", "reverse", "sub", "upper"));
        addModule("table", "Lua table 库", functions(
                "concat", "insert", "maxn", "remove", "sort", "unpack"));
        addModule("math", "Lua math 库", concatMembers(
                functions("abs", "acos", "asin", "atan", "atan2", "ceil", "cos", "cosh",
                        "deg", "exp", "floor", "fmod", "frexp", "ldexp", "log", "log10",
                        "max", "min", "modf", "pow", "rad", "random", "randomseed", "sin",
                        "sinh", "sqrt", "tan", "tanh"),
                fields("huge", "pi")));
        addModule("os", "Lua os 库", functions(
                "clock", "date", "difftime", "execute", "exit", "getenv", "remove",
                "rename", "setlocale", "time", "tmpname"));
        addModule("io", "Lua io 库", functions(
                "close", "flush", "input", "lines", "open", "output", "popen", "read",
                "tmpfile", "type", "write"));
        addModule("coroutine", "Lua coroutine 库", functions(
                "create", "resume", "running", "status", "wrap", "yield"));
        addModule("debug", "Lua debug 库", functions(
                "debug", "getfenv", "gethook", "getinfo", "getlocal", "getmetatable",
                "getregistry", "getupvalue", "setfenv", "sethook", "setlocal",
                "setmetatable", "setupvalue", "traceback", "upvalueid", "upvaluejoin"));
        addModule("package", "Lua package 库", concatMembers(
                functions("loadlib", "seeall", "searchpath"),
                fields("cpath", "loaded", "path", "preload", "searchers")));
        addModule("utf8", "Lua utf8 库", functions(
                "char", "codepoint", "codes", "len", "offset"));

        // HTTP（resources/lua/http.lua）
        addModule("http", "内置 HTTP 模块", new BuiltinMember[]{
                new BuiltinMember("get", "http.get(url, cookie, userAgent, headers)",
                        CompletionItemKind.Function),
                new BuiltinMember("post", "http.post(url, data, cookie, userAgent, headers)",
                        CompletionItemKind.Function),
                new BuiltinMember("upload", "http.upload(url, data, files, cookie, userAgent, headers)",
                        CompletionItemKind.Function),
                new BuiltinMember("download", "http.download(url, path, cookie, userAgent, referer, headers)",
                        CompletionItemKind.Function),
                new BuiltinMember("request", "http.request(reqt, body)", CompletionItemKind.Function),
                new BuiltinMember("open", "http.open(host, port, create)", CompletionItemKind.Function),
                new BuiltinMember("TIMEOUT", "http 超时（秒）", CompletionItemKind.Field),
                new BuiltinMember("PORT", "http 默认端口", CompletionItemKind.Field),
                new BuiltinMember("USERAGENT", "http 默认 User-Agent", CompletionItemKind.Field),
                new BuiltinMember("PROXY", "http 代理", CompletionItemKind.Field),
                new BuiltinMember("cookie", "http 默认 Cookie", CompletionItemKind.Field),
                new BuiltinMember("header", "http 默认请求头", CompletionItemKind.Field),
                new BuiltinMember("ua", "http 默认 User-Agent", CompletionItemKind.Field)
        });

        // cjson（libcjson.so）
        addModule("cjson", "内置 cjson 模块", new BuiltinMember[]{
                new BuiltinMember("encode", "cjson.encode(value)", CompletionItemKind.Function),
                new BuiltinMember("decode", "cjson.decode(text)", CompletionItemKind.Function),
                new BuiltinMember("null", "cjson.null", CompletionItemKind.Constant),
                new BuiltinMember("encode_invalid_numbers", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("encode_keep_buffer", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("encode_max_depth", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("encode_number_precision", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("encode_sparse_array", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("decode_invalid_numbers", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("decode_max_depth", "配置 / 读取", CompletionItemKind.Function),
                new BuiltinMember("safe", "require \"cjson.safe\"", CompletionItemKind.Module)
        });
        MODULES.put("cjson.safe", Arrays.asList(
                new BuiltinMember("encode", "cjson.safe.encode(value)", CompletionItemKind.Function),
                new BuiltinMember("decode", "cjson.safe.decode(text)", CompletionItemKind.Function)));

        addModule("json", "Lua json 库", functions(
                "encode", "decode", "null"));

        // luajava
        addModule("luajava", "LuaJava 模块", new BuiltinMember[]{
                new BuiltinMember("bindClass", "luajava.bindClass(className)", CompletionItemKind.Function),
                new BuiltinMember("new", "luajava.new(Class, ...)", CompletionItemKind.Function),
                new BuiltinMember("newInstance", "luajava.newInstance(className, ...)", CompletionItemKind.Function),
                new BuiltinMember("astable", "luajava.astable(object)", CompletionItemKind.Function),
                new BuiltinMember("ids", "资源 id 表", CompletionItemKind.Field),
                new BuiltinMember("loaded", "已加载类表", CompletionItemKind.Field),
                new BuiltinMember("imported", "已导入表", CompletionItemKind.Field)
        });

        // import.lua 注入 _G 的全局函数
        String[] importFunctions = {
                "compile", "enum", "each", "dump", "printstack", "getids",
                "thread", "task", "timer", "loadlayout", "loadbitmap"
        };
        for (String name : importFunctions) {
            addTop(name, CompletionItemKind.Function, "import 内置库");
        }
        addTop("import", CompletionItemKind.Function, "导入 Java 类或 Lua 模块");

        // Lua 内置函数
        String[] luaFunctions = {
                "assert", "collectgarbage", "dofile", "error", "getfenv", "getmetatable",
                "ipairs", "load", "loadfile", "loadstring", "module", "newproxy", "next",
                "pairs", "pcall", "print", "rawequal", "rawget", "rawlen", "rawset",
                "require", "select", "setfenv", "setmetatable", "tonumber", "tostring",
                "type", "unpack", "xpcall"
        };
        for (String name : luaFunctions) {
            LUA_GLOBAL_BUILTINS.add(name);
            addTop(name, CompletionItemKind.Function, "Lua 内置函数");
        }

        // 环境变量
        addTop("_G", CompletionItemKind.Variable, "全局环境表");
        addTop("_VERSION", CompletionItemKind.Variable, "Lua 版本");
        addTop("activity", CompletionItemKind.Variable, "当前 Activity");
        addTop("service", CompletionItemKind.Variable, "当前 Service");
        addTop("context", CompletionItemKind.Variable, "当前 Context");
    }

    private static void initKnownGlobals() {
        KNOWN_GLOBALS.put("activity", new TypeValue("android.app.Activity", false));
        KNOWN_GLOBALS.put("service", new TypeValue("android.app.Service", false));
        KNOWN_GLOBALS.put("context", new TypeValue("android.content.Context", false));
        KNOWN_GLOBALS.put("application", new TypeValue("android.app.Application", false));
    }

    private static void putLayoutAttr(String name, String description) {
        LOADLAYOUT_ATTRS.put(name, "loadlayout · " + description);
    }

    private static void putLayoutAttrs(String description, String... names) {
        for (String name : names) {
            putLayoutAttr(name, description);
        }
    }

    /** Attribute keys recognized by the template's loadlayout.lua. */
    private static void initLoadlayoutAttributes() {
        putLayoutAttr("layout_width", "布局宽度：fill_parent / wrap_content / 具体尺寸");
        putLayoutAttr("layout_height", "布局高度：fill_parent / wrap_content / 具体尺寸");
        putLayoutAttr("layout_margin", "四周边距，例如 8dp");
        putLayoutAttr("layout_marginLeft", "左边距");
        putLayoutAttr("layout_marginTop", "上边距");
        putLayoutAttr("layout_marginRight", "右边距");
        putLayoutAttr("layout_marginBottom", "下边距");
        putLayoutAttr("layout_marginStart", "起始侧边距（随布局方向）");
        putLayoutAttr("layout_marginEnd", "结束侧边距（随布局方向）");
        putLayoutAttr("layout_gravity", "在父布局中的对齐方式，如 center");
        putLayoutAttr("layout_weight", "LinearLayout 中分配剩余空间的权重");
        putLayoutAttr("layout_behavior", "CoordinatorLayout 行为，如 appbar_scrolling_view_behavior");
        putLayoutAttr("layout_scrollFlags", "AppBarLayout 滚动标志，如 scroll|enterAlways");
        putLayoutAttr("layout_x", "相对父容器的 x 偏移");
        putLayoutAttr("layout_y", "相对父容器的 y 偏移");

        putLayoutAttrs("RelativeLayout · 位于指定控件上方", "layout_above");
        putLayoutAttrs("RelativeLayout · 与指定控件基线对齐", "layout_alignBaseline");
        putLayoutAttrs("RelativeLayout · 与指定控件底部对齐", "layout_alignBottom");
        putLayoutAttrs("RelativeLayout · 与指定控件结束侧对齐", "layout_alignEnd");
        putLayoutAttrs("RelativeLayout · 与指定控件左侧对齐", "layout_alignLeft");
        putLayoutAttrs("RelativeLayout · 与父布局底部对齐", "layout_alignParentBottom");
        putLayoutAttrs("RelativeLayout · 与父布局结束侧对齐", "layout_alignParentEnd");
        putLayoutAttrs("RelativeLayout · 与父布局左侧对齐", "layout_alignParentLeft");
        putLayoutAttrs("RelativeLayout · 与父布局右侧对齐", "layout_alignParentRight");
        putLayoutAttrs("RelativeLayout · 与父布局起始侧对齐", "layout_alignParentStart");
        putLayoutAttrs("RelativeLayout · 与父布局顶部对齐", "layout_alignParentTop");
        putLayoutAttrs("RelativeLayout · 与指定控件右侧对齐", "layout_alignRight");
        putLayoutAttrs("RelativeLayout · 与指定控件起始侧对齐", "layout_alignStart");
        putLayoutAttrs("RelativeLayout · 与指定控件顶部对齐", "layout_alignTop");
        putLayoutAttrs("RelativeLayout · 缺少对齐目标时仍使用父布局", "layout_alignWithParentIfMissing");
        putLayoutAttrs("RelativeLayout · 位于指定控件下方", "layout_below");
        putLayoutAttrs("RelativeLayout · 在父布局中水平居中", "layout_centerHorizontal");
        putLayoutAttrs("RelativeLayout · 在父布局中居中", "layout_centerInParent");
        putLayoutAttrs("RelativeLayout · 在父布局中垂直居中", "layout_centerVertical");
        putLayoutAttrs("RelativeLayout · 放到指定控件右侧", "layout_toRightOf");
        putLayoutAttrs("RelativeLayout · 放到指定控件左侧", "layout_toLeftOf");
        putLayoutAttrs("RelativeLayout · 放到指定控件结束侧", "layout_toEndOf");
        putLayoutAttrs("RelativeLayout · 放到指定控件起始侧", "layout_toStartOf");

        putLayoutAttr("padding", "四边内边距，例如 12dp");
        putLayoutAttr("paddingLeft", "左内边距");
        putLayoutAttr("paddingTop", "上内边距");
        putLayoutAttr("paddingRight", "右内边距");
        putLayoutAttr("paddingBottom", "下内边距");
        putLayoutAttr("paddingStart", "起始侧内边距（随布局方向）");
        putLayoutAttr("paddingEnd", "结束侧内边距（随布局方向）");

        putLayoutAttr("id", "控件变量名：loadlayout 会把它设为可用变量");
        putLayoutAttr("style", "样式资源名或样式表");
        putLayoutAttr("background", "背景颜色、图片、资源或 Drawable");
        putLayoutAttr("visibility", "可见性：visible / invisible / gone");
        putLayoutAttr("gravity", "内容对齐方式，如 center / center_vertical");
        putLayoutAttr("orientation", "LinearLayout 方向：vertical / horizontal");
        putLayoutAttr("weightSum", "LinearLayout 的总权重");
        putLayoutAttr("enabled", "控件是否启用");
        putLayoutAttr("clickable", "控件是否可点击");
        putLayoutAttr("focusable", "控件是否可获得焦点");
        putLayoutAttr("focusableInTouchMode", "触摸模式下是否可获焦点");
        putLayoutAttr("selected", "控件是否选中");
        putLayoutAttr("activated", "控件是否处于激活状态");
        putLayoutAttr("alpha", "透明度，0.0 到 1.0");
        putLayoutAttr("contentDescription", "无障碍阅读的内容描述");
        putLayoutAttr("minWidth", "最小宽度");
        putLayoutAttr("minHeight", "最小高度");
        putLayoutAttr("maxWidth", "最大宽度");
        putLayoutAttr("maxHeight", "最大高度");
        putLayoutAttr("fitsSystemWindows", "是否为系统窗口留出空间");
        putLayoutAttr("clipToPadding", "是否把子控件裁剪到 padding 范围");
        putLayoutAttr("baselineAligned", "LinearLayout 是否按基线对齐子控件");
        putLayoutAttr("onClick", "点击事件回调：function(view)");

        putLayoutAttr("text", "显示的文字");
        putLayoutAttr("textColor", "文字颜色，支持 #AARRGGBB / #RRGGBB");
        putLayoutAttr("textSize", "字号，例如 16sp");
        putLayoutAttr("textStyle", "字形：normal / bold / italic / bold_italic");
        putLayoutAttr("textAppearance", "文字外观样式属性名");
        putLayoutAttr("ellipsize", "省略方式：start / end / middle / marquee");
        putLayoutAttr("hint", "输入框提示文字");
        putLayoutAttr("hintTextColor", "提示文字颜色");
        putLayoutAttr("singleLine", "是否单行显示");
        putLayoutAttr("maxLines", "最大行数");
        putLayoutAttr("minLines", "最少行数");
        putLayoutAttr("lines", "固定行数");
        putLayoutAttr("textIsSelectable", "文字是否可选择");
        putLayoutAttr("cursorVisible", "是否显示输入光标");
        putLayoutAttr("allCaps", "文字是否全部大写");
        putLayoutAttr("letterSpacing", "字间距，单位 em");
        putLayoutAttr("lineSpacingExtra", "额外行间距");
        putLayoutAttr("lineSpacingMultiplier", "行间距倍数");
        putLayoutAttr("textScaleX", "文字水平缩放倍数");
        putLayoutAttr("inputType", "输入类型，如 textPassword / numberDecimal");
        putLayoutAttr("imeOptions", "软键盘动作，如 actionDone / actionNext");
        putLayoutAttr("password", "写 true 时设为密码输入框");

        putLayoutAttr("src", "图片路径或图片资源");
        putLayoutAttr("scaleType", "图片缩放：fitXY / centerCrop / centerInside 等");
        putLayoutAttr("adjustViewBounds", "ImageView 是否按内容调整边界");
        putLayoutAttr("url", "WebView 要加载的网址");
        putLayoutAttr("items", "ListView / Spinner 等的数据项表或函数");
        putLayoutAttr("pages", "ViewPager 的页面表");
        putLayoutAttr("checked", "是否勾选");
        putLayoutAttr("progress", "ProgressBar / SeekBar 当前进度");
        putLayoutAttr("max", "ProgressBar 最大进度值");
        putLayoutAttr("secondaryProgress", "ProgressBar 第二进度值");
        putLayoutAttr("textOn", "Switch 开启状态文字");
        putLayoutAttr("textOff", "Switch 关闭状态文字");
    }

    /** True while the caret is within a Lua table constructor on this source. */
    private static boolean isInsideTableConstructor(List<String> lines, int lineIndex, int column) {
        int depth = 0;
        for (int i = 0; i <= lineIndex && i < lines.size(); i++) {
            String raw = lines.get(i);
            if (raw == null) {
                continue;
            }
            if (i == lineIndex) {
                raw = raw.substring(0, Math.max(0, Math.min(column, raw.length())));
            }
            String code = maskStrings(stripLineComment(raw));
            for (int c = 0; c < code.length(); c++) {
                char ch = code.charAt(c);
                if (ch == '{') {
                    depth++;
                } else if (ch == '}' && depth > 0) {
                    depth--;
                }
            }
        }
        return depth > 0;
    }

    private static BuiltinMember[] concatMembers(BuiltinMember[]... arrays) {
        ArrayList<BuiltinMember> list = new ArrayList<>();
        for (BuiltinMember[] array : arrays) {
            list.addAll(Arrays.asList(array));
        }
        return list.toArray(new BuiltinMember[0]);
    }
}
