package net.fusionapp.ui.fragment.tools;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.BaseExpandableListAdapter;
import android.widget.EditText;
import android.widget.ExpandableListView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;
import net.fusionapp.core.FusionActivity;
import net.fusionapp.ui.view.luaeditor.LuaEditor;
import net.fusionapp.ui.view.luaeditor.a.a.a.g;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Tools -> Code editor: a standalone Lua scratchpad that does not need a project.
 *
 * <p>Run writes the current text into an internal preview project, puts every DEX from
 * assets/dexmod.zip into that project's libs/ directory, then opens the normal
 * FusionActivity preview. The plus action opens the code-snippet bottom sheet whose
 * catalog was extracted from the supplied BottomSheetDialog代码添加器.lua.</p>
 */
public class CodeEditorActivity extends net.fusionapp.a {

    private static final String TAG = "FA2CodeEditor";
    private static final int REQUEST_OPEN_DOCUMENT = 4101;
    private static final int REQUEST_SAVE_DOCUMENT = 4102;
    private static final String EXTRA_MANUAL_TEST = "fa2.code_editor.extra.MANUAL_TEST";
    private static final String EXTRA_MANUAL_CODE = "fa2.code_editor.extra.MANUAL_CODE";
    private static final String MANUAL_TEST_DRAFT_FILE = "manual_test.lua";
    private static final String[] SYMBOL_KEYS = {
            "fun", ".", ",", ":", ";", "'", "\"", "~", "=", "-",
            "(", ")", "[", "]", "{", "}", "fill", "wrap", "%h", "%w",
            "dp", "sp", "px", "+", "_", "*", "/", "\\", "@", "^",
            "%", "$", "&", "#", "center", "|", "left", "right",
            "top", "bottom", "vertical", "horizontal"
    };

    private LuaEditor editor;
    private Toolbar toolbar;
    private File draftFile;
    private Uri documentUri;
    private boolean preparing;
    private boolean importAnalyzing;
    private List<SnippetCategory> snippets;
    private View normalBar;
    private View selectionBar;
    private boolean selectionMode;
    private TextToSpeech tts;
    private boolean ttsReady;
    private String pendingSpeech;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    /**
     * Opens the standalone code editor with a Lua teaching-manual snippet for testing.
     * The regular Tools draft (draft.lua) is deliberately not used or overwritten.
     */
    public static Intent manualTestIntent(Context context, String code) {
        Intent intent = new Intent(context, CodeEditorActivity.class);
        intent.putExtra(EXTRA_MANUAL_TEST, true);
        intent.putExtra(EXTRA_MANUAL_CODE, code == null ? "" : code);
        return intent;
    }

    // ------------------------------------------------------------------ MCP bridge
    // These accessors must be invoked on the UI thread (McpCodeEditorTools does).

    public String mcpGetText() {
        return editor == null ? "" : editor.getText().toString();
    }

    public File mcpGetDraftFile() {
        return draftFile;
    }

    public Uri mcpGetDocumentUri() {
        return documentUri;
    }

    public boolean mcpIsManualTest() {
        return draftFile != null && MANUAL_TEST_DRAFT_FILE.equals(draftFile.getName());
    }

    public boolean mcpIsPreparing() {
        return preparing;
    }

    public int mcpGetSelectionStart() {
        return editor == null ? 0 : Math.max(0, editor.getSelectionStart());
    }

    public int mcpGetSelectionEnd() {
        return editor == null ? 0 : Math.max(0, editor.getSelectionEnd());
    }

    /** Replace the scratch buffer with text and set its selection; persists the draft. */
    public void mcpSetText(String text, int selectionStart, int selectionEnd) {
        if (editor == null) {
            return;
        }
        String value = text == null ? "" : text;
        editor.setText(value);
        int start = Math.max(0, Math.min(selectionStart, value.length()));
        int end = Math.max(0, Math.min(selectionEnd, value.length()));
        editor.setSelectionRange(start, end);
        saveDraft();
    }

    public void mcpSave() {
        saveCurrentDocument(false);
    }

    /** Returns false only when the editor is already preparing a previous run. */
    public boolean mcpRun() {
        if (preparing) {
            return false;
        }
        runCode();
        return true;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_code_editor);
        installSymbolBarGestureInset();

        toolbar = findViewById(R.id.code_editor_toolbar);
        toolbar.setTitle(R.string.code_editor_title);
        setSupportActionBar(toolbar);

        editor = findViewById(R.id.code_editor_editor);
        File draftDir = new File(getFilesDir(), "code_editor");
        boolean manualTest = getIntent().getBooleanExtra(EXTRA_MANUAL_TEST, false);
        if (manualTest) {
            draftFile = new File(draftDir, MANUAL_TEST_DRAFT_FILE);
            editor.setFilePath(draftFile.getAbsolutePath());
            if (savedInstanceState == null) {
                String manualCode = getIntent().getStringExtra(EXTRA_MANUAL_CODE);
                editor.setText(manualCode == null ? "" : manualCode);
                try {
                    writeFile(draftFile, editor.getText().toString());
                } catch (Throwable error) {
                    Log.w(TAG, "save manual test draft failed", error);
                }
            } else {
                editor.setText(readDraft());
            }
        } else {
            draftFile = new File(draftDir, "draft.lua");
            editor.setFilePath(draftFile.getAbsolutePath());
            editor.setText(readDraft());
        }
        editor.setSelection(0);
        editor.enableReferenceSelectionStyle();

        bindActionViews();
        bindSelectionActionViews();
        bindKeyViews();
        bindSelectionMode();
    }

    /**
     * Keep the standalone editor's bottom symbol row above the gesture handle.
     * The bar has a fixed height, so grow it by the inset and put that inset in
     * its bottom padding. Its own background fills to the screen edge while
     * its keys keep their original height and move upward.
     */
    private void installSymbolBarGestureInset() {
        final LinearLayout bar = findViewById(R.id.code_editor_symbol_bar);
        if (bar == null) {
            return;
        }
        final ViewGroup.LayoutParams layoutParams = bar.getLayoutParams();
        final int baseHeight = layoutParams.height;
        final int basePaddingBottom = bar.getPaddingBottom();
        if (baseHeight <= 0) {
            return;
        }
        bar.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                int bottom = insets.getSystemWindowInsetBottom();
                ViewGroup.LayoutParams params = view.getLayoutParams();
                int targetHeight = baseHeight + bottom;
                if (params.height != targetHeight) {
                    params.height = targetHeight;
                    view.setLayoutParams(params);
                }
                int targetPaddingBottom = basePaddingBottom + bottom;
                if (view.getPaddingBottom() != targetPaddingBottom) {
                    view.setPadding(view.getPaddingLeft(), view.getPaddingTop(),
                            view.getPaddingRight(), targetPaddingBottom);
                }
                return insets;
            }
        });
        bar.requestApplyInsets();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.code_editor_menu, menu);
        return true;
    }

    @Override
    public boolean onPrepareOptionsMenu(Menu menu) {
        MenuItem run = menu.findItem(R.id.code_editor_action_run);
        if (run != null) {
            run.setEnabled(!preparing);
        }
        return super.onPrepareOptionsMenu(menu);
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == android.R.id.home) {
            finish();
            return true;
        }
        if (id == R.id.code_editor_action_run) {
            runCode();
            return true;
        }
        if (id == R.id.code_editor_action_undo) {
            editor.h1();
            return true;
        }
        if (id == R.id.code_editor_action_redo) {
            editor.b1();
            return true;
        }
        if (id == R.id.code_editor_action_add) {
            showSnippetSheet();
            return true;
        }
        if (id == R.id.code_editor_action_save) {
            saveCurrentDocument(true);
            return true;
        }
        if (id == R.id.code_editor_action_share) {
            shareCurrentCode();
            return true;
        }
        if (id == R.id.code_editor_action_copy) {
            copyCurrentCode();
            return true;
        }
        if (id == R.id.code_editor_action_read_saf) {
            openWithSaf();
            return true;
        }
        if (id == R.id.code_editor_action_save_saf) {
            saveWithSaf();
            return true;
        }
        if (id == R.id.code_editor_action_exit) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onPause() {
        saveDraft();
        super.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (editor != null) {
            editor.refreshColorScheme();
        }
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            try {
                tts.stop();
                tts.shutdown();
            } catch (Throwable ignored) {
            }
            tts = null;
            ttsReady = false;
            pendingSpeech = null;
        }
        super.onDestroy();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_OPEN_DOCUMENT) {
            try {
                String text = readUri(uri);
                editor.setText(text);
                editor.setSelection(0);
                documentUri = uri;
                saveDraft();
            } catch (Throwable error) {
                Log.e(TAG, "read SAF document failed", error);
                toast(getString(R.string.code_editor_read_failed, messageOf(error)));
            }
            return;
        }
        if (requestCode == REQUEST_SAVE_DOCUMENT) {
            try {
                writeUri(uri, editor.getText().toString());
                documentUri = uri;
                saveDraft();
                toast(R.string.code_editor_saved_to);
            } catch (Throwable error) {
                Log.e(TAG, "write SAF document failed", error);
                toast(getString(R.string.code_editor_save_failed, messageOf(error)));
            }
        }
    }

    // ------------------------------------------------------------------ toolbar / key bars

    private void bindActionViews() {
        int[] ids = {
                R.id.code_editor_bar_select_all,
                R.id.code_editor_bar_clear,
                R.id.code_editor_bar_navigate,
                R.id.code_editor_bar_search,
                R.id.code_editor_bar_replace,
                R.id.code_editor_bar_jump,
                R.id.code_editor_bar_format,
                R.id.code_editor_bar_import_analysis,
                R.id.code_editor_bar_remove_comments,
                R.id.code_editor_bar_remove_blank_lines
        };
        View.OnClickListener listener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onBarAction(v.getId());
            }
        };
        for (int id : ids) {
            View view = findViewById(id);
            if (view != null) {
                view.setOnClickListener(listener);
            }
        }
    }

    private void bindSelectionActionViews() {
        int[] ids = {
                R.id.code_editor_sel_copy_selection,
                R.id.code_editor_sel_comment_lines,
                R.id.code_editor_sel_uncomment_lines,
                R.id.code_editor_sel_delete_lines,
                R.id.code_editor_sel_remove_comments,
                R.id.code_editor_sel_remove_blank_lines,
                R.id.code_editor_sel_speak,
                R.id.code_editor_sel_replace,
                R.id.code_editor_sel_uppercase,
                R.id.code_editor_sel_lowercase
        };
        View.OnClickListener listener = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                onSelectionAction(v.getId());
            }
        };
        for (int id : ids) {
            View view = findViewById(id);
            if (view != null) {
                view.setOnClickListener(listener);
            }
        }
    }

    private void bindSelectionMode() {
        normalBar = findViewById(R.id.code_editor_bar_normal);
        selectionBar = findViewById(R.id.code_editor_bar_selection);
        editor.v(new g() {
            @Override
            public void a(boolean selected, int start, int end) {
                showSelectionActions(selected && end > start);
            }
        });
        showSelectionActions(false);
    }

    private void showSelectionActions(boolean active) {
        if (selectionMode == active) {
            return;
        }
        selectionMode = active;
        if (normalBar != null) {
            normalBar.setVisibility(active ? View.GONE : View.VISIBLE);
        }
        if (selectionBar != null) {
            selectionBar.setVisibility(active ? View.VISIBLE : View.GONE);
        }
    }

    private void bindKeyViews() {
        LinearLayout container = findViewById(R.id.code_editor_symbol_container);
        if (container == null) {
            return;
        }
        container.removeAllViews();

        ImageView indent = new ImageView(this);
        indent.setImageResource(R.drawable.ic_code_editor_indent);
        indent.setColorFilter(ContextCompat.getColor(this, R.color.textColorPrimary));
        indent.setContentDescription(getString(R.string.code_editor_indent));
        indent.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        indent.setPadding(dp(4), dp(10), dp(4), dp(10));
        TypedValue ripple = new TypedValue();
        if (getTheme().resolveAttribute(
                android.R.attr.selectableItemBackgroundBorderless, ripple, true)) {
            indent.setBackgroundResource(ripple.resourceId);
        }
        indent.setLayoutParams(new LinearLayout.LayoutParams(dp(32), ViewGroup.LayoutParams.MATCH_PARENT));
        indent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                editor.indentSelectionOrInsertSpaces();
            }
        });
        container.addView(indent);

        for (final String token : SYMBOL_KEYS) {
            TextView key = new TextView(this, null, 0, R.style.CodeEditorKey);
            key.setText(token);
            key.setContentDescription(token);
            key.setLayoutParams(new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            key.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    insertSymbol(token);
                }
            });
            container.addView(key);
        }

        View paste = findViewById(R.id.code_editor_key_paste);
        if (paste != null) {
            paste.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    pasteClipboard();
                }
            });
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void onBarAction(int id) {
        if (id == R.id.code_editor_bar_select_all) {
            editor.selectAllText();
            showSelectionActions(true);
        } else if (id == R.id.code_editor_bar_clear) {
            editor.setText("");
            editor.setSelection(0);
            showSelectionActions(false);
        } else if (id == R.id.code_editor_bar_navigate) {
            showNavigationDialog();
        } else if (id == R.id.code_editor_bar_search) {
            editor.e1();
        } else if (id == R.id.code_editor_bar_replace) {
            showReplaceDialog();
        } else if (id == R.id.code_editor_bar_jump) {
            editor.g1();
        } else if (id == R.id.code_editor_bar_format) {
            editor.P();
            toast(R.string.code_editor_formatted);
        } else if (id == R.id.code_editor_bar_import_analysis) {
            analyzeImports();
        } else if (id == R.id.code_editor_bar_remove_comments) {
            editor.setText(stripLuaComments(editor.getText().toString()));
            editor.setSelection(0);
            toast(R.string.code_editor_comments_removed);
        } else if (id == R.id.code_editor_bar_remove_blank_lines) {
            editor.setText(removeBlankLines(editor.getText().toString()));
            editor.setSelection(0);
            toast(R.string.code_editor_blank_lines_removed);
        }
    }

    private void onSelectionAction(int id) {
        int start = editor.getSelectionStart();
        int end = editor.getSelectionEnd();
        if (start > end) {
            int swap = start;
            start = end;
            end = swap;
        }
        if (end <= start) {
            showSelectionActions(false);
            return;
        }
        String source = editor.getText().toString();
        if (id == R.id.code_editor_sel_copy_selection) {
            copySelectedCode(source, start, end);
            return;
        }
        if (id == R.id.code_editor_sel_comment_lines
                || id == R.id.code_editor_sel_uncomment_lines) {
            int firstStart = lineStartOffset(source, start);
            int lastEnd = lineEndWithNewline(source, end - 1);
            String block = source.substring(firstStart, lastEnd);
            String updated = id == R.id.code_editor_sel_comment_lines
                    ? commentSelectedLines(block) : uncommentSelectedLines(block);
            if (!updated.equals(block)) {
                replaceSourceRange(source, firstStart, lastEnd, updated,
                        firstStart + updated.length());
            }
            return;
        }
        if (id == R.id.code_editor_sel_delete_lines) {
            int firstStart = lineStartOffset(source, start);
            int lastEnd = lineEndWithNewline(source, end - 1);
            replaceSourceRange(source, firstStart, lastEnd, "", firstStart);
            return;
        }
        if (id == R.id.code_editor_sel_remove_comments) {
            editor.setText(stripLuaComments(source));
            editor.setSelection(0);
            showSelectionActions(false);
            return;
        }
        if (id == R.id.code_editor_sel_remove_blank_lines) {
            editor.setText(removeBlankLines(source));
            editor.setSelection(0);
            showSelectionActions(false);
            return;
        }
        if (id == R.id.code_editor_sel_speak) {
            speakSelection();
            return;
        }
        if (id == R.id.code_editor_sel_replace) {
            showReplaceSelectionDialog(source, start, end);
            return;
        }
        if (id == R.id.code_editor_sel_uppercase
                || id == R.id.code_editor_sel_lowercase) {
            String selected = source.substring(start, end);
            String converted = id == R.id.code_editor_sel_uppercase
                    ? selected.toUpperCase(Locale.ROOT)
                    : selected.toLowerCase(Locale.ROOT);
            if (!converted.equals(selected)) {
                replaceSourceRange(source, start, end, converted,
                        start + converted.length());
            }
        }
    }

    /**
     * Copy exactly the selected text to the clipboard. Never expand the range
     * to whole lines and do not change the editor text or selection.
     */
    private void copySelectedCode(String source, int start, int end) {
        if (start < 0 || end <= start || end > source.length()) {
            return;
        }
        String selected = source.substring(start, end);
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Lua code", selected));
            toast(R.string.copy_success);
        }
    }

    private void showReplaceSelectionDialog(final String source,
                                            final int start, final int end) {
        View content = LayoutInflater.from(this).inflate(
                R.layout.dialog_code_editor_replace_selection, null, false);
        final EditText input = content.findViewById(R.id.code_editor_selection_input);
        input.setText(source.substring(start, end));
        input.setSelection(input.getText().length());
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.code_editor_selection_replace_title)
                .setView(content)
                .setPositiveButton(android.R.string.ok, (dialog, which) -> {
                    String replacement = input.getText().toString();
                    replaceSourceRange(source, start, end, replacement,
                            start + replacement.length());
                })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void replaceSourceRange(String source, int start, int end,
                                    String replacement, int caret) {
        if (start < 0 || end < start || end > source.length()) {
            return;
        }
        String updated = source.substring(0, start) + replacement + source.substring(end);
        editor.setText(updated);
        editor.setSelection(Math.max(0, Math.min(caret, updated.length())));
        showSelectionActions(false);
    }

    private static int lineStartOffset(String source, int offset) {
        int position = Math.max(0, Math.min(offset, source.length()));
        if (position == 0) {
            return 0;
        }
        return source.lastIndexOf('\n', position - 1) + 1;
    }

    private static int lineEndWithNewline(String source, int offset) {
        int from = Math.max(0, Math.min(offset, Math.max(0, source.length() - 1)));
        int newline = source.indexOf('\n', from);
        return newline < 0 ? source.length() : newline + 1;
    }

    private static String commentSelectedLines(String block) {
        StringBuilder out = new StringBuilder(block.length() + 16);
        int index = 0;
        while (index < block.length()) {
            int newline = block.indexOf('\n', index);
            int lineEnd = newline < 0 ? block.length() : newline;
            String line = block.substring(index, lineEnd);
            int indent = 0;
            while (indent < line.length()) {
                char c = line.charAt(indent);
                if (c != ' ' && c != '\t') {
                    break;
                }
                indent++;
            }
            if (indent < line.length() && !line.startsWith("--", indent)) {
                out.append(line, 0, indent).append("--").append(line.substring(indent));
            } else {
                out.append(line);
            }
            if (newline < 0) {
                break;
            }
            out.append('\n');
            index = newline + 1;
        }
        return out.toString();
    }

    private static String uncommentSelectedLines(String block) {
        StringBuilder out = new StringBuilder(block.length());
        int index = 0;
        while (index < block.length()) {
            int newline = block.indexOf('\n', index);
            int lineEnd = newline < 0 ? block.length() : newline;
            String line = block.substring(index, lineEnd);
            int indent = 0;
            while (indent < line.length()) {
                char c = line.charAt(indent);
                if (c != ' ' && c != '\t') {
                    break;
                }
                indent++;
            }
            if (line.startsWith("--", indent)
                    && (indent + 2 >= line.length() || line.charAt(indent + 2) != '[')) {
                out.append(line, 0, indent).append(line.substring(indent + 2));
            } else {
                out.append(line);
            }
            if (newline < 0) {
                break;
            }
            out.append('\n');
            index = newline + 1;
        }
        return out.toString();
    }

    private void speakSelection() {
        String selected = editor.getSelectedText();
        if (selected == null || selected.trim().isEmpty()) {
            return;
        }
        if (tts == null) {
            pendingSpeech = selected;
            tts = new TextToSpeech(this, this::onTtsInit);
        } else if (ttsReady) {
            tts.speak(selected, TextToSpeech.QUEUE_FLUSH, null, "code-editor-selection");
        } else {
            pendingSpeech = selected;
        }
    }

    private void onTtsInit(int status) {
        if (status != TextToSpeech.SUCCESS || tts == null) {
            Log.w(TAG, "TextToSpeech init failed: " + status);
            ttsReady = false;
            pendingSpeech = null;
            return;
        }
        try {
            tts.setLanguage(Locale.getDefault());
            ttsReady = true;
            if (pendingSpeech != null) {
                tts.speak(pendingSpeech, TextToSpeech.QUEUE_FLUSH, null,
                        "code-editor-selection");
                pendingSpeech = null;
            }
        } catch (Throwable error) {
            Log.w(TAG, "TextToSpeech setup failed", error);
            ttsReady = false;
            pendingSpeech = null;
        }
    }

    private void insertSymbol(String token) {
        editor.B0("fun".equals(token) ? "function " : token);
        editor.requestEditorFocus();
    }

    // ------------------------------------------------------------------ editing actions

    private void showReplaceDialog() {
        View content = LayoutInflater.from(this).inflate(
                R.layout.dialog_code_editor_replace, null, false);
        final EditText find = content.findViewById(R.id.code_editor_replace_find);
        final EditText replace = content.findViewById(R.id.code_editor_replace_with);
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.code_editor_replace)
                .setView(content)
                .setPositiveButton(R.string.code_editor_replace_all,
                        (dialog, which) -> {
                            String needle = find.getText().toString();
                            if (needle.isEmpty()) {
                                toast(R.string.code_editor_nothing_to_replace);
                                return;
                            }
                            String source = editor.getText().toString();
                            int count = countOccurrences(source, needle);
                            String replacement = replace.getText().toString();
                            editor.setText(source.replace(needle, replacement));
                            editor.setSelection(0);
                            toast(getString(R.string.code_editor_replaced, count));
                        })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void showNavigationDialog() {
        final String source = editor.getText().toString();
        String[] lines = source.split("\n", -1);
        Pattern function = Pattern.compile(
                "^\\s*(?:local\\s+)?function\\s+([\\p{L}\\p{N}_.:]+)");
        final List<String> labels = new ArrayList<>();
        final List<Integer> lineIndexes = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            Matcher matcher = function.matcher(lines[i]);
            if (matcher.find()) {
                labels.add(getString(R.string.code_editor_navigation_item,
                        i + 1, matcher.group(1)));
                lineIndexes.add(i);
            }
        }
        if (labels.isEmpty()) {
            toast(R.string.code_editor_no_functions);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.code_editor_navigate)
                .setItems(labels.toArray(new CharSequence[0]), (dialog, which) -> {
                    editor.Y0(lineIndexes.get(which));
                    editor.requestEditorFocus();
                })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void analyzeImports() {
        if (importAnalyzing || preparing) {
            return;
        }
        final String source = editor.getText().toString();
        if (source.trim().isEmpty()) {
            toast(R.string.code_editor_no_imports);
            return;
        }
        importAnalyzing = true;
        final Context appContext = getApplicationContext();
        final androidx.appcompat.app.AlertDialog progress =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(R.string.code_editor_imports_title)
                        .setMessage(R.string.code_editor_imports_analyzing)
                        .setCancelable(false)
                        .show();
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<String> found = null;
                Throwable failure = null;
                try {
                    found = CodeEditorImportAnalyzer.analyze(appContext, source);
                } catch (Throwable error) {
                    failure = error;
                }
                final List<String> candidates = found;
                final Throwable finalFailure = failure;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        importAnalyzing = false;
                        try {
                            if (progress.isShowing()) {
                                progress.dismiss();
                            }
                        } catch (Throwable ignored) {
                        }
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (finalFailure != null) {
                            Log.e(TAG, "import analysis failed", finalFailure);
                            toast(getString(R.string.code_editor_imports_failed,
                                    messageOf(finalFailure)));
                            return;
                        }
                        if (candidates == null || candidates.isEmpty()) {
                            toast(R.string.code_editor_no_imports);
                            return;
                        }
                        showImportSuggestions(candidates);
                    }
                });
            }
        }, "code-editor-import-analysis").start();
    }

    private void showImportSuggestions(final List<String> candidates) {
        final String[] items = candidates.toArray(new String[0]);
        final boolean[] checked = new boolean[items.length];
        for (int i = 0; i < items.length; i++) {
            int sameSimpleName = 0;
            String simple = simpleNameOfClass(items[i]);
            for (String item : items) {
                if (simple.equals(simpleNameOfClass(item))) {
                    sameSimpleName++;
                }
            }
            // A unique match can be pre-checked. Ambiguous simple names (for example the
            // three AlertDialog variants in the runtime) must be chosen by the user.
            checked[i] = sameSimpleName == 1;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(getString(R.string.code_editor_imports_title)
                        + " · " + getString(R.string.code_editor_imports_summary, items.length))
                .setMultiChoiceItems(items, checked,
                        (dialog, which, isChecked) -> checked[which] = isChecked)
                .setPositiveButton(R.string.action_import, (dialog, which) -> {
                    int count = 0;
                    StringBuilder block = new StringBuilder();
                    for (int i = 0; i < items.length; i++) {
                        if (!checked[i]) {
                            continue;
                        }
                        if (count > 0) {
                            block.append('\n');
                        }
                        block.append("import \"").append(items[i]).append('"');
                        count++;
                    }
                    if (count == 0) {
                        toast(R.string.code_editor_imports_none_selected);
                        return;
                    }
                    editor.insertImportBlock(block.toString());
                    saveDraft();
                    toast(getString(R.string.code_editor_imports_added, count));
                })
                .setNeutralButton(android.R.string.copy, (dialog, which) -> {
                    StringBuilder block = new StringBuilder();
                    for (int i = 0; i < items.length; i++) {
                        if (!checked[i]) {
                            continue;
                        }
                        if (block.length() > 0) {
                            block.append('\n');
                        }
                        block.append("import \"").append(items[i]).append('"');
                    }
                    if (block.length() == 0) {
                        toast(R.string.code_editor_imports_none_selected);
                        return;
                    }
                    ClipboardManager clipboard =
                            (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                    if (clipboard != null) {
                        clipboard.setPrimaryClip(
                                ClipData.newPlainText("Lua imports", block.toString()));
                        toast(R.string.copy_success);
                    }
                })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private static String simpleNameOfClass(String fullName) {
        int sep = Math.max(fullName.lastIndexOf('.'), fullName.lastIndexOf('$'));
        return sep < 0 ? fullName : fullName.substring(sep + 1);
    }

    /** Removes Lua comments outside quoted strings while preserving line breaks. */
    private static String stripLuaComments(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int i = 0;
        int n = source.length();
        char quote = 0;
        int longStringEquals = -1;
        int longCommentEquals = -1;
        while (i < n) {
            char c = source.charAt(i);
            if (longCommentEquals >= 0) {
                if (c == ']' && matchesLongClose(source, i, longCommentEquals)) {
                    i += longCommentEquals + 2;
                    longCommentEquals = -1;
                } else {
                    if (c == '\n') {
                        out.append('\n');
                    }
                    i++;
                }
                continue;
            }
            if (longStringEquals >= 0) {
                if (c == ']' && matchesLongClose(source, i, longStringEquals)) {
                    int end = i + longStringEquals + 2;
                    out.append(source, i, end);
                    i = end;
                    longStringEquals = -1;
                } else {
                    out.append(c);
                    i++;
                }
                continue;
            }
            if (quote != 0) {
                out.append(c);
                if (c == '\\' && i + 1 < n) {
                    out.append(source.charAt(i + 1));
                    i += 2;
                    continue;
                }
                if (c == quote) {
                    quote = 0;
                }
                i++;
                continue;
            }
            if (c == '"' || c == '\'') {
                quote = c;
                out.append(c);
                i++;
                continue;
            }
            if (c == '[') {
                int equals = longBracketOpen(source, i);
                if (equals >= 0) {
                    longStringEquals = equals;
                    int end = i + equals + 2;
                    out.append(source, i, end);
                    i = end;
                    continue;
                }
            }
            if (c == '-' && i + 1 < n && source.charAt(i + 1) == '-') {
                int equals = longBracketOpen(source, i + 2);
                if (equals >= 0) {
                    longCommentEquals = equals;
                    i += equals + 4;
                    continue;
                }
                while (out.length() > 0) {
                    char last = out.charAt(out.length() - 1);
                    if (last == ' ' || last == '\t') {
                        out.setLength(out.length() - 1);
                    } else {
                        break;
                    }
                }
                i += 2;
                while (i < n && source.charAt(i) != '\n' && source.charAt(i) != '\r') {
                    i++;
                }
                continue;
            }
            out.append(c);
            i++;
        }
        return out.toString();
    }

    private static int longBracketOpen(String source, int position) {
        if (position >= source.length() || source.charAt(position) != '[') {
            return -1;
        }
        int i = position + 1;
        while (i < source.length() && source.charAt(i) == '=') {
            i++;
        }
        return i < source.length() && source.charAt(i) == '[' ? i - position - 1 : -1;
    }

    private static boolean matchesLongClose(String source, int position, int equals) {
        if (position + equals + 1 >= source.length()) {
            return false;
        }
        for (int i = 1; i <= equals; i++) {
            if (source.charAt(position + i) != '=') {
                return false;
            }
        }
        return source.charAt(position + equals + 1) == ']';
    }

    private static String removeBlankLines(String source) {
        String[] lines = source.split("\n", -1);
        StringBuilder out = new StringBuilder(source.length());
        for (String line : lines) {
            if (line.trim().isEmpty()) {
                continue;
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        return out.toString();
    }

    private static int countOccurrences(String source, String needle) {
        if (needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int from = 0;
        while (true) {
            int at = source.indexOf(needle, from);
            if (at < 0) {
                return count;
            }
            count++;
            from = at + needle.length();
        }
    }

    // ------------------------------------------------------------------ snippets bottom sheet

    private List<SnippetCategory> loadSnippets() throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (InputStream in = getAssets().open("code_editor/snippets.json")) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
        }
        JSONArray root = new JSONArray(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        List<SnippetCategory> result = new ArrayList<>();
        for (int i = 0; i < root.length(); i++) {
            JSONObject groupJson = root.getJSONObject(i);
            SnippetCategory category = new SnippetCategory();
            category.title = groupJson.getString("title");
            JSONArray items = groupJson.getJSONArray("items");
            for (int j = 0; j < items.length(); j++) {
                JSONObject itemJson = items.getJSONObject(j);
                SnippetItem item = new SnippetItem();
                item.title = itemJson.getString("title");
                item.code = itemJson.getString("code");
                category.items.add(item);
            }
            result.add(category);
        }
        return result;
    }

    private void showSnippetSheet() {
        if (snippets == null) {
            try {
                snippets = loadSnippets();
            } catch (Throwable error) {
                Log.e(TAG, "load snippets failed", error);
                toast(getString(R.string.code_editor_snippet_load_failed, messageOf(error)));
                return;
            }
        }
        if (snippets.isEmpty()) {
            toast(R.string.code_editor_snippet_empty);
            return;
        }

        final BottomSheetDialog dialog = new BottomSheetDialog(this);
        View sheet = LayoutInflater.from(this).inflate(
                R.layout.code_snippet_sheet, null, false);
        ExpandableListView list = sheet.findViewById(R.id.code_snippet_list);
        final SnippetAdapter adapter = new SnippetAdapter(snippets);
        list.setAdapter(adapter);
        list.setOnGroupClickListener((parent, v, groupPosition, id) -> {
            if (parent.isGroupExpanded(groupPosition)) {
                parent.collapseGroup(groupPosition);
            } else {
                parent.expandGroup(groupPosition);
            }
            adapter.notifyDataSetChanged();
            return true;
        });
        list.setOnChildClickListener((parent, v, groupPosition, childPosition, id) -> {
            SnippetItem item = snippets.get(groupPosition).items.get(childPosition);
            editor.B0(item.code);
            saveDraft();
            toast(getString(R.string.code_editor_inserted, item.title));
            dialog.dismiss();
            return true;
        });

        dialog.setContentView(sheet);
        int height = Math.max(240,
                (int) (getResources().getDisplayMetrics().heightPixels * 0.8f));
        View parent = (View) sheet.getParent();
        ViewGroup.LayoutParams params = parent.getLayoutParams();
        if (params != null) {
            params.height = height;
            parent.setLayoutParams(params);
        }
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
        BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(parent);
        behavior.setPeekHeight(height);
        behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    private final class SnippetAdapter extends BaseExpandableListAdapter {
        private final List<SnippetCategory> groups;

        SnippetAdapter(List<SnippetCategory> groups) {
            this.groups = groups;
        }

        @Override
        public int getGroupCount() {
            return groups.size();
        }

        @Override
        public int getChildrenCount(int groupPosition) {
            return groups.get(groupPosition).items.size();
        }

        @Override
        public SnippetCategory getGroup(int groupPosition) {
            return groups.get(groupPosition);
        }

        @Override
        public SnippetItem getChild(int groupPosition, int childPosition) {
            return groups.get(groupPosition).items.get(childPosition);
        }

        @Override
        public long getGroupId(int groupPosition) {
            return groupPosition;
        }

        @Override
        public long getChildId(int groupPosition, int childPosition) {
            return childPosition;
        }

        @Override
        public boolean hasStableIds() {
            return false;
        }

        @Override
        public View getGroupView(int groupPosition, boolean isExpanded,
                                 View convertView, ViewGroup parent) {
            SnippetGroupHolder holder;
            if (convertView == null) {
                convertView = LayoutInflater.from(CodeEditorActivity.this)
                        .inflate(R.layout.item_code_snippet_group, parent, false);
                holder = new SnippetGroupHolder(convertView);
                convertView.setTag(holder);
            } else {
                holder = (SnippetGroupHolder) convertView.getTag();
            }
            holder.title.setText(getGroup(groupPosition).title);
            holder.arrow.setRotation(isExpanded ? 180f : 0f);
            return convertView;
        }

        @Override
        public View getChildView(int groupPosition, int childPosition,
                                 boolean isLastChild, View convertView, ViewGroup parent) {
            TextView title;
            if (convertView == null) {
                convertView = LayoutInflater.from(CodeEditorActivity.this)
                        .inflate(R.layout.item_code_snippet_child, parent, false);
            }
            title = (TextView) convertView;
            title.setText(getChild(groupPosition, childPosition).title);
            return convertView;
        }

        @Override
        public boolean isChildSelectable(int groupPosition, int childPosition) {
            return true;
        }
    }

    private static final class SnippetGroupHolder {
        final ImageView arrow;
        final TextView title;

        SnippetGroupHolder(View view) {
            arrow = view.findViewById(R.id.code_snippet_group_arrow);
            title = view.findViewById(R.id.code_snippet_group_title);
        }
    }

    private static final class SnippetCategory {
        String title;
        final List<SnippetItem> items = new ArrayList<>();
    }

    private static final class SnippetItem {
        String title;
        String code;
    }

    // ------------------------------------------------------------------ run with DEX warehouse

    private void runCode() {
        if (preparing) {
            return;
        }
        final String code = editor.getText().toString();
        saveDraft();
        preparing = true;
        invalidateOptionsMenu();
        final Context appContext = getApplicationContext();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    CodeEditorWorkspace.prepare(appContext, code);
                    final File workspace = CodeEditorWorkspace.getDir(appContext);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            preparing = false;
                            invalidateOptionsMenu();
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            startActivity(FusionActivity.getIntent(
                                    CodeEditorActivity.this,
                                    workspace.getAbsolutePath(), "main"));
                        }
                    });
                } catch (final Throwable error) {
                    Log.e(TAG, "prepare run workspace failed", error);
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            preparing = false;
                            invalidateOptionsMenu();
                            if (isFinishing() || isDestroyed()) {
                                return;
                            }
                            new MaterialAlertDialogBuilder(CodeEditorActivity.this)
                                    .setTitle(R.string.code_editor_title)
                                    .setMessage(getString(
                                            R.string.code_editor_prepare_failed,
                                            messageOf(error)))
                                    .setPositiveButton(android.R.string.ok, null)
                                    .show();
                        }
                    });
                }
            }
        }, "fa2-code-editor-run").start();
    }

    // ------------------------------------------------------------------ save / share / SAF

    private String readDraft() {
        try {
            if (draftFile != null && draftFile.isFile()) {
                return new String(readFile(draftFile), StandardCharsets.UTF_8);
            }
        } catch (Throwable error) {
            Log.w(TAG, "read draft failed", error);
        }
        return "";
    }

    private void saveDraft() {
        if (draftFile == null || editor == null) {
            return;
        }
        try {
            writeFile(draftFile, editor.getText().toString());
        } catch (Throwable error) {
            Log.w(TAG, "save draft failed", error);
        }
    }

    private void saveCurrentDocument(boolean showToast) {
        String code = editor.getText().toString();
        try {
            writeFile(draftFile, code);
            if (documentUri != null) {
                writeUri(documentUri, code);
                if (showToast) {
                    toast(R.string.code_editor_saved_to);
                }
            } else if (showToast) {
                toast(R.string.code_editor_saved);
            }
        } catch (Throwable error) {
            Log.e(TAG, "save failed", error);
            toast(getString(R.string.code_editor_save_failed, messageOf(error)));
        }
    }

    private void shareCurrentCode() {
        String code = editor.getText().toString();
        if (code.isEmpty()) {
            toast(R.string.code_editor_share_empty);
            return;
        }
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, code);
        startActivity(Intent.createChooser(share, getString(R.string.code_editor_share)));
    }

    private void copyCurrentCode() {
        String code = editor.getText().toString();
        if (code.isEmpty()) {
            toast(R.string.code_editor_share_empty);
            return;
        }
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Lua code", code));
            toast(R.string.copy_success);
        }
    }

    private void pasteClipboard() {
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()
                || clipboard.getPrimaryClip() == null
                || clipboard.getPrimaryClip().getItemCount() == 0) {
            return;
        }
        CharSequence text = clipboard.getPrimaryClip().getItemAt(0)
                .coerceToText(this);
        if (text != null && text.length() > 0) {
            editor.B0(text.toString());
            editor.requestEditorFocus();
        }
    }

    private void openWithSaf() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        startActivityForResult(intent, REQUEST_OPEN_DOCUMENT);
    }

    private void saveWithSaf() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, "code.lua");
        startActivityForResult(intent, REQUEST_SAVE_DOCUMENT);
    }

    private String readUri(Uri uri) throws Exception {
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new IllegalStateException("cannot open input stream");
            }
            return new String(readAll(in), StandardCharsets.UTF_8);
        }
    }

    private void writeUri(Uri uri, String text) throws Exception {
        try (java.io.OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
            if (out == null) {
                throw new IllegalStateException("cannot open output stream");
            }
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
        }
    }

    private static byte[] readFile(File file) throws Exception {
        try (FileInputStream in = new FileInputStream(file)) {
            return readAll(in);
        }
    }

    private static void writeFile(File file, String text) throws Exception {
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()
                && !parent.isDirectory()) {
            throw new IllegalStateException("cannot create directory: " + parent);
        }
        try (FileOutputStream out = new FileOutputStream(file, false)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static byte[] readAll(InputStream in) throws Exception {
        try (InputStream input = in) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            return bytes.toByteArray();
        }
    }

    private static String messageOf(Throwable error) {
        if (error == null) {
            return "";
        }
        String message = error.getMessage();
        return message == null || message.isEmpty()
                ? error.getClass().getSimpleName() : message;
    }

    private void toast(int stringRes) {
        Toast.makeText(this, stringRes, Toast.LENGTH_SHORT).show();
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
