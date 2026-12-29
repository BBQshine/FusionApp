package net.fusionapp.ui.view.luaeditor;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

import net.fusionapp.editor.ui.activity.EditQuickFunctionBarActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.Cursor;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.SelectionMovement;

/**
 * Catalog and executor for the short-press / long-press functions of a quick-bar item.
 * Actions operate on the project code editor (sora CodeEditor) on the UI thread.
 */
public final class QuickFunctionActions {

    public static final String NONE = "none";
    public static final String INSERT_TEXT = "insert_text";
    public static final String PLUGIN = "plugin";
    public static final String SEARCH_REPLACE = "search_replace";
    public static final String COPY = "copy";
    public static final String CUT = "cut";
    public static final String PASTE = "paste";
    public static final String COPY_LINE = "copy_line";
    public static final String CUT_LINE = "cut_line";
    public static final String DELETE_LINE = "delete_line";
    public static final String CLEAR_LINE = "clear_line";
    public static final String REPLACE_LINE = "replace_line";
    public static final String REPEAT_LINE = "repeat_line";
    public static final String TO_UPPER = "to_upper";
    public static final String TO_LOWER = "to_lower";
    public static final String INDENT_PLUS = "indent_plus";
    public static final String INDENT_MINUS = "indent_minus";
    public static final String TOGGLE_COMMENT = "toggle_comment";
    public static final String FORMAT_CODE = "format_code";
    public static final String COMPRESS_CODE = "compress_code";
    public static final String SEARCH = "search";
    public static final String UNDO = "undo";
    public static final String REDO = "redo";
    public static final String PREV_LOCATION = "prev_location";
    public static final String NEXT_LOCATION = "next_location";
    public static final String SETTINGS = "settings";
    public static final String LINE_START = "line_start";
    public static final String LINE_END = "line_end";
    public static final String FILE_START = "file_start";
    public static final String FILE_END = "file_end";
    public static final String CURSOR_LEFT = "cursor_left";
    public static final String CURSOR_RIGHT = "cursor_right";
    public static final String CURSOR_UP = "cursor_up";
    public static final String CURSOR_DOWN = "cursor_down";
    public static final String MATCHING_BRACKET = "matching_bracket";
    public static final String SELECT_BRACKET = "select_bracket";
    public static final String EDIT_QUICKBAR = "edit_quickbar";

    public static final class ActionDef {
        public final String id;
        public final String label;

        ActionDef(String id, String label) {
            this.id = id;
            this.label = label;
        }
    }

    private static final List<ActionDef> ACTIONS;
    private static final Map<String, ActionDef> BY_ID = new HashMap<>();
    private static final Map<LuaEditor, ArrayList<Integer>> HISTORY = new java.util.WeakHashMap<>();
    private static final Map<LuaEditor, Integer> HISTORY_INDEX = new java.util.WeakHashMap<>();

    static {
        List<ActionDef> list = new ArrayList<>();
        add(list, INSERT_TEXT, "插入文本");
        add(list, PLUGIN, "插件功能");
        add(list, SEARCH_REPLACE, "查找替换");
        add(list, COPY, "复制");
        add(list, CUT, "剪切");
        add(list, PASTE, "粘贴");
        add(list, COPY_LINE, "复制行");
        add(list, CUT_LINE, "剪切行");
        add(list, DELETE_LINE, "删除行");
        add(list, CLEAR_LINE, "清空行");
        add(list, REPLACE_LINE, "替换行");
        add(list, REPEAT_LINE, "重复行");
        add(list, TO_UPPER, "转为大写");
        add(list, TO_LOWER, "转为小写");
        add(list, INDENT_PLUS, "增加缩进");
        add(list, INDENT_MINUS, "减小缩进");
        add(list, TOGGLE_COMMENT, "切换注释");
        add(list, FORMAT_CODE, "格式化代码");
        add(list, COMPRESS_CODE, "压缩代码");
        add(list, SEARCH, "搜索");
        add(list, UNDO, "撤销");
        add(list, REDO, "重做");
        add(list, PREV_LOCATION, "上个位置");
        add(list, NEXT_LOCATION, "下个位置");
        add(list, SETTINGS, "设置");
        add(list, LINE_START, "到行首");
        add(list, LINE_END, "到行尾");
        add(list, FILE_START, "到文件开头");
        add(list, FILE_END, "到文件结尾");
        add(list, CURSOR_LEFT, "光标左移");
        add(list, CURSOR_RIGHT, "光标右移");
        add(list, CURSOR_UP, "光标上移");
        add(list, CURSOR_DOWN, "光标下移");
        add(list, MATCHING_BRACKET, "跳转至另一括号");
        add(list, SELECT_BRACKET, "选中括号间内容");
        add(list, EDIT_QUICKBAR, "编辑快捷功能栏");
        ACTIONS = Collections.unmodifiableList(list);
    }

    private static void add(List<ActionDef> list, String id, String label) {
        ActionDef def = new ActionDef(id, label);
        list.add(def);
        BY_ID.put(id, def);
    }

    private QuickFunctionActions() {
    }

    public static List<ActionDef> shortActions() {
        return ACTIONS;
    }

    public static List<ActionDef> longActions() {
        List<ActionDef> result = new ArrayList<>();
        result.add(new ActionDef(NONE, "无操作"));
        result.addAll(ACTIONS);
        return result;
    }

    public static String label(String id) {
        if (NONE.equals(id) || id == null) {
            return "无操作";
        }
        ActionDef def = BY_ID.get(id);
        return def == null ? "插入文本" : def.label;
    }

    public static boolean isKnown(String id) {
        return NONE.equals(id) || BY_ID.containsKey(id);
    }

    public static String normalizeShort(String id) {
        return BY_ID.containsKey(id) ? id : INSERT_TEXT;
    }

    public static String normalizeLong(String id) {
        return isKnown(id) ? id : NONE;
    }

    public static void perform(LuaEditor host, String actionId, String title) {
        if (host == null || actionId == null || NONE.equals(actionId)) {
            return;
        }
        contextPerform(host, actionId, title == null ? "" : title);
    }

    private static void contextPerform(LuaEditor host, String actionId, String title) {
        final CodeEditor editor = host.getQuickActionEditor();
        if (editor == null) {
            return;
        }
        Context context = host.getContext();
        try {
            switch (actionId) {
                case INSERT_TEXT:
                    insertTemplate(host, title);
                    break;
                case SEARCH_REPLACE:
                case SEARCH:
                    host.e1();
                    break;
                case COPY:
                    if (editor.isTextSelected()) {
                        editor.copyText(false);
                    } else {
                        toast(host, "请先选中要复制的文本");
                    }
                    break;
                case CUT:
                    if (editor.isTextSelected()) {
                        editor.cutText();
                    }
                    break;
                case PASTE:
                    if (!editor.isEditable()) {
                        break;
                    }
                    editor.pasteText();
                    break;
                case COPY_LINE:
                    copyCurrentLine(host, editor);
                    break;
                case CUT_LINE:
                    editor.cutLine();
                    break;
                case DELETE_LINE:
                    deleteCurrentLine(editor);
                    break;
                case CLEAR_LINE:
                    clearCurrentLine(editor);
                    break;
                case REPLACE_LINE:
                    replaceCurrentLine(editor, expandSimple(title));
                    break;
                case REPEAT_LINE:
                    editor.duplicateLine();
                    break;
                case TO_UPPER:
                    changeCase(host, editor, true);
                    break;
                case TO_LOWER:
                    changeCase(host, editor, false);
                    break;
                case INDENT_PLUS:
                    host.indentSelectionOrInsertSpaces();
                    break;
                case INDENT_MINUS:
                    editor.unindentSelection();
                    break;
                case TOGGLE_COMMENT:
                    toggleLineComment(editor);
                    break;
                case FORMAT_CODE:
                    host.P();
                    break;
                case COMPRESS_CODE:
                    compressCode(host, editor);
                    break;
                case UNDO:
                    host.h1();
                    break;
                case REDO:
                    host.b1();
                    break;
                case PREV_LOCATION:
                    moveHistory(host, true);
                    break;
                case NEXT_LOCATION:
                    moveHistory(host, false);
                    break;
                case SETTINGS:
                    net.fusionapp.ui.GeneralActivity.t(context, 4);
                    break;
                case LINE_START:
                    remember(host);
                    editor.moveSelection(SelectionMovement.LINE_START);
                    break;
                case LINE_END:
                    remember(host);
                    editor.moveSelection(SelectionMovement.LINE_END);
                    break;
                case FILE_START:
                    remember(host);
                    editor.moveSelection(SelectionMovement.TEXT_START);
                    break;
                case FILE_END:
                    remember(host);
                    editor.moveSelection(SelectionMovement.TEXT_END);
                    break;
                case CURSOR_LEFT:
                    remember(host);
                    editor.moveSelection(SelectionMovement.LEFT);
                    break;
                case CURSOR_RIGHT:
                    remember(host);
                    editor.moveSelection(SelectionMovement.RIGHT);
                    break;
                case CURSOR_UP:
                    remember(host);
                    editor.moveSelection(SelectionMovement.UP);
                    break;
                case CURSOR_DOWN:
                    remember(host);
                    editor.moveSelection(SelectionMovement.DOWN);
                    break;
                case MATCHING_BRACKET:
                    jumpToMatchingBracket(host, editor);
                    break;
                case SELECT_BRACKET:
                    selectBracketContent(host, editor);
                    break;
                case EDIT_QUICKBAR:
                    context.startActivity(new Intent(context, EditQuickFunctionBarActivity.class));
                    break;
                case PLUGIN:
                    toast(host, "当前版本没有可用的快捷功能插件");
                    break;
                default:
                    break;
            }
        } catch (Throwable error) {
            toast(host, "快捷功能执行失败：" + error.getMessage());
        }
        editor.requestFocus();
    }

    private static void toast(LuaEditor host, String text) {
        try {
            Toast.makeText(host.getContext(), text, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private static String expandSimple(String value) {
        return value == null ? "" : value.replace("$$", "$");
    }

    private static void insertTemplate(LuaEditor host, String template) {
        String text = template == null ? "" : template;
        boolean marked = text.contains("$S") || text.contains("$E") || text.contains("$T");
        if (!marked) {
            host.B0(expandSimple(text));
            return;
        }
        String selected = host.getSelectedText();
        String value = text.replace("$$", "\u0001").replace("$T", selected);
        int startMarker = value.indexOf("$S");
        value = value.replace("$S", "");
        int endMarker = value.indexOf("$E");
        value = value.replace("$E", "");
        value = value.replace("\u0001", "$");
        int start = startMarker >= 0 ? startMarker : (endMarker >= 0 ? endMarker : -1);
        int end = endMarker >= 0 ? endMarker : (startMarker >= 0 ? startMarker : -1);
        if (startMarker >= 0 && endMarker >= 0 && endMarker < startMarker) {
            start = endMarker;
            end = startMarker;
        }
        host.B0(value);
        if (start >= 0 && end >= 0) {
            int insertionEnd = host.getSelectionEnd();
            int base = Math.max(0, insertionEnd - value.length());
            host.setSelectionRange(base + Math.min(start, end), base + Math.max(start, end));
        }
    }

    private static void copyCurrentLine(LuaEditor host, CodeEditor editor) {
        Cursor cursor = editor.getCursor();
        Content content = editor.getText();
        int line = Math.max(0, Math.min(cursor.getLeftLine(), content.getLineCount() - 1));
        String value = content.getLine(line).toString() + "\n";
        ClipboardManager clipboard = (ClipboardManager)
                host.getContext().getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("FusionApp quick line", value));
        }
    }

    private static void deleteCurrentLine(CodeEditor editor) {
        Content content = editor.getText();
        int line = Math.max(0, Math.min(editor.getCursor().getLeftLine(),
                content.getLineCount() - 1));
        int start = content.getCharIndex(line, 0);
        int end = line + 1 < content.getLineCount()
                ? content.getCharIndex(line + 1, 0) : content.length();
        if (line + 1 >= content.getLineCount() && start > 0) {
            start--;
        }
        content.delete(start, Math.max(start, end));
    }

    private static void clearCurrentLine(CodeEditor editor) {
        Content content = editor.getText();
        int line = Math.max(0, Math.min(editor.getCursor().getLeftLine(),
                content.getLineCount() - 1));
        int start = content.getCharIndex(line, 0);
        int end = start + content.getColumnCount(line);
        content.delete(start, end);
        editor.setSelection(line, 0);
    }

    private static void replaceCurrentLine(CodeEditor editor, String replacement) {
        Content content = editor.getText();
        int line = Math.max(0, Math.min(editor.getCursor().getLeftLine(),
                content.getLineCount() - 1));
        int start = content.getCharIndex(line, 0);
        int end = start + content.getColumnCount(line);
        content.replace(start, end, replacement);
        editor.setSelection(line, Math.min(replacement.length(), editor.getText().getColumnCount(line)));
    }

    private static void changeCase(LuaEditor host, CodeEditor editor, boolean upper) {
        Content content = editor.getText();
        int start = host.getSelectionStart();
        int end = host.getSelectionEnd();
        if (end <= start) {
            start = end = editor.getCursor().getLeft();
            while (start > 0 && isWordChar(content.charAt(start - 1))) {
                start--;
            }
            while (end < content.length() && isWordChar(content.charAt(end))) {
                end++;
            }
        }
        if (end <= start) {
            return;
        }
        String before = content.substring(start, end);
        String after = upper ? before.toUpperCase(java.util.Locale.ROOT)
                : before.toLowerCase(java.util.Locale.ROOT);
        if (!before.equals(after)) {
            content.replace(start, end, after);
            host.setSelectionRange(start, start + after.length());
        }
    }

    private static boolean isWordChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private static void toggleLineComment(CodeEditor editor) {
        Content content = editor.getText();
        Cursor cursor = editor.getCursor();
        int first = Math.max(0, Math.min(cursor.getLeftLine(), content.getLineCount() - 1));
        int last = Math.max(first, Math.min(cursor.getRightLine(), content.getLineCount() - 1));
        if (last > first && cursor.getRightColumn() == 0) {
            last--;
        }
        boolean allCommented = true;
        for (int line = first; line <= last; line++) {
            String raw = content.getLine(line).toString();
            if (!raw.trim().isEmpty() && !raw.trim().startsWith("--")) {
                allCommented = false;
                break;
            }
        }
        for (int line = last; line >= first; line--) {
            String raw = content.getLine(line).toString();
            int lineStart = content.getCharIndex(line, 0);
            if (allCommented) {
                int pos = raw.indexOf("--");
                if (pos >= 0) {
                    int length = 2;
                    if (pos + 2 < raw.length() && raw.charAt(pos + 2) == ' ') {
                        length = 3;
                    }
                    content.delete(lineStart + pos, lineStart + pos + length);
                }
            } else {
                int indent = 0;
                while (indent < raw.length() && (raw.charAt(indent) == ' '
                        || raw.charAt(indent) == '\t')) {
                    indent++;
                }
                if (!raw.trim().isEmpty()) {
                    content.insert(line, indent, "-- ");
                }
            }
        }
    }

    private static void compressCode(LuaEditor host, CodeEditor editor) {
        String source = editor.getText().toString();
        String[] lines = source.split("\n", -1);
        StringBuilder out = new StringBuilder(source.length());
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(trimmed);
        }
        String result = out.toString();
        if (!result.equals(source)) {
            editor.setText(result);
            host.setSelection(0);
        }
    }

    private static final Map<LuaEditor, Integer> LAST_RECORDED = new java.util.WeakHashMap<>();

    private static void remember(LuaEditor host) {
        int current = host.getSelectionStart();
        ArrayList<Integer> list = HISTORY.get(host);
        if (list == null) {
            list = new ArrayList<>();
            HISTORY.put(host, list);
        }
        int existingIndex = HISTORY_INDEX.containsKey(host)
                ? HISTORY_INDEX.get(host) : list.size() - 1;
        if (existingIndex >= 0 && existingIndex < list.size()
                && list.get(existingIndex) == current) {
            return;
        }
        while (list.size() > existingIndex + 1) {
            list.remove(list.size() - 1);
        }
        list.add(current);
        if (list.size() > 80) {
            list.remove(0);
        }
        HISTORY_INDEX.put(host, list.size() - 1);
    }

    private static void moveHistory(LuaEditor host, boolean previous) {
        ArrayList<Integer> list = HISTORY.get(host);
        if (list == null || list.isEmpty()) {
            toast(host, previous ? "没有上个位置" : "没有下个位置");
            return;
        }
        int index = HISTORY_INDEX.containsKey(host)
                ? HISTORY_INDEX.get(host) : list.size() - 1;
        int target = index + (previous ? -1 : 1);
        if (target < 0 || target >= list.size()) {
            toast(host, previous ? "没有上个位置" : "没有下个位置");
            return;
        }
        HISTORY_INDEX.put(host, target);
        host.setSelection(list.get(target));
    }

    private static int findClosing(Content content, int opening, char open, char close) {
        int depth = 0;
        for (int i = opening; i < content.length(); i++) {
            char c = content.charAt(i);
            if (c == open) {
                depth++;
            } else if (c == close) {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    private static int findOpeningBackward(Content content, int closing, char open, char close) {
        int depth = 0;
        for (int i = closing; i >= 0; i--) {
            char c = content.charAt(i);
            if (c == close) {
                depth++;
            } else if (c == open) {
                depth--;
                if (depth == 0) {
                    return i;
                }
            }
        }
        return -1;
    }

    /** Returns [opening, closing] for a bracket at/next to the caret. */
    private static int[] bracketPair(CodeEditor editor) {
        Content content = editor.getText();
        int cursor = editor.getCursor().getLeft();
        int index = -1;
        if (cursor > 0 && isBracket(content.charAt(cursor - 1))) {
            index = cursor - 1;
        } else if (cursor < content.length() && isBracket(content.charAt(cursor))) {
            index = cursor;
        }
        if (index >= 0) {
            char c = content.charAt(index);
            int match = matchBracket(content, index, c);
            if (match >= 0) {
                return new int[]{Math.min(index, match), Math.max(index, match)};
            }
        }
        // Otherwise search for the nearest unmatched opening bracket before the caret.
        int[] stack = new int[Math.min(content.length(), 4096)];
        int size = 0;
        for (int i = 0; i < cursor && i < content.length(); i++) {
            char c = content.charAt(i);
            if ("([{".indexOf(c) >= 0) {
                if (size < stack.length) {
                    stack[size++] = i;
                }
            } else if (")]}".indexOf(c) >= 0 && size > 0) {
                size--;
            }
        }
        while (size > 0) {
            int opening = stack[--size];
            char c = content.charAt(opening);
            int match = findClosing(content, opening, c, matchingClose(c));
            if (match >= cursor) {
                return new int[]{opening, match};
            }
        }
        return null;
    }

    private static boolean isBracket(char c) {
        return "()[]{}".indexOf(c) >= 0;
    }

    private static char matchingClose(char c) {
        if (c == '(') return ')';
        if (c == '[') return ']';
        return '}';
    }

    private static char matchingOpen(char c) {
        if (c == ')') return '(';
        if (c == ']') return '[';
        return '{';
    }

    private static int matchBracket(Content content, int index, char c) {
        if ("([{".indexOf(c) >= 0) {
            return findClosing(content, index, c, matchingClose(c));
        }
        if (")]}".indexOf(c) >= 0) {
            return findOpeningBackward(content, index, matchingOpen(c), c);
        }
        return -1;
    }

    private static void jumpToMatchingBracket(LuaEditor host, CodeEditor editor) {
        int[] pair = bracketPair(editor);
        if (pair == null) {
            toast(host, "当前位置没有可匹配的括号");
            return;
        }
        remember(host);
        int cursor = editor.getCursor().getLeft();
        int target = cursor > pair[0] ? pair[0] : pair[1];
        host.setSelection(target);
    }

    private static void selectBracketContent(LuaEditor host, CodeEditor editor) {
        int[] pair = bracketPair(editor);
        if (pair == null || pair[1] <= pair[0] + 1) {
            return;
        }
        host.setSelectionRange(pair[0] + 1, pair[1]);
    }
}
