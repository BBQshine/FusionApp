package net.fusionapp.editor.ui.activity;

import android.content.Context;
import android.content.SharedPreferences;

import net.fusionapp.ui.view.luaeditor.QuickFunctionActions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Persistent groups/items/actions for the code editor's bottom quick bar.
 *
 * <p>v2 config: {version, activeGroupId, groups:[{id,name,builtIn,items:[
 * {title,shortAction,longAction}]}]}. The unmodified v1 string-array is migrated
 * into the resident "默认" group. Group array order is tab order; newly created
 * groups are inserted at index 0 and become active.</p>
 */
public final class QuickFunctionBarStore {

    public static final int MAX_ITEMS = 200;
    public static final int MAX_LENGTH = 64;
    public static final int MAX_GROUPS = 20;
    public static final int MAX_GROUP_NAME_LENGTH = 24;
    public static final String DEFAULT_GROUP_ID = "default";
    public static final String DEFAULT_GROUP_NAME = "默认";
    private static final String PREFS = "quick_function_bar";
    private static final String KEY_ITEMS = "items_v1";
    private static final String KEY_CONFIG = "config_v2";
    private static final AtomicInteger GENERATION = new AtomicInteger();

    private QuickFunctionBarStore() {
    }

    public static final class Item {
        public String title;
        public String shortAction;
        public String longAction;

        public Item(String title, String shortAction, String longAction) {
            this.title = title == null ? "" : title;
            this.shortAction = QuickFunctionActions.normalizeShort(shortAction);
            this.longAction = QuickFunctionActions.normalizeLong(longAction);
        }
    }

    public static final class Group {
        public String id;
        public String name;
        public boolean builtIn;
        public ArrayList<Item> items = new ArrayList<>();

        public Group(String id, String name, boolean builtIn) {
            this.id = id;
            this.name = name;
            this.builtIn = builtIn;
        }
    }

    public static final class Config {
        public final ArrayList<Group> groups = new ArrayList<>();
        public String activeGroupId = DEFAULT_GROUP_ID;
    }

    public static ArrayList<String> defaults() {
        return new ArrayList<>(Arrays.asList(net.fusionapp.e.b.b.d.b()));
    }

    public static Group defaultGroup() {
        Group group = new Group(DEFAULT_GROUP_ID, DEFAULT_GROUP_NAME, true);
        for (String symbol : defaults()) {
            group.items.add(new Item(symbol, QuickFunctionActions.INSERT_TEXT,
                    QuickFunctionActions.NONE));
        }
        return group;
    }

    /** Deep-copies items so a new/reset group never shares mutable Item objects. */
    public static ArrayList<Item> copyItems(List<Item> items) {
        ArrayList<Item> copy = new ArrayList<>();
        if (items != null) {
            for (Item item : items) {
                if (item != null) {
                    copy.add(new Item(item.title, item.shortAction, item.longAction));
                }
            }
        }
        return copy;
    }

    public static Config defaultConfig() {
        Config config = new Config();
        config.groups.add(defaultGroup());
        config.activeGroupId = DEFAULT_GROUP_ID;
        return config;
    }

    public static String newGroupId() {
        return "g" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    public static Group findGroup(Config config, String id) {
        if (config == null || id == null) {
            return null;
        }
        for (Group group : config.groups) {
            if (id.equals(group.id)) {
                return group;
            }
        }
        return null;
    }

    public static Group activeGroup(Config config) {
        if (config == null) {
            return null;
        }
        Group group = findGroup(config, config.activeGroupId);
        if (group != null) {
            return group;
        }
        Group fallback = findGroup(config, DEFAULT_GROUP_ID);
        if (fallback == null && !config.groups.isEmpty()) {
            fallback = config.groups.get(0);
        }
        if (fallback != null) {
            config.activeGroupId = fallback.id;
        }
        return fallback;
    }

    /** Makes sure the resident default group and a valid active id always exist. */
    public static void normalize(Config config) {
        if (config == null) {
            return;
        }
        Group resident = null;
        for (int i = config.groups.size() - 1; i >= 0; i--) {
            Group group = config.groups.get(i);
            if (group == null || group.id == null || group.id.trim().isEmpty()
                    || group.name == null || group.name.trim().isEmpty()) {
                config.groups.remove(i);
                continue;
            }
            if (DEFAULT_GROUP_ID.equals(group.id)) {
                if (resident == null) {
                    resident = group;
                } else {
                    config.groups.remove(i);
                }
            }
        }
        if (resident == null) {
            resident = defaultGroup();
            config.groups.add(resident);
        } else {
            resident.name = DEFAULT_GROUP_NAME;
            resident.builtIn = true;
        }
        for (Group group : config.groups) {
            if (group.name.length() > MAX_GROUP_NAME_LENGTH) {
                group.name = group.name.substring(0, MAX_GROUP_NAME_LENGTH);
            }
            if (group.items == null) {
                group.items = new ArrayList<>();
            }
            while (group.items.size() > MAX_ITEMS) {
                group.items.remove(group.items.size() - 1);
            }
            for (Item item : group.items) {
                if (item.title == null) {
                    item.title = "";
                }
                item.shortAction = QuickFunctionActions.normalizeShort(item.shortAction);
                item.longAction = QuickFunctionActions.normalizeLong(item.longAction);
            }
        }
        if (findGroup(config, config.activeGroupId) == null) {
            config.activeGroupId = DEFAULT_GROUP_ID;
        }
    }

    public static synchronized Config loadConfig(Context context) {
        SharedPreferences prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String saved = prefs.getString(KEY_CONFIG, null);
        if (saved != null) {
            try {
                return parseConfig(saved);
            } catch (Throwable ignored) {
            }
        }
        String legacy = prefs.getString(KEY_ITEMS, null);
        Config config = defaultConfig();
        if (legacy != null) {
            try {
                JSONArray array = new JSONArray(legacy);
                Group group = config.groups.get(0);
                group.items.clear();
                for (int i = 0; i < array.length() && group.items.size() < MAX_ITEMS; i++) {
                    Object value = array.opt(i);
                    if (value instanceof String && !((String) value).isEmpty()) {
                        group.items.add(new Item((String) value,
                                QuickFunctionActions.INSERT_TEXT, QuickFunctionActions.NONE));
                    }
                }
            } catch (Throwable ignored) {
                return defaultConfig();
            }
        }
        return config;
    }

    /** Parses editor saves and imported JSON files; malformed JSON throws JSONException. */
    public static Config parseConfig(String json) throws JSONException {
        if (json == null) {
            throw new JSONException("配置文件为空");
        }
        String value = json.trim();
        if (value.startsWith("\uFEFF")) {
            value = value.substring(1);
        }
        JSONObject root = new JSONObject(value);
        if (!root.has("groups") || !(root.opt("groups") instanceof JSONArray)) {
            throw new JSONException("缺少 groups 分组数组");
        }
        JSONArray groupArray = root.getJSONArray("groups");
        Config config = new Config();
        Group defaultFromFile = null;
        java.util.HashSet<String> ids = new java.util.HashSet<>();
        for (int i = 0; i < groupArray.length() && config.groups.size() < MAX_GROUPS; i++) {
            JSONObject groupObject = groupArray.optJSONObject(i);
            if (groupObject == null) {
                continue;
            }
            String name = groupObject.optString("name", "").trim();
            if (name.isEmpty()) {
                continue;
            }
            if (name.length() > MAX_GROUP_NAME_LENGTH) {
                name = name.substring(0, MAX_GROUP_NAME_LENGTH);
            }
            String id = groupObject.optString("id", "").trim();
            boolean builtIn = DEFAULT_GROUP_ID.equals(id);
            if (builtIn) {
                if (defaultFromFile != null) {
                    continue;
                }
                ids.add(id);
            } else if (id.isEmpty() || !ids.add(id)) {
                id = newGroupId();
                while (!ids.add(id)) {
                    id = newGroupId();
                }
            }
            Group group = new Group(id, builtIn ? DEFAULT_GROUP_NAME : name, builtIn);
            JSONArray itemArray = groupObject.optJSONArray("items");
            if (itemArray != null) {
                for (int j = 0; j < itemArray.length() && group.items.size() < MAX_ITEMS; j++) {
                    Object itemValue = itemArray.opt(j);
                    if (itemValue instanceof String) {
                        String title = (String) itemValue;
                        if (!title.isEmpty()) {
                            group.items.add(new Item(title, QuickFunctionActions.INSERT_TEXT,
                                    QuickFunctionActions.NONE));
                        }
                    } else if (itemValue instanceof JSONObject) {
                        JSONObject itemObject = (JSONObject) itemValue;
                        String title = itemObject.optString("title", "");
                        if (title.trim().isEmpty() || title.length() > MAX_LENGTH) {
                            continue;
                        }
                        group.items.add(new Item(title,
                                QuickFunctionActions.normalizeShort(
                                        itemObject.optString("shortAction",
                                                QuickFunctionActions.INSERT_TEXT)),
                                QuickFunctionActions.normalizeLong(
                                        itemObject.optString("longAction",
                                                QuickFunctionActions.NONE))));
                    }
                }
            }
            config.groups.add(group);
            if (builtIn) {
                defaultFromFile = group;
            }
        }
        if (config.groups.isEmpty()) {
            throw new JSONException("没有可用的快捷功能分组");
        }
        if (defaultFromFile == null) {
            if (config.groups.size() >= MAX_GROUPS) {
                config.groups.remove(config.groups.size() - 1);
            }
            config.groups.add(defaultGroup());
        }
        config.activeGroupId = root.optString("activeGroupId", DEFAULT_GROUP_ID);
        normalize(config);
        return config;
    }

    public static String serializeConfig(Config config, boolean pretty) {
        normalize(config);
        JSONObject root = new JSONObject();
        try {
            root.put("version", 2);
            root.put("activeGroupId", config.activeGroupId);
            JSONArray groupArray = new JSONArray();
            for (Group group : config.groups) {
                JSONObject groupObject = new JSONObject();
                groupObject.put("id", group.id);
                groupObject.put("name", group.name);
                groupObject.put("builtIn", group.builtIn);
                JSONArray itemArray = new JSONArray();
                for (Item item : group.items) {
                    JSONObject itemObject = new JSONObject();
                    itemObject.put("title", item.title);
                    itemObject.put("shortAction", QuickFunctionActions.normalizeShort(
                            item.shortAction));
                    itemObject.put("longAction", QuickFunctionActions.normalizeLong(
                            item.longAction));
                    itemArray.put(itemObject);
                }
                groupObject.put("items", itemArray);
                groupArray.put(groupObject);
            }
            root.put("groups", groupArray);
            return pretty ? root.toString(2) : root.toString();
        } catch (JSONException ignored) {
            return "{}";
        }
    }

    /**
     * Exports only one group. Import also applies the returned group to the
     * currently selected group, leaving all other groups untouched.
     */
    public static String serializeGroup(Group group, boolean pretty) {
        JSONObject root = new JSONObject();
        try {
            root.put("format", "fusionapp-quickbar-group");
            root.put("version", 2);
            root.put("name", group.name);
            JSONArray items = new JSONArray();
            for (Item item : group.items) {
                JSONObject obj = new JSONObject();
                obj.put("title", item.title);
                obj.put("shortAction", QuickFunctionActions.normalizeShort(item.shortAction));
                obj.put("longAction", QuickFunctionActions.normalizeLong(item.longAction));
                items.put(obj);
            }
            root.put("items", items);
            return pretty ? root.toString(2) : root.toString();
        } catch (JSONException ignored) {
            return "{}";
        }
    }

    /**
     * Parses the single-group export above. Old whole-config exports are still
     * accepted by taking their active group, so previous export files remain importable.
     */
    public static Group parseGroup(String json) throws JSONException {
        if (json == null) {
            throw new JSONException("配置文件为空");
        }
        String value = json.trim();
        if (value.startsWith("\uFEFF")) {
            value = value.substring(1);
        }
        JSONObject root = new JSONObject(value);
        if (root.has("groups") && root.opt("groups") instanceof JSONArray) {
            Config legacy = parseConfig(value);
            Group active = activeGroup(legacy);
            if (active == null) {
                throw new JSONException("没有可导入的快捷项");
            }
            Group result = new Group(null, active.name, false);
            result.items = copyItems(active.items);
            return result;
        }
        if (!root.has("items") || !(root.opt("items") instanceof JSONArray)) {
            throw new JSONException("缺少 items 快捷项数组（请选择导出的当前分组配置）");
        }
        Group group = new Group(null, root.optString("name", "").trim(), false);
        JSONArray array = root.getJSONArray("items");
        for (int i = 0; i < array.length() && group.items.size() < MAX_ITEMS; i++) {
            Object valueItem = array.opt(i);
            if (valueItem instanceof String) {
                String title = (String) valueItem;
                if (!title.isEmpty()) {
                    group.items.add(new Item(title, QuickFunctionActions.INSERT_TEXT,
                            QuickFunctionActions.NONE));
                }
            } else if (valueItem instanceof JSONObject) {
                JSONObject obj = (JSONObject) valueItem;
                String title = obj.optString("title", "");
                if (title.trim().isEmpty() || title.length() > MAX_LENGTH) {
                    continue;
                }
                group.items.add(new Item(title,
                        QuickFunctionActions.normalizeShort(
                                obj.optString("shortAction", QuickFunctionActions.INSERT_TEXT)),
                        QuickFunctionActions.normalizeLong(
                                obj.optString("longAction", QuickFunctionActions.NONE))));
            }
        }
        return group;
    }

    /** Saves a snapshot and tells live editor fragments to reload. */
    public static synchronized boolean saveConfig(Context context, Config config) {
        if (context == null || config == null) {
            return false;
        }
        SharedPreferences.Editor editor = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        boolean ok = editor.putString(KEY_CONFIG, serializeConfig(config, false))
                .remove(KEY_ITEMS).commit();
        if (ok) {
            GENERATION.incrementAndGet();
        }
        return ok;
    }

    /** Removes all customization so only the original default group returns. */
    public static synchronized boolean reset(Context context) {
        boolean ok = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .remove(KEY_CONFIG).remove(KEY_ITEMS).commit();
        if (ok) {
            GENERATION.incrementAndGet();
        }
        return ok;
    }

    public static int generation() {
        return GENERATION.get();
    }
}
