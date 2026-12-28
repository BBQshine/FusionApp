package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;

import org.json.JSONObject;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stores the user-editable Lua editor palette, separately for light and dark mode.
 *
 * <p>Token and editor chrome defaults follow the palette that LuaEditor applied before
 * the custom palette feature existed. The dark completion window uses a readable dark
 * surface (instead of the old light selected-item default).</p>
 */
public final class EditorColorStore {

    public static final int CUSTOM_BRACKET = 100;
    public static final int CUSTOM_NUMBER = 101;
    public static final int CUSTOM_REQUIRE = 102;
    /** 缩进参考线按层级取色：第一层用 FIRST，依次递增，超过最后一种后循环。 */
    public static final int INDENT_GUIDE_FIRST = 110;
    public static final int INDENT_GUIDE_COUNT = 8;
    public static final String INDENT_GUIDE_GROUP_TITLE = "缩进线（由外到内）";

    private static final String PREFS = "editor_color_schemes";
    private static final String KEY_INDENT_GUIDE_COLORED = "indent_guide_colored";
    // Lets a long-lived editor skip rebuilding its syntax scheme on every tab
    // resume unless the user actually changed a palette color or night mode.
    private static final AtomicInteger REVISION = new AtomicInteger();

    public static final class Item {
        public final int slot;
        public final String name;
        public final int light;
        public final int dark;

        Item(int slot, String name, int light, int dark) {
            this.slot = slot;
            this.name = name;
            this.light = light;
            this.dark = dark;
        }
    }

    public static final class Group {
        public final String title;
        public final Item[] items;

        Group(String title, Item[] items) {
            this.title = title;
            this.items = items;
        }
    }

    private static final Group[] GROUPS = new Group[] {
            new Group("基础", new Item[] {
                    new Item(4, "背景", 0xFFFFFFFF, 0xFF282828),
                    new Item(5, "普通文本", 0xFF333333, 0xFFCCCCCC),
                    new Item(2, "行号", 0xFF9AA89A, 0xFF6F7F72),
                    new Item(45, "当前行号", 0xFF333333, 0xFFCCCCCC)
            }),
            new Group("编辑区", new Item[] {
                    new Item(9, "当前行底色", 0xFFE8F2FE, 0xFF323232),
                    new Item(6, "选中底色", 0xFFB5D5FF, 0xFF3E4A5C),
                    new Item(30, "选中文字", 0xFFFFFFFF, 0xFFFFFFFF)
            }),
            new Group(INDENT_GUIDE_GROUP_TITLE, indentGuideItems()),
            new Group("语法", new Item[] {
                    new Item(21, "关键字", 0xFFB36B3E, 0xFFD69875),
                    new Item(22, "注释", 0xFF808080, 0xFF808080),
                    new Item(23, "运算符", 0xFF333333, 0xFFCCCCCC),
                    new Item(24, "字面量", 0xFF509968, 0xFF74B888),
                    new Item(25, "变量", 0xFF333333, 0xFFCCCCCC),
                    new Item(26, "标识符", 0xFF3872B9, 0xFF639CD9),
                    new Item(27, "函数名", 0xFF4678B3, 0xFF78A8D8)
            }),
            new Group("辅助", new Item[] {
                    new Item(41, "匹配括号底色", 0x1D000000, 0x1D000000),
                    new Item(29, "匹配文本底色", 0xFFD4D4D4, 0xFF32593D)
            }),
            new Group("补全窗", new Item[] {
                    new Item(19, "背景", 0xFFFFFFFF, 0xFF3B4253),
                    new Item(20, "边框", 0xFFFFFFFF, 0xFF434C5F),
                    new Item(42, "主文字", 0xFF000000, 0xFFD8DEEA),
                    new Item(43, "次文字", 0xFF000000, 0xFF616E89),
                    new Item(44, "当前项", 0xFFEEEEEE, 0xFF434C5F)
            }),
            new Group("Lua 词法", new Item[] {
                    new Item(CUSTOM_BRACKET, "括号", 0xFF444444, 0xFFBBBBBB),
                    new Item(CUSTOM_NUMBER, "数字", 0xFF509968, 0xFF74B888),
                    new Item(CUSTOM_REQUIRE, "require / import", 0xFF4678B3, 0xFF78A8D8)
            })
    };

    private EditorColorStore() {
    }

    private static Item[] indentGuideItems() {
        // Eight distinct, semi-opaque rainbow steps. They are intentionally
        // stronger than the old single 20%/33% guide so indentation is easy
        // to see, while alpha keeps them behind the code visually.
        int[] light = {
                0xCCC62828, 0xCCE65100, 0xCC9E7B00, 0xCC2E7D32,
                0xCC00695C, 0xCC1565C0, 0xCC5E35B1, 0xCCAD1457
        };
        int[] dark = {
                0xCCEF9A9A, 0xCCFFCC80, 0xCCFFF59D, 0xCCA5D6A7,
                0xCC80DEEA, 0xCC90CAF9, 0xCCCE93D8, 0xCCF48FB1
        };
        Item[] items = new Item[INDENT_GUIDE_COUNT];
        for (int i = 0; i < items.length; i++) {
            items[i] = new Item(INDENT_GUIDE_FIRST + i,
                    "第" + (i + 1) + "条缩进线", light[i], dark[i]);
        }
        return items;
    }

    public static Group[] groups() {
        return GROUPS;
    }

    /**
     * Colors used for indent guides from outermost level to innermost level.
     * LuaCodeEditor loops over this array when code nests deeper than it.
     */
    public static int[] indentGuideColors(Context context, boolean dark) {
        int[] colors = new int[INDENT_GUIDE_COUNT];
        for (int i = 0; i < colors.length; i++) {
            colors[i] = getColor(context, dark, INDENT_GUIDE_FIRST + i);
        }
        return colors;
    }

    public static int defaultColor(boolean dark, int slot) {
        for (Group group : GROUPS) {
            for (Item item : group.items) {
                if (item.slot == slot) {
                    return dark ? item.dark : item.light;
                }
            }
        }
        return 0;
    }

    public static int getColor(Context context, boolean dark, int slot) {
        return prefs(context).getInt(key(dark, slot), defaultColor(dark, slot));
    }

    public static void setColor(Context context, boolean dark, int slot, int color) {
        prefs(context).edit().putInt(key(dark, slot), color).apply();
        REVISION.incrementAndGet();
    }

    /**
     * Colored indent guides are opt-in and default off: until enabled, editors
     * keep the original single gray guide color for that light/dark palette.
     */
    public static boolean isIndentGuideColored(Context context, boolean dark) {
        return prefs(context).getBoolean(
                key(dark, KEY_INDENT_GUIDE_COLORED), false);
    }

    public static void setIndentGuideColored(Context context, boolean dark, boolean colored) {
        prefs(context).edit().putBoolean(
                key(dark, KEY_INDENT_GUIDE_COLORED), colored).apply();
        REVISION.incrementAndGet();
    }

    /** The original low-key gray guide used while colored indent guides are off. */
    public static int originalIndentGuideColor(boolean dark) {
        return dark ? 0x55FFFFFF : 0x33000000;
    }

    public static void resetMode(Context context, boolean dark) {
        SharedPreferences.Editor editor = prefs(context).edit();
        for (Group group : GROUPS) {
            for (Item item : group.items) {
                editor.remove(key(dark, item.slot));
            }
        }
        editor.remove(key(dark, KEY_INDENT_GUIDE_COLORED));
        editor.apply();
        REVISION.incrementAndGet();
    }

    public static int revision() {
        return REVISION.get();
    }

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String key(boolean dark, int slot) {
        return (dark ? "dark_" : "light_") + slot;
    }

    private static String key(boolean dark, String name) {
        return (dark ? "dark_" : "light_") + name;
    }

    /**
     * Convert an ARGB int to the shortest hex form: #RRGGBB when opaque, #AARRGGBB otherwise.
     */
    public static String toHex(int color) {
        if (Color.alpha(color) == 0xFF) {
            return String.format(Locale.US, "#%06X", color & 0xFFFFFF);
        }
        return String.format(Locale.US, "#%08X", color);
    }

    /**
     * Accept #RRGGBB / #AARRGGBB (the leading # is optional). Returns null for invalid input.
     */
    public static Integer parseColor(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim().toUpperCase(Locale.US);
        if (!value.startsWith("#")) {
            value = "#" + value;
        }
        if (value.length() != 7 && value.length() != 9) {
            return null;
        }
        try {
            return Color.parseColor(value);
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }

    public static String exportJson(Context context) {
        try {
            JSONObject root = new JSONObject();
            root.put("version", 1);
            root.put("light", modeJson(context, false));
            root.put("dark", modeJson(context, true));
            return root.toString(2);
        } catch (Throwable error) {
            throw new IllegalStateException("cannot export editor colors", error);
        }
    }

    private static JSONObject modeJson(Context context, boolean dark) throws Exception {
        JSONObject result = new JSONObject();
        result.put(KEY_INDENT_GUIDE_COLORED, isIndentGuideColored(context, dark));
        for (Group group : GROUPS) {
            for (Item item : group.items) {
                result.put(String.valueOf(item.slot),
                        toHex(getColor(context, dark, item.slot)));
            }
        }
        return result;
    }

    /**
     * Import the JSON produced by {@link #exportJson(Context)}. Unknown slots are ignored;
     * malformed known slots reject the whole import so a bad file cannot partially change
     * the current palette.
     */
    public static boolean importJson(Context context, String text) {
        if (text == null) {
            return false;
        }
        try {
            JSONObject root = new JSONObject(text);
            JSONObject light = root.optJSONObject("light");
            JSONObject dark = root.optJSONObject("dark");
            if (light == null && dark == null) {
                return false;
            }
            Map<String, Integer> pending = new LinkedHashMap<>();
            Boolean lightColored = optionalColoredFlag(light);
            Boolean darkColored = optionalColoredFlag(dark);
            for (Group group : GROUPS) {
                for (Item item : group.items) {
                    stage(pending, light, false, item.slot);
                    stage(pending, dark, true, item.slot);
                }
            }
            if (pending.isEmpty() && lightColored == null && darkColored == null) {
                return false;
            }
            SharedPreferences.Editor editor = prefs(context).edit();
            for (Map.Entry<String, Integer> entry : pending.entrySet()) {
                editor.putInt(entry.getKey(), entry.getValue());
            }
            if (lightColored != null) {
                editor.putBoolean(key(false, KEY_INDENT_GUIDE_COLORED), lightColored);
            }
            if (darkColored != null) {
                editor.putBoolean(key(true, KEY_INDENT_GUIDE_COLORED), darkColored);
            }
            editor.apply();
            return true;
        } catch (Throwable error) {
            return false;
        }
    }

    private static Boolean optionalColoredFlag(JSONObject object) throws Exception {
        if (object == null || !object.has(KEY_INDENT_GUIDE_COLORED)) {
            return null;
        }
        Object raw = object.get(KEY_INDENT_GUIDE_COLORED);
        if (!(raw instanceof Boolean)) {
            throw new IllegalArgumentException("indent_guide_colored must be a boolean");
        }
        return (Boolean) raw;
    }

    private static void stage(Map<String, Integer> pending, JSONObject object,
                              boolean dark, int slot) throws Exception {
        if (object == null || !object.has(String.valueOf(slot))) {
            return;
        }
        Object raw = object.get(String.valueOf(slot));
        if (!(raw instanceof String)) {
            throw new IllegalArgumentException("color must be a string");
        }
        Integer parsed = parseColor((String) raw);
        if (parsed == null) {
            throw new IllegalArgumentException("invalid color");
        }
        pending.put(key(dark, slot), parsed);
    }
}
