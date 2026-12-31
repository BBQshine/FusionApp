package net.fusionapp.project;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.fusionapp.R;
import net.fusionapp.ui.f.e.ProjectListRefresh;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Project recycle bin. A project is kept intact here after deletion and can
 * either be restored to projects/ or removed permanently.
 */
public class RecycleBinActivity extends net.fusionapp.a {

    private RecyclerView list;
    private TextView emptyView;
    private TextView locationView;
    private RecycleAdapter adapter;
    private final SimpleDateFormat timeFormat =
            new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_recycle_bin);
        Toolbar toolbar = findViewById(R.id.recycle_toolbar);
        toolbar.setTitle("回收站");
        setSupportActionBar(toolbar);
        list = findViewById(R.id.recycle_list);
        emptyView = findViewById(R.id.recycle_empty);
        locationView = findViewById(R.id.recycle_location);
        list.setLayoutManager(new LinearLayoutManager(this));
        adapter = new RecycleAdapter();
        list.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.recycle_bin, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_recycle_delete_all) {
            confirmClearRecycleBin();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void refresh() {
        List<RecycleBin.Entry> entries = RecycleBin.list(this);
        adapter.submit(entries);
        emptyView.setVisibility(entries.isEmpty() ? View.VISIBLE : View.GONE);
        locationView.setText("当前位置：" + RecycleBin.getDirectory(this).getAbsolutePath()
                + " · 共 " + entries.size() + " 个");
    }

    private void restore(RecycleBin.Entry entry) {
        String restored = RecycleBin.restore(this, entry);
        if (restored == null) {
            Toast.makeText(this, "恢复失败", Toast.LENGTH_LONG).show();
            return;
        }
        Toast.makeText(this, "已恢复到工程列表：" + restored, Toast.LENGTH_LONG).show();
        refresh();
        ProjectListRefresh.refreshHome();
    }

    private void confirmDeletePermanently(RecycleBin.Entry entry) {
        ConfirmDialog.show(this,
                "永久删除？",
                "「" + entry.label() + "」将在回收站中被永久删除，无法恢复。",
                getString(R.string.delete),
                R.color.confirm_dialog_positive_red,
                () -> {
                    if (RecycleBin.deletePermanently(entry)) {
                        Toast.makeText(this, "已永久删除", Toast.LENGTH_SHORT).show();
                        refresh();
                    } else {
                        Toast.makeText(this, "永久删除失败", Toast.LENGTH_LONG).show();
                    }
                });
    }

    /**
     * Overflow action: clear the whole recycle bin. With exactly one item the
     * existing single-project permanent-delete dialog is reused verbatim; with
     * several items the same ConfirmDialog style asks for one bulk confirmation.
     */
    private void confirmClearRecycleBin() {
        final List<RecycleBin.Entry> entries = RecycleBin.list(this);
        if (entries.isEmpty()) {
            Toast.makeText(this, "回收站是空的", Toast.LENGTH_SHORT).show();
            return;
        }
        if (entries.size() == 1) {
            confirmDeletePermanently(entries.get(0));
            return;
        }
        ConfirmDialog.show(this,
                "永久删除？",
                "回收站中的全部 " + entries.size() + " 个项目将被永久删除，无法恢复。",
                getString(R.string.delete),
                R.color.confirm_dialog_positive_red,
                () -> clearRecycleBin(entries));
    }

    private void clearRecycleBin(List<RecycleBin.Entry> entries) {
        int failed = 0;
        for (RecycleBin.Entry entry : entries) {
            if (!RecycleBin.deletePermanently(entry)) {
                failed++;
            }
        }
        refresh();
        if (failed == 0) {
            Toast.makeText(this, "回收站已清空", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "有 " + failed + " 个项目永久删除失败",
                    Toast.LENGTH_LONG).show();
        }
    }

    private final class RecycleAdapter extends RecyclerView.Adapter<RecycleHolder> {
        private final List<RecycleBin.Entry> items = new ArrayList<>();

        void submit(List<RecycleBin.Entry> newItems) {
            items.clear();
            if (newItems != null) {
                items.addAll(newItems);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public RecycleHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.list_item_recycle_project, parent, false);
            return new RecycleHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RecycleHolder holder, int position) {
            RecycleBin.Entry entry = items.get(position);
            holder.name.setText(entry.label());
            String info = entry.packageName == null ? "" : entry.packageName;
            if (info.isEmpty()) {
                info = "原工程：" + entry.originalName;
            }
            holder.info.setText(info);
            holder.time.setText("删除于 " + timeFormat.format(new Date(entry.deletedAt)));
            holder.restore.setOnClickListener(view -> restore(entry));
            holder.delete.setOnClickListener(view -> confirmDeletePermanently(entry));
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static final class RecycleHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView info;
        final TextView time;
        final View restore;
        final View delete;

        RecycleHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.recycle_name);
            info = itemView.findViewById(R.id.recycle_info);
            time = itemView.findViewById(R.id.recycle_time);
            restore = itemView.findViewById(R.id.recycle_restore);
            delete = itemView.findViewById(R.id.recycle_delete_forever);
        }
    }
}
