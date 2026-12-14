package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.ActionMode;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ProgressBar;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

import io.github.rosemoe.sora.event.SelectionChangeEvent;
import io.github.rosemoe.sora.event.SubscriptionReceipt;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.EditorSearcher;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula;
import io.github.rosemoe.sora.widget.schemes.SchemeEclipse;
import net.fusionapp.ui.view.luaeditor.a.a.a.g;
import net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.f;
import net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h;

/**
 * IDE 代码编辑器的兼容壳：对外仍是 {@code net.fusionapp.ui.view.luaeditor.LuaEditor}，
 * 内部换成 Rosemoe sora-editor。旧 TextWarrior 的公开方法按原语义转接到 sora。
 */
public class LuaEditor extends FrameLayout {

    private final CodeEditor editor;
    private final LuaLanguage language = new LuaLanguage();
    private String filePath;
    private boolean dark = true;
    private ProgressBar loadingBar;
    private g selectionListener;
    private SubscriptionReceipt<SelectionChangeEvent> selectionReceipt;

    public LuaEditor(Context context, AttributeSet attrs) {
        super(context, attrs);
        editor = new CodeEditor(context);
        editor.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        editor.setTextSize(16f);
        editor.setTypefaceText(Typeface.MONOSPACE);
        editor.setWordwrap(false);
        editor.setUndoEnabled(true);
        editor.setEditorLanguage(language);
        applyScheme();
        addView(editor);
    }

    private void applyScheme() {
        EditorColorScheme scheme = dark ? new SchemeDarcula() : new SchemeEclipse();
        editor.setColorScheme(scheme);
    }

    // ------------------------------------------------------------------ 文本

    public void setText(CharSequence text) {
        editor.setText(text == null ? "" : text);
    }

    public f getText() {
        return new SoraDocument(editor.getText().toString());
    }

    // ------------------------------------------------------------------ 光标 / 选区

    public void setSelection(int index) {
        CharPosition position = offsetToPosition(index);
        editor.setSelection(position.line, position.column);
    }

    public int getSelectionStart() {
        return editor.getCursor().getLeft();
    }

    public int getSelectionEnd() {
        return editor.getCursor().getRight();
    }

    public String getSelectedText() {
        int start = getSelectionStart();
        int end = getSelectionEnd();
        if (end <= start) {
            return "";
        }
        return editor.getText().substring(start, end);
    }

    /** 直接取 [start, end) 的文本，避免为了取一小段先 toString() 整个文档。 */
    public String getTextRange(int start, int end) {
        Content content = editor.getText();
        int s = Math.max(0, Math.min(start, content.length()));
        int e = Math.max(s, Math.min(end, content.length()));
        return content.substring(s, e);
    }

    private CharPosition offsetToPosition(int offset) {
        Content content = editor.getText();
        int remaining = Math.max(0, Math.min(offset, content.length()));
        int lineCount = content.getLineCount();
        for (int line = 0; line < lineCount; line++) {
            int length = content.getLine(line).length();
            if (remaining <= length || line == lineCount - 1) {
                return new CharPosition(line, Math.min(remaining, length));
            }
            remaining -= length + 1;
        }
        return new CharPosition(0, 0);
    }

    // ------------------------------------------------------------------ 兼容旧 API

    /** 旧 TextWarrior：在光标处插入文本。 */
    public void B0(String text) {
        if (text != null && !text.isEmpty()) {
            editor.commitText(text);
        }
    }

    /** 旧 TextWarrior：true 显示软键盘，false 收起。 */
    public void J0(boolean show) {
        InputMethodManager imm = (InputMethodManager) getContext()
                .getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm == null) {
            return;
        }
        if (show) {
            editor.requestFocus();
            imm.showSoftInput(editor, InputMethodManager.SHOW_IMPLICIT);
        } else {
            imm.hideSoftInputFromWindow(editor.getWindowToken(), 0);
            editor.clearFocus();
        }
    }

    public void h1() {
        if (editor.canUndo()) {
            editor.undo();
        }
    }

    public void b1() {
        if (editor.canRedo()) {
            editor.redo();
        }
    }

    public void X0() {
        g1();
    }

    public void Y0(int line) {
        jumpToLine(line);
    }

    public void a1(int line, String insert) {
        jumpToLine(line);
        if (insert != null && !insert.isEmpty()) {
            editor.commitText(insert);
        }
    }

    /** 兼容旧 API：按字符偏移跳转。 */
    public void v0(int index) {
        setSelection(index);
    }

    /** 旧 API 的加载进度条，sora 同步加载，仅保留引用。 */
    public void W0(ProgressBar bar) {
        this.loadingBar = bar;
    }

    /** 旧 TextWarrior 的“符号面板”，sora 使用软键盘，无需处理 */
    public void f1() {
    }

    /** 旧菜单“格式化”：用原工程的 Lua 格式化器整理当前文本。 */
    public void P() {
        J0(false);
        try {
            String src = editor.getText().toString();
            // 旧实现：a.c(text, this.o)，缩进宽度 o 默认为 4；传 0 等于不做缩进，看起来就是“格式化没反应”
            CharSequence formatted = net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.a
                    .c(src, 4);
            if (formatted == null) {
                return;
            }
            String out = formatted.toString();
            if (out.equals(src)) {
                return;
            }
            int caret = editor.getCursor().getLeft();
            editor.setText(out);
            int pos = Math.max(0, Math.min(caret, out.length()));
            editor.setSelection(pos, pos);
        } catch (Throwable ignored) {
        }
    }

    /** 旧编辑器：选区变化回调（Fragment 用它刷新状态栏/按钮）。 */
    public void v(g listener) {
        this.selectionListener = listener;
        if (selectionReceipt != null) {
            selectionReceipt.unsubscribe();
        }
        selectionReceipt = editor.subscribeEvent(SelectionChangeEvent.class,
                (event, unsubscribe) -> {
                    g l = selectionListener;
                    if (l != null) {
                        l.a(event.isSelected(), event.getLeft().getIndex(), event.getRight().getIndex());
                    }
                });
    }

    private void jumpToLine(int line) {
        int count = editor.getText().getLineCount();
        int target = Math.max(0, Math.min(line, count - 1));
        editor.setSelection(target, 0);
    }

    // ------------------------------------------------------------------ 搜索 / 跳行

    public void e1() {
        startActionMode(new SearchAction(), ActionMode.TYPE_PRIMARY);
    }

    public void g1() {
        startActionMode(new GotoAction(), ActionMode.TYPE_PRIMARY);
    }

    private EditText createInput(int inputType, String hint) {
        EditText input = new EditText(getContext());
        input.setSingleLine(true);
        input.setInputType(inputType);
        input.setHint(hint);
        input.setTextSize(15f);
        input.setTextColor(0xFFE8E8E8);
        input.setHintTextColor(0xFF8A8A8A);
        input.setBackgroundColor(0x00000000);
        return input;
    }

    private final class SearchAction implements ActionMode.Callback {
        private EditText input;

        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            input = createInput(InputType.TYPE_CLASS_TEXT, "搜索");
            mode.setCustomView(input);
            input.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    String query = s.toString();
                    if (query.isEmpty()) {
                        editor.getSearcher().stopSearch();
                    } else {
                        editor.getSearcher().search(query,
                                new EditorSearcher.SearchOptions(false, false));
                    }
                }
            });
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            menu.clear();
            menu.add(0, 1, 0, "上一个");
            menu.add(0, 2, 1, "下一个");
            return true;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            if (item.getItemId() == 1) {
                editor.getSearcher().gotoPrevious();
                return true;
            }
            if (item.getItemId() == 2) {
                editor.getSearcher().gotoNext();
                return true;
            }
            return false;
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {
            editor.getSearcher().stopSearch();
        }
    }

    private final class GotoAction implements ActionMode.Callback {
        private EditText input;

        @Override
        public boolean onCreateActionMode(ActionMode mode, Menu menu) {
            input = createInput(InputType.TYPE_CLASS_NUMBER, "行号");
            mode.setCustomView(input);
            input.setOnEditorActionListener((v, actionId, event) -> {
                if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_GO) {
                    jumpToParsedLine(mode);
                    return true;
                }
                return false;
            });
            return true;
        }

        @Override
        public boolean onPrepareActionMode(ActionMode mode, Menu menu) {
            menu.clear();
            menu.add(0, 3, 0, "跳转");
            return true;
        }

        @Override
        public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
            if (item.getItemId() == 3) {
                jumpToParsedLine(mode);
                return true;
            }
            return false;
        }

        private void jumpToParsedLine(ActionMode mode) {
            try {
                int line = Integer.parseInt(input.getText().toString().trim());
                jumpToLine(line - 1);
            } catch (NumberFormatException ignored) {
            }
            mode.finish();
        }

        @Override
        public void onDestroyActionMode(ActionMode mode) {
        }
    }

    // ------------------------------------------------------------------ 外观 / 配置

    public void setWordWrap(boolean wrap) {
        editor.setWordwrap(wrap);
    }

    public void setDark(boolean dark) {
        this.dark = dark;
        applyScheme();
    }

    public void setBackgoudColor(int color) {
        editor.setBackgroundColor(color);
        EditorColorScheme scheme = editor.getColorScheme();
        if (scheme != null) {
            scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, color);
        }
    }

    public void setTextColor(int color) {
        setSchemeColor(EditorColorScheme.TEXT_NORMAL, color);
    }

    public void setKeywordColor(int color) {
        setSchemeColor(EditorColorScheme.KEYWORD, color);
    }

    public void setCommentColor(int color) {
        setSchemeColor(EditorColorScheme.COMMENT, color);
    }

    public void setStringColor(int color) {
        setSchemeColor(EditorColorScheme.LITERAL, color);
    }

    public void setBasewordColor(int color) {
        setSchemeColor(EditorColorScheme.IDENTIFIER_VAR, color);
    }

    public void setUserwordColor(int color) {
        setSchemeColor(EditorColorScheme.IDENTIFIER_NAME, color);
    }

    public void setTextHighlightColor(int color) {
        setSchemeColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, color);
    }

    public void setPanelBackgroundColor(int color) {
        // 旧编辑器的浮动面板在 sora 中不存在
    }

    public void setPanelTextColor(int color) {
        // 旧编辑器的浮动面板在 sora 中不存在
    }

    private void setSchemeColor(int id, int color) {
        EditorColorScheme scheme = editor.getColorScheme();
        if (scheme != null) {
            scheme.setColor(id, color);
        }
    }

    public void setTextSize(int size) {
        editor.setTextSize(size);
    }

    public void setTypeface(Typeface typeface) {
        if (typeface != null) {
            editor.setTypefaceText(typeface);
        }
    }

    /** 旧编辑器接收 TextWarrior 的 Language 对象；sora 已内置 Lua 支持，忽略即可。 */
    public void setLanguage(h language) {
        // no-op：高亮/补全由内置 LuaLanguage 提供
    }

    public void setFilePath(String path) {
        this.filePath = path;
    }

    public String getFilePath() {
        return filePath;
    }

    /** 保存当前内容到 filePath；null 路径视为成功（未关联文件）。 */
    public boolean c1() {
        return d1(filePath);
    }

    public boolean d1(String path) {
        if (path == null) {
            return true;
        }
        File file = new File(path);
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            return false;
        }
        try (FileOutputStream out = new FileOutputStream(file);
             OutputStreamWriter writer = new OutputStreamWriter(out, StandardCharsets.UTF_8)) {
            writer.write(editor.getText().toString());
            writer.flush();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean onKeyShortcut(int keyCode, KeyEvent event) {
        return false;
    }
}
