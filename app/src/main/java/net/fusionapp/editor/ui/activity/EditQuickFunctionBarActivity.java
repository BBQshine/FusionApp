package net.fusionapp.editor.ui.activity;

import android.content.DialogInterface;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.PopupMenu;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Custom editor for the project code editor's bottom quick-insert bar.
 * The defaults are the original EditorConfig symbol array; users can add or
 * edit arbitrary single-line text and drag rows into their preferred order.
 * Every change is saved immediately and picked up by a live cached Code tab.
 */
public final class EditQuickFunctionBarActivity extends AppCompatActivity {

    private final ArrayList<String> mItems = new ArrayList<>();
    private QuickEditAdapter mAdapter;
    private RecyclerView mList;
    private TextView mCount;
    private TextView mEmpty;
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
        mItems.clear();
        mItems.addAll(QuickFunctionBarStore.load(this));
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
        Window window = getWindow();
        int accent = getColor(R.color.colorAccent);
        window.setStatusBarColor(accent);
        window.setNavigationBarColor(getColor(R.color.windowBackground));
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        boolean dark = false;
        try {
            dark = net.fusionapp.g.j.a.c(this);
        } catch (Throwable ignored) {
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (dark) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
    }

    private void renderState() {
        mAdapter.notifyDataSetChanged();
        mCount.setText("共 " + mItems.size() + " 项");
        mEmpty.setVisibility(mItems.isEmpty() ? View.VISIBLE : View.GONE);
        mList.setVisibility(mItems.isEmpty() ? View.INVISIBLE : View.VISIBLE);
    }

    private boolean saveItems() {
        boolean ok = QuickFunctionBarStore.save(this, mItems);
        if (!ok) {
            Toast.makeText(this, "保存快捷功能栏失败", Toast.LENGTH_SHORT).show();
        }
        return ok;
    }

    private String validate(String value, int editIndex) {
        if (value == null || value.isEmpty()) {
            return "请输入要插入的内容";
        }
        if (value.length() > QuickFunctionBarStore.MAX_LENGTH) {
            return "最多 " + QuickFunctionBarStore.MAX_LENGTH + " 个字符";
        }
        if (value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            return "快捷项不支持换行";
        }
        if (value.trim().isEmpty()) {
            return "内容不能只包含空白字符";
        }
        if (editIndex < 0 && mItems.size() >= QuickFunctionBarStore.MAX_ITEMS) {
            return "最多添加 " + QuickFunctionBarStore.MAX_ITEMS + " 个快捷项";
        }
        for (int i = 0; i < mItems.size(); i++) {
            if (i != editIndex && value.equals(mItems.get(i))) {
                return "内容已存在，请修改后再保存";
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
        if (editing) {
            input.setText(mItems.get(editIndex));
            input.setSelection(input.length());
        }
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this)
                .setTitle(editing ? "编辑快捷项" : "添加快捷项")
                .setView(content)
                .setNegativeButton(android.R.string.cancel, null)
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
                        String error = validate(value, editing ? editIndex : -1);
                        if (error != null) {
                            layout.setError(error);
                            input.requestFocus();
                            return;
                        }
                        if (editing) {
                            mItems.set(editIndex, value);
                        } else {
                            // New entries are shown at the top of both this editor
                            // and the actual code editor quick bar.
                            mItems.add(0, value);
                        }
                        saveItems();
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
                            confirmDelete(editIndex);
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

    private void confirmDelete(final int index) {
        if (index < 0 || index >= mItems.size()) {
            return;
        }
        final String value = mItems.get(index);
        new MaterialAlertDialogBuilder(this)
                .setTitle("删除快捷项")
                .setMessage("确定删除“" + value + "”吗？")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("删除", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        int current = mItems.indexOf(value);
                        if (current >= 0) {
                            mItems.remove(current);
                            saveItems();
                            renderState();
                        }
                    }
                })
                .show();
    }

    private void showOverflow(View anchor) {
        PopupMenu menu = new PopupMenu(this, anchor);
        MenuItem reset = menu.getMenu().add("恢复默认符号");
        menu.setOnMenuItemClickListener(item -> {
            if (item == reset) {
                confirmReset();
                return true;
            }
            return false;
        });
        menu.show();
    }

    private void confirmReset() {
        int count = QuickFunctionBarStore.defaults().size();
        new MaterialAlertDialogBuilder(this)
                .setTitle("恢复默认符号")
                .setMessage("将恢复 IDE 原始的 " + count + " 个工具栏符号及顺序，并移除自定义内容。")
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton("恢复", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        QuickFunctionBarStore.reset(EditQuickFunctionBarActivity.this);
                        mItems.clear();
                        mItems.addAll(QuickFunctionBarStore.defaults());
                        renderState();
                        Toast.makeText(EditQuickFunctionBarActivity.this,
                                "已恢复默认快捷符号", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private final class ReorderCallback extends ItemTouchHelper.SimpleCallback {
        ReorderCallback() {
            super(ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0);
        }

        @Override
        public boolean isLongPressDragEnabled() {
            // Dragging starts only from the visible right-hand ≡ handle.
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
            String moved = mItems.remove(from);
            mItems.add(to, moved);
            mAdapter.notifyItemMoved(from, to);
            saveItems();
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
            final String value = mItems.get(position);
            holder.symbol.setText(value);
            holder.title.setText(value);
            holder.row.setContentDescription("快捷项 " + value + "，插入文本，点击编辑或删除");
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
        final TextView drag;

        QuickEditHolder(View itemView) {
            super(itemView);
            row = itemView.findViewById(R.id.quick_edit_row);
            symbol = (TextView) itemView.findViewById(R.id.quick_edit_symbol);
            title = (TextView) itemView.findViewById(R.id.quick_edit_title);
            drag = (TextView) itemView.findViewById(R.id.quick_edit_drag);
        }
    }
}
