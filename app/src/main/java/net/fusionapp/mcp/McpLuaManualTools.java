package net.fusionapp.mcp;

import android.content.Context;

import net.fusionapp.ui.fragment.manual.LuaManualRepository;
import net.fusionapp.ui.fragment.manual.LuaManualRepository.ManualEntry;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** MCP tools for browsing and learning the bundled Lua teaching manual. */
public final class McpLuaManualTools {
    private static List<ManualEntry> cachedEntries;

    private McpLuaManualTools() {
    }

    private static synchronized List<ManualEntry> entries(Context context) throws Exception {
        if (cachedEntries == null) {
            File dir = new File(context.getCacheDir(), "mcp_lua_manual");
            cachedEntries = LuaManualRepository.load(context, dir);
        }
        return cachedEntries;
    }

    public static JSONObject list(Context context, JSONObject args) throws Exception {
        List<ManualEntry> all = entries(context);
        String category = optString(args, "category", "").trim();
        String query = optString(args, "query", "").trim();
        int limit = args == null ? 200 : args.optInt("limit", 200);
        limit = Math.max(1, Math.min(limit, 500));

        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, String> labels = new LinkedHashMap<>();
        for (ManualEntry entry : all) {
            labels.put(entry.category, entry.categoryLabel);
            Integer count = counts.get(entry.category);
            counts.put(entry.category, count == null ? 1 : count + 1);
        }
        List<ManualEntry> filtered = new ArrayList<>();
        for (ManualEntry entry : all) {
            if (!category.isEmpty() && !matchesCategory(entry, category)) {
                continue;
            }
            if (!query.isEmpty()
                    && !entry.searchText.contains(query.toLowerCase(Locale.ROOT))) {
                continue;
            }
            filtered.add(entry);
        }
        JSONArray entries = new JSONArray();
        for (int i = 0; i < filtered.size() && i < limit; i++) {
            ManualEntry entry = filtered.get(i);
            JSONObject item = new JSONObject();
            item.put("id", indexOf(all, entry));
            item.put("title", entry.title);
            item.put("category", entry.category);
            item.put("categoryLabel", entry.categoryLabel);
            item.put("length", entry.content.length());
            entries.put(item);
        }
        JSONArray categories = new JSONArray();
        for (Map.Entry<String, Integer> item : counts.entrySet()) {
            JSONObject cat = new JSONObject();
            cat.put("category", item.getKey());
            cat.put("label", labels.get(item.getKey()));
            cat.put("count", item.getValue());
            categories.put(cat);
        }
        JSONObject result = new JSONObject();
        result.put("manual", "FusionApp Lua 教学手册");
        result.put("totalEntries", all.size());
        result.put("total", filtered.size());
        result.put("returned", entries.length());
        result.put("truncated", filtered.size() > limit);
        result.put("categories", categories);
        result.put("entries", entries);
        result.put("usage", "先用 lua_manual_search 按关键词查，再用 lua_manual_read 读全文；"
                + "可用 lua_manual_open_in_code_editor 在代码编辑器中打开教程代码。");
        return result;
    }

    public static JSONObject search(Context context, JSONObject args) throws Exception {
        String query = optString(args, "query", "").trim();
        if (query.isEmpty()) {
            throw new IllegalArgumentException("query 不能为空");
        }
        String category = optString(args, "category", "").trim();
        int limit = args == null ? 10 : args.optInt("limit", 10);
        limit = Math.max(1, Math.min(limit, 50));
        String lower = query.toLowerCase(Locale.ROOT);
        List<ManualEntry> all = entries(context);
        List<ManualEntry> matches = new ArrayList<>();
        List<ManualEntry> titleFirst = new ArrayList<>();
        for (ManualEntry entry : all) {
            if (!category.isEmpty() && !matchesCategory(entry, category)) {
                continue;
            }
            if (entry.searchText.contains(lower)) {
                matches.add(entry);
                if (entry.title.toLowerCase(Locale.ROOT).contains(lower)
                        || entry.categoryLabel.toLowerCase(Locale.ROOT).contains(lower)) {
                    titleFirst.add(entry);
                }
            }
        }
        List<ManualEntry> ordered = new ArrayList<>();
        ordered.addAll(titleFirst);
        for (ManualEntry entry : matches) {
            if (!ordered.contains(entry)) {
                ordered.add(entry);
            }
        }
        JSONArray results = new JSONArray();
        for (int i = 0; i < ordered.size() && i < limit; i++) {
            ManualEntry entry = ordered.get(i);
            JSONObject item = new JSONObject();
            item.put("id", indexOf(all, entry));
            item.put("title", entry.title);
            item.put("category", entry.category);
            item.put("categoryLabel", entry.categoryLabel);
            item.put("length", entry.content.length());
            addSnippet(item, entry, lower);
            results.put(item);
        }
        JSONObject result = new JSONObject();
        result.put("query", query);
        result.put("category", category.isEmpty() ? JSONObject.NULL : category);
        result.put("total", matches.size());
        result.put("returned", results.length());
        result.put("truncated", ordered.size() > limit);
        result.put("results", results);
        result.put("usage", "用 lua_manual_read(id=...) 读取文章全文；代码可用 "
                + "lua_manual_open_in_code_editor(id=...) 在代码编辑器中打开并运行。");
        return result;
    }

    public static JSONObject read(Context context, JSONObject args) throws Exception {
        List<ManualEntry> all = entries(context);
        ManualEntry entry = resolveEntry(all, args);
        int start = args == null ? 0 : args.optInt("start_char", 0);
        int limit = args == null ? 30000 : args.optInt("max_chars", 30000);
        limit = Math.max(1, Math.min(limit, 200000));
        start = Math.max(0, Math.min(start, entry.content.length()));
        int end = Math.min(entry.content.length(), start + limit);
        boolean truncated = end < entry.content.length();
        JSONObject result = new JSONObject();
        result.put("id", indexOf(all, entry));
        result.put("title", entry.title);
        result.put("category", entry.category);
        result.put("categoryLabel", entry.categoryLabel);
        result.put("total_chars", entry.content.length());
        result.put("start_char", start);
        result.put("end_char", end);
        result.put("truncated", truncated);
        result.put("next_start_char", truncated ? end : JSONObject.NULL);
        result.put("content", entry.content.substring(start, end));
        return result;
    }

    public static JSONObject openInCodeEditor(Context context, JSONObject args) throws Exception {
        List<ManualEntry> all = entries(context);
        ManualEntry entry = resolveEntry(all, args);
        JSONObject openArgs = new JSONObject();
        openArgs.put("mode", "manual");
        openArgs.put("text", entry.content);
        JSONObject result = McpCodeEditorTools.open(context, openArgs);
        result.put("lessonId", indexOf(all, entry));
        result.put("lessonTitle", entry.title);
        result.put("lessonCategory", entry.category);
        return result;
    }

    private static ManualEntry resolveEntry(List<ManualEntry> all, JSONObject args) {
        if (args != null && args.has("id") && !args.isNull("id")) {
            int id = args.optInt("id", -1);
            if (id < 0 || id >= all.size()) {
                throw new IllegalArgumentException("手册文章 id 不存在: " + id
                        + "（可用 lua_manual_list 查看，共 " + all.size() + " 篇）");
            }
            return all.get(id);
        }
        String title = optString(args, "title", "").trim();
        if (!title.isEmpty()) {
            String category = optString(args, "category", "").trim();
            List<ManualEntry> matches = new ArrayList<>();
            for (ManualEntry entry : all) {
                if (title.equalsIgnoreCase(entry.title)
                        && (category.isEmpty() || matchesCategory(entry, category))) {
                    matches.add(entry);
                }
            }
            if (matches.size() == 1) {
                return matches.get(0);
            }
            if (matches.isEmpty()) {
                throw new IllegalArgumentException("找不到标题为“" + title
                        + "”的手册文章；可先用 lua_manual_search 查询");
            }
            StringBuilder ids = new StringBuilder();
            for (ManualEntry match : matches) {
                if (ids.length() > 0) ids.append(", ");
                ids.append(indexOf(all, match));
            }
            throw new IllegalArgumentException("标题匹配到多篇文章，请改用 id: " + ids);
        }
        throw new IllegalArgumentException("必须提供 id（lua_manual_list/search 返回值）或 title");
    }

    private static boolean matchesCategory(ManualEntry entry, String category) {
        return category.equalsIgnoreCase(entry.category)
                || category.equalsIgnoreCase(entry.categoryLabel);
    }

    private static int indexOf(List<ManualEntry> all, ManualEntry target) {
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i) == target) {
                return i;
            }
        }
        return -1;
    }

    private static void addSnippet(JSONObject item, ManualEntry entry, String queryLower)
            throws Exception {
        String content = entry.content;
        String lower = content.toLowerCase(Locale.ROOT);
        int index = lower.indexOf(queryLower);
        int line = 1;
        if (index >= 0) {
            for (int i = 0; i < index; i++) {
                if (content.charAt(i) == '\n') line++;
            }
            int from = Math.max(0, index - 90);
            int to = Math.min(content.length(), index + queryLower.length() + 180);
            item.put("match_line", line);
            item.put("snippet", content.substring(from, to).replace('\r', ' '));
        } else {
            int to = Math.min(content.length(), 260);
            item.put("match_line", 1);
            item.put("snippet", content.substring(0, to).replace('\r', ' '));
        }
    }

    private static String optString(JSONObject args, String key, String fallback) {
        if (args == null || !args.has(key) || args.isNull(key)) {
            return fallback;
        }
        Object value = args.opt(key);
        return value == null ? fallback : String.valueOf(value);
    }
}
