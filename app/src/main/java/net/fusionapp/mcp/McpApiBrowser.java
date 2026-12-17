package net.fusionapp.mcp;

import android.content.Context;

import dalvik.system.DexClassLoader;
import dalvik.system.DexFile;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Read-only, offline API browser for the running FusionApp IDE.
 *
 * <p>It reads Java class metadata through reflection, project libs/*.dex through a
 * DexClassLoader, built-in Lua sources from app_lua, and the theme schema from the framework
 * model. Nothing here starts a preview, changes project files, or makes network requests.
 * Results are cached in small LRU maps and a cached Lua source index.</p>
 */
public final class McpApiBrowser {

    private static final String TAG = "FusionMcp";

    private static final int DEFAULT_MEMBER_LIMIT = 1000;
    private static final int MAX_MEMBER_LIMIT = 2000;
    private static final int CLASS_CACHE_LIMIT = 64;
    private static final int PROJECT_LIB_CACHE_LIMIT = 8;

    private static final int LUA_MAX_FILES = 800;
    private static final int LUA_MAX_FILE_BYTES = 512 * 1024;
    private static final int LUA_MAX_TOTAL_BYTES = 8 * 1024 * 1024;
    private static final int LUA_DEFAULT_LIMIT = 50;
    private static final int LUA_MAX_LIMIT = 200;
    private static final int LUA_MAX_LINE_CHARS = 500;
    private static final int LUA_MAX_CONTEXT_LINES = 3;

    private static final String FX_ACTIVITY = "net.fusionapp.core.FusionActivity";
    private static final String UI_MANAGER = "net.fusionapp.core.ui.UiManager";
    private static final String LOADER = "net.fusionapp.core.loader.Loader";
    private static final String FUSION_UTIL = "net.fusionapp.core.util.FusionUtil";
    private static final String R_ID = "net.fusionapp.R$id";
    private static final String CORE_R_ID = "net.fusionapp.core.R$id";

    private static final String[] FUSION_ACTIVITY_CALLBACKS = {
            "onStart",
            "onResume",
            "onPause",
            "onStop",
            "onDestroy",
            "onRestart",
            "onActivityResult",
            "onRequestPermissionsResult",
            "shouldShowRequestPermissionRationale",
            "onHomeButtonClick",
            "onMenuItemClick",
            "onDrawerListItemClick",
            "onSearchEvent",
            "onFloatingActionButtonClick",
    };

    private static final String[] EDITOR_COMPLETION_CALLBACKS = {
            "onCreate",
            "onStart",
            "onResume",
            "onPause",
            "onStop",
            "onDestroy",
            "onMenuItemClick",
            "onDrawerListItemClick",
            "onActivityResult",
            "onResult",
            "onSearchEvent",
            "onFloatingActionButtonClick",
            "onClick",
            "onTouch",
            "onLongClick",
            "onItemClick",
            "onItemLongClick",
    };

    private static final Map<String, ClassMetadata> CLASS_CACHE =
            new LinkedHashMap<String, ClassMetadata>(32, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ClassMetadata> eldest) {
                    return size() > CLASS_CACHE_LIMIT;
                }
            };

    private static final Map<String, ProjectLibIndex> PROJECT_LIB_CACHE =
            new LinkedHashMap<String, ProjectLibIndex>(8, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, ProjectLibIndex> eldest) {
                    return size() > PROJECT_LIB_CACHE_LIMIT;
                }
            };

    private static final Object LUA_LOCK = new Object();
    private static volatile LuaIndex luaIndex;
    private static final Object THEME_LOCK = new Object();
    private static volatile JSONObject themeSchema;

    private McpApiBrowser() {
    }

    // ---------------------------------------------------------------------
    // Public MCP entry points
    // ---------------------------------------------------------------------

    public static JSONObject apiClass(Context context, JSONObject args) {
        String requested = optString(args, "class");
        try {
            if (requested.isEmpty()) {
                return failure("缺少参数: class");
            }
            ResolvedClass resolved = resolveClass(requested);
            ProjectContext project = projectContextForClass(context, args);
            String query = optString(args, "query");
            boolean includeInherited = args != null && args.optBoolean("include_inherited", false);
            int limit = optLimit(args, DEFAULT_MEMBER_LIMIT, MAX_MEMBER_LIMIT);
            MetadataLookup lookup = lookupClass(context, resolved, project, includeInherited);
            return renderClass(lookup.metadata, requested, query, includeInherited, limit,
                    lookup.cached, project, resolved.note);
        } catch (Throwable error) {
            return failureWithRequested("api_class 查询失败: " + message(error), requested);
        }
    }

    public static JSONObject apiFramework(Context context, JSONObject args) {
        String topic = optString(args, "topic");
        try {
            String key = normalizeTopic(topic);
            if (key.isEmpty() || "overview".equals(key) || "all".equals(key)
                    || "help".equals(key) || "topics".equals(key)) {
                return frameworkOverview();
            }
            String query = optString(args, "query");
            int limit = optLimit(args, DEFAULT_MEMBER_LIMIT, MAX_MEMBER_LIMIT);
            if ("fusionactivity".equals(key) || "activity".equals(key)) {
                JSONObject out = frameworkClassTopic(context, "FusionActivity",
                        "FusionActivity 是页面预览运行时的宿主 Activity；"
                                + "通过 runFunction 调用页面 main.lua 中的全局回调函数。"
                                + "实际触发的页面回调见 topic=pageCallbacks。",
                        FX_ACTIVITY, query, limit, null);
                out.put("relatedTopic", "pageCallbacks");
                return out;
            }
            if ("uimanager".equals(key)) {
                JSONObject extra = new JSONObject();
                JSONObject method = findMethodMetadata(context, FX_ACTIVITY, "getUiManager");
                if (method != null) {
                    extra.put("method", method);
                }
                extra.put("hint", "Java 中通过 FusionActivity.getUiManager() 获取 UiManager。");
                return frameworkClassTopic(context, "uiManager",
                        "UiManager 提供工具栏、侧边栏、ViewPager、颜色、主题配置等 UI 管理器 API。",
                        UI_MANAGER, query, limit, extra);
            }
            if ("loader".equals(key)) {
                JSONObject extra = new JSONObject();
                JSONObject method = findMethodMetadata(context, FX_ACTIVITY, "getLoader");
                if (method != null) {
                    extra.put("method", method);
                }
                extra.put("hint", "Java 中通过 FusionActivity.getLoader() 获取 Loader；"
                        + "activity.getLoader().getFusionDir() 返回当前页面目录。");
                return frameworkClassTopic(context, "activity.getLoader()",
                        "activity.getLoader() 的返回类型是 net.fusionapp.core.loader.Loader，"
                                + "页面加载器/资源查找器。",
                        LOADER, query, limit, extra);
            }
            if ("fusionutil".equals(key) || "util".equals(key)) {
                return frameworkClassTopic(context, "FusionUtil",
                        "FusionUtil 提供框架的静态工具方法。",
                        FUSION_UTIL, query, limit, null);
            }
            if ("rid".equals(key)) {
                JSONObject extra = new JSONObject();
                extra.put("hint", "默认查询 app 资源表 net.fusionapp.R$id；"
                        + "核心框架模块的资源表是 net.fusionapp.core.R$id（topic=core.R.id）。");
                extra.put("alternateClass", CORE_R_ID);
                return frameworkClassTopic(context, "R.id",
                        "app 资源表的 R.id.* 字段；适合查编辑器/框架资源 ID。",
                        R_ID, query, limit, extra);
            }
            if ("core.rid".equals(key)) {
                JSONObject extra = new JSONObject();
                extra.put("hint", "核心框架模块资源表；FusionActivity 等 core 代码使用该 R 类。");
                return frameworkClassTopic(context, "core.R.id",
                        "核心框架资源表的 R.id.* 字段。",
                        CORE_R_ID, query, limit, extra);
            }
            if ("callbacks".equals(key)) {
                return frameworkCallbacksTopic(query);
            }
            return unknownFrameworkTopic(topic);
        } catch (Throwable error) {
            return failure("api_framework 查询失败: " + message(error));
        }
    }

    public static JSONObject apiLuaSource(Context context, JSONObject args) {
        try {
            String query = optString(args, "query");
            String fileFilter = optString(args, "file");
            boolean caseSensitive = args != null && args.optBoolean("case_sensitive", false);
            int limit = optLimit(args, LUA_DEFAULT_LIMIT, LUA_MAX_LIMIT);
            int contextLines = clamp(args == null ? 1 : args.optInt("context_lines", 1),
                    0, LUA_MAX_CONTEXT_LINES);
            boolean[] reused = new boolean[1];
            LuaIndex index = getLuaIndex(context, reused);
            if (!index.errors.isEmpty() && index.files.isEmpty()) {
                JSONObject out = failure("未找到内置 Lua 源码: " + index.errors.get(0));
                out.put("cached", reused[0]);
                out.put("sourceRoot", "app_lua");
                return out;
            }
            List<LuaFile> selected = new ArrayList<>();
            String fileLower = fileFilter.toLowerCase(Locale.ROOT);
            for (LuaFile file : index.files) {
                if (fileFilter.isEmpty()
                        || file.path.toLowerCase(Locale.ROOT).contains(fileLower)) {
                    selected.add(file);
                }
            }
            JSONObject result = new JSONObject();
            result.put("sourceRoot", "app_lua");
            result.put("query", query);
            result.put("file", fileFilter);
            result.put("caseSensitive", caseSensitive);
            result.put("cached", reused[0]);
            result.put("fileCount", selected.size());
            if (selected.isEmpty()) {
                result.put("found", false);
                result.put("reason", fileFilter.isEmpty()
                        ? "未找到内置 Lua 源文件"
                        : "未找到匹配文件: " + fileFilter);
                result.put("files", new JSONArray());
                result.put("matches", new JSONArray());
                result.put("returned", 0);
                result.put("truncated", false);
                if (!index.errors.isEmpty()) {
                    result.put("warnings", stringsToJson(index.errors));
                }
                return result;
            }
            if (query.isEmpty()) {
                JSONArray files = new JSONArray();
                int count = Math.min(selected.size(), limit);
                for (int i = 0; i < count; i++) {
                    LuaFile file = selected.get(i);
                    JSONObject item = new JSONObject();
                    item.put("file", file.path);
                    item.put("bytes", file.bytes);
                    item.put("lines", file.lines.length);
                    files.put(item);
                }
                result.put("found", true);
                result.put("files", files);
                result.put("matches", new JSONArray());
                result.put("returned", files.length());
                result.put("truncated", selected.size() > limit);
                result.put("reason", "");
                if (!index.errors.isEmpty()) {
                    result.put("warnings", stringsToJson(index.errors));
                }
                return result;
            }
            String needle = caseSensitive ? query : query.toLowerCase(Locale.ROOT);
            JSONArray matches = new JSONArray();
            Set<String> matchedFiles = new LinkedHashSet<>();
            boolean truncated = false;
            boolean done = false;
            for (int fi = 0; fi < selected.size() && !done; fi++) {
                LuaFile file = selected.get(fi);
                for (int li = 0; li < file.lines.length; li++) {
                    String line = file.lines[li];
                    String haystack = caseSensitive ? line : line.toLowerCase(Locale.ROOT);
                    if (haystack.indexOf(needle) < 0) {
                        continue;
                    }
                    if (matches.length() >= limit) {
                        truncated = true;
                        done = true;
                        break;
                    }
                    JSONObject item = new JSONObject();
                    item.put("file", file.path);
                    item.put("line", li + 1);
                    item.put("text", truncateLine(line));
                    item.put("snippet", makeSnippet(file.lines, li, contextLines));
                    item.put("snippetStartLine", Math.max(1, li + 1 - contextLines));
                    item.put("snippetEndLine", Math.min(file.lines.length, li + 1 + contextLines));
                    matches.put(item);
                    matchedFiles.add(file.path);
                }
            }
            result.put("found", matches.length() > 0);
            result.put("matches", matches);
            result.put("returned", matches.length());
            result.put("truncated", truncated);
            result.put("contextLines", contextLines);
            result.put("limit", limit);
            result.put("matchedFiles", stringsToJson(matchedFiles));
            result.put("reason", matches.length() == 0
                    ? "未找到包含关键词的片段: " + query
                    : (truncated ? "结果超过 limit，已截断；可用 file 或更具体的关键词缩小范围" : ""));
            if (!index.errors.isEmpty()) {
                result.put("warnings", stringsToJson(index.errors));
            }
            return result;
        } catch (Throwable error) {
            return failure("api_lua_source 查询失败: " + message(error));
        }
    }

    public static JSONObject apiThemeSchema(Context context, JSONObject args) {
        try {
            String query = optString(args, "query");
            String field = optString(args, "field");
            if (field.toLowerCase(Locale.ROOT).startsWith("theme.")) {
                field = field.substring(6);
            }
            JSONObject schema = getThemeSchema();
            JSONArray all = schema.getJSONArray("fields");
            JSONArray fields = new JSONArray();
            String queryLower = query.toLowerCase(Locale.ROOT);
            String fieldLower = field.toLowerCase(Locale.ROOT);
            for (int i = 0; i < all.length(); i++) {
                JSONObject item = all.getJSONObject(i);
                String path = item.optString("path", "");
                if (!fieldLower.isEmpty() && !path.toLowerCase(Locale.ROOT).equals(fieldLower)) {
                    continue;
                }
                if (!queryLower.isEmpty()) {
                    String haystack = (path + " " + item.optString("type", "") + " "
                            + item.optString("legalValues", "") + " "
                            + item.optString("description", "") + " "
                            + String.valueOf(item.opt("example"))).toLowerCase(Locale.ROOT);
                    if (!haystack.contains(queryLower)) {
                        continue;
                    }
                }
                fields.put(item);
            }
            JSONObject result = new JSONObject();
            result.put("schema", "theme/*.json");
            result.put("source", "net.fusionapp.core.config.ThemeConfig");
            result.put("query", query);
            result.put("field", field);
            result.put("fields", fields);
            result.put("fieldCount", fields.length());
            result.put("totalFieldCount", all.length());
            result.put("found", fields.length() > 0);
            result.put("reason", fields.length() > 0 ? ""
                    : ("未找到" + (field.isEmpty() ? "匹配关键词的" : "指定") + "字段"
                    + (!field.isEmpty() ? ": " + field : "")
                    + (!query.isEmpty() ? "（关键词: " + query + "）" : "")));
            result.put("notes", schema.optJSONArray("notes"));
            result.put("examples", schema.optJSONArray("examples"));
            result.put("cached", true);
            return result;
        } catch (Throwable error) {
            return failure("api_theme_schema 查询失败: " + message(error));
        }
    }

    // ---------------------------------------------------------------------
    // Class resolution and reflection
    // ---------------------------------------------------------------------

    private static final class ResolvedClass {
        final String className;
        final String note;

        ResolvedClass(String className, String note) {
            this.className = className;
            this.note = note;
        }
    }

    private static final class MemberInfo {
        final String name;
        final String signature;
        final String searchText;
        final JSONObject json;

        MemberInfo(String name, String signature, String generic, JSONObject json) {
            this.name = name;
            this.signature = signature;
            this.searchText = (name + " " + signature + " " + (generic == null ? "" : generic))
                    .toLowerCase(Locale.ROOT);
            this.json = json;
        }
    }

    private static final class ClassMetadata {
        boolean found;
        String reason = "";
        String className = "";
        String kind = "";
        String packageName = "";
        String superclassName = "";
        String source = "";
        String sourceLabel = "";
        String sourceDetail = "";
        JSONArray modifiers = new JSONArray();
        JSONArray interfaces = new JSONArray();
        final List<MemberInfo> constructors = new ArrayList<>();
        final List<MemberInfo> methods = new ArrayList<>();
        final List<MemberInfo> fields = new ArrayList<>();
        final List<String> dexFiles = new ArrayList<>();
        final List<String> alsoInProjectLibs = new ArrayList<>();
        final List<String> warnings = new ArrayList<>();
        final List<String> candidates = new ArrayList<>();
    }

    private static final class MetadataLookup {
        final ClassMetadata metadata;
        final boolean cached;

        MetadataLookup(ClassMetadata metadata, boolean cached) {
            this.metadata = metadata;
            this.cached = cached;
        }
    }

    private static final class ProjectContext {
        final String name;
        final File dir;
        final String key;
        final ProjectLibIndex libs;

        ProjectContext(String name, File dir, String key, ProjectLibIndex libs) {
            this.name = name;
            this.dir = dir;
            this.key = key;
            this.libs = libs;
        }
    }

    private static final class ProjectLibIndex {
        String fingerprint = "";
        ClassLoader loader;
        final List<String> dexFiles = new ArrayList<>();
        final List<String> dexPaths = new ArrayList<>();
        final Map<String, List<String>> classToDex = new HashMap<>();
        final List<String> errors = new ArrayList<>();
    }

    private static ResolvedClass resolveClass(String raw) {
        String input = raw == null ? "" : raw.trim();
        String compact = input.toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("\t", "")
                .replace("()", "")
                .replace("_", "")
                .replace("-", "");

        if (compact.equals("fusionactivity") || compact.equals("activity")) {
            return new ResolvedClass(FX_ACTIVITY, "FusionActivity 简写");
        }
        if (compact.equals("uimanager") || compact.equals("getuimanager")
                || compact.equals("activity.uimanager") || compact.equals("activity.getuimanager")
                || compact.equals("fusionactivity.getuimanager")) {
            return new ResolvedClass(UI_MANAGER, "UiManager 简写；FusionActivity.getUiManager()");
        }
        if (compact.equals("loader") || compact.equals("getloader")
                || compact.equals("activity.getloader")
                || compact.equals("fusionactivity.getloader")) {
            return new ResolvedClass(LOADER, "activity.getLoader() 的返回类型");
        }
        if (compact.equals("fusionutil") || compact.equals("corefusionutil")) {
            return new ResolvedClass(FUSION_UTIL, "FusionUtil 简写");
        }

        String rKey = compact.endsWith(".*")
                ? compact.substring(0, compact.length() - 2) : compact;
        if (rKey.equals("r")) {
            return new ResolvedClass("net.fusionapp.R", "app 资源表 R");
        }
        if (rKey.startsWith("r.")) {
            String type = rKey.substring(2);
            return new ResolvedClass("net.fusionapp.R$" + type,
                    "app 资源表 R." + type + "；核心框架资源表可用 core.R." + type);
        }
        if (rKey.equals("core.r")) {
            return new ResolvedClass("net.fusionapp.core.R", "核心框架资源表 core.R");
        }
        if (rKey.startsWith("core.r.")) {
            String type = rKey.substring("core.r.".length());
            return new ResolvedClass("net.fusionapp.core.R$" + type,
                    "核心框架资源表 core.R." + type);
        }
        return new ResolvedClass(normalizeClassName(input), null);
    }

    private static String normalizeClassName(String input) {
        String name = input == null ? "" : input.trim();
        if (name.regionMatches(true, 0, "class ", 0, 6)) {
            name = name.substring(6).trim();
        } else if (name.regionMatches(true, 0, "interface ", 0, 10)) {
            name = name.substring(10).trim();
        } else if (name.regionMatches(true, 0, "enum ", 0, 5)) {
            name = name.substring(5).trim();
        }
        if (name.length() > 2 && name.startsWith("L") && name.endsWith(";")) {
            name = name.substring(1, name.length() - 1).replace('/', '.');
        }
        return name.replace('/', '.');
    }

    private static ProjectContext projectContextForClass(Context context, JSONObject args)
            throws Exception {
        String requestedProject = optString(args, "project");
        if (!requestedProject.isEmpty()) {
            return buildProjectContext(context, requestedProject, true);
        }
        return buildProjectContext(context, null, false);
    }

    private static ProjectContext buildProjectContext(Context context, String explicitName,
                                                      boolean explicit) throws Exception {
        File project;
        String name;
        if (explicit) {
            if (explicitName.isEmpty() || ".".equals(explicitName) || "..".equals(explicitName)
                    || explicitName.indexOf('/') >= 0 || explicitName.indexOf('\\') >= 0
                    || explicitName.indexOf('\0') >= 0) {
                throw new IllegalArgumentException("非法项目名: " + explicitName);
            }
            File root = context.getExternalFilesDir("projects");
            if (root == null) {
                throw new IllegalStateException("无法访问 projects 目录");
            }
            File rootCanonical = root.getCanonicalFile();
            project = new File(rootCanonical, explicitName).getCanonicalFile();
            if (!isInside(rootCanonical, project) || !project.isDirectory()) {
                throw new IllegalArgumentException("项目不存在: " + explicitName);
            }
            name = explicitName;
        } else {
            File current = McpEditorTools.currentProjectDir();
            if (current == null) {
                return null;
            }
            project = current.getCanonicalFile();
            name = project.getName();
        }

        List<File> dexFiles = listDexFiles(project);
        String fingerprint = fingerprint(dexFiles);
        ProjectLibIndex libs = null;
        if (!dexFiles.isEmpty()) {
            String cacheKey = project.getAbsolutePath() + "|" + fingerprint;
            synchronized (PROJECT_LIB_CACHE) {
                libs = PROJECT_LIB_CACHE.get(cacheKey);
            }
            if (libs == null) {
                libs = buildProjectLibIndex(context, dexFiles, fingerprint);
                synchronized (PROJECT_LIB_CACHE) {
                    PROJECT_LIB_CACHE.put(cacheKey, libs);
                }
            }
        }
        String key = project.getAbsolutePath() + "|"
                + (libs == null ? "no-libs" : fingerprint);
        return new ProjectContext(name, project, key, libs);
    }

    private static boolean isInside(File parent, File child) throws IOException {
        String parentPath = parent.getCanonicalPath();
        String childPath = child.getCanonicalPath();
        return childPath.startsWith(parentPath + File.separator);
    }

    private static List<File> listDexFiles(File project) {
        List<File> result = new ArrayList<>();
        File libs = new File(project, "libs");
        File[] children = libs.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isFile()
                        && child.getName().toLowerCase(Locale.ROOT).endsWith(".dex")) {
                    result.add(child);
                }
            }
        }
        Collections.sort(result, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareToIgnoreCase(right.getName());
            }
        });
        return result;
    }

    private static String fingerprint(List<File> dexFiles) {
        StringBuilder builder = new StringBuilder();
        for (File file : dexFiles) {
            if (builder.length() > 0) {
                builder.append(';');
            }
            builder.append(file.getName()).append(':')
                    .append(file.length()).append(':').append(file.lastModified());
        }
        return builder.toString();
    }

    private static ProjectLibIndex buildProjectLibIndex(Context context, List<File> dexFiles,
                                                         String fingerprint) {
        ProjectLibIndex index = new ProjectLibIndex();
        index.fingerprint = fingerprint;
        for (File file : dexFiles) {
            DexFile dex = null;
            try {
                dex = new DexFile(file);
                Enumeration<String> entries = dex.entries();
                while (entries.hasMoreElements()) {
                    String className = entries.nextElement();
                    List<String> owners = index.classToDex.get(className);
                    if (owners == null) {
                        owners = new ArrayList<>();
                        index.classToDex.put(className, owners);
                    }
                    if (!owners.contains(file.getName())) {
                        owners.add(file.getName());
                    }
                }
                index.dexFiles.add(file.getName());
                index.dexPaths.add(file.getAbsolutePath());
            } catch (Throwable error) {
                index.errors.add(file.getName() + ": " + message(error));
            } finally {
                if (dex != null) {
                    try {
                        dex.close();
                    } catch (Throwable ignored) {
                    }
                }
            }
        }
        if (!index.dexPaths.isEmpty()) {
            try {
                File baseCache = context.getCodeCacheDir();
                if (baseCache == null) {
                    baseCache = context.getCacheDir();
                }
                File optimizedDir = new File(baseCache, "mcp-api-browser");
                if (!optimizedDir.isDirectory() && !optimizedDir.mkdirs()) {
                    index.errors.add("无法创建 dex 缓存目录: " + optimizedDir.getAbsolutePath());
                } else {
                    StringBuilder paths = new StringBuilder();
                    for (String path : index.dexPaths) {
                        if (paths.length() > 0) {
                            paths.append(File.pathSeparator);
                        }
                        paths.append(path);
                    }
                    index.loader = new DexClassLoader(paths.toString(),
                            optimizedDir.getAbsolutePath(), null, context.getClassLoader());
                }
            } catch (Throwable error) {
                index.errors.add("DexClassLoader 初始化失败: " + message(error));
            }
        }
        return index;
    }

    private static MetadataLookup lookupClass(Context context, ResolvedClass resolved,
                                              ProjectContext project, boolean includeInherited) {
        String key = resolved.className + "|" + (includeInherited ? "1" : "0") + "|"
                + (project == null ? "" : project.key);
        synchronized (CLASS_CACHE) {
            ClassMetadata cached = CLASS_CACHE.get(key);
            if (cached != null) {
                return new MetadataLookup(cached, true);
            }
        }
        ClassMetadata metadata = buildClassMetadata(context, resolved, project, includeInherited);
        synchronized (CLASS_CACHE) {
            CLASS_CACHE.put(key, metadata);
        }
        return new MetadataLookup(metadata, false);
    }

    private static ClassMetadata buildClassMetadata(Context context, ResolvedClass resolved,
                                                    ProjectContext project,
                                                    boolean includeInherited) {
        ClassMetadata metadata = new ClassMetadata();
        metadata.candidates.addAll(candidateNames(resolved.className));
        List<String> candidates = metadata.candidates;
        Class<?> foundClass = null;
        String foundName = null;
        boolean projectLoaded = false;
        String lastError = "";
        String primaryError = "";
        for (String candidate : candidates) {
            boolean primary = candidate.equals(candidates.get(0));
            try {
                foundClass = Class.forName(candidate, false, context.getClassLoader());
                foundName = candidate;
                projectLoaded = false;
                break;
            } catch (Throwable error) {
                lastError = message(error);
                if (primary) {
                    primaryError = lastError;
                }
            }
            if (project != null && project.libs != null && project.libs.loader != null) {
                try {
                    foundClass = Class.forName(candidate, false, project.libs.loader);
                    foundName = candidate;
                    projectLoaded = true;
                    break;
                } catch (Throwable error) {
                    lastError = message(error);
                    if (primary) {
                        primaryError = lastError;
                    }
                }
            }
        }
        if (foundClass == null) {
            metadata.found = false;
            metadata.className = resolved.className;
            metadata.reason = buildNotFoundReason(resolved, project,
                    primaryError.isEmpty() ? lastError : primaryError);
            return metadata;
        }

        try {
            metadata.found = true;
            metadata.className = foundClass.getName();
            metadata.kind = kindOf(foundClass);
            Package pkg = foundClass.getPackage();
            metadata.packageName = pkg == null ? "" : pkg.getName();
            metadata.modifiers = modifiersJson(foundClass.getModifiers());
            Class<?> superclass = foundClass.getSuperclass();
            metadata.superclassName = superclass == null ? "" : typeName(superclass);
            Class<?>[] interfaces = foundClass.getInterfaces();
            for (Class<?> item : interfaces) {
                metadata.interfaces.put(typeName(item));
            }

            if (projectLoaded) {
                metadata.source = "project_libs";
                metadata.sourceLabel = "项目 libs/*.dex";
                List<String> owners = project.libs == null
                        ? null : project.libs.classToDex.get(foundName);
                if (owners == null && project.libs != null) {
                    owners = project.libs.classToDex.get(foundClass.getName());
                }
                if (owners != null) {
                    metadata.dexFiles.addAll(owners);
                }
                metadata.sourceDetail = metadata.dexFiles.isEmpty()
                        ? "项目 libs/*.dex" : join(metadata.dexFiles, ", ");
            } else {
                metadata.source = sourceForClassName(foundClass.getName());
                metadata.sourceLabel = sourceLabel(metadata.source);
                metadata.sourceDetail = sourceDetail(metadata.source);
                if (project != null && project.libs != null) {
                    List<String> owners = project.libs.classToDex.get(foundClass.getName());
                    if (owners != null) {
                        metadata.alsoInProjectLibs.addAll(owners);
                    }
                }
            }
            if (project != null && project.libs != null) {
                metadata.warnings.addAll(project.libs.errors);
            }
            collectMembers(foundClass, includeInherited, metadata);
        } catch (Throwable error) {
            metadata.warnings.add("成员读取失败: " + message(error));
            metadata.reason = "类已加载，但读取成员失败: " + message(error);
        }
        return metadata;
    }

    private static List<String> candidateNames(String className) {
        LinkedHashSet<String> names = new LinkedHashSet<>();
        names.add(className);
        if (className.indexOf('.') < 0) {
            names.add("java.lang." + className);
        }
        String current = className;
        for (int i = 0; i < 4; i++) {
            int dot = current.lastIndexOf('.');
            if (dot <= 0) {
                break;
            }
            current = current.substring(0, dot) + "$" + current.substring(dot + 1);
            names.add(current);
        }
        return new ArrayList<>(names);
    }

    private static String buildNotFoundReason(ResolvedClass resolved, ProjectContext project,
                                              String lastError) {
        StringBuilder builder = new StringBuilder("未找到类 ").append(resolved.className);
        if (project == null) {
            builder.append("；已检查框架/AndroidX/SDK 类路径。若类来自项目 libs/*.dex，请传入 project 参数");
        } else if (project.libs != null) {
            builder.append("；已检查框架/AndroidX/SDK 和项目 ").append(project.name)
                    .append(" 的 libs/*.dex（").append(project.libs.dexFiles.size()).append(" 个）");
        } else {
            builder.append("；项目 ").append(project.name).append(" 没有 libs/*.dex");
        }
        if (lastError != null && !lastError.isEmpty()) {
            builder.append("；最后错误: ").append(lastError);
        }
        return builder.toString();
    }

    private static void collectMembers(Class<?> clazz, boolean includeInherited,
                                       ClassMetadata metadata) {
        try {
            for (Constructor<?> constructor : clazz.getDeclaredConstructors()) {
                try {
                    metadata.constructors.add(constructorInfo(constructor));
                } catch (Throwable error) {
                    metadata.warnings.add("无法读取构造器: " + message(error));
                }
            }
        } catch (Throwable error) {
            metadata.warnings.add("构造器读取失败: " + message(error));
        }

        LinkedHashMap<String, MemberInfo> methods = new LinkedHashMap<>();
        try {
            for (Method method : clazz.getDeclaredMethods()) {
                addMethod(method, false, methods, metadata);
            }
        } catch (Throwable error) {
            metadata.warnings.add("声明方法读取失败: " + message(error));
        }
        if (includeInherited) {
            try {
                for (Method method : clazz.getMethods()) {
                    boolean inherited = method.getDeclaringClass() != clazz;
                    if (inherited) {
                        addMethod(method, true, methods, metadata);
                    }
                }
            } catch (Throwable error) {
                metadata.warnings.add("继承方法读取失败: " + message(error));
            }
            Class<?> parent = clazz.getSuperclass();
            while (parent != null) {
                try {
                    for (Method method : parent.getDeclaredMethods()) {
                        if (Modifier.isProtected(method.getModifiers())) {
                            addMethod(method, true, methods, metadata);
                        }
                    }
                } catch (Throwable error) {
                    metadata.warnings.add("父类方法读取失败: " + message(error));
                }
                parent = parent.getSuperclass();
            }
        }
        metadata.methods.addAll(methods.values());

        LinkedHashMap<String, MemberInfo> fields = new LinkedHashMap<>();
        try {
            for (Field field : clazz.getDeclaredFields()) {
                addField(field, false, fields, metadata);
            }
        } catch (Throwable error) {
            metadata.warnings.add("声明字段读取失败: " + message(error));
        }
        if (includeInherited) {
            try {
                for (Field field : clazz.getFields()) {
                    if (field.getDeclaringClass() != clazz) {
                        addField(field, true, fields, metadata);
                    }
                }
            } catch (Throwable error) {
                metadata.warnings.add("继承字段读取失败: " + message(error));
            }
            Class<?> parent = clazz.getSuperclass();
            while (parent != null) {
                try {
                    for (Field field : parent.getDeclaredFields()) {
                        if (Modifier.isProtected(field.getModifiers())) {
                            addField(field, true, fields, metadata);
                        }
                    }
                } catch (Throwable error) {
                    metadata.warnings.add("父类字段读取失败: " + message(error));
                }
                parent = parent.getSuperclass();
            }
        }
        metadata.fields.addAll(fields.values());

        sortMembers(metadata.constructors);
        sortMembers(metadata.methods);
        sortMembers(metadata.fields);
    }

    private static void addMethod(Method method, boolean inherited,
                                  Map<String, MemberInfo> methods, ClassMetadata metadata) {
        try {
            Class<?>[] parameters = method.getParameterTypes();
            String key = method.getName() + "(" + typeList(parameters) + ")";
            if (methods.containsKey(key)) {
                return;
            }
            methods.put(key, methodInfo(method, parameters, inherited));
        } catch (Throwable error) {
            metadata.warnings.add("无法读取方法 " + method.getName() + ": " + message(error));
        }
    }

    private static void addField(Field field, boolean inherited,
                                 Map<String, MemberInfo> fields, ClassMetadata metadata) {
        try {
            if (fields.containsKey(field.getName())) {
                return;
            }
            fields.put(field.getName(), fieldInfo(field, inherited));
        } catch (Throwable error) {
            metadata.warnings.add("无法读取字段 " + field.getName() + ": " + message(error));
        }
    }

    private static MemberInfo methodInfo(Method method, Class<?>[] parameters,
                                         boolean inherited) throws JSONException {
        String name = method.getName();
        String signature = methodSignature(method, parameters);
        String generic = genericMethod(method);
        JSONObject json = new JSONObject();
        json.put("kind", "method");
        json.put("name", name);
        json.put("signature", signature);
        json.put("returnType", typeName(method.getReturnType()));
        json.put("parameterTypes", typesJson(parameters));
        json.put("modifiers", modifiersJson(method.getModifiers()));
        json.put("modifierString", Modifier.toString(method.getModifiers()));
        json.put("throws", typesJson(method.getExceptionTypes()));
        json.put("declaringClass", method.getDeclaringClass().getName());
        json.put("inherited", inherited);
        json.put("declared", !inherited);
        json.put("synthetic", method.isSynthetic());
        json.put("bridge", method.isBridge());
        json.put("varArgs", method.isVarArgs());
        if (!generic.isEmpty() && !generic.equals(signature)) {
            json.put("genericSignature", generic);
        }
        return new MemberInfo(name, signature, generic, json);
    }

    private static MemberInfo constructorInfo(Constructor<?> constructor) throws JSONException {
        Class<?>[] parameters = constructor.getParameterTypes();
        String signature = constructorSignature(constructor, parameters);
        String generic = genericConstructor(constructor);
        JSONObject json = new JSONObject();
        json.put("kind", "constructor");
        json.put("name", constructor.getDeclaringClass().getSimpleName());
        json.put("signature", signature);
        json.put("parameterTypes", typesJson(parameters));
        json.put("modifiers", modifiersJson(constructor.getModifiers()));
        json.put("modifierString", Modifier.toString(constructor.getModifiers()));
        json.put("throws", typesJson(constructor.getExceptionTypes()));
        json.put("declaringClass", constructor.getDeclaringClass().getName());
        json.put("inherited", false);
        json.put("declared", true);
        json.put("synthetic", constructor.isSynthetic());
        json.put("varArgs", constructor.isVarArgs());
        if (!generic.isEmpty() && !generic.equals(signature)) {
            json.put("genericSignature", generic);
        }
        return new MemberInfo(constructor.getDeclaringClass().getSimpleName(), signature,
                generic, json);
    }

    private static MemberInfo fieldInfo(Field field, boolean inherited) throws JSONException {
        String name = field.getName();
        String signature = fieldSignature(field);
        String generic = genericField(field);
        JSONObject json = new JSONObject();
        json.put("kind", "field");
        json.put("name", name);
        json.put("type", typeName(field.getType()));
        json.put("signature", signature);
        json.put("modifiers", modifiersJson(field.getModifiers()));
        json.put("modifierString", Modifier.toString(field.getModifiers()));
        json.put("declaringClass", field.getDeclaringClass().getName());
        json.put("inherited", inherited);
        json.put("declared", !inherited);
        json.put("synthetic", field.isSynthetic());
        if (!generic.isEmpty() && !generic.equals(signature)) {
            json.put("genericSignature", generic);
        }
        return new MemberInfo(name, signature, generic, json);
    }

    private static String methodSignature(Method method, Class<?>[] parameters) {
        StringBuilder signature = new StringBuilder();
        String modifiers = Modifier.toString(method.getModifiers());
        if (!modifiers.isEmpty()) {
            signature.append(modifiers).append(' ');
        }
        signature.append(typeName(method.getReturnType())).append(' ')
                .append(method.getName()).append('(')
                .append(parameterList(parameters, method.isVarArgs())).append(')');
        appendThrows(signature, method.getExceptionTypes());
        return signature.toString();
    }

    private static String constructorSignature(Constructor<?> constructor, Class<?>[] parameters) {
        StringBuilder signature = new StringBuilder();
        String modifiers = Modifier.toString(constructor.getModifiers());
        if (!modifiers.isEmpty()) {
            signature.append(modifiers).append(' ');
        }
        signature.append(typeName(constructor.getDeclaringClass())).append('(')
                .append(parameterList(parameters, constructor.isVarArgs())).append(')');
        appendThrows(signature, constructor.getExceptionTypes());
        return signature.toString();
    }

    private static String fieldSignature(Field field) {
        StringBuilder signature = new StringBuilder();
        String modifiers = Modifier.toString(field.getModifiers());
        if (!modifiers.isEmpty()) {
            signature.append(modifiers).append(' ');
        }
        signature.append(typeName(field.getType())).append(' ').append(field.getName());
        return signature.toString();
    }

    private static String parameterList(Class<?>[] parameters, boolean varArgs) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < parameters.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            if (varArgs && i == parameters.length - 1 && parameters[i].isArray()) {
                builder.append(typeName(parameters[i].getComponentType())).append("...");
            } else {
                builder.append(typeName(parameters[i]));
            }
        }
        return builder.toString();
    }

    private static String typeList(Class<?>[] types) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(typeName(types[i]));
        }
        return builder.toString();
    }

    private static void appendThrows(StringBuilder builder, Class<?>[] exceptions) {
        if (exceptions == null || exceptions.length == 0) {
            return;
        }
        builder.append(" throws ");
        for (int i = 0; i < exceptions.length; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(typeName(exceptions[i]));
        }
    }

    private static String genericMethod(Method method) {
        try {
            return method.toGenericString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String genericConstructor(Constructor<?> constructor) {
        try {
            return constructor.toGenericString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String genericField(Field field) {
        try {
            return field.toGenericString();
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static String typeName(Class<?> type) {
        if (type == null) {
            return "void";
        }
        if (type.isArray()) {
            return typeName(type.getComponentType()) + "[]";
        }
        try {
            String canonical = type.getCanonicalName();
            if (canonical != null) {
                return canonical;
            }
        } catch (Throwable ignored) {
        }
        return type.getName();
    }

    private static JSONArray typesJson(Class<?>[] types) {
        JSONArray array = new JSONArray();
        if (types != null) {
            for (Class<?> type : types) {
                array.put(typeName(type));
            }
        }
        return array;
    }

    private static JSONArray modifiersJson(int modifiers) {
        JSONArray array = new JSONArray();
        String text = Modifier.toString(modifiers);
        if (!text.isEmpty()) {
            for (String part : text.split(" ")) {
                array.put(part);
            }
        }
        return array;
    }

    private static String kindOf(Class<?> clazz) {
        if (clazz.isAnnotation()) {
            return "annotation";
        }
        if (clazz.isInterface()) {
            return "interface";
        }
        if (clazz.isEnum()) {
            return "enum";
        }
        return "class";
    }

    private static String sourceForClassName(String className) {
        if (className.startsWith("net.fusionapp.")
                || className.startsWith("com.androlua.")
                || className.startsWith("com.icon.")
                || className.startsWith("com.luajava.")) {
            return "framework";
        }
        if (className.startsWith("androidx.") || className.startsWith("android.support.")) {
            return "androidx";
        }
        if (className.startsWith("android.") || className.startsWith("java.")
                || className.startsWith("javax.") || className.startsWith("dalvik.")
                || className.startsWith("org.w3c.") || className.startsWith("org.xml.")
                || className.startsWith("org.json.")) {
            return "sdk";
        }
        return "third_party";
    }

    private static String sourceLabel(String source) {
        if ("framework".equals(source)) {
            return "框架";
        }
        if ("project_libs".equals(source)) {
            return "项目 libs/*.dex";
        }
        if ("androidx".equals(source)) {
            return "AndroidX";
        }
        if ("sdk".equals(source)) {
            return "SDK";
        }
        return "第三方库";
    }

    private static String sourceDetail(String source) {
        if ("framework".equals(source)) {
            return "FusionApp IDE / 框架类";
        }
        if ("androidx".equals(source)) {
            return "AndroidX 依赖";
        }
        if ("sdk".equals(source)) {
            return "Android/Java SDK";
        }
        return "打包在应用内的第三方依赖";
    }

    private static void sortMembers(List<MemberInfo> members) {
        Collections.sort(members, new Comparator<MemberInfo>() {
            @Override
            public int compare(MemberInfo left, MemberInfo right) {
                int result = left.name.compareToIgnoreCase(right.name);
                if (result != 0) {
                    return result;
                }
                return left.signature.compareTo(right.signature);
            }
        });
    }

    private static JSONObject renderClass(ClassMetadata metadata, String requested, String query,
                                          boolean includeInherited, int limit, boolean cached,
                                          ProjectContext project, String note) throws JSONException {
        JSONObject result = new JSONObject();
        result.put("found", metadata.found);
        result.put("requested", requested);
        if (!metadata.className.isEmpty()) {
            result.put("class", metadata.className);
        }
        if (note != null && !note.isEmpty()) {
            result.put("note", note);
        }
        if (project != null) {
            result.put("project", project.name);
        }
        result.put("cached", cached);
        if (!metadata.found) {
            result.put("reason", metadata.reason);
            if (!metadata.candidates.isEmpty()) {
                result.put("candidates", stringsToJson(metadata.candidates));
            }
            if (project != null && project.libs != null) {
                result.put("projectLibsChecked", stringsToJson(project.libs.dexFiles));
                if (!project.libs.errors.isEmpty()) {
                    result.put("projectLibWarnings", stringsToJson(project.libs.errors));
                }
            }
            return result;
        }

        result.put("source", metadata.source);
        result.put("sourceLabel", metadata.sourceLabel);
        if (!metadata.sourceDetail.isEmpty()) {
            result.put("sourceDetail", metadata.sourceDetail);
        }
        if (!metadata.dexFiles.isEmpty()) {
            result.put("dexFiles", stringsToJson(metadata.dexFiles));
        }
        if (!metadata.alsoInProjectLibs.isEmpty()) {
            result.put("alsoInProjectLibs", stringsToJson(metadata.alsoInProjectLibs));
        }
        result.put("kind", metadata.kind);
        result.put("package", metadata.packageName);
        result.put("modifiers", metadata.modifiers);
        result.put("superclass", metadata.superclassName);
        result.put("interfaces", metadata.interfaces);
        result.put("includeInherited", includeInherited);
        result.put("limit", limit);
        if (!metadata.warnings.isEmpty()) {
            result.put("warnings", stringsToJson(metadata.warnings));
        }

        String queryLower = query.toLowerCase(Locale.ROOT);
        List<MemberInfo> constructors = filterMembers(metadata.constructors, queryLower);
        List<MemberInfo> methods = filterMembers(metadata.methods, queryLower);
        List<MemberInfo> fields = filterMembers(metadata.fields, queryLower);

        int returnedConstructors = Math.min(constructors.size(), limit);
        int returnedMethods = Math.min(methods.size(), limit);
        int returnedFields = Math.min(fields.size(), limit);
        boolean truncated = constructors.size() > limit || methods.size() > limit
                || fields.size() > limit;

        result.put("constructors", memberArray(constructors, limit));
        result.put("methods", memberArray(methods, limit));
        result.put("fields", memberArray(fields, limit));

        JSONObject totals = new JSONObject();
        totals.put("constructors", metadata.constructors.size());
        totals.put("methods", metadata.methods.size());
        totals.put("fields", metadata.fields.size());
        result.put("totals", totals);
        JSONObject matched = new JSONObject();
        matched.put("constructors", constructors.size());
        matched.put("methods", methods.size());
        matched.put("fields", fields.size());
        result.put("matched", matched);
        JSONObject returned = new JSONObject();
        returned.put("constructors", returnedConstructors);
        returned.put("methods", returnedMethods);
        returned.put("fields", returnedFields);
        result.put("returned", returned);
        result.put("truncated", truncated);
        if (!query.isEmpty()) {
            result.put("query", query);
        }
        String reason = metadata.reason == null ? "" : metadata.reason;
        if (!query.isEmpty() && constructors.isEmpty() && methods.isEmpty() && fields.isEmpty()) {
            reason = "类已找到，但未找到匹配关键词的成员: " + query;
        } else if (truncated && reason.isEmpty()) {
            reason = "结果超过 limit，已截断；可用 query 过滤或调大 limit";
        }
        result.put("reason", reason);
        return result;
    }

    private static List<MemberInfo> filterMembers(List<MemberInfo> members, String queryLower) {
        if (queryLower.isEmpty()) {
            return members;
        }
        List<MemberInfo> result = new ArrayList<>();
        for (MemberInfo member : members) {
            if (member.searchText.contains(queryLower)) {
                result.add(member);
            }
        }
        return result;
    }

    private static JSONArray memberArray(List<MemberInfo> members, int limit) {
        JSONArray array = new JSONArray();
        int count = Math.min(members.size(), limit);
        for (int i = 0; i < count; i++) {
            array.put(members.get(i).json);
        }
        return array;
    }

    // ---------------------------------------------------------------------
    // Framework topics
    // ---------------------------------------------------------------------

    private static JSONObject frameworkOverview() throws JSONException {
        JSONObject result = new JSONObject();
        result.put("found", true);
        result.put("topic", "overview");
        result.put("description", "FusionApp 框架入口、资源表与页面回调；"
                + "省略 topic 时返回本总览。");
        JSONArray topics = new JSONArray();
        topics.put(topic("FusionActivity", "Activity 宿主类；含生命周期、菜单、搜索、抽屉、"
                + "悬浮按钮和权限等回调。", FX_ACTIVITY));
        topics.put(topic("uiManager", "UiManager 接口/实现 API；Java 通过 "
                + "FusionActivity.getUiManager() 获取。", UI_MANAGER));
        topics.put(topic("activity.getLoader()", "FusionActivity.getLoader() 的返回类型 "
                + "Loader 及页面加载 API。", LOADER));
        topics.put(topic("FusionUtil", "框架静态工具类。", FUSION_UTIL));
        topics.put(topic("R.id", "app 资源表的 R.id.* 字段。", R_ID));
        topics.put(topic("core.R.id", "核心框架资源表的 R.id.* 字段。", CORE_R_ID));
        JSONObject callbacksTopic = new JSONObject();
        callbacksTopic.put("topic", "pageCallbacks");
        callbacksTopic.put("description", "框架支持的页面回调函数名（两组来源）。");
        topics.put(callbacksTopic);
        result.put("topics", topics);
        result.put("pageCallbacks", pageCallbacks(""));
        result.put("notes", pageCallbacksNotes());
        result.put("examples", stringsToJson(new String[]{
                "api_framework {topic:\"FusionActivity\", query:\"getLoader\"}",
                "api_framework {topic:\"activity.getLoader()\"}",
                "api_framework {topic:\"pageCallbacks\"}",
                "api_framework {topic:\"R.id\", query:\"menu_editor_file\"}",
        }));
        return result;
    }

    private static JSONObject topic(String name, String description, String className)
            throws JSONException {
        JSONObject item = new JSONObject();
        item.put("topic", name);
        item.put("description", description);
        item.put("class", className);
        return item;
    }

    private static JSONObject frameworkClassTopic(Context context, String topic,
                                                 String description, String className,
                                                 String query, int limit,
                                                 JSONObject extra) throws Exception {
        ResolvedClass resolved = new ResolvedClass(className, null);
        JSONObject info = queryClassInternal(context, resolved, className, null, query, false,
                limit);
        JSONObject result = new JSONObject();
        result.put("found", info.optBoolean("found", false));
        result.put("topic", topic);
        result.put("description", description);
        if (info.has("class")) {
            result.put("class", info.optString("class", className));
        }
        if (info.has("source")) {
            result.put("source", info.optString("source", ""));
            result.put("sourceLabel", info.optString("sourceLabel", ""));
        }
        if (info.has("cached")) {
            result.put("cached", info.optBoolean("cached", false));
        }
        if (info.has("reason")) {
            result.put("reason", info.optString("reason", ""));
        }
        if (extra != null) {
            Iterator<String> keys = extra.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                result.put(key, extra.opt(key));
            }
        }
        result.put("classInfo", info);
        return result;
    }

    private static JSONObject queryClassInternal(Context context, ResolvedClass resolved,
                                                 String requested, ProjectContext project,
                                                 String query, boolean includeInherited,
                                                 int limit) throws Exception {
        MetadataLookup lookup = lookupClass(context, resolved, project, includeInherited);
        return renderClass(lookup.metadata, requested, query, includeInherited, limit,
                lookup.cached, project, resolved.note);
    }

    private static JSONObject findMethodMetadata(Context context, String className,
                                                String methodName) {
        try {
            MetadataLookup lookup = lookupClass(context, new ResolvedClass(className, null),
                    null, false);
            if (lookup.metadata.found) {
                for (MemberInfo method : lookup.metadata.methods) {
                    if (methodName.equals(method.name)) {
                        return method.json;
                    }
                }
            }
            MetadataLookup inherited = lookupClass(context, new ResolvedClass(className, null),
                    null, true);
            if (inherited.metadata.found) {
                for (MemberInfo method : inherited.metadata.methods) {
                    if (methodName.equals(method.name)) {
                        return method.json;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static JSONObject frameworkCallbacksTopic(String query) throws JSONException {
        JSONObject callbacks = pageCallbacks(query);
        int matched = callbacks.optJSONArray("fusionActivityCallbacks").length()
                + callbacks.optJSONArray("editorCompletionCallbacks").length();
        JSONObject result = new JSONObject();
        result.put("found", query.isEmpty() || matched > 0);
        result.put("topic", "pageCallbacks");
        result.put("description", "页面回调函数名。fusionActivityCallbacks 是 FusionActivity 实际"
                + " runFunction 调用；editorCompletionCallbacks 是内置 editor.lua 的补全列表。");
        result.put("query", query);
        result.put("pageCallbacks", callbacks);
        result.put("reason", query.isEmpty() || matched > 0
                ? "" : "未找到匹配的回调名: " + query);
        return result;
    }

    private static JSONObject unknownFrameworkTopic(String topic) throws JSONException {
        JSONObject result = new JSONObject();
        result.put("found", false);
        result.put("topic", topic);
        result.put("reason", "未知 topic: " + topic);
        result.put("availableTopics", stringsToJson(new String[]{
                "FusionActivity", "uiManager", "activity.getLoader()", "FusionUtil",
                "R.id", "core.R.id", "pageCallbacks",
        }));
        return result;
    }

    private static JSONObject pageCallbacks(String query) throws JSONException {
        JSONObject result = new JSONObject();
        String lower = query.toLowerCase(Locale.ROOT);
        JSONArray fusion = new JSONArray();
        JSONArray editor = new JSONArray();
        for (String name : FUSION_ACTIVITY_CALLBACKS) {
            if (lower.isEmpty() || name.toLowerCase(Locale.ROOT).contains(lower)) {
                fusion.put(name);
            }
        }
        for (String name : EDITOR_COMPLETION_CALLBACKS) {
            if (lower.isEmpty() || name.toLowerCase(Locale.ROOT).contains(lower)) {
                editor.put(name);
            }
        }
        Set<String> all = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (int i = 0; i < fusion.length(); i++) {
            all.add(fusion.optString(i));
        }
        for (int i = 0; i < editor.length(); i++) {
            all.add(editor.optString(i));
        }
        result.put("fusionActivityCallbacks", fusion);
        result.put("editorCompletionCallbacks", editor);
        result.put("all", stringsToJson(all));
        result.put("notes", pageCallbacksNotes());
        return result;
    }

    private static JSONArray pageCallbacksNotes() throws JSONException {
        JSONArray notes = new JSONArray();
        notes.put("fusionActivityCallbacks 来自 FusionActivity 的 runFunction 调用，"
                + "是实际触发页面 main.lua 全局函数的回调。");
        notes.put("editorCompletionCallbacks 来自内置 app_lua/editor.lua 的补全表，"
                + "其中 onCreate、onResult、onClick/onTouch/onLongClick/onItemClick/"
                + "onItemLongClick 属于 LuaActivity/Lua UI 通用回调，"
                + "当前 FusionActivity 页面是否触发取决于控件和场景。");
        notes.put("页面 main.lua 顶层代码在页面创建时执行；... 接收 project_run 注入的参数。");
        return notes;
    }

    private static String normalizeTopic(String raw) {
        if (raw == null) {
            return "";
        }
        String key = raw.trim().toLowerCase(Locale.ROOT)
                .replace(" ", "")
                .replace("\t", "")
                .replace("(", "")
                .replace(")", "")
                .replace("_", "")
                .replace("-", "");
        if (key.endsWith(".*")) {
            key = key.substring(0, key.length() - 2);
        }
        if (key.equals("fusionactivity") || key.equals("activity")) {
            return "fusionactivity";
        }
        if (key.equals("uimanager") || key.equals("getuimanager")
                || key.equals("activity.uimanager") || key.equals("activity.getuimanager")
                || key.equals("fusionactivity.getuimanager")) {
            return "uimanager";
        }
        if (key.equals("loader") || key.equals("getloader")
                || key.equals("activity.getloader")
                || key.equals("fusionactivity.getloader")) {
            return "loader";
        }
        if (key.equals("fusionutil") || key.equals("util")) {
            return "fusionutil";
        }
        if (key.equals("r") || key.equals("r.id") || key.equals("rid") || key.equals("r$id")) {
            return "rid";
        }
        if (key.equals("core.r.id") || key.equals("core.rid") || key.equals("corerid")) {
            return "core.rid";
        }
        if (key.equals("pagecallbacks") || key.equals("callbacks")
                || key.equals("回调") || key.equals("页面回调")) {
            return "callbacks";
        }
        if (key.equals("overview") || key.equals("all") || key.equals("help")
                || key.equals("topics")) {
            return "overview";
        }
        return key;
    }

    // ---------------------------------------------------------------------
    // Built-in Lua sources
    // ---------------------------------------------------------------------

    private static final class LuaFile {
        final String path;
        final String[] lines;
        final int bytes;

        LuaFile(String path, String[] lines, int bytes) {
            this.path = path;
            this.lines = lines;
            this.bytes = bytes;
        }
    }

    private static final class LuaIndex {
        final List<LuaFile> files = new ArrayList<>();
        final List<String> errors = new ArrayList<>();
    }

    private static LuaIndex getLuaIndex(Context context, boolean[] reused) {
        LuaIndex current = luaIndex;
        if (current != null) {
            reused[0] = true;
            return current;
        }
        synchronized (LUA_LOCK) {
            current = luaIndex;
            if (current != null) {
                reused[0] = true;
                return current;
            }
            reused[0] = false;
            current = buildLuaIndex(context);
            luaIndex = current;
            return current;
        }
    }

    private static LuaIndex buildLuaIndex(Context context) {
        LuaIndex index = new LuaIndex();
        File root;
        try {
            root = new File(context.getApplicationInfo().dataDir, "app_lua");
        } catch (Throwable error) {
            index.errors.add("无法定位 app_lua: " + message(error));
            return index;
        }
        if (!root.isDirectory()) {
            index.errors.add("未找到内置 Lua 目录: " + root.getAbsolutePath());
            return index;
        }
        List<File> files = new ArrayList<>();
        collectLuaFiles(root, root, files, new int[]{0}, new long[]{0}, index.errors);
        Collections.sort(files, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getAbsolutePath().compareToIgnoreCase(right.getAbsolutePath());
            }
        });
        String rootPath = root.getAbsolutePath();
        for (File file : files) {
            try {
                long length = file.length();
                if (length > LUA_MAX_FILE_BYTES) {
                    index.errors.add("跳过过大文件: " + file.getName());
                    continue;
                }
                byte[] bytes = readBytes(file);
                String content = new String(bytes, StandardCharsets.UTF_8);
                String[] lines = content.split("\n", -1);
                for (int i = 0; i < lines.length; i++) {
                    if (lines[i].endsWith("\r")) {
                        lines[i] = lines[i].substring(0, lines[i].length() - 1);
                    }
                }
                String relative = file.getAbsolutePath().substring(rootPath.length() + 1)
                        .replace('\\', '/');
                index.files.add(new LuaFile(relative, lines, bytes.length));
            } catch (Throwable error) {
                index.errors.add(file.getName() + ": " + message(error));
            }
        }
        return index;
    }

    private static void collectLuaFiles(File root, File dir, List<File> out, int[] count,
                                        long[] totalBytes, List<String> errors) {
        File[] children = dir.listFiles();
        if (children == null) {
            errors.add("无法读取目录: " + dir.getAbsolutePath());
            return;
        }
        List<File> sorted = new ArrayList<>();
        for (File child : children) {
            sorted.add(child);
        }
        Collections.sort(sorted, new Comparator<File>() {
            @Override
            public int compare(File left, File right) {
                return left.getName().compareToIgnoreCase(right.getName());
            }
        });
        for (File child : sorted) {
            if (count[0] >= LUA_MAX_FILES) {
                errors.add("Lua 文件数量超过 " + LUA_MAX_FILES + "，后续文件未索引");
                return;
            }
            try {
                if (!isInside(root, child) && child.isDirectory()) {
                    errors.add("跳过符号链接目录: " + child.getName());
                    continue;
                }
            } catch (Throwable ignored) {
            }
            if (child.isDirectory()) {
                collectLuaFiles(root, child, out, count, totalBytes, errors);
            } else if (child.isFile()
                    && child.getName().toLowerCase(Locale.ROOT).endsWith(".lua")) {
                if (totalBytes[0] + child.length() > LUA_MAX_TOTAL_BYTES) {
                    errors.add("Lua 源码总大小超过 " + LUA_MAX_TOTAL_BYTES + " 字节，"
                            + "后续文件未索引");
                    return;
                }
                totalBytes[0] += child.length();
                count[0]++;
                out.add(child);
            }
        }
    }

    private static byte[] readBytes(File file) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[16384];
        try (FileInputStream input = new FileInputStream(file)) {
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
        }
        return output.toByteArray();
    }

    private static String truncateLine(String line) {
        if (line == null) {
            return "";
        }
        if (line.length() <= LUA_MAX_LINE_CHARS) {
            return line;
        }
        return line.substring(0, LUA_MAX_LINE_CHARS) + "…";
    }

    private static String makeSnippet(String[] lines, int matchIndex, int contextLines) {
        int start = Math.max(0, matchIndex - contextLines);
        int end = Math.min(lines.length - 1, matchIndex + contextLines);
        StringBuilder builder = new StringBuilder();
        for (int i = start; i <= end; i++) {
            if (builder.length() > 0) {
                builder.append('\n');
            }
            builder.append(i + 1).append(": ").append(truncateLine(lines[i]));
        }
        return builder.toString();
    }

    // ---------------------------------------------------------------------
    // Theme schema
    // ---------------------------------------------------------------------

    private static JSONObject getThemeSchema() throws JSONException {
        JSONObject current = themeSchema;
        if (current != null) {
            return current;
        }
        synchronized (THEME_LOCK) {
            current = themeSchema;
            if (current != null) {
                return current;
            }
            JSONArray fields = new JSONArray();
            fields.put(themeField("nightMode", "boolean", "",
                    "true | false",
                    "是否启用夜间主题；true 时框架使用 NightAppTheme，false 使用浅色 AppTheme。",
                    false));
            fields.put(themeField("statusBarDark", "boolean", "",
                    "true | false",
                    "状态栏图标/文字是否为深色；true 会设置浅色状态栏（SYSTEM_UI_FLAG_LIGHT_STATUS_BAR），"
                            + "适合浅色背景。",
                    true));
            fields.put(themeField("colors", "object", "",
                    "JSON 对象（见 colors.* 字段）",
                    "基础颜色配置。", null));
            fields.put(themeField("colors.colorPrimary", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "主色：状态栏、侧边栏标题栏等。", "#ffffff"));
            fields.put(themeField("colors.colorAccent", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "强调色：控件高亮、ViewPager 指示器等。", "#FF1B92F3"));
            fields.put(themeField("colors.textColorPrimary", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "主要文字颜色：工具栏标题、侧边栏主标题等。", "#444444"));
            fields.put(themeField("colors.textColorSecondary", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "次要文字颜色：工具栏副标题、侧边栏副标题等。", "#757575"));
            fields.put(themeField("colors.windowBackground", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "页面/窗口背景颜色。", "#ffffff"));
            fields.put(themeField("drawerStyle", "object", "",
                    "JSON 对象（见 drawerStyle.* 字段）",
                    "侧边栏样式配置。", null));
            fields.put(themeField("drawerStyle.itemTextColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "侧边栏列表项文字颜色。", "#444444"));
            fields.put(themeField("drawerStyle.itemIconTint", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "侧边栏列表项图标着色。", "#757575"));
            fields.put(themeField("drawerStyle.dividerColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "侧边栏列表分隔线颜色。", "#bdbdbd"));
            fields.put(themeField("drawerStyle.avatarSize", "integer", "dp",
                    "非负整数（dp）；建议 32-128",
                    "侧边栏顶部头像的边长。", 64));
            fields.put(themeField("drawerStyle.avatarCornerSize", "integer", "%",
                    "0-100 的整数（头像边长的百分比）；0 为方形，50 为圆形",
                    "头像圆角大小，框架按头像边长的百分比计算。", 50));
            fields.put(themeField("drawerStyle.headerMainTextSize", "integer", "sp",
                    "非负整数（sp）",
                    "侧边栏顶部主标题字号。", 18));
            fields.put(themeField("drawerStyle.headerMainTextBold", "boolean", "",
                    "true | false",
                    "侧边栏顶部主标题是否加粗。", false));
            fields.put(themeField("drawerStyle.headerSecondaryTextSize", "integer", "sp",
                    "非负整数（sp）",
                    "侧边栏顶部副标题字号。", 14));
            fields.put(themeField("drawerStyle.width", "integer", "%",
                    "0-100 的整数（屏幕宽度百分比）",
                    "侧边栏宽度占屏幕宽度的百分比。", 80));
            fields.put(themeField("indicatorStyle", "object", "",
                    "JSON 对象（见 indicatorStyle.* 字段）",
                    "ViewPager 指示器样式配置。", null));
            fields.put(themeField("indicatorStyle.lineColors", "array<string>", "",
                    "颜色字符串数组；元素由 Color.parseColor 解析，通常至少 1 个",
                    "页面指示器线条颜色数组，按顺序取色。",
                    new JSONArray().put("#EFDC05").put("#2b90d9")
                            .put("#fe4365").put("#ff7473")));
            fields.put(themeField("indicatorStyle.titleNormalColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "指示器未选中标题颜色。", "#444444"));
            fields.put(themeField("indicatorStyle.titleSelectedColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "指示器选中标题颜色。", "#FF1B92F3"));
            fields.put(themeField("indicatorStyle.textSize", "integer", "sp",
                    "非负整数（sp）",
                    "指示器标题字号。", 15));
            fields.put(themeField("indicatorStyle.background", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "指示器背景颜色。", "#ffffff"));
            fields.put(themeField("toolbarStyle", "object", "",
                    "JSON 对象（见 toolbarStyle.* 字段）",
                    "工具栏样式配置。", null));
            fields.put(themeField("toolbarStyle.searchBarTextColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "工具栏搜索框文字颜色。", "#757575"));
            fields.put(themeField("toolbarStyle.searchBarBackgroundColor", "string", "",
                    "颜色字符串；Color.parseColor 可解析，常用 #RRGGBB 或 #AARRGGBB",
                    "工具栏搜索框背景颜色。", "#f5f5f5"));
            fields.put(themeField("toolbarStyle.toolbarTitleSize", "integer", "sp",
                    "非负整数（sp）",
                    "工具栏主标题字号。", 20));
            fields.put(themeField("toolbarStyle.toolbarSubtitleSize", "integer", "sp",
                    "非负整数（sp）",
                    "工具栏副标题字号。", 12));
            fields.put(themeField("toolbarStyle.toolbarTitleBold", "boolean", "",
                    "true | false",
                    "工具栏主标题是否加粗。", false));
            JSONArray notes = new JSONArray();
            notes.put("字段来自 net.fusionapp.core.config.ThemeConfig；"
                    + "颜色字段传字符串，框架使用 Color.parseColor 解析。");
            notes.put("Color.parseColor 常用合法格式是 #RRGGBB 或 #AARRGGBB；"
                    + "无效颜色会导致解析或渲染异常。");
            notes.put("dp/sp 字段由框架换算成像素；width 和 avatarCornerSize 是 0-100 的百分比。");
            notes.put("未知字段会被 Gson 忽略；默认主题完整提供全部字段，"
                    + "缺失颜色字符串可能导致解析失败。");
            notes.put("statusBarDark 的实际含义是浅色状态栏（深色系统图标），"
                    + "true 时设置 SYSTEM_UI_FLAG_LIGHT_STATUS_BAR。");
            JSONArray examples = new JSONArray();
            examples.put("assets/fusionproject/theme/Default_Light.json");
            examples.put("templates/drawer/theme/Night.json");
            current = new JSONObject();
            current.put("fields", fields);
            current.put("notes", notes);
            current.put("examples", examples);
            themeSchema = current;
            return current;
        }
    }

    private static JSONObject themeField(String path, String type, String unit,
                                         String legalValues, String description, Object example)
            throws JSONException {
        JSONObject field = new JSONObject();
        field.put("path", path);
        field.put("type", type);
        if (!unit.isEmpty()) {
            field.put("unit", unit);
        }
        field.put("legalValues", legalValues);
        field.put("description", description);
        if (example != null) {
            field.put("example", example);
        }
        return field;
    }

    // ---------------------------------------------------------------------
    // Small helpers
    // ---------------------------------------------------------------------

    private static JSONObject failure(String reason) {
        JSONObject result = new JSONObject();
        try {
            result.put("found", false);
            result.put("reason", reason == null ? "查询失败" : reason);
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static JSONObject failureWithRequested(String reason, String requested) {
        JSONObject result = failure(reason);
        try {
            result.put("requested", requested);
        } catch (Throwable ignored) {
        }
        return result;
    }

    private static String optString(JSONObject args, String key) {
        if (args == null) {
            return "";
        }
        Object value = args.opt(key);
        if (value == null || value == JSONObject.NULL) {
            return "";
        }
        return String.valueOf(value).trim();
    }

    private static int optLimit(JSONObject args, int defaultValue, int max) {
        int value = defaultValue;
        if (args != null) {
            Object raw = args.opt("limit");
            if (raw instanceof Number) {
                value = ((Number) raw).intValue();
            } else if (raw instanceof String) {
                try {
                    value = Integer.parseInt(((String) raw).trim());
                } catch (Throwable ignored) {
                }
            }
        }
        return clamp(value, 1, max);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static String message(Throwable error) {
        if (error == null) {
            return "";
        }
        String text = error.getMessage();
        if (text == null || text.isEmpty()) {
            text = error.getClass().getSimpleName();
        }
        return text;
    }

    private static JSONArray stringsToJson(Iterable<String> values) {
        JSONArray array = new JSONArray();
        if (values != null) {
            for (String value : values) {
                array.put(value);
            }
        }
        return array;
    }

    private static JSONArray stringsToJson(String[] values) {
        JSONArray array = new JSONArray();
        if (values != null) {
            for (String value : values) {
                array.put(value);
            }
        }
        return array;
    }

    private static String join(Iterable<String> values, String separator) {
        StringBuilder builder = new StringBuilder();
        if (values != null) {
            for (String value : values) {
                if (builder.length() > 0) {
                    builder.append(separator);
                }
                builder.append(value);
            }
        }
        return builder.toString();
    }
}
