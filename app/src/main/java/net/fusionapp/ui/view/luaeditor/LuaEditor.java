package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;

import io.github.rosemoe.sora.event.SelectionChangeEvent;
import io.github.rosemoe.sora.event.SubscriptionReceipt;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.widget.EditorSearcher;
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow;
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

    private static final String PREF_WORD_WRAP = "code_editor_word_wrap";
    // Project editor caret: white, 2dp and blinking, like a conventional editor caret.
    // On a light background use a dark color so the caret remains visible.
    private static final float PROJECT_CURSOR_WIDTH_DP = 2f;
    private static final int PROJECT_CURSOR_DARK = 0xFFFFFFFF;
    private static final int PROJECT_CURSOR_LIGHT = 0xFF1565C0;

    private final LuaCodeEditor editor;
    private final LuaLanguage language = new LuaLanguage();
    private String filePath;
    private boolean dark = true;
    private int appliedColorRevision = -1;
    private boolean wordWrap;
    private boolean antiWordBreaking;
    private int appliedFontSize;
    private float appliedLineSpacing;
    private ProgressBar loadingBar;
    private g selectionListener;
    private SubscriptionReceipt<SelectionChangeEvent> selectionReceipt;
    private boolean referenceSelectionStyle;
    private boolean pendingEditorFocus;

    public LuaEditor(Context context, AttributeSet attrs) {
        super(context, attrs);
        editor = new LuaCodeEditor(context);
        editor.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        appliedFontSize = EditorTypographyStore.getFontSize(context);
        appliedLineSpacing = EditorTypographyStore.getLineSpacing(context);
        antiWordBreaking = EditorTypographyStore.isAntiWordBreakingEnabled(context);
        editor.setTextSize(appliedFontSize);
        editor.setLineSpacingMultiplier(appliedLineSpacing);
        editor.setTypefaceText(Typeface.MONOSPACE);
        wordWrap = isWordWrapEnabled(context);
        editor.setWordwrap(wordWrap, antiWordBreaking);
        editor.setUndoEnabled(true);
        editor.setEditorLanguage(language);
        dark = detectDarkMode();
        applyScheme();
        addView(editor);
    }

    /** 当前 IDE 是否为深色模式（跟随 IDE 的深色/浅色设置，而不是系统暗色）。 */
    private boolean detectDarkMode() {
        try {
            return net.fusionapp.g.j.a.c(getContext());
        } catch (Throwable ignored) {
            int mode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
            return mode == Configuration.UI_MODE_NIGHT_YES;
        }
    }

    @Override
    protected void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        boolean nowDark = detectDarkMode();
        if (nowDark != dark) {
            dark = nowDark;
            applyScheme();
        }
    }

    /**
     * Lua 专用配色。每个可编辑色槽都从 {@link EditorColorStore} 读取当前模式和
     * 用户保存的颜色；未编辑时返回与改造前相同的默认值。
     */
    private void applyScheme() {
        EditorColorScheme scheme = dark ? new SchemeDarcula() : new SchemeEclipse();
        Context context = getContext();
        for (EditorColorStore.Group group : EditorColorStore.groups()) {
            for (EditorColorStore.Item item : group.items) {
                scheme.setColor(item.slot, EditorColorStore.getColor(context, dark, item.slot));
            }
        }
        // The line-number gutter keeps using the main editor background, as before.
        scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND,
                EditorColorStore.getColor(context, dark, EditorColorScheme.WHOLE_BACKGROUND));
        scheme.setColor(EditorColorScheme.LINE_DIVIDER, dark ? 0xFF3A3A3A : 0xFFE6E6E6);
        if (referenceSelectionStyle) {
            // Standalone code editor: match the reference inline selection palette.
            // The normal editor palette activity still controls every other slot.
            scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, 0xFF1E88E5);
            scheme.setColor(EditorColorScheme.SELECTED_TEXT_BORDER, 0xFF1E88E5);
            scheme.setColor(EditorColorScheme.TEXT_SELECTED, 0xFFFFFFFF);
            scheme.setColor(EditorColorScheme.SELECTION_HANDLE, 0xFF1E88E5);
            scheme.setColor(EditorColorScheme.SELECTION_INSERT, 0xFF1E88E5);
        } else {
            // The normal project editor uses a white caret; light mode keeps a dark
            // caret so it is still visible on the light background.
            scheme.setColor(EditorColorScheme.SELECTION_INSERT,
                    dark ? PROJECT_CURSOR_DARK : PROJECT_CURSOR_LIGHT);
        }
        editor.setColorScheme(scheme);
        float density = getResources().getDisplayMetrics().density;
        if (referenceSelectionStyle) {
            // Tools' standalone editor keeps sora's original thin blinking caret.
            editor.setCursorWidth(1.5f * density);
            editor.setCursorAnimationEnabled(true);
            editor.setCursorBlinkPeriod(io.github.rosemoe.sora.widget.CodeEditor
                    .DEFAULT_CURSOR_BLINK_PERIOD);
            editor.setVerticalExtraSpaceFactor(0.5f);
        } else {
            editor.setCursorWidth(Math.max(2f,
                    PROJECT_CURSOR_WIDTH_DP * density));
            // Keep the 500ms blink, but do not run the move/fade cursor animator:
            // that extra animation is not needed for blinking and adds focus-time
            // invalidation/layout work while a project page is being opened.
            editor.setCursorAnimationEnabled(false);
            editor.setCursorBlinkPeriod(io.github.rosemoe.sora.widget.CodeEditor
                    .DEFAULT_CURSOR_BLINK_PERIOD);
            // Keep a generous blank area below the last code line (same half-viewport
            // extra scrollable space as the standalone editor / reference look), so
            // short files still show clear bottom whitespace and the last line does
            // not sit flush against the bottom bar.
            editor.setVerticalExtraSpaceFactor(0.5f);
        }
        if (EditorColorStore.isIndentGuideColored(context, dark)) {
            editor.setIndentGuideColors(EditorColorStore.indentGuideColors(context, dark));
        } else {
            editor.setIndentGuideColor(EditorColorStore.originalIndentGuideColor(dark));
        }
        appliedColorRevision = EditorColorStore.revision();
        styleInlineSearchBar();
    }

    /** Called when returning from the palette activity, or after a theme change. */
    public void refreshColorScheme() {
        boolean nowDark = detectDarkMode();
        if (nowDark == dark && appliedColorRevision == EditorColorStore.revision()) {
            return;
        }
        dark = nowDark;
        applyScheme();
    }

    /** Re-reads font size, line-height multiplier and anti-word-break settings. */
    public void refreshTypographyFromPreferences() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        int fontSize = EditorTypographyStore.getFontSize(context);
        if (fontSize != appliedFontSize) {
            appliedFontSize = fontSize;
            editor.setTextSize(fontSize);
        }
        float spacing = EditorTypographyStore.getLineSpacing(context);
        if (Math.abs(spacing - appliedLineSpacing) > 0.001f) {
            appliedLineSpacing = spacing;
            editor.setLineSpacingMultiplier(spacing);
        }
        boolean anti = EditorTypographyStore.isAntiWordBreakingEnabled(context);
        boolean wrap = isWordWrapEnabled(context);
        if (anti != antiWordBreaking || wrap != wordWrap) {
            antiWordBreaking = anti;
            wordWrap = wrap;
            editor.setWordwrap(wordWrap, antiWordBreaking);
        }
    }

    /**
     * Standalone code editor mode: use the reference blue selection highlight/handles and
     * suppress sora's floating Copy/Paste window (the page supplies its own selection actions).
     */
    public void enableReferenceSelectionStyle() {
        referenceSelectionStyle = true;
        try {
            EditorTextActionWindow window = editor.getComponent(EditorTextActionWindow.class);
            if (window != null) {
                window.setEnabled(false);
            }
        } catch (Throwable ignored) {
        }
        applyScheme();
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

    /** Select a character range using the same 0-based offsets as getSelectionStart/End. */
    public void setSelectionRange(int start, int end) {
        int left = Math.min(start, end);
        int right = Math.max(start, end);
        CharPosition leftPosition = offsetToPosition(left);
        CharPosition rightPosition = offsetToPosition(right);
        editor.setSelectionRegion(leftPosition.line, leftPosition.column,
                rightPosition.line, rightPosition.column);
    }

    public void selectAllText() {
        editor.selectAll();
        editor.requestFocus();
    }

    /** Bottom symbol bar's indent key: indent selected lines, otherwise insert two spaces. */
    public void indentSelectionOrInsertSpaces() {
        if (editor.isTextSelected()) {
            editor.indentSelection();
        } else {
            editor.commitText("  ");
        }
        editor.requestFocus();
    }

    public void requestEditorFocus() {
        editor.requestFocus();
    }

    /**
     * Focus after the current lifecycle callback/layout pass instead of grabbing
     * focus synchronously from Fragment.onResume. This lets the restored document
     * settle first, avoiding focus/animation work racing with page creation.
     */
    public void requestEditorFocusWhenReady() {
        if (pendingEditorFocus || editor.isFocused()) {
            return;
        }
        pendingEditorFocus = true;
        editor.post(new Runnable() {
            @Override
            public void run() {
                pendingEditorFocus = false;
                if (editor.isAttachedToWindow() && editor.isShown()) {
                    editor.requestFocus();
                }
            }
        });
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

    /** Package-private bridge used by the configurable quick-bar action executor. */
    LuaCodeEditor getQuickActionEditor() {
        return editor;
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

    /**
     * 导入分析：把选中的 import 行插到文件顶部 require/import 区之后，
     * 避免像原来的 a1(-1, ...) 那样插到第 0 行并粘在注释上。
     */
    public void insertImportBlock(String block) {
        if (block == null || block.isEmpty()) {
            return;
        }
        try {
            String text = editor.getText().toString();
            String[] lines = text.split("\n", -1);
            int insertLine = 0;
            for (int i = 0; i < lines.length; i++) {
                String t = lines[i].trim();
                if (t.isEmpty() || t.startsWith("--")) {
                    continue;
                }
                if (t.startsWith("import ") || t.startsWith("import\"")
                        || t.startsWith("import'") || t.startsWith("require")) {
                    insertLine = i + 1;
                    continue;
                }
                break;
            }
            if (insertLine >= lines.length) {
                int lastLine = Math.max(0, editor.getLineCount() - 1);
                int col = editor.getText().getColumnCount(lastLine);
                editor.setSelection(lastLine, col, false);
                editor.commitText((text.isEmpty() ? "" : "\n") + block);
            } else {
                editor.setSelection(insertLine, 0, false);
                editor.commitText(block + "\n");
            }
        } catch (Throwable ignored) {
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

    /**
     * 旧菜单“格式化”：根据当前文件类型整理文本。
     * Lua 仍用原格式化器；JSON 用保序的两空格 JSON 格式；HTML 整理块级缩进。
     */
    public void P() {
        J0(false);
        try {
            String src = editor.getText().toString();
            String out;
            if (CodeFormatter.isJsonFile(filePath)) {
                try {
                    out = CodeFormatter.formatJson(src);
                } catch (org.json.JSONException error) {
                    Toast.makeText(getContext(), "JSON 格式化失败：" + error.getMessage(),
                            Toast.LENGTH_LONG).show();
                    return;
                }
            } else if (CodeFormatter.isHtmlFile(filePath)) {
                out = CodeFormatter.formatHtml(src);
            } else {
                // 2 空格缩进；该格式化器对 else/elseif/case/default 使用半档缩进（width/2 = 1 格）
                CharSequence formatted = net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.a
                        .c(src, 2);
                if (formatted == null) {
                    return;
                }
                out = formatted.toString();
            }
            if (out.equals(src)) {
                Toast.makeText(getContext(), "已格式化", Toast.LENGTH_SHORT).show();
                return;
            }
            int scrollX = editor.getOffsetX();
            int scrollY = editor.getOffsetY();
            int caretLine = editor.getCursor().getLeftLine();
            int caretColumn = editor.getCursor().getLeftColumn();
            editor.setText(out);
            int line = Math.max(0, Math.min(caretLine, editor.getLineCount() - 1));
            int col = Math.max(0, Math.min(caretColumn, editor.getText().getColumnCount(line)));
            editor.setSelection(line, col, false);
            editor.getScroller().startScroll(scrollX, scrollY, 0, 0, 0);
            editor.invalidate();
            Toast.makeText(getContext(), "已格式化", Toast.LENGTH_SHORT).show();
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
        showInlineSearch(false);
    }

    public void g1() {
        showInlineSearch(true);
    }

    // ------------------------------------------------------------------
    // Inline search / goto bar.
    //
    // The old implementation used startActionMode() with a custom EditText.
    // AppCompat then inserts an action-mode bar above the whole EditorActivity
    // (and its white background showed up as a blank strip pushing the toolbar
    // down, flashing while opening/closing search). The bar below lives inside
    // this editor view, follows the editor's day/night colors and is simply
    // hidden/shown without any system action-mode window.
    // ------------------------------------------------------------------
    private LinearLayout inlineSearchBar;
    private EditText inlineSearchInput;
    private TextView inlineSearchPrev;
    private TextView inlineSearchNext;
    private TextView inlineSearchGo;
    private TextView inlineSearchClose;
    private boolean inlineSearchGotoMode;
    private boolean inlineSearchShowing;
    private int inlineSavedScrollX;
    private int inlineSavedScrollY;

    private int inlineDp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void showInlineSearch(boolean gotoMode) {
        try {
            ensureInlineSearchBar();
            if (inlineSearchShowing && inlineSearchGotoMode == gotoMode) {
                hideInlineSearch();
                return;
            }
            inlineSearchGotoMode = gotoMode;
            inlineSearchShowing = true;
            inlineSavedScrollX = editor.getOffsetX();
            inlineSavedScrollY = editor.getOffsetY();
            styleInlineSearchBar();
            inlineSearchBar.setVisibility(View.VISIBLE);
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) editor.getLayoutParams();
            lp.topMargin = inlineDp(48);
            editor.setLayoutParams(lp);
            inlineSearchPrev.setVisibility(gotoMode ? View.GONE : View.VISIBLE);
            inlineSearchNext.setVisibility(gotoMode ? View.GONE : View.VISIBLE);
            inlineSearchGo.setVisibility(gotoMode ? View.VISIBLE : View.GONE);
            inlineSearchInput.setText("");
            inlineSearchInput.setInputType(gotoMode
                    ? InputType.TYPE_CLASS_NUMBER : InputType.TYPE_CLASS_TEXT);
            inlineSearchInput.setHint(gotoMode ? "行号" : "搜索");
            inlineSearchInput.requestFocus();
            inlineSearchInput.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (inlineSearchInput != null && inlineSearchShowing) {
                        InputMethodManager imm = (InputMethodManager) getContext()
                                .getSystemService(Context.INPUT_METHOD_SERVICE);
                        if (imm != null) {
                            imm.showSoftInput(inlineSearchInput,
                                    InputMethodManager.SHOW_IMPLICIT);
                        }
                    }
                }
            }, 80);
        } catch (Throwable ignored) {
        }
    }

    private void hideInlineSearch() {
        if (!inlineSearchShowing) {
            return;
        }
        inlineSearchShowing = false;
        try {
            if (inlineSearchBar != null) {
                inlineSearchBar.setVisibility(View.GONE);
            }
            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) editor.getLayoutParams();
            lp.topMargin = 0;
            editor.setLayoutParams(lp);
            editor.getScroller().startScroll(inlineSavedScrollX, inlineSavedScrollY, 0, 0, 0);
            editor.invalidate();
            if (inlineSearchInput != null) {
                inlineSearchInput.setText("");
                inlineSearchInput.clearFocus();
                InputMethodManager imm = (InputMethodManager) getContext()
                        .getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null && inlineSearchInput.getWindowToken() != null) {
                    imm.hideSoftInputFromWindow(inlineSearchInput.getWindowToken(), 0);
                }
            }
            editor.getSearcher().stopSearch();
            editor.requestFocus();
        } catch (Throwable ignored) {
        }
    }

    private TextView makeInlineBarButton(Context context, String label, float textSizeSp) {
        TextView button = new TextView(context);
        button.setText(label);
        button.setTextSize(textSizeSp);
        button.setGravity(Gravity.CENTER);
        button.setPadding(inlineDp(10), 0, inlineDp(10), 0);
        button.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
        button.setClickable(true);
        button.setFocusable(true);
        return button;
    }

    private void ensureInlineSearchBar() {
        if (inlineSearchBar != null || getContext() == null) {
            return;
        }
        Context context = getContext();
        LinearLayout bar = new LinearLayout(context);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setPadding(inlineDp(12), 0, inlineDp(2), 0);
        FrameLayout.LayoutParams barParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, inlineDp(48));
        barParams.gravity = Gravity.TOP;
        bar.setLayoutParams(barParams);

        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setBackgroundColor(0x00000000);
        input.setTextSize(15f);
        input.setPadding(inlineDp(4), 0, inlineDp(4), 0);
        LinearLayout.LayoutParams inputParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.MATCH_PARENT, 1f);
        bar.addView(input, inputParams);

        final TextView prev = makeInlineBarButton(context, "上一个", 14f);
        final TextView next = makeInlineBarButton(context, "下一个", 14f);
        final TextView go = makeInlineBarButton(context, "跳转", 14f);
        final TextView close = makeInlineBarButton(context, "×", 20f);
        bar.addView(prev);
        bar.addView(next);
        bar.addView(go);
        bar.addView(close);

        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                if (inlineSearchGotoMode) {
                    return;
                }
                String query = s == null ? "" : s.toString();
                if (query.isEmpty()) {
                    editor.getSearcher().stopSearch();
                } else {
                    editor.getSearcher().search(query,
                            new EditorSearcher.SearchOptions(false, false));
                }
            }
        });
        input.setOnEditorActionListener((v, actionId, event) -> {
            if (inlineSearchGotoMode) {
                jumpToInlineGoto();
                return true;
            }
            return false;
        });
        prev.setOnClickListener(v -> {
            EditorSearcher searcher = editor.getSearcher();
            if (searcher.hasQuery()) {
                searcher.gotoPrevious();
            }
        });
        next.setOnClickListener(v -> {
            EditorSearcher searcher = editor.getSearcher();
            if (searcher.hasQuery()) {
                searcher.gotoNext();
            }
        });
        go.setOnClickListener(v -> jumpToInlineGoto());
        close.setOnClickListener(v -> hideInlineSearch());

        inlineSearchBar = bar;
        inlineSearchInput = input;
        inlineSearchPrev = prev;
        inlineSearchNext = next;
        inlineSearchGo = go;
        inlineSearchClose = close;
        addView(bar);
        bar.setVisibility(View.GONE);
    }

    private void jumpToInlineGoto() {
        try {
            int line = Integer.parseInt(inlineSearchInput.getText().toString().trim());
            jumpToLine(line - 1);
        } catch (NumberFormatException ignored) {
        }
        hideInlineSearch();
    }

    private void styleInlineSearchBar() {
        if (inlineSearchBar == null) {
            return;
        }
        int background = dark ? 0xFF2C2C2C : 0xFFF3F3F3;
        int textColor = dark ? 0xFFE8E8E8 : 0xFF1B1B1B;
        int hintColor = dark ? 0xFF9A9A9A : 0xFF666666;
        inlineSearchBar.setBackgroundColor(background);
        if (inlineSearchInput != null) {
            inlineSearchInput.setTextColor(textColor);
            inlineSearchInput.setHintTextColor(hintColor);
        }
        if (inlineSearchPrev != null) {
            inlineSearchPrev.setTextColor(textColor);
        }
        if (inlineSearchNext != null) {
            inlineSearchNext.setTextColor(textColor);
        }
        if (inlineSearchGo != null) {
            inlineSearchGo.setTextColor(textColor);
        }
        if (inlineSearchClose != null) {
            inlineSearchClose.setTextColor(textColor);
        }
    }

    // ------------------------------------------------------------------ 外观 / 配置

    public void setWordWrap(boolean wrap) {
        this.wordWrap = wrap;
        if (getContext() != null) {
            antiWordBreaking = EditorTypographyStore.isAntiWordBreakingEnabled(getContext());
            setWordWrapEnabled(getContext(), wrap);
        }
        editor.setWordwrap(wrap, antiWordBreaking);
    }

    public boolean isWordWrap() {
        return wordWrap;
    }

    /** Persisted editor wrap preference (default off, like the original behavior). */
    public static boolean isWordWrapEnabled(Context context) {
        try {
            return PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(PREF_WORD_WRAP, false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** Shared wrap preference used by the project and XML editors. */
    public static void setWordWrapEnabled(Context context, boolean wrap) {
        if (context == null) {
            return;
        }
        try {
            PreferenceManager.getDefaultSharedPreferences(context).edit()
                    .putBoolean(PREF_WORD_WRAP, wrap).apply();
        } catch (Throwable ignored) {
        }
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
        language.setSourceFile(path);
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
        if ("app.json".equals(file.getName())) {
            // Project application metadata is read-only in the IDE editor.
            return false;
        }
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
