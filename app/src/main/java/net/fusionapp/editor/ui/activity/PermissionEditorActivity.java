package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.HorizontalScrollView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import net.fusionapp.R;
import net.fusionapp.permission.PermissionDictionary;
import net.fusionapp.permission.PermissionXml;
import net.fusionapp.permission.XmlAnalyzeManager;
import net.fusionapp.permission.XmlLanguage;
import net.fusionapp.project.g;
import net.fusionapp.ui.view.luaeditor.EditorTypographyStore;
import net.fusionapp.ui.view.luaeditor.LuaCodeEditor;
import net.fusionapp.ui.view.luaeditor.LuaEditor;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import io.github.rosemoe.sora.event.ContentChangeEvent;
import io.github.rosemoe.sora.event.SubscriptionReceipt;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;
import io.github.rosemoe.sora.widget.schemes.SchemeDarcula;
import io.github.rosemoe.sora.widget.schemes.SchemeEclipse;

/** Per-project AndroidManifest.xml preset editor opened from the 清单 page. */
public final class PermissionEditorActivity extends net.fusionapp.a {

    public static final String EXTRA_PROJECT_DIR = "project_dir";

    private static final int COLOR_OK = 0xFF4CAF50;
    private static final int COLOR_ERROR = 0xFFEF5350;
    private static final long VALIDATION_DELAY_MS = 220L;
    private static final Pattern ACTIVITY_NAME_PATTERN = Pattern.compile(
            "\\.?[A-Za-z_][A-Za-z0-9_$]*(\\.[A-Za-z_][A-Za-z0-9_$]*)*");

    /**
     * One horizontal row containing exactly the symbols in the supplied example:
     * the three source rows are flattened in reading order; nothing extra is added.
     * The row is wider than a phone screen, so HorizontalScrollView scrolls sideways.
     */
    private static final String[] SYMBOL_KEYS = {
            "\u2192", "/", "+", "-", "*", "=", "<", ">",
            "\"", "'", ";", "|", "\\", "_", "()", "[]",
            "{}", "..."
    };

    private File projectDir;
    private File permissionFile;
    private String savedText = "";
    private LuaCodeEditor editor;
    private TextView statusView;
    private DrawerLayout drawer;
    private View symbolBar;
    private View symbolDivider;
    private int symbolBottomInset;
    private int statusBasePaddingBottom;
    private PermissionAdapter adapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SubscriptionReceipt<ContentChangeEvent> contentReceipt;

    private final Runnable validateRunnable = this::validateNow;

    public static void openFromProject(Activity activity, g projectInfo) {
        if (activity == null || projectInfo == null) {
            return;
        }
        File dir = projectInfo.j();
        if (dir == null || !dir.isDirectory()) {
            return;
        }
        open(activity, dir);
    }

    public static void open(Activity activity, File projectDir) {
        if (activity == null || projectDir == null) {
            return;
        }
        PermissionXml.ensure(projectDir);
        PermissionXml.ensureDefault(activity, projectDir);
        Intent intent = new Intent(activity, PermissionEditorActivity.class);
        intent.putExtra(EXTRA_PROJECT_DIR, projectDir.getAbsolutePath());
        activity.startActivity(intent);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        String path = getIntent() == null ? null : getIntent().getStringExtra(EXTRA_PROJECT_DIR);
        if (path == null || path.isEmpty()) {
            finish();
            return;
        }
        projectDir = new File(path);
        if (!projectDir.isDirectory()) {
            finish();
            return;
        }

        setContentView(R.layout.activity_permission_editor);
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true);
            actionBar.setTitle("Mainfest预设");
            actionBar.setSubtitle(PermissionXml.FILE_NAME);
        }

        PermissionXml.ensure(projectDir);
        permissionFile = PermissionXml.fileFor(projectDir);
        if (!permissionFile.exists()) {
            PermissionXml.ensureDefault(this, projectDir);
        }
        savedText = PermissionXml.read(permissionFile);
        PermissionXml.ValidationResult initial = PermissionXml.validate(savedText);
        List<String> extraNames = initial.permissionNames;

        editor = findViewById(R.id.permission_editor);
        statusView = findViewById(R.id.permission_status);
        drawer = findViewById(R.id.permission_drawer);
        setupEditor();
        setupSymbolBar();
        setupDictionary(extraNames);
        View addActivityButton = findViewById(R.id.permission_add_activity_button);
        if (addActivityButton != null) {
            addActivityButton.setOnClickListener(v -> addQuickActivity());
        }

        editor.setText(savedText);
        editor.setSelection(0, 0);
        contentReceipt = editor.subscribeEvent(ContentChangeEvent.class, (event, unsubscribe) -> {
            handler.removeCallbacks(validateRunnable);
            handler.postDelayed(validateRunnable, VALIDATION_DELAY_MS);
        });
        validateNow();
    }

    private void setupEditor() {
        editor.setTypefaceText(Typeface.MONOSPACE);
        applyEditorTypography();
        editor.setUndoEnabled(true);
        editor.setLineNumberEnabled(true);
        editor.setPinLineNumber(true);
        editor.setEditorLanguage(new XmlLanguage());
        applyEditorScheme();
    }

    /** Use the same typography settings as the project's Lua editor. */
    private void applyEditorTypography() {
        if (editor == null) {
            return;
        }
        editor.setTextSize(EditorTypographyStore.getFontSize(this));
        editor.setLineSpacingMultiplier(EditorTypographyStore.getLineSpacing(this));
        editor.setWordwrap(LuaEditor.isWordWrapEnabled(this),
                EditorTypographyStore.isAntiWordBreakingEnabled(this));
    }

    private void setupSymbolBar() {
        final HorizontalScrollView symbolScroll =
                findViewById(R.id.permission_symbol_scroll);
        symbolBar = symbolScroll;
        symbolDivider = findViewById(R.id.permission_symbol_divider);
        if (statusView != null) {
            statusBasePaddingBottom = statusView.getPaddingBottom();
        }
        if (symbolScroll != null) {
            final int basePaddingBottom = symbolScroll.getPaddingBottom();
            symbolScroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                    symbolBottomInset = insets.getSystemWindowInsetBottom();
                    view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                            view.getPaddingRight(),
                            basePaddingBottom + symbolBottomInset);
                    updateStatusBottomInset();
                    return insets;
                }
            });
            symbolScroll.requestApplyInsets();
        }
        LinearLayout container = findViewById(R.id.permission_symbol_container);
        if (container == null) {
            return;
        }
        container.removeAllViews();
        int keyWidth = dp(46);
        int keyHeight = dp(38);
        container.setOrientation(LinearLayout.HORIZONTAL);
        container.setMinimumHeight(keyHeight);
        for (final String token : SYMBOL_KEYS) {
            TextView key = new TextView(this, null, 0, R.style.XmlEditorSymbolKey);
            String label = symbolLabel(token);
            key.setText(label);
            key.setContentDescription("插入 " + label);
            key.setLayoutParams(new LinearLayout.LayoutParams(keyWidth, keyHeight));
            key.setOnClickListener(v -> insertSymbol(token));
            container.addView(key);
        }
    }

    /**
     * When the symbol row is collapsed, the status line becomes the bottom
     * surface and must reserve the same gesture inset itself.
     */
    private void updateStatusBottomInset() {
        if (statusView == null) {
            return;
        }
        boolean symbolsVisible = symbolBar != null
                && symbolBar.getVisibility() == View.VISIBLE;
        statusView.setPadding(statusView.getPaddingLeft(), statusView.getPaddingTop(),
                statusView.getPaddingRight(),
                statusBasePaddingBottom + (symbolsVisible ? 0 : symbolBottomInset));
    }

    private void setSymbolBarVisible(boolean visible) {
        if (symbolBar == null) {
            return;
        }
        symbolBar.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (symbolDivider != null) {
            symbolDivider.setVisibility(visible ? View.VISIBLE : View.GONE);
        }
        updateStatusBottomInset();
    }

    private static String symbolLabel(String token) {
        if ("()".equals(token)) {
            return "( )";
        }
        if ("[]".equals(token)) {
            return "[ ]";
        }
        if ("{}".equals(token)) {
            return "{ }";
        }
        return token;
    }

    /**
     * Inserts at the current caret (replacing a selection through commitText's normal
     * editing path). Brackets are inserted as a pair with the caret placed between them.
     */
    private void insertSymbol(String token) {
        if (editor == null || token == null || token.isEmpty()) {
            return;
        }
        boolean paired = "()".equals(token) || "[]".equals(token) || "{}".equals(token);
        if (!paired) {
            editor.commitText(token);
        } else {
            int start = editor.getCursor().getLeft();
            int end = editor.getCursor().getRight();
            if (end > start) {
                String selected = editor.getText().subSequence(start, end).toString();
                editor.commitText(token.charAt(0) + selected + token.charAt(1));
            } else {
                editor.commitText(token);
                int caret = editor.getCursor().getLeft();
                setCursorOffset(Math.max(0, caret - 1));
            }
        }
        editor.requestFocus();
    }

    private void setCursorOffset(int offset) {
        String text = editor.getText().toString();
        int limit = Math.max(0, Math.min(offset, text.length()));
        int line = 0;
        int column = 0;
        for (int i = 0; i < limit; i++) {
            if (text.charAt(i) == '\n') {
                line++;
                column = 0;
            } else {
                column++;
            }
        }
        editor.setSelection(line, column);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void applyEditorScheme() {
        boolean dark;
        try {
            dark = net.fusionapp.g.j.a.c(this);
        } catch (Throwable ignored) {
            dark = (getResources().getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        }
        EditorColorScheme scheme = dark ? new SchemeDarcula() : new SchemeEclipse();
        int background;
        int text;
        int comment;
        int tag;
        int attribute;
        int literal;
        int punctuation;
        if (dark) {
            background = 0xFF282828;
            text = 0xFFCCCCCC;
            comment = 0xFF808080;
            tag = 0xFFD69875;
            attribute = 0xFF78A8D8;
            literal = 0xFF74B888;
            punctuation = 0xFFBBBBBB;
        } else {
            background = 0xFFFFFFFF;
            text = 0xFF333333;
            comment = 0xFF808080;
            tag = 0xFFB36B3E;
            attribute = 0xFF4678B3;
            literal = 0xFF509968;
            punctuation = 0xFF444444;
        }
        scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, background);
        scheme.setColor(EditorColorScheme.TEXT_NORMAL, text);
        scheme.setColor(EditorColorScheme.COMMENT, comment);
        scheme.setColor(EditorColorScheme.KEYWORD, tag);
        scheme.setColor(EditorColorScheme.IDENTIFIER_NAME, attribute);
        scheme.setColor(EditorColorScheme.LITERAL, literal);
        scheme.setColor(XmlAnalyzeManager.COLOR_XML_PUNCTUATION, punctuation);
        scheme.setColor(EditorColorScheme.OPERATOR, text);
        scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, background);
        scheme.setColor(EditorColorScheme.LINE_NUMBER, dark ? 0xFF6F7F72 : 0xFF9AA89A);
        scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, text);
        scheme.setColor(EditorColorScheme.LINE_DIVIDER, dark ? 0xFF3A3A3A : 0xFFE6E6E6);
        scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND,
                dark ? 0xFF3E4A5C : 0xFFB5D5FF);
        editor.setColorScheme(scheme);
        if (net.fusionapp.ui.view.luaeditor.EditorColorStore.isIndentGuideColored(this, dark)) {
            editor.setIndentGuideColors(
                    net.fusionapp.ui.view.luaeditor.EditorColorStore.indentGuideColors(this, dark));
        } else {
            editor.setIndentGuideColor(
                    net.fusionapp.ui.view.luaeditor.EditorColorStore
                            .originalIndentGuideColor(dark));
        }
    }

    private void setupDictionary(List<String> extraNames) {
        List<PermissionDictionary.Entry> entries =
                PermissionDictionary.load(this, extraNames);
        adapter = new PermissionAdapter(entries, this::togglePermission);
        RecyclerView listView = findViewById(R.id.permission_list);
        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setAdapter(adapter);

        TextInputEditText search = findViewById(R.id.permission_search);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                adapter.filter(s == null ? "" : s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        View tabAll = findViewById(R.id.permission_tab_all);
        View tabAdded = findViewById(R.id.permission_tab_added);
        if (tabAll != null) {
            tabAll.setOnClickListener(v -> selectPermissionTab(false));
        }
        if (tabAdded != null) {
            tabAdded.setOnClickListener(v -> selectPermissionTab(true));
        }
        selectPermissionTab(false);

        View button = findViewById(R.id.permission_dictionary_button);
        button.setOnClickListener(v -> drawer.openDrawer(GravityCompat.START));
        View close = findViewById(R.id.permission_dictionary_close);
        close.setOnClickListener(v -> drawer.closeDrawer(GravityCompat.START));
    }

    private void selectPermissionTab(boolean onlyAdded) {
        if (adapter != null) {
            adapter.setOnlyIncluded(onlyAdded);
        }
        TextView allLabel = findViewById(R.id.permission_tab_all_label);
        TextView addedLabel = findViewById(R.id.permission_tab_added_label);
        View allIndicator = findViewById(R.id.permission_tab_all_indicator);
        View addedIndicator = findViewById(R.id.permission_tab_added_indicator);
        if (allLabel == null || addedLabel == null) {
            return;
        }
        int selectedColor = ContextCompat.getColor(this, R.color.colorAccent);
        int normalColor = ContextCompat.getColor(this, R.color.textColorSecondary);
        allLabel.setTextColor(onlyAdded ? normalColor : selectedColor);
        addedLabel.setTextColor(onlyAdded ? selectedColor : normalColor);
        allLabel.setTypeface(null, onlyAdded ? Typeface.NORMAL : Typeface.BOLD);
        addedLabel.setTypeface(null, onlyAdded ? Typeface.BOLD : Typeface.NORMAL);
        if (allIndicator != null) {
            allIndicator.setVisibility(onlyAdded ? View.GONE : View.VISIBLE);
        }
        if (addedIndicator != null) {
            addedIndicator.setVisibility(onlyAdded ? View.VISIBLE : View.GONE);
        }
    }

    private void validateNow() {
        handler.removeCallbacks(validateRunnable);
        if (editor == null || statusView == null) {
            return;
        }
        String text = editor.getText().toString();
        PermissionXml.ValidationResult result = PermissionXml.validate(text);
        if (!result.valid) {
            statusView.setTextColor(COLOR_ERROR);
            statusView.setText("第 " + result.line + " 行：" + result.message);
        } else {
            statusView.setTextColor(COLOR_OK);
            int count = result.permissionNames.size();
            statusView.setText(count == 0 ? "语法正确" : "语法正确，共 " + count + " 个权限");
            updateIncluded(result.permissionNames);
        }
    }

    private void updateIncluded(List<String> permissionNames) {
        if (adapter != null) {
            adapter.setIncluded(permissionNames);
        }
    }

    private void togglePermission(PermissionDictionary.Entry entry) {
        String current = editor.getText().toString();
        PermissionXml.ValidationResult check = PermissionXml.validate(current);
        if (!check.valid) {
            showValidationError(check);
            Toast.makeText(this, "请先修正 XML 语法错误", Toast.LENGTH_SHORT).show();
            return;
        }
        if (check.permissionNames.contains(entry.fullName)) {
            confirmRemovePermission(entry);
            return;
        }
        applyPermissionChange(entry, false);
    }

    private void confirmRemovePermission(PermissionDictionary.Entry entry) {
        new AlertDialog.Builder(this)
                .setTitle("移除权限")
                .setMessage("确定要从 AndroidManifest.xml 中移除“" + entry.label
                        + "”（" + entry.shortName + "）吗？")
                .setPositiveButton("移除", (dialog, which) ->
                        applyPermissionChange(entry, true))
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void applyPermissionChange(PermissionDictionary.Entry entry, boolean remove) {
        String current = editor.getText().toString();
        PermissionXml.ValidationResult check = PermissionXml.validate(current);
        if (!check.valid) {
            showValidationError(check);
            Toast.makeText(this, "请先修正 XML 语法错误", Toast.LENGTH_SHORT).show();
            return;
        }
        String updated = remove
                ? PermissionXml.removePermissions(current,
                        Collections.singletonList(entry.fullName))
                : PermissionXml.insertPermission(current, entry.fullName, entry.label);
        editor.setText(updated);
        moveCursorToEnd();
        validateNow();
        Toast.makeText(this, (remove ? "已移除：" : "已添加：") + entry.label,
                Toast.LENGTH_SHORT).show();
    }

    /** Opens a dialog and inserts an activity-alias template with the entered values. */
    private void addQuickActivity() {
        if (editor == null) {
            return;
        }
        String current = editor.getText().toString();
        PermissionXml.ValidationResult check = PermissionXml.validate(current);
        if (!check.valid) {
            showValidationError(check);
            Toast.makeText(this, "请先修正 XML 语法错误", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            View form = getLayoutInflater().inflate(R.layout.dialog_add_activity, null, false);
            final TextInputLayout nameLayout =
                    form.findViewById(R.id.add_activity_name_layout);
            final TextInputLayout pageLayout =
                    form.findViewById(R.id.add_activity_page_layout);
            final TextInputEditText nameInput =
                    form.findViewById(R.id.add_activity_name_input);
            final TextInputEditText pageInput =
                    form.findViewById(R.id.add_activity_page_input);

            final AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("添加 Activity")
                    .setView(form)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton("添加", null)
                    .create();
            dialog.setOnShowListener(ignored -> {
                nameInput.requestFocus();
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                    nameLayout.setError(null);
                    pageLayout.setError(null);
                    String rawName = nameInput.getText() == null
                            ? "" : nameInput.getText().toString().trim();
                    if (rawName.isEmpty()) {
                        nameLayout.setError("请输入 Activity 名字");
                        return;
                    }
                    String aliasName = normalizeActivityAliasName(rawName);
                    if (!ACTIVITY_NAME_PATTERN.matcher(aliasName).matches()) {
                        nameLayout.setError("名字只能包含字母、数字、下划线和点，例如 SecondActivity");
                        return;
                    }
                    String pageName = pageInput.getText() == null
                            ? "" : pageInput.getText().toString().trim();
                    if (pageName.isEmpty()) {
                        pageLayout.setError("请输入要进入的页面");
                        return;
                    }
                    if (".".equals(pageName) || "..".equals(pageName)
                            || pageName.indexOf('/') >= 0 || pageName.indexOf('\\') >= 0
                            || pageName.matches(".*\\s+.*")) {
                        pageLayout.setError("只填 pages 下的单级目录名，例如 second");
                        return;
                    }
                    String activityName = aliasName.substring(aliasName.lastIndexOf('.') + 1);
                    String appLabel = PermissionXml.projectAppName(projectDir);
                    if (appLabel.isEmpty()) {
                        appLabel = activityName;
                    }
                    String updated;
                    try {
                        updated = PermissionXml.insertActivityAlias(
                                current, aliasName, pageName, appLabel);
                    } catch (IllegalArgumentException e) {
                        pageLayout.setError(e.getMessage());
                        return;
                    }
                    if (updated.equals(current)) {
                        nameLayout.setError("已存在同名 Activity 入口");
                        return;
                    }
                    editor.setText(updated);
                    moveCursorToEnd();
                    validateNow();
                    dialog.dismiss();
                    Toast.makeText(this,
                            "已添加 " + activityName + "（" + pageName + "），保存后生效",
                            Toast.LENGTH_LONG).show();
                });
            });
            dialog.show();
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private static String normalizeActivityAliasName(String rawName) {
        if (rawName.startsWith(".") || rawName.indexOf('.') >= 0) {
            return rawName;
        }
        return "." + rawName;
    }

    private void moveCursorToEnd() {
        String text = editor.getText().toString();
        int line = 0;
        int column = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n') {
                line++;
                column = 0;
            } else {
                column++;
            }
        }
        editor.setSelection(line, column);
    }

    private void formatXml() {
        String text = editor.getText().toString();
        PermissionXml.ValidationResult check = PermissionXml.validate(text);
        if (!check.valid) {
            showValidationError(check);
            return;
        }
        try {
            String formatted = PermissionXml.format(text);
            editor.setText(formatted);
            editor.setSelection(0, 0);
            validateNow();
            Toast.makeText(this, "已格式化", Toast.LENGTH_SHORT).show();
        } catch (IllegalArgumentException e) {
            Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean save(boolean finishAfter) {
        String text = editor.getText().toString();
        PermissionXml.ValidationResult check = PermissionXml.validate(text);
        if (!check.valid) {
            showValidationError(check);
            Toast.makeText(this, "XML 语法错误，无法保存", Toast.LENGTH_SHORT).show();
            return false;
        }
        try {
            PermissionXml.write(permissionFile, text);
            savedText = text;
            Toast.makeText(this, R.string.save_success, Toast.LENGTH_SHORT).show();
            if (finishAfter) {
                finish();
            }
            return true;
        } catch (IOException e) {
            Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            return false;
        }
    }

    private void showValidationError(PermissionXml.ValidationResult result) {
        if (statusView != null) {
            statusView.setTextColor(COLOR_ERROR);
            statusView.setText("第 " + result.line + " 行：" + result.message);
        }
        if (drawer != null) {
            drawer.closeDrawer(GravityCompat.START);
        }
    }

    private boolean isDirty() {
        return editor != null && !editor.getText().toString().equals(savedText);
    }

    private void handleBack() {
        if (drawer != null && drawer.isDrawerOpen(GravityCompat.START)) {
            drawer.closeDrawer(GravityCompat.START);
            return;
        }
        if (!isDirty()) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.content_changed_whether_to_save)
                .setPositiveButton(R.string.save, (dialog, which) -> save(true))
                .setNegativeButton("不保存", (dialog, which) -> finish())
                .setNeutralButton(R.string.cancel, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (editor != null) {
            applyEditorTypography();
            applyEditorScheme();
        }
        invalidateOptionsMenu();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.permission_editor_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem wrap = menu.findItem(R.id.action_editor_word_wrap);
        if (wrap != null) {
            wrap.setChecked(LuaEditor.isWordWrapEnabled(this));
        }
        MenuItem symbols = menu.findItem(R.id.xml_editor_toggle_symbols);
        if (symbols != null) {
            boolean visible = symbolBar == null || symbolBar.getVisibility() == View.VISIBLE;
            symbols.setChecked(visible);
            symbols.setTitle(visible
                    ? R.string.xml_editor_hide_symbol_bar
                    : R.string.xml_editor_show_symbol_bar);
        }
        if (editor != null) {
            MenuItem undo = menu.findItem(R.id.edit_undo);
            if (undo != null) {
                undo.setEnabled(editor.canUndo());
            }
            MenuItem redo = menu.findItem(R.id.edit_redo);
            if (redo != null) {
                redo.setEnabled(editor.canRedo());
            }
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            handleBack();
            return true;
        }
        if (id == R.id.save) {
            save(false);
            return true;
        }
        if (id == R.id.edit_format) {
            formatXml();
            return true;
        }
        if (id == R.id.edit_undo) {
            if (editor != null && editor.canUndo()) {
                editor.undo();
                validateNow();
            }
            return true;
        }
        if (id == R.id.edit_redo) {
            if (editor != null && editor.canRedo()) {
                editor.redo();
                validateNow();
            }
            return true;
        }
        if (id == R.id.edit_search) {
            showSearchReplaceDialog();
            return true;
        }
        if (id == R.id.edit_grammar_check) {
            validateManifestFromMenu();
            return true;
        }
        if (id == R.id.action_editor_word_wrap) {
            boolean enabled = !LuaEditor.isWordWrapEnabled(this);
            LuaEditor.setWordWrapEnabled(this, enabled);
            applyEditorTypography();
            item.setChecked(enabled);
            Toast.makeText(this, enabled ? "自动换行：开启" : "自动换行：关闭",
                    Toast.LENGTH_SHORT).show();
            return true;
        }
        if (id == R.id.xml_editor_toggle_symbols) {
            setSymbolBarVisible(symbolBar == null
                    || symbolBar.getVisibility() != View.VISIBLE);
            return true;
        }
        if (id == R.id.xml_editor_reset_template) {
            confirmResetTemplate();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void showSearchReplaceDialog() {
        if (editor == null) {
            return;
        }
        final View content = getLayoutInflater().inflate(
                R.layout.dialog_code_editor_replace, null, false);
        final EditText find = content.findViewById(R.id.code_editor_replace_find);
        final EditText replace = content.findViewById(R.id.code_editor_replace_with);
        final AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(R.string.xml_editor_search_replace)
                .setView(content)
                .setPositiveButton(R.string.code_editor_replace_all, null)
                .setNeutralButton(R.string.search, null)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String needle = find.getText().toString();
                if (needle.isEmpty()) {
                    Toast.makeText(this, R.string.code_editor_nothing_to_replace,
                            Toast.LENGTH_SHORT).show();
                    find.requestFocus();
                    return;
                }
                String source = editor.getText().toString();
                int count = countOccurrences(source, needle);
                if (count == 0) {
                    Toast.makeText(this, "未找到匹配内容", Toast.LENGTH_SHORT).show();
                    return;
                }
                editor.setText(source.replace(needle, replace.getText().toString()));
                editor.setSelection(0, 0);
                validateNow();
                dialog.dismiss();
                Toast.makeText(this, getString(R.string.code_editor_replaced, count),
                        Toast.LENGTH_SHORT).show();
            });
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(
                    v -> findNextOccurrence(find));
        });
        dialog.show();
    }

    private void findNextOccurrence(EditText find) {
        String needle = find.getText().toString();
        if (needle.isEmpty()) {
            Toast.makeText(this, R.string.code_editor_nothing_to_replace,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String source = editor.getText().toString();
        int start = Math.min(editor.getCursor().getRight(), source.length());
        int index = source.indexOf(needle, start);
        if (index < 0 && start > 0) {
            index = source.indexOf(needle);
        }
        if (index < 0) {
            Toast.makeText(this, "未找到匹配内容", Toast.LENGTH_SHORT).show();
            return;
        }
        int[] startPosition = lineColumnAt(source, index);
        int[] endPosition = lineColumnAt(source, index + needle.length());
        editor.setSelectionRegion(startPosition[0], startPosition[1],
                endPosition[0], endPosition[1]);
    }

    private static int[] lineColumnAt(String source, int offset) {
        int line = 0;
        int column = 0;
        int limit = Math.max(0, Math.min(offset, source.length()));
        for (int i = 0; i < limit; i++) {
            if (source.charAt(i) == '\n') {
                line++;
                column = 0;
            } else {
                column++;
            }
        }
        return new int[]{line, column};
    }

    private static int countOccurrences(String source, String needle) {
        if (needle == null || needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int from = 0;
        while (true) {
            int index = source.indexOf(needle, from);
            if (index < 0) {
                return count;
            }
            count++;
            from = index + needle.length();
        }
    }

    private void validateManifestFromMenu() {
        if (editor == null) {
            return;
        }
        PermissionXml.ValidationResult result =
                PermissionXml.validate(editor.getText().toString());
        if (!result.valid) {
            showValidationError(result);
            Toast.makeText(this, "清单校验未通过", Toast.LENGTH_SHORT).show();
            return;
        }
        validateNow();
        int count = result.permissionNames.size();
        Toast.makeText(this, count == 0
                        ? "清单校验通过"
                        : "清单校验通过，共 " + count + " 个权限",
                Toast.LENGTH_SHORT).show();
    }

    private void confirmResetTemplate() {
        if (editor == null || projectDir == null) {
            return;
        }
        final String template = PermissionXml.defaultProjectManifest(this, projectDir);
        if (template.isEmpty()) {
            Toast.makeText(this, "无法生成默认模板", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.xml_editor_reset_template)
                .setMessage(R.string.xml_editor_reset_template_message)
                .setPositiveButton(R.string.xml_editor_reset_action,
                        (dialog, which) -> {
                            editor.setText(template);
                            editor.setSelection(0, 0);
                            validateNow();
                            Toast.makeText(this, "已恢复默认模板",
                                    Toast.LENGTH_SHORT).show();
                        })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (contentReceipt != null) {
            contentReceipt.unsubscribe();
            contentReceipt = null;
        }
        super.onDestroy();
    }

    private static final class PermissionViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView summary;
        final ImageView icon;

        PermissionViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.title);
            summary = itemView.findViewById(R.id.summary_tvw);
            icon = itemView.findViewById(R.id.icon);
        }
    }

    private static final class PermissionAdapter
            extends RecyclerView.Adapter<PermissionViewHolder> {

        private final List<PermissionDictionary.Entry> all;
        private final List<PermissionDictionary.Entry> visible = new ArrayList<>();
        private final Set<String> included = new HashSet<>();
        private final OnPermissionClickListener listener;
        private boolean onlyIncluded;
        private String query = "";

        PermissionAdapter(List<PermissionDictionary.Entry> all,
                          OnPermissionClickListener listener) {
            this.all = all;
            this.visible.addAll(all);
            this.listener = listener;
        }

        @NonNull
        @Override
        public PermissionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.list_item_permission, parent, false);
            return new PermissionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull PermissionViewHolder holder, int position) {
            PermissionDictionary.Entry entry = visible.get(position);
            holder.title.setText(entry.label);
            String summary = entry.shortName;
            if (!entry.description.isEmpty()) {
                summary += " · " + entry.description;
            }
            holder.summary.setText(summary);
            boolean added = included.contains(entry.fullName);
            holder.icon.setImageResource(added
                    ? R.drawable.ic_mtrl_checked_circle
                    : R.drawable.ic_baseline_admin_panel_settings_24);
            holder.icon.setImageTintList(ColorStateList.valueOf(added
                    ? COLOR_OK
                    : ContextCompat.getColor(holder.itemView.getContext(),
                            R.color.reverseBlack)));
            holder.itemView.setOnClickListener(v -> listener.onClick(entry));
        }

        @Override
        public int getItemCount() {
            return visible.size();
        }

        void filter(String query) {
            this.query = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
            rebuildVisible();
        }

        void setOnlyIncluded(boolean onlyIncluded) {
            if (this.onlyIncluded == onlyIncluded) {
                return;
            }
            this.onlyIncluded = onlyIncluded;
            rebuildVisible();
        }

        void setIncluded(List<String> names) {
            Set<String> next = names == null ? new HashSet<>() : new HashSet<>(names);
            if (next.equals(included)) {
                return;
            }
            included.clear();
            included.addAll(next);
            rebuildVisible();
        }

        private void rebuildVisible() {
            visible.clear();
            for (PermissionDictionary.Entry entry : all) {
                if (onlyIncluded && !included.contains(entry.fullName)) {
                    continue;
                }
                if (!query.isEmpty()
                        && !entry.label.toLowerCase(Locale.ROOT).contains(query)
                        && !entry.shortName.toLowerCase(Locale.ROOT).contains(query)
                        && !entry.fullName.toLowerCase(Locale.ROOT).contains(query)
                        && !entry.description.toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                visible.add(entry);
            }
            notifyDataSetChanged();
        }
    }

    private interface OnPermissionClickListener {
        void onClick(PermissionDictionary.Entry entry);
    }
}
