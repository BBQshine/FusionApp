package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import net.fusionapp.R;
import net.fusionapp.ui.view.luaeditor.QuickFunctionActions;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Editor for the project code editor's bottom quick-function bar.
 *
 * <p>Configuration consists of ordered groups of items. The "默认" group is
 * resident and always present. A newly created group is inserted at index 0
 * (leftmost tab) and immediately becomes the active group used by the code
 * editor. Each item has a displayed title and independent short-press and
 * long-press actions. All edits persist immediately.</p>
 */
public final class EditQuickFunctionBarActivity extends AppCompatActivity {

    private static final int REQUEST_EXPORT_CONFIG = 0x51A1;
    private static final int REQUEST_IMPORT_CONFIG = 0x51A2;
    private static final int MAX_IMPORT_BYTES = 512 * 1024;
    private static final int MENU_ADD_GROUP = 1;
    private static final int MENU_IMPORT = 2;
    private static final int MENU_EXPORT = 3;
    private static final int MENU_RESET = 4;

    private QuickFunctionBarStore.Config mConfig;
    private QuickFunctionBarStore.Group mCurrentGroup;
    private ArrayList<QuickFunctionBarStore.Item> mItems;
    private QuickEditAdapter mAdapter;
    private RecyclerView mList;
    private TextView mCount;
    private TextView mEmpty;
    private TextView mGroupLabel;
    private HorizontalScrollView mGroupsScroll;
    private LinearLayout mGroupTabs;
    private ItemTouchHelper mTouchHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        net.fusionapp.c.d.b().d(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_quick_functions);
        applySystemBars();
        mList = (RecyclerView) findViewById(R.id.quick_edit_list);
        mCount = (TextView) findViewById(R.id.quick_edit_count);
        mEmpty = (TextView) findViewById(R.id.quick_edit_empty);
        mGroupLabel = (TextView) findViewById(R.id.quick_edit_group_label);
        mGroupsScroll = (HorizontalScrollView) findViewById(R.id.quick_edit_groups_scroll);
        mGroupTabs = (LinearLayout) findViewById(R.id.quick_edit_group_tabs);
        mConfig = QuickFunctionBarStore.loadConfig(this);
        QuickFunctionBarStore.normalize(mConfig);
        mCurrentGroup = QuickFunctionBarStore.activeGroup(mConfig);
        mItems = mCurrentGroup.items;
        mList.setLayoutManager(new LinearLayoutManager(this));
        mList.setHasFixedSize(false);
        mAdapter = new QuickEditAdapter();
        mList.setAdapter(mAdapter);
        mTouchHelper = new ItemTouchHelper(new ReorderCallback());
        mTouchHelper.attachToRecyclerView(mList);
        findViewById(R.id.quick_edit_back).setOnClickListener(v -> finish());
        findViewById(R.id.quick_edit_add).setOnClickListener(v -> showItemDialog(-1));
        findViewById(R.id.quick_edit_more).setOnClickListener(this::showOverflow);
        renderState();
    }

    private void applySystemBars() {
        boolean dark = false;
        try {
            dark = net.fusionapp.g.j.a.c(this);
        } catch (Throwable ignored) {
        }
        Window window = getWindow();
        int background = getColor(R.color.windowBackground);
        window.setStatusBarColor(background);
        window.setNavigationBarColor(background);
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        } else {
            flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        }
        decor.setSystemUiVisibility(flags);
    }

    private void renderState() {
        if (mCurrentGroup == null) {
            mCurrentGroup = QuickFunctionBarStore.activeGroup(mConfig);
        }
        mItems = mCurrentGroup.items;
        mAdapter.notifyDataSetChanged();
        mCount.setText("共 " + mItems.size() + " 项");
        mGroupLabel.setText("当前分组：" + mCurrentGroup.name
                + (mCurrentGroup.builtIn ? "（常驻）" : ""));
        mEmpty.setVisibility(mItems.isEmpty() ? View.VISIBLE : View.GONE);
        mList.setVisibility(mItems.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        rebuildGroupTabs();
    }

    private void rebuildGroupTabs() {
        mGroupTabs.removeAllViews();
        int accent = getColor(R.color.colorAccent);
        int normal = getColor(R.color.textColorSecondary);
        View selectedTab = null;
        for (final QuickFunctionBarStore.Group group : mConfig.groups) {
            final boolean selected = group == mCurrentGroup;
            final LinearLayout tab = new LinearLayout(this);
            tab.setOrientation(LinearLayout.VERTICAL);
            tab.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
            tab.setPadding(dp(16), dp(7), dp(16), 0);
            tab.setBackgroundResource(android.R.drawable.list_selector_background);
            tab.setClickable(true);
            tab.setFocusable(true);
            TextView name = new TextView(this);
            name.setText(group.name);
            name.setTextSize(15f);
            name.setTextColor(selected ? accent : normal);
            name.setTypeface(name.getTypeface(),
                    selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
            name.setSingleLine(true);
            tab.addView(name, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            View underline = new View(this);
            underline.setBackgroundColor(selected ? accent : 0x00000000);
            LinearLayout.LayoutParams lineLp = new LinearLayout.LayoutParams(dp(44), dp(3));
            lineLp.topMargin = dp(8);
            tab.addView(underline, lineLp);
            if (selected) {
                tab.setContentDescription("当前分组：" + group.name);
            } else {
                tab.setContentDescription("切换到分组：" + group.name);
            }
            tab.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (mCurrentGroup != group) {
                        mConfig.activeGroupId = group.id;
                        mCurrentGroup = group;
                        mItems = group.items;
                        saveConfig();
                        renderState();
                    }
                }
            });
            tab.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    showGroupMenu(group, v);
                    return true;
                }
            });
            mGroupTabs.addView(tab, new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.MATCH_PARENT));
            if (selected) {
                selectedTab = tab;
            }
        }
        final View targetTab = selectedTab;
        mGroupsScroll.post(new Runnable() {
            @Override
            public void run() {
                if (targetTab != null) {
                    int target = Math.max(0, targetTab.getLeft() - dp(16));
                    mGroupsScroll.smoothScrollTo(target, 0);
                }
            }
        });
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private boolean saveConfig() {
        boolean ok = QuickFunctionBarStore.saveConfig(this, mConfig);
        if (!ok) {
            Toast.makeText(this, "保存快捷功能栏失败", Toast.LENGTH_SHORT).show();
        }
        return ok;
    }

    private String validateTitle(String value, int editIndex) {
        if (value == null || value.isEmpty()) {
            return "请输入标题";
        }
        if (value.length() > QuickFunctionBarStore.MAX_LENGTH) {
            return "最多 " + QuickFunctionBarStore.MAX_LENGTH + " 个字符";
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "标题不支持换行";
        }
        if (value.trim().isEmpty()) {
            return "标题不能只包含空白字符";
        }
        if (editIndex < 0 && mItems.size() >= QuickFunctionBarStore.MAX_ITEMS) {
            return "最多添加 " + QuickFunctionBarStore.MAX_ITEMS + " 个快捷项";
        }
        for (int i = 0; i < mItems.size(); i++) {
            if (i != editIndex && value.equals(mItems.get(i).title)) {
                return "当前分组已有同名快捷项，请修改后再保存";
            }
        }
        return null;
    }

    private void showItemDialog(final int editIndex) {
        final boolean editing = editIndex >= 0 && editIndex < mItems.size();
        View content = LayoutInflater.from(this)
                .inflate(R.layout.dialog_quick_function_item, null, false);
        final TextInputLayout layout = (TextInputLayout)
                content.findViewById(R.id.quick_function_input_layout);
        final TextInputEditText input = (TextInputEditText)
                content.findViewById(R.id.quick_function_input);
        final Spinner shortSpinner = (Spinner)
                content.findViewById(R.id.quick_function_short_action);
        final Spinner longSpinner = (Spinner)
                content.findViewById(R.id.quick_function_long_action);
        final List<QuickFunctionActions.ActionDef> shortDefs =
                QuickFunctionActions.shortActions();
        final List<QuickFunctionActions.ActionDef> longDefs =
                QuickFunctionActions.longActions();
        List<String> shortLabels = new ArrayList<>();
        for (QuickFunctionActions.ActionDef def : shortDefs) {
            shortLabels.add(def.label);
        }
        List<String> longLabels = new ArrayList<>();
        for (QuickFunctionActions.ActionDef def : longDefs) {
            longLabels.add(def.label);
        }
        ArrayAdapter<String> shortAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, shortLabels);
        shortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        shortSpinner.setAdapter(shortAdapter);
        ArrayAdapter<String> longAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, longLabels);
        longAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        longSpinner.setAdapter(longAdapter);
        int shortSelection = indexOfAction(shortDefs, QuickFunctionActions.INSERT_TEXT);
        int longSelection = indexOfAction(longDefs, QuickFunctionActions.NONE);
        if (editing) {
            QuickFunctionBarStore.Item item = mItems.get(editIndex);
            input.setText(item.title);
            input.setSelection(input.length());
            shortSelection = indexOfAction(shortDefs, item.shortAction);
            longSelection = indexOfAction(longDefs, item.longAction);
        }
        shortSpinner.setSelection(Math.max(0, shortSelection));
        longSpinner.setSelection(Math.max(0, longSelection));
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(editing ? "编辑快捷项" : "添加快捷项")
                .setView(content)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton(editing ? "保存" : "添加", null);
        if (editing) {
            builder.setNeutralButton("删除", null);
        }
        final AlertDialog dialog = builder.create();
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                layout.setError(null);
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                Button positive = dialog.getButton(DialogInterface.BUTTON_POSITIVE);
                positive.setOnClickListener(new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        String value = input.getText() == null ? ""
                                : input.getText().toString();
                        String error = validateTitle(value, editing ? editIndex : -1);
                        if (error != null) {
                            layout.setError(error);
                            input.requestFocus();
                            return;
                        }
                        String shortId = shortDefs.get(
                                Math.max(0, shortSpinner.getSelectedItemPosition())).id;
                        String longId = longDefs.get(
                                Math.max(0, longSpinner.getSelectedItemPosition())).id;
                        if (editing) {
                            QuickFunctionBarStore.Item item = mItems.get(editIndex);
                            item.title = value;
                            item.shortAction = shortId;
                            item.longAction = longId;
                        } else {
                            mItems.add(0, new QuickFunctionBarStore.Item(value,
                                    shortId, longId));
                        }
                        saveConfig();
                        renderState();
                        dialog.dismiss();
                    }
                });
                if (editing) {
                    Button delete = dialog.getButton(DialogInterface.BUTTON_NEUTRAL);
                    delete.setTextColor(0xFFEF5350);
                    delete.setOnClickListener(new View.OnClickListener() {
                        @Override
                        public void onClick(View v) {
                            dialog.dismiss();
                            confirmDeleteItem(editIndex);
                        }
                    });
                }
                input.requestFocus();
                dialog.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });
        dialog.show();
    }

    private static int indexOfAction(List<QuickFunctionActions.ActionDef> defs, String id) {
        for (int i = 0; i < defs.size(); i++) {
            if (defs.get(i).id.equals(id)) {
                return i;
            }
        }
        return 0;
    }

    private void confirmDeleteItem(final int index) {
        if (index < 0 || index >= mItems.size()) {
            return;
        }
        final String value = mItems.get(index).title;
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除快捷项")
                .setMessage("确定删除“" + value + "”吗？")
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        if (index >= 0 && index < mItems.size()) {
                            mItems.remove(index);
                            saveConfig();
                            renderState();
                        }
                    }
                })
                .show();
    }

    private void showOverflow(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, MENU_ADD_GROUP, 0, "添加分组");
        menu.getMenu().add(0, MENU_IMPORT, 1, "导入配置");
        menu.getMenu().add(0, MENU_EXPORT, 2, "导出配置");
        menu.getMenu().add(0, MENU_RESET, 3, "恢复默认配置");
        menu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                switch (item.getItemId()) {
                    case MENU_ADD_GROUP:
                        showGroupNameDialog(null, -1);
                        return true;
                    case MENU_IMPORT:
                        requestImportConfig();
                        return true;
                    case MENU_EXPORT:
                        requestExportConfig();
                        return true;
                    case MENU_RESET:
                        confirmReset();
                        return true;
                    default:
                        return false;
                }
            }
        });
        menu.show();
    }

    private String validateGroupName(String name, int renameId) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            return "请输入分组名称";
        }
        if (value.length() > QuickFunctionBarStore.MAX_GROUP_NAME_LENGTH) {
            return "分组名称最多 " + QuickFunctionBarStore.MAX_GROUP_NAME_LENGTH + " 个字符";
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "分组名称不支持换行";
        }
        for (QuickFunctionBarStore.Group group : mConfig.groups) {
            int id = System.identityHashCode(group);
            if (id != renameId && group.name.equals(value)) {
                return "已有同名分组，请换一个名称";
            }
        }
        if (QuickFunctionBarStore.DEFAULT_GROUP_NAME.equals(value)) {
            return "“默认”是常驻分组名称，请换一个名称";
        }
        return null;
    }

    private void showGroupNameDialog(final QuickFunctionBarStore.Group renameGroup,
                                     final int renameIdentity) {
        View content = LayoutInflater.from(this)
                .inflate(R.layout.dialog_quick_function_group, null, false);
        final TextInputLayout layout = (TextInputLayout)
                content.findViewById(R.id.quick_group_input_layout);
        final EditText input = (EditText)
                content.findViewById(R.id.quick_group_input);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(
                QuickFunctionBarStore.MAX_GROUP_NAME_LENGTH)});
        if (renameGroup != null) {
            input.setText(renameGroup.name);
            input.setSelection(input.length());
        }
        final AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(renameGroup == null ? "添加分组" : "重命名分组")
                .setView(content)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton(renameGroup == null ? "添加" : "保存", null)
                .create();
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                dialog.getButton(DialogInterface.BUTTON_POSITIVE).setOnClickListener(
                        new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String name = input.getText() == null ? ""
                                        : input.getText().toString().trim();
                                String error = validateGroupName(name, renameIdentity);
                                if (error != null) {
                                    layout.setError(error);
                                    input.requestFocus();
                                    return;
                                }
                                if (renameGroup == null) {
                                    if (mConfig.groups.size() >= QuickFunctionBarStore.MAX_GROUPS) {
                                        layout.setError("最多添加 "
                                                + QuickFunctionBarStore.MAX_GROUPS + " 个分组");
                                        return;
                                    }
                                    QuickFunctionBarStore.Group group =
                                            new QuickFunctionBarStore.Group(
                                                    QuickFunctionBarStore.newGroupId(),
                                                    name, false);
                                    QuickFunctionBarStore.Group resident =
                                            QuickFunctionBarStore.findGroup(mConfig,
                                                    QuickFunctionBarStore.DEFAULT_GROUP_ID);
                                    if (resident != null) {
                                        group.items.addAll(QuickFunctionBarStore.copyItems(
                                                resident.items));
                                    }
                                    // New groups go to the far left and become active.
                                    mConfig.groups.add(0, group);
                                    mConfig.activeGroupId = group.id;
                                    mCurrentGroup = group;
                                    mItems = group.items;
                                    saveConfig();
                                    renderState();
                                    Toast.makeText(EditQuickFunctionBarActivity.this,
                                            "已添加分组并设为当前使用，快捷项与默认配置相同",
                                            Toast.LENGTH_SHORT).show();
                                } else {
                                    renameGroup.name = name;
                                    saveConfig();
                                    renderState();
                                }
                                dialog.dismiss();
                            }
                        });
                input.requestFocus();
                dialog.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });
        dialog.show();
    }

    private void showGroupMenu(final QuickFunctionBarStore.Group group, View anchor) {
        if (group.builtIn) {
            Toast.makeText(this, "默认分组常驻，不能重命名或删除", Toast.LENGTH_SHORT).show();
            return;
        }
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, 1, 0, "重命名分组");
        menu.getMenu().add(0, 2, 1, "删除分组");
        menu.setOnMenuItemClickListener(new PopupMenu.OnMenuItemClickListener() {
            @Override
            public boolean onMenuItemClick(MenuItem item) {
                if (item.getItemId() == 1) {
                    showGroupNameDialog(group, System.identityHashCode(group));
                    return true;
                }
                if (item.getItemId() == 2) {
                    confirmDeleteGroup(group);
                    return true;
                }
                return false;
            }
        });
        menu.show();
    }

    private void confirmDeleteGroup(final QuickFunctionBarStore.Group group) {
        if (group.builtIn) {
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除分组")
                .setMessage("确定删除分组“" + group.name + "”及其中 "
                        + group.items.size() + " 个快捷项吗？")
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        mConfig.groups.remove(group);
                        if (mCurrentGroup == group) {
                            QuickFunctionBarStore.Group fallback =
                                    QuickFunctionBarStore.findGroup(mConfig,
                                            QuickFunctionBarStore.DEFAULT_GROUP_ID);
                            mConfig.activeGroupId = fallback != null
                                    ? fallback.id : mConfig.groups.get(0).id;
                            mCurrentGroup = fallback != null
                                    ? fallback : mConfig.groups.get(0);
                            mItems = mCurrentGroup.items;
                        }
                        saveConfig();
                        renderState();
                    }
                })
                .show();
    }

    private void confirmReset() {
        final QuickFunctionBarStore.Group target = mCurrentGroup;
        final boolean isDefault = target.builtIn;
        QuickFunctionBarStore.Group resident = QuickFunctionBarStore.findGroup(
                mConfig, QuickFunctionBarStore.DEFAULT_GROUP_ID);
        final int count = isDefault
                ? QuickFunctionBarStore.defaults().size()
                : (resident == null ? 0 : resident.items.size());
        new MaterialAlertDialogBuilder(this)
                .setTitle("恢复默认配置")
                .setMessage(isDefault
                        ? "将把“默认”分组的快捷项恢复为 IDE 原始的 " + count
                        + " 个工具栏符号及顺序，不会删除其它分组，是否继续？"
                        : "将把当前分组“" + target.name + "”的快捷项恢复为默认分组的 "
                        + count + " 项配置（含顺序和短按/长按动作），不会删除该分组或其它分组，是否继续？")
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        java.util.ArrayList<QuickFunctionBarStore.Item> restored;
                        if (isDefault) {
                            restored = new ArrayList<>();
                            for (String symbol : QuickFunctionBarStore.defaults()) {
                                restored.add(new QuickFunctionBarStore.Item(symbol,
                                        QuickFunctionActions.INSERT_TEXT,
                                        QuickFunctionActions.NONE));
                            }
                        } else {
                            QuickFunctionBarStore.Group resident =
                                    QuickFunctionBarStore.findGroup(mConfig,
                                            QuickFunctionBarStore.DEFAULT_GROUP_ID);
                            restored = QuickFunctionBarStore.copyItems(
                                    resident == null ? null : resident.items);
                        }
                        target.items.clear();
                        target.items.addAll(restored);
                        mItems = target.items;
                        saveConfig();
                        renderState();
                        Toast.makeText(EditQuickFunctionBarActivity.this,
                                "已将当前分组恢复为默认配置", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void requestExportConfig() {
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/json");
        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
                .format(new Date());
        String groupName = mCurrentGroup.name.replaceAll("[\\\\/:*?\"<>|\\s]+", "_");
        if (groupName.isEmpty()) {
            groupName = "group";
        }
        intent.putExtra(Intent.EXTRA_TITLE,
                "fusionapp-quickbar-" + groupName + "-" + stamp + ".json");
        try {
            startActivityForResult(intent, REQUEST_EXPORT_CONFIG);
        } catch (Throwable error) {
            Toast.makeText(this, "无法打开文件保存器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void requestImportConfig() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{
                "application/json", "text/plain", "application/octet-stream"});
        try {
            startActivityForResult(intent, REQUEST_IMPORT_CONFIG);
        } catch (Throwable error) {
            Toast.makeText(this, "无法打开文件选择器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            return;
        }
        Uri uri = data.getData();
        if (requestCode == REQUEST_EXPORT_CONFIG) {
            try (OutputStream out = getContentResolver().openOutputStream(uri, "wt")) {
                if (out == null) {
                    throw new java.io.IOException("无法写入所选文件");
                }
                String json = QuickFunctionBarStore.serializeGroup(mCurrentGroup, true);
                out.write(json.getBytes(StandardCharsets.UTF_8));
                out.flush();
                Toast.makeText(this, "配置已导出：" + uri.getLastPathSegment(),
                        Toast.LENGTH_SHORT).show();
            } catch (Throwable error) {
                Toast.makeText(this, "导出失败：" + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        } else if (requestCode == REQUEST_IMPORT_CONFIG) {
            try {
                String json = readImportText(uri);
                final QuickFunctionBarStore.Group imported =
                        QuickFunctionBarStore.parseGroup(json);
                final int itemCount = imported.items.size();
                final String importedName = imported.name;
                final String targetName = mCurrentGroup.name;
                new MaterialAlertDialogBuilder(this)
                        .setTitle("导入快捷栏配置")
                        .setMessage("将用文件中的 " + itemCount
                                + " 个快捷项覆盖当前分组“" + targetName
                                + "”的快捷项，其它分组不受影响，是否继续？")
                        .setNegativeButton(net.fusionapp.R.string.cancel, null)
                        .setPositiveButton("导入", new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface dialog, int which) {
                                if (!mCurrentGroup.builtIn
                                        && !importedName.isEmpty()
                                        && !QuickFunctionBarStore.DEFAULT_GROUP_NAME.equals(
                                                importedName)) {
                                    boolean nameConflict = false;
                                    for (QuickFunctionBarStore.Group group : mConfig.groups) {
                                        if (group != mCurrentGroup
                                                && group.name.equals(importedName)) {
                                            nameConflict = true;
                                            break;
                                        }
                                    }
                                    if (!nameConflict) {
                                        mCurrentGroup.name = importedName;
                                    }
                                }
                                mCurrentGroup.items.clear();
                                mCurrentGroup.items.addAll(
                                        QuickFunctionBarStore.copyItems(imported.items));
                                mItems = mCurrentGroup.items;
                                saveConfig();
                                renderState();
                                Toast.makeText(EditQuickFunctionBarActivity.this,
                                        "已导入到当前分组：" + mCurrentGroup.name,
                                        Toast.LENGTH_SHORT).show();
                            }
                        })
                        .show();
            } catch (Throwable error) {
                Toast.makeText(this, "导入失败：" + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    private String readImportText(Uri uri) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        try (InputStream in = getContentResolver().openInputStream(uri)) {
            if (in == null) {
                throw new java.io.IOException("无法读取所选文件");
            }
            int read;
            while ((read = in.read(buffer)) != -1) {
                if (out.size() + read > MAX_IMPORT_BYTES) {
                    throw new java.io.IOException("配置文件过大");
                }
                out.write(buffer, 0, read);
            }
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private final class ReorderCallback extends ItemTouchHelper.SimpleCallback {
        ReorderCallback() {
            super(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0);
        }

        @Override
        public boolean isLongPressDragEnabled() {
            return false;
        }

        @Override
        public boolean onMove(@NonNull RecyclerView recyclerView,
                              @NonNull RecyclerView.ViewHolder viewHolder,
                              @NonNull RecyclerView.ViewHolder target) {
            int from = viewHolder.getAdapterPosition();
            int to = target.getAdapterPosition();
            if (from == RecyclerView.NO_POSITION || to == RecyclerView.NO_POSITION
                    || from == to) {
                return false;
            }
            QuickFunctionBarStore.Item moved = mItems.remove(from);
            mItems.add(to, moved);
            mAdapter.notifyItemMoved(from, to);
            saveConfig();
            return true;
        }

        @Override
        public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
        }

        @Override
        public void onSelectedChanged(RecyclerView.ViewHolder viewHolder, int actionState) {
            super.onSelectedChanged(viewHolder, actionState);
            if (actionState == ItemTouchHelper.ACTION_STATE_DRAG && viewHolder != null) {
                viewHolder.itemView.setAlpha(0.72f);
            }
        }

        @Override
        public void clearView(@NonNull RecyclerView recyclerView,
                              @NonNull RecyclerView.ViewHolder viewHolder) {
            super.clearView(recyclerView, viewHolder);
            viewHolder.itemView.setAlpha(1f);
        }
    }

    private final class QuickEditAdapter extends RecyclerView.Adapter<QuickEditHolder> {
        @NonNull
        @Override
        public QuickEditHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new QuickEditHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_quick_function_edit, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull final QuickEditHolder holder, int position) {
            final QuickFunctionBarStore.Item item = mItems.get(position);
            final String value = item.title;
            String shortLabel = QuickFunctionActions.label(item.shortAction);
            String longLabel = QuickFunctionActions.label(item.longAction);
            String subtitle = shortLabel;
            if (!QuickFunctionActions.NONE.equals(item.longAction)) {
                subtitle += " · 长按：" + longLabel;
            }
            holder.symbol.setText(value);
            holder.title.setText(value);
            holder.subtitle.setText(subtitle);
            holder.row.setContentDescription("快捷项 " + value + "，短按：" + shortLabel
                    + (QuickFunctionActions.NONE.equals(item.longAction) ? ""
                    : "，长按：" + longLabel) + "，点击编辑或删除");
            holder.row.setOnClickListener(v -> {
                int current = holder.getAdapterPosition();
                if (current != RecyclerView.NO_POSITION) {
                    showItemDialog(current);
                }
            });
            holder.drag.setContentDescription("拖动排序：" + value);
            holder.drag.setOnTouchListener((v, event) -> {
                if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    mTouchHelper.startDrag(holder);
                }
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return mItems.size();
        }
    }

    private static final class QuickEditHolder extends RecyclerView.ViewHolder {
        final View row;
        final TextView symbol;
        final TextView title;
        final TextView subtitle;
        final TextView drag;

        QuickEditHolder(View itemView) {
            super(itemView);
            row = itemView.findViewById(R.id.quick_edit_row);
            symbol = (TextView) itemView.findViewById(R.id.quick_edit_symbol);
            title = (TextView) itemView.findViewById(R.id.quick_edit_title);
            subtitle = (TextView) itemView.findViewById(R.id.quick_edit_subtitle);
            drag = (TextView) itemView.findViewById(R.id.quick_edit_drag);
        }
    }
}
