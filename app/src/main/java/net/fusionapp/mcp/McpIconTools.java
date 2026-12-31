package net.fusionapp.mcp;

import android.content.Context;

import com.icon.designer.IconEntry;
import com.icon.designer.IconRepository;
import com.icon.designer.IconfontApi;

import net.fusionapp.R;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * MCP helpers for the IDE icon warehouse.  Local icons come from the bundled
 * material-icons zip; network icons come from the same iconfont.cn client the
 * icon warehouse UI uses.
 */
public final class McpIconTools {
    private static final String NETWORK_PREFIX = "network:";
    private static final IconfontApi ICONFONT = new IconfontApi();

    private McpIconTools() {
    }

    public static JSONObject search(Context context, JSONObject args) throws Exception {
        String source = optString(args, "source", "local").trim().toLowerCase(Locale.ROOT);
        if (source.isEmpty() || "material".equals(source) || "builtin".equals(source)) {
            source = "local";
        }
        if ("online".equals(source) || "net".equals(source) || "iconfont".equals(source)) {
            source = "network";
        }
        if (!"local".equals(source) && !"network".equals(source)) {
            throw new IllegalArgumentException("source 只支持 local 或 network");
        }
        int limit = args.optInt("limit", 30);
        limit = Math.max(1, Math.min(100, limit));
        String query = optString(args, "query", "").trim();
        if ("local".equals(source)) {
            return searchLocal(context, args, query, limit);
        }
        return searchNetwork(args, query, limit);
    }

    private static JSONObject searchLocal(Context context, JSONObject args,
                                          String query, int limit) throws Exception {
        IconRepository repository = IconRepository.get(context);
        String categoryInput = optString(args, "category", "").trim();
        String category = null;
        if (!categoryInput.isEmpty()) {
            category = findCategory(context, repository, categoryInput);
            if (category == null) {
                throw new IllegalArgumentException("未知本地图标分类: " + categoryInput
                        + "；可用分类: " + repository.getCategories());
            }
        }
        List<IconEntry> matches;
        if (query.isEmpty()) {
            matches = category == null ? repository.getAll() : repository.getIcons(category);
        } else {
            List<IconEntry> all = repository.search(query);
            if (category == null) {
                matches = all;
            } else {
                matches = new ArrayList<>();
                for (IconEntry entry : all) {
                    if (category.equals(entry.category)) {
                        matches.add(entry);
                    }
                }
            }
        }
        JSONArray icons = new JSONArray();
        int returned = Math.min(limit, matches.size());
        for (int i = 0; i < returned; i++) {
            icons.put(iconItem(matches.get(i), "local", null, i));
        }
        JSONObject result = new JSONObject();
        result.put("source", "local");
        result.put("query", query);
        if (category == null) {
            result.put("category", JSONObject.NULL);
        } else {
            result.put("category", category);
        }
        result.put("icons", icons);
        result.put("total", matches.size());
        result.put("truncated", matches.size() > returned);
        result.put("available_categories", new JSONArray(repository.getCategories()));
        return result;
    }

    private static JSONObject searchNetwork(JSONObject args, String query, int limit)
            throws Exception {
        if (query.isEmpty()) {
            throw new IllegalArgumentException("网络图标搜索必须提供 query");
        }
        int page = Math.max(1, args.optInt("page", 1));
        IconfontApi.SearchResult result = ICONFONT.searchBlocking(query, page, limit);
        JSONArray icons = new JSONArray();
        for (int i = 0; i < result.icons.size(); i++) {
            icons.put(iconItem(result.icons.get(i), "network",
                    createNetworkRef(query, page, limit, i), i));
        }
        boolean hasMore = page * limit < result.total;
        JSONObject out = new JSONObject();
        out.put("source", "network");
        out.put("query", query);
        out.put("page", page);
        out.put("page_size", limit);
        out.put("icons", icons);
        out.put("total", result.total);
        out.put("has_more", hasMore);
        out.put("truncated", hasMore);
        return out;
    }

    private static JSONObject iconItem(IconEntry entry, String source, String ref, int index)
            throws Exception {
        String id = ref != null ? ref : entry.category + "/" + entry.name;
        JSONObject item = new JSONObject();
        item.put("name", entry.name);
        item.put("category", entry.category);
        item.put("id", id);
        item.put("ref", id);
        item.put("source", source);
        item.put("index", index);
        return item;
    }

    private static String findCategory(Context context, IconRepository repository,
                                       String input) {
        for (String category : repository.getCategories()) {
            if (category.equalsIgnoreCase(input)) {
                return category;
            }
        }
        // The icon warehouse shows Chinese category labels. Map them back by the
        // same order as the bundled zip (matching IconLibraryActivity).
        String[] labels = context.getResources().getStringArray(
                R.array.material_icons_library_dir_names);
        List<String> categories = repository.getCategories();
        for (int i = 0; i < labels.length && i < categories.size(); i++) {
            if (labels[i].equals(input)) {
                return categories.get(i);
            }
        }
        return null;
    }

    /** Build the stateless ref stored in icon_search network results. */
    public static String createNetworkRef(String query, int page, int pageSize, int index)
            throws Exception {
        return NETWORK_PREFIX + URLEncoder.encode(query, "UTF-8")
                + "#" + page + ":" + pageSize + ":" + index;
    }

    public static boolean isNetworkRef(String spec) {
        return spec != null && spec.startsWith(NETWORK_PREFIX);
    }

    /**
     * Resolve a network ref returned by icon_search(source=network).  The ref is
     * stateless: query/page/pageSize/index are encoded in it, so it survives a
     * process restart.
     */
    public static IconEntry resolveNetworkRef(String ref) throws Exception {
        if (!isNetworkRef(ref)) {
            return null;
        }
        String payload = ref.substring(NETWORK_PREFIX.length());
        int hash = payload.lastIndexOf('#');
        if (hash <= 0 || hash + 1 >= payload.length()) {
            throw badNetworkRef();
        }
        String encoded = payload.substring(0, hash);
        String[] parts = payload.substring(hash + 1).split(":");
        if (parts.length != 3) {
            throw badNetworkRef();
        }
        int page;
        int pageSize;
        int index;
        try {
            page = Integer.parseInt(parts[0]);
            pageSize = Integer.parseInt(parts[1]);
            index = Integer.parseInt(parts[2]);
        } catch (NumberFormatException error) {
            throw badNetworkRef();
        }
        if (page < 1 || pageSize < 1 || pageSize > 100 || index < 0) {
            throw badNetworkRef();
        }
        String query;
        try {
            query = URLDecoder.decode(encoded, "UTF-8");
        } catch (Exception error) {
            throw badNetworkRef();
        }
        if (query.trim().isEmpty()) {
            throw badNetworkRef();
        }
        IconfontApi.SearchResult result = ICONFONT.searchBlocking(query, page, pageSize);
        if (index >= result.icons.size()) {
            throw new IllegalArgumentException("网络图标引用已失效或结果已变化，请重新调用 "
                    + "icon_search(source=network) 获取新的 ref: " + ref);
        }
        return result.icons.get(index);
    }

    private static IllegalArgumentException badNetworkRef() {
        return new IllegalArgumentException("无效的网络图标 ref；请直接使用 "
                + "icon_search(source=network) 返回的 ref");
    }

    /** Deterministic, filesystem-safe project .png filename for a generated network icon. */
    public static String networkIconFileName(IconEntry entry) {
        String base = entry.name == null ? "" : entry.name.replaceAll("[^A-Za-z0-9_-]+", "_");
        while (base.contains("__")) {
            base = base.replace("__", "_");
        }
        base = base.replaceAll("^[_-]+|[_-]+$", "");
        if (base.isEmpty()) {
            base = "icon";
        }
        if (base.length() > 32) {
            base = base.substring(0, 32);
        }
        String digest = Integer.toHexString((entry.category + "|" + entry.name + "|"
                + entry.toSvgXml()).hashCode());
        return "iconfont_" + base + "_" + digest + ".png";
    }

    private static String optString(JSONObject args, String key, String fallback) {
        if (args == null || !args.has(key) || args.isNull(key)) {
            return fallback;
        }
        Object value = args.opt(key);
        return value == null ? fallback : String.valueOf(value);
    }
}
