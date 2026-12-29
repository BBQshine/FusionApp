package net.fusionapp.ui.fragment.manual;

import android.app.Dialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextWatcher;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.fusionapp.R;
import net.fusionapp.ui.fragment.tools.CodeEditorActivity;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

/**
 * Offline code manual reader restored for the Tools page. The source zip lives in
 * assets/manual/code.zip and is extracted and parsed when this page opens. Supports full-text
 * search (title/body/category) and category chips; clicking an entry opens it in the tool code
 * editor. The My page keeps the separate IDE 教学手册 (LuaManualActivity).
 */
public class CodeManualActivity extends net.fusionapp.a {

    private static final String TAG = "FA2Manual";
    private static final Set<String> LUA_KEYWORDS = new HashSet<>(Arrays.asList(
            "and", "break", "do", "else", "elseif", "end", "false", "for", "function",
            "goto", "if", "in", "local", "nil", "not", "or", "repeat", "return", "then",
            "true", "until", "while"));

    private EditText searchView;
    private LinearLayout categoryView;
    private TextView countView;
    private TextView emptyView;
    private View loadingView;
    private RecyclerView listView;
    private ManualAdapter adapter;

    private final List<LuaManualRepository.ManualEntry> allEntries = new ArrayList<>();
    private final List<String> categories = new ArrayList<>();
    private String selectedCategory;
    private String query = "";
    private boolean loaded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        setContentView(R.layout.activity_lua_manual);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.tool_manual);
        setSupportActionBar(toolbar);

        searchView = findViewById(R.id.manual_search);
        categoryView = findViewById(R.id.manual_categories);
        countView = findViewById(R.id.manual_count);
        emptyView = findViewById(R.id.manual_empty);
        loadingView = findViewById(R.id.manual_loading);
        listView = findViewById(R.id.manual_list);

        listView.setLayoutManager(new LinearLayoutManager(this));
        listView.setItemAnimator(null);
        adapter = new ManualAdapter();
        listView.setAdapter(adapter);

        searchView.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT);
                applyFilter();
            }
        });
        searchView.clearFocus();
        startLoad();
    }

    private void startLoad() {
        loadingView.setVisibility(View.VISIBLE);
        listView.setVisibility(View.GONE);
        emptyView.setVisibility(View.GONE);
        countView.setVisibility(View.GONE);

        final Context appContext = getApplicationContext();
        final File targetDir = new File(appContext.getCacheDir(), "lua_manual");
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<LuaManualRepository.ManualEntry> result = null;
                String error = null;
                try {
                    result = LuaManualRepository.load(appContext, targetDir);
                } catch (Throwable t) {
                    Log.e(TAG, "load manual failed", t);
                    error = t.getMessage() == null ? t.toString() : t.getMessage();
                }
                final List<LuaManualRepository.ManualEntry> loadedEntries = result;
                final String loadedError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (loadedEntries == null) {
                            showError(loadedError);
                        } else {
                            onManualLoaded(loadedEntries);
                        }
                    }
                });
            }
        }, "lua-manual-loader").start();
    }

    private void onManualLoaded(List<LuaManualRepository.ManualEntry> entries) {
        allEntries.clear();
        allEntries.addAll(entries);
        loaded = true;

        Set<String> uniqueCategories = new LinkedHashSet<>();
        for (LuaManualRepository.ManualEntry entry : entries) {
            uniqueCategories.add(entry.category);
        }
        categories.clear();
        categories.addAll(uniqueCategories);

        loadingView.setVisibility(View.GONE);
        countView.setVisibility(View.VISIBLE);
        setupCategoryChips();
        applyFilter();
    }

    private void showError(String error) {
        loadingView.setVisibility(View.GONE);
        listView.setVisibility(View.GONE);
        countView.setVisibility(View.GONE);
        emptyView.setVisibility(View.VISIBLE);
        String message = getString(R.string.lua_manual_load_failed);
        if (error != null && !error.isEmpty()) {
            message = message + "\n" + error;
        }
        emptyView.setText(message);
    }

    private void setupCategoryChips() {
        categoryView.removeAllViews();
        selectedCategory = null;
        addCategoryChip(getString(R.string.lua_manual_all), null);
        for (String category : categories) {
            addCategoryChip(LuaManualRepository.categoryLabel(category), category);
        }
    }

    private void addCategoryChip(String label, final String category) {
        TextView chip = new TextView(this);
        chip.setText(label);
        chip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        chip.setGravity(Gravity.CENTER);
        chip.setPadding(dp(14), dp(7), dp(14), dp(7));
        chip.setTag(category);
        styleChip(chip, category == null);
        chip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                selectCategory(category);
            }
        });
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(8);
        categoryView.addView(chip, lp);
    }

    private void selectCategory(String category) {
        if (Objects.equals(selectedCategory, category)) {
            return;
        }
        selectedCategory = category;
        for (int i = 0; i < categoryView.getChildCount(); i++) {
            View child = categoryView.getChildAt(i);
            if (child instanceof TextView) {
                styleChip((TextView) child, Objects.equals(child.getTag(), selectedCategory));
            }
        }
        applyFilter();
    }

    private void styleChip(TextView chip, boolean selected) {
        GradientDrawable background = new GradientDrawable();
        background.setColor(ContextCompat.getColor(this,
                selected ? R.color.tool_icon_tint : R.color.tool_card_background));
        background.setCornerRadius(dp(16));
        chip.setBackground(background);
        chip.setTextColor(selected ? Color.WHITE
                : ContextCompat.getColor(this, R.color.tool_label));
    }

    private void applyFilter() {
        if (!loaded) {
            return;
        }
        List<LuaManualRepository.ManualEntry> result = new ArrayList<>();
        for (LuaManualRepository.ManualEntry entry : allEntries) {
            if (selectedCategory != null && !selectedCategory.equals(entry.category)) {
                continue;
            }
            if (!query.isEmpty() && !entry.searchText.contains(query)) {
                continue;
            }
            result.add(entry);
        }
        adapter.submit(result);
        countView.setVisibility(View.VISIBLE);
        countView.setText(query.isEmpty()
                ? getString(R.string.lua_manual_count, result.size())
                : getString(R.string.lua_manual_found, result.size()));
        if (result.isEmpty()) {
            listView.setVisibility(View.GONE);
            emptyView.setVisibility(View.VISIBLE);
            emptyView.setText(R.string.lua_manual_empty);
        } else {
            emptyView.setVisibility(View.GONE);
            listView.setVisibility(View.VISIBLE);
            listView.scrollToPosition(0);
        }
    }

    private int dp(int value) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value,
                getResources().getDisplayMetrics()));
    }

    private final class ManualAdapter extends RecyclerView.Adapter<ManualViewHolder> {

        private List<LuaManualRepository.ManualEntry> items = new ArrayList<>();

        void submit(List<LuaManualRepository.ManualEntry> entries) {
            items = new ArrayList<>(entries);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ManualViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_lua_manual_entry, parent, false);
            return new ManualViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ManualViewHolder holder, int position) {
            final LuaManualRepository.ManualEntry entry = items.get(position);
            holder.title.setText(entry.title);
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openCodeForTest(entry);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static final class ManualViewHolder extends RecyclerView.ViewHolder {
        final TextView title;

        ManualViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.manual_entry_title);
        }
    }

    /** Manual entries open in the Tools code editor so their code can be edited and run. */
    private void openCodeForTest(LuaManualRepository.ManualEntry entry) {
        startActivity(CodeEditorActivity.manualTestIntent(this, entry.content));
    }

    private void showCodeDialog(final LuaManualRepository.ManualEntry entry) {
        final Dialog dialog = new Dialog(this);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_lua_manual_code);
        dialog.setCanceledOnTouchOutside(true);

        TextView title = dialog.findViewById(R.id.manual_dialog_title);
        TextView copy = dialog.findViewById(R.id.manual_dialog_copy);
        TextView lineNumbers = dialog.findViewById(R.id.manual_dialog_line_numbers);
        TextView code = dialog.findViewById(R.id.manual_dialog_code);

        title.setText(entry.title);
        lineNumbers.setText(buildLineNumbers(entry.content));
        code.setHorizontallyScrolling(true);
        code.setText(highlightLua(entry.content));
        copy.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyText(entry.content);
            }
        });

        Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(0.55f);
        }
        dialog.show();
        if (window != null) {
            WindowManager.LayoutParams lp = window.getAttributes();
            lp.gravity = Gravity.BOTTOM;
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = (int) (getResources().getDisplayMetrics().heightPixels * 0.85f);
            window.setAttributes(lp);
        }
    }

    private void copyText(String text) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("Lua code", text));
            Toast.makeText(this, R.string.lua_manual_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private static String buildLineNumbers(String code) {
        int lines = code.split("\n", -1).length;
        StringBuilder result = new StringBuilder();
        for (int i = 1; i <= lines; i++) {
            if (i > 1) {
                result.append('\n');
            }
            result.append(i);
        }
        return result.toString();
    }

    private CharSequence highlightLua(String code) {
        SpannableStringBuilder result = new SpannableStringBuilder(code);
        int keywordColor = ContextCompat.getColor(this, R.color.syntax_keyword);
        int stringColor = ContextCompat.getColor(this, R.color.syntax_string);
        int commentColor = ContextCompat.getColor(this, R.color.syntax_comment);
        int numberColor = ContextCompat.getColor(this, R.color.syntax_number);
        int length = code.length();
        int i = 0;
        while (i < length) {
            char c = code.charAt(i);
            if (c == '-' && i + 1 < length && code.charAt(i + 1) == '-') {
                int end;
                if (i + 3 < length && code.charAt(i + 2) == '['
                        && code.charAt(i + 3) == '[') {
                    end = code.indexOf("]]", i + 4);
                    end = end < 0 ? length : end + 2;
                } else {
                    end = code.indexOf('\n', i + 2);
                    end = end < 0 ? length : end;
                }
                result.setSpan(new ForegroundColorSpan(commentColor), i, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = end;
            } else if (c == '"' || c == '\'') {
                int j = i + 1;
                while (j < length) {
                    char d = code.charAt(j);
                    if (d == '\\') {
                        j += 2;
                        continue;
                    }
                    if (d == c) {
                        j++;
                        break;
                    }
                    if (d == '\n') {
                        break;
                    }
                    j++;
                }
                j = Math.min(j, length);
                result.setSpan(new ForegroundColorSpan(stringColor), i, j,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = j;
            } else if (c == '[' && i + 1 < length && code.charAt(i + 1) == '[') {
                int end = code.indexOf("]]", i + 2);
                end = end < 0 ? length : end + 2;
                result.setSpan(new ForegroundColorSpan(stringColor), i, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = end;
            } else if (Character.isLetter(c) || c == '_') {
                int j = i + 1;
                while (j < length && (Character.isLetterOrDigit(code.charAt(j))
                        || code.charAt(j) == '_')) {
                    j++;
                }
                String word = code.substring(i, j);
                if (LUA_KEYWORDS.contains(word)) {
                    result.setSpan(new ForegroundColorSpan(keywordColor), i, j,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
                i = j;
            } else if (Character.isDigit(c)) {
                int j = i + 1;
                while (j < length) {
                    char d = code.charAt(j);
                    if (Character.isDigit(d) || d == '.' || d == 'x' || d == 'X'
                            || (d >= 'a' && d <= 'f') || (d >= 'A' && d <= 'F')) {
                        j++;
                    } else {
                        break;
                    }
                }
                result.setSpan(new ForegroundColorSpan(numberColor), i, j,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                i = j;
            } else {
                i++;
            }
        }
        return result;
    }
}
