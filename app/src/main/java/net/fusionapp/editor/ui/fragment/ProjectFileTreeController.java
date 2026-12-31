package net.fusionapp.editor.ui.fragment;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import net.fusionapp.R;
import net.fusionapp.core.loader.Loader;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Shared project file tree used by the original bottom popup and by the new
 * left/right side drawers. It deliberately renders only files below the
 * current project root and never writes outside it.
 */
public final class ProjectFileTreeController {

    public interface Listener {
        void onFilePicked(File file);

        void onFileCreated(File file);

        void onFileRenamed(File oldFile, File newFile);

        void onFilesDeleted(List<File> files);

        void onImportFilesRequested(File directory);

        void onCloseRequested();
    }

    private static final class Node {
        final File file;
        final int depth;

        Node(File file, int depth) {
            this.file = file;
            this.depth = depth;
        }
    }

    private final Context context;
    private final TextView titleView;
    private final TextView pathView;
    private final TextView emptyView;
    private final RecyclerView listView;
    private final TreeAdapter adapter = new TreeAdapter();
    private final Set<String> expanded = new HashSet<>();
    private final Listener listener;
    private final int textPrimary;
    private final int textSecondary;
    private final int accent;
    private File projectDir;
    private File currentFile;

    public ProjectFileTreeController(View root, Listener listener) {
        this.context = root.getContext();
        this.listener = listener;
        this.titleView = (TextView) root.findViewById(R.id.project_file_tree_title);
        this.pathView = (TextView) root.findViewById(R.id.project_file_tree_path);
        this.emptyView = (TextView) root.findViewById(R.id.project_file_tree_empty);
        this.listView = (RecyclerView) root.findViewById(R.id.project_file_tree_list);
        this.textPrimary = resolveColor(android.R.attr.textColorPrimary, Color.DKGRAY);
        this.textSecondary = resolveColor(android.R.attr.textColorSecondary, Color.GRAY);
        this.accent = ContextCompat.getColor(context, R.color.colorAccent);

        listView.setLayoutManager(new LinearLayoutManager(context));
        listView.setAdapter(adapter);
        listView.setItemAnimator(null);

        root.findViewById(R.id.project_file_tree_refresh).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refresh();
            }
        });
        root.findViewById(R.id.project_file_tree_add).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (projectDir != null) {
                    showActions(projectDir, true);
                }
            }
        });
        // The project root is represented by the header rather than a row:
        // give it the same long-press import entry as every visible folder.
        View.OnLongClickListener importToRoot = new View.OnLongClickListener() {
            @Override
            public boolean onLongClick(View v) {
                if (projectDir != null) {
                    listener.onImportFilesRequested(projectDir);
                    return true;
                }
                return false;
            }
        };
        if (titleView != null) {
            titleView.setOnLongClickListener(importToRoot);
        }
        if (pathView != null) {
            pathView.setOnLongClickListener(importToRoot);
        }
        root.findViewById(R.id.project_file_tree_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onCloseRequested();
            }
        });
    }

    public void setProject(File root, File current) {
        try {
            this.projectDir = root.getCanonicalFile();
        } catch (IOException ignored) {
            this.projectDir = root.getAbsoluteFile();
        }
        this.currentFile = current;
        this.expanded.clear();
        this.expanded.add(this.projectDir.getAbsolutePath());
        expandAncestors(current);
        if (titleView != null) {
            titleView.setText(this.projectDir.getName());
            pathView.setText(this.projectDir.getAbsolutePath());
        }
        refresh();
    }

    public void setCurrentFile(File file) {
        this.currentFile = file;
        expandAncestors(file);
        refresh();
    }

    public boolean hasProject() {
        return projectDir != null && projectDir.isDirectory();
    }

    public void refresh() {
        if (projectDir == null || !projectDir.isDirectory()) {
            adapter.setNodes(Collections.<Node>emptyList());
            emptyView.setText("项目目录不可用");
            emptyView.setVisibility(View.VISIBLE);
            return;
        }
        File[] children = projectDir.listFiles();
        List<Node> nodes = new ArrayList<>();
        if (children != null) {
            appendChildren(children, 0, nodes);
        }
        adapter.setNodes(nodes);
        emptyView.setText(nodes.isEmpty() ? "项目内暂无文件" : "");
        emptyView.setVisibility(nodes.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void appendChildren(File[] children, int depth, List<Node> out) {
        List<File> sorted = new ArrayList<>();
        for (File child : children) {
            // .build, the root app.json and each page's generated control/view
            // JSON are IDE-owned project metadata, not ordinary editable files.
            if (child != null && child.exists() && !isHiddenProjectMetadata(child)) {
                sorted.add(child);
            }
        }
        Collections.sort(sorted, new Comparator<File>() {
            @Override
            public int compare(File a, File b) {
                boolean ad = a.isDirectory();
                boolean bd = b.isDirectory();
                if (ad != bd) {
                    return ad ? -1 : 1;
                }
                return a.getName().toLowerCase(Locale.ROOT)
                        .compareTo(b.getName().toLowerCase(Locale.ROOT));
            }
        });
        for (File child : sorted) {
            out.add(new Node(child, depth));
            if (child.isDirectory() && expanded.contains(child.getAbsolutePath())) {
                File[] grandChildren = child.listFiles();
                if (grandChildren != null) {
                    appendChildren(grandChildren, depth + 1, out);
                }
            }
        }
    }

    /**
     * Hides IDE-owned manifests from the tree while keeping the real files on
     * disk: project-root app.json and pages/&lt;page&gt;/control.json plus
     * view.json. Same-named files anywhere else (for example inside a page's
     * assets folder) remain visible.
     */
    private boolean isHiddenProjectMetadata(File file) {
        if (file == null || projectDir == null) {
            return false;
        }
        if (".build".equals(file.getName())) {
            return true;
        }
        if (!file.isFile()) {
            return false;
        }
        File parent = file.getParentFile();
        if (parent == null) {
            return false;
        }
        if (Loader.CONFIG_APP.equals(file.getName())
                && samePath(parent, projectDir)) {
            return true;
        }
        if (!Loader.WEB_CONTROL.equals(file.getName())
                && !Loader.VIEW_CONFIG_NAME.equals(file.getName())) {
            return false;
        }
        return parent.getParentFile() != null
                && samePath(parent.getParentFile(), new File(projectDir, "pages"));
    }

    private static boolean samePath(File left, File right) {
        if (left == null || right == null) {
            return false;
        }
        return left.getAbsolutePath().equals(right.getAbsolutePath());
    }

    private void expandAncestors(File file) {
        if (projectDir == null || file == null) {
            return;
        }
        try {
            File canonical = file.getCanonicalFile();
            File root = projectDir.getCanonicalFile();
            if (canonical.equals(root) || !isInside(root, canonical)) {
                return;
            }
            File parent = canonical.getParentFile();
            while (parent != null && isInside(root, parent)) {
                expanded.add(parent.getAbsolutePath());
                if (parent.equals(root)) {
                    break;
                }
                parent = parent.getParentFile();
            }
        } catch (IOException ignored) {
        }
    }

    private static boolean isInside(File root, File file) {
        String base = root.getAbsolutePath();
        String path = file.getAbsolutePath();
        return path.equals(base) || path.startsWith(base + File.separator);
    }

    private void toggleDirectory(Node node) {
        String path = node.file.getAbsolutePath();
        if (expanded.contains(path)) {
            expanded.remove(path);
        } else {
            expanded.add(path);
        }
        refresh();
    }

    private int dp(float value) {
        return Math.round(value * context.getResources().getDisplayMetrics().density);
    }

    private int resolveColor(int attr, int fallback) {
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(context, value.resourceId);
            }
            return value.data;
        }
        return fallback;
    }

    private GradientDrawable roundedBackground(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private final class TreeAdapter extends RecyclerView.Adapter<TreeHolder> {
        private final List<Node> nodes = new ArrayList<>();

        void setNodes(List<Node> next) {
            nodes.clear();
            nodes.addAll(next);
            notifyDataSetChanged();
        }

        @Override
        public int getItemCount() {
            return nodes.size();
        }

        @NonNull
        @Override
        public TreeHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View row = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_project_file_tree, parent, false);
            ViewGroup.LayoutParams params = row.getLayoutParams();
            if (params instanceof ViewGroup.MarginLayoutParams) {
                ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) params;
                margins.leftMargin = dp(8);
                margins.rightMargin = dp(8);
                row.setLayoutParams(margins);
            }
            return new TreeHolder(row);
        }

        @Override
        public void onBindViewHolder(@NonNull TreeHolder holder, int position) {
            final Node node = nodes.get(position);
            final File file = node.file;
            final boolean directory = file.isDirectory();
            final boolean active = currentFile != null
                    && file.getAbsolutePath().equals(currentFile.getAbsolutePath());
            final boolean isOpen = directory && expanded.contains(file.getAbsolutePath());

            holder.row.setPadding(dp(Math.max(4, 8 + node.depth * 18)), 0, 0, 0);
            if (active) {
                int fill = Color.argb(30, Color.red(accent), Color.green(accent), Color.blue(accent));
                holder.row.setBackground(roundedBackground(fill, 10));
            } else {
                holder.row.setBackgroundColor(Color.TRANSPARENT);
            }

            holder.arrow.setVisibility(directory ? View.VISIBLE : View.INVISIBLE);
            holder.arrow.setRotation(isOpen ? 0.0f : -90.0f);
            holder.arrow.setColorFilter(textSecondary);

            if (directory) {
                holder.icon.setImageResource(R.drawable.ic_folder_32);
                holder.icon.setColorFilter(accent);
            } else {
                String lower = file.getName().toLowerCase(Locale.ROOT);
                if (lower.endsWith(".lua") || lower.endsWith(".aly")) {
                    holder.icon.setImageResource(R.drawable.ic_code_32);
                    holder.icon.setColorFilter(accent);
                } else if (lower.endsWith(".json") || lower.endsWith(".xml")) {
                    holder.icon.setImageResource(R.drawable.ic_code_32);
                    holder.icon.setColorFilter(textSecondary);
                } else {
                    holder.icon.setImageResource(R.drawable.ic_file_32);
                    holder.icon.setColorFilter(textSecondary);
                }
            }

            holder.name.setText(file.getName());
            holder.name.setTextColor(active ? accent : textPrimary);
            holder.name.setTypeface(directory || active ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            holder.more.setColorFilter(textSecondary);

            holder.row.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (directory) {
                        toggleDirectory(node);
                    } else {
                        listener.onFilePicked(file);
                    }
                }
            });
            holder.row.setOnLongClickListener(new View.OnLongClickListener() {
                @Override
                public boolean onLongClick(View v) {
                    if (directory) {
                        // Folder rows: long press directly imports documents into
                        // this folder. The ⋮ menu still exposes every action.
                        listener.onImportFilesRequested(file);
                    } else {
                        showActions(file, false);
                    }
                    return true;
                }
            });
            holder.more.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showActions(file, directory);
                }
            });
        }
    }

    private static final class TreeHolder extends RecyclerView.ViewHolder {
        final LinearLayout row;
        final ImageView arrow;
        final ImageView icon;
        final TextView name;
        final ImageView more;

        TreeHolder(View itemView) {
            super(itemView);
            row = (LinearLayout) itemView.findViewById(R.id.file_tree_row);
            arrow = (ImageView) itemView.findViewById(R.id.file_tree_arrow);
            icon = (ImageView) itemView.findViewById(R.id.file_tree_icon);
            name = (TextView) itemView.findViewById(R.id.file_tree_name);
            more = (ImageView) itemView.findViewById(R.id.file_tree_more);
        }
    }

    private void showActions(final File file, final boolean directory) {
        final BottomSheetDialog dialog = new BottomSheetDialog(context);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(8), 0, dp(20));
        box.setBackgroundColor(resolveColor(android.R.attr.colorBackground, Color.WHITE));

        View handle = new View(context);
        handle.setBackground(roundedBackground(Color.argb(70, Color.red(textSecondary),
                Color.green(textSecondary), Color.blue(textSecondary)), 3));
        LinearLayout.LayoutParams handleParams = new LinearLayout.LayoutParams(dp(38), dp(4));
        handleParams.gravity = Gravity.CENTER_HORIZONTAL;
        handleParams.bottomMargin = dp(12);
        box.addView(handle, handleParams);

        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(dp(24), 0, dp(24), dp(10));
        ImageView headerIcon = new ImageView(context);
        headerIcon.setImageResource(directory ? R.drawable.ic_folder_32
                : fileIcon(file.getName()));
        headerIcon.setColorFilter(directory ? accent : textSecondary);
        header.addView(headerIcon, new LinearLayout.LayoutParams(dp(27), dp(27)));
        TextView headerName = new TextView(context);
        headerName.setText(file.getName());
        headerName.setTextColor(textSecondary);
        headerName.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        nameParams.leftMargin = dp(10);
        header.addView(headerName, nameParams);
        box.addView(header, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));

        if (directory) {
            addAction(box, dialog, "导入文件", R.drawable.ic_library_add_35, false,
                    new Runnable() {
                        @Override
                        public void run() {
                            listener.onImportFilesRequested(file);
                        }
                    });
            addAction(box, dialog, "新建文件", R.drawable.ic_add_24dp, false,
                    new Runnable() {
                        @Override
                        public void run() {
                            showNamePrompt(file, false, null);
                        }
                    });
            addAction(box, dialog, "新建文件夹", R.drawable.ic_folder_32, false,
                    new Runnable() {
                        @Override
                        public void run() {
                            showNamePrompt(file, true, null);
                        }
                    });
        }
        addAction(box, dialog, "重命名", R.drawable.material_ic_edit_black_24dp, false,
                new Runnable() {
                    @Override
                    public void run() {
                        showNamePrompt(file.getParentFile(), file.isDirectory(), file);
                    }
                });
        addAction(box, dialog, "复制路径", R.drawable.round_content_copy_20, false,
                new Runnable() {
                    @Override
                    public void run() {
                        copyPath(file);
                    }
                });
        addAction(box, dialog, "删除", R.drawable.ic_delete_24dp, true,
                new Runnable() {
                    @Override
                    public void run() {
                        confirmDelete(file);
                    }
                });
        dialog.setContentView(box);
        dialog.show();
    }

    /** Expand a folder that received imported files and refresh this tree. */
    public void onFilesImported(File folder) {
        if (folder != null) {
            expanded.add(folder.getAbsolutePath());
        }
        refresh();
    }

    private int fileIcon(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".lua") || lower.endsWith(".json") || lower.endsWith(".xml")
                || lower.endsWith(".aly")) {
            return R.drawable.ic_code_32;
        }
        return R.drawable.ic_file_32;
    }

    private void addAction(LinearLayout box, final BottomSheetDialog dialog, String label,
                           int iconRes, boolean danger, final Runnable action) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(24), 0, dp(24), 0);
        row.setMinimumHeight(dp(52));
        TypedValue background = new TypedValue();
        if (context.getTheme().resolveAttribute(android.R.attr.selectableItemBackground,
                background, true)) {
            row.setBackgroundResource(background.resourceId);
        }
        ImageView icon = new ImageView(context);
        icon.setImageResource(iconRes);
        icon.setColorFilter(danger ? Color.rgb(211, 47, 47) : textSecondary);
        row.addView(icon, new LinearLayout.LayoutParams(dp(24), dp(24)));
        TextView text = new TextView(context);
        text.setText(label);
        text.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        text.setTextColor(danger ? Color.rgb(211, 47, 47) : textPrimary);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1.0f);
        textParams.leftMargin = dp(18);
        row.addView(text, textParams);
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
                action.run();
            }
        });
        box.addView(row, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void copyPath(File file) {
        ClipboardManager clipboard = (ClipboardManager) context
                .getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText("项目文件路径", file.getAbsolutePath()));
            Toast.makeText(context, "已复制路径", Toast.LENGTH_SHORT).show();
        }
    }

    private void confirmDelete(final File file) {
        new MaterialAlertDialogBuilder(context)
                .setTitle("确认删除")
                .setMessage(file.getAbsolutePath())
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("删除", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        deleteFile(file);
                    }
                })
                .show();
    }

    private void deleteFile(File file) {
        boolean ok = file.isDirectory() ? deleteTree(file) : (!file.exists() || file.delete());
        if (!ok) {
            Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show();
            refresh();
            return;
        }
        String deleted = file.getAbsolutePath();
        expanded.remove(deleted);
        List<String> stale = new ArrayList<>();
        for (String path : expanded) {
            if (path.startsWith(deleted + File.separator)) {
                stale.add(path);
            }
        }
        expanded.removeAll(stale);
        if (currentFile != null && (currentFile.getAbsolutePath().equals(deleted)
                || currentFile.getAbsolutePath().startsWith(deleted + File.separator))) {
            currentFile = null;
        }
        Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show();
        listener.onFilesDeleted(Collections.singletonList(file));
        refresh();
    }

    private static boolean deleteTree(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteTree(child)) {
                        return false;
                    }
                }
            }
        }
        return file.delete();
    }

    private void showNamePrompt(final File parentDir, final boolean folder,
                                final File renameFrom) {
        final boolean renaming = renameFrom != null;
        final String title = renaming ? "重命名" : (folder ? "新建文件夹" : "新建文件");
        final TextInputLayout inputLayout = new TextInputLayout(context);
        inputLayout.setHintEnabled(true);
        inputLayout.setHint(renaming ? "新名称" : (folder ? "文件夹名称" : "文件名"));
        final TextInputEditText edit = new TextInputEditText(inputLayout.getContext());
        edit.setSingleLine(true);
        edit.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        edit.setText(renaming ? renameFrom.getName() : "");
        edit.setSelection(edit.getText().length());
        inputLayout.addView(edit, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        FrameLayout wrapper = new FrameLayout(context);
        int padding = dp(22);
        wrapper.setPadding(padding, dp(4), padding, 0);
        wrapper.addView(inputLayout, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setView(wrapper)
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("确定", null)
                .create();
        dialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface d) {
                dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                        .setOnClickListener(new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                String name = edit.getText() == null ? ""
                                        : edit.getText().toString().trim();
                                if (TextUtils.isEmpty(name)) {
                                    inputLayout.setError("名称不能为空");
                                    return;
                                }
                                if (".".equals(name) || "..".equals(name)
                                        || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
                                        || name.indexOf('\0') >= 0 || name.length() > 128) {
                                    inputLayout.setError("名称包含不支持的字符");
                                    return;
                                }
                                File target = new File(parentDir, name);
                                if (target.exists()) {
                                    inputLayout.setError(context.getString(
                                            R.string.error_file_already_exists));
                                    return;
                                }
                                inputLayout.setError(null);
                                if (renaming) {
                                    renameFile(renameFrom, target);
                                } else {
                                    createFile(target, folder);
                                }
                                dialog.dismiss();
                            }
                        });
                edit.requestFocus();
                dialog.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
                InputMethodManager imm = (InputMethodManager) context
                        .getSystemService(Context.INPUT_METHOD_SERVICE);
                if (imm != null) {
                    imm.showSoftInput(edit, InputMethodManager.SHOW_IMPLICIT);
                }
            }
        });
        dialog.show();
    }

    private void createFile(File target, boolean folder) {
        boolean ok;
        try {
            ok = folder ? target.mkdirs() : target.createNewFile();
        } catch (IOException error) {
            ok = false;
        }
        if (!ok) {
            Toast.makeText(context, context.getString(R.string.message_create_failed),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        expanded.add(target.getParentFile().getAbsolutePath());
        if (target.isDirectory()) {
            expanded.add(target.getAbsolutePath());
        } else {
            currentFile = target;
        }
        Toast.makeText(context, context.getString(R.string.message_create_success),
                Toast.LENGTH_SHORT).show();
        listener.onFileCreated(target);
        refresh();
    }

    private void renameFile(File from, File to) {
        String oldPath = from.getAbsolutePath();
        if (!from.renameTo(to)) {
            Toast.makeText(context, context.getString(R.string.message_exec_failed),
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String newPath = to.getAbsolutePath();
        Set<String> remapped = new HashSet<>();
        for (String path : expanded) {
            if (path.equals(oldPath)) {
                remapped.add(newPath);
            } else if (path.startsWith(oldPath + File.separator)) {
                remapped.add(newPath + path.substring(oldPath.length()));
            } else {
                remapped.add(path);
            }
        }
        expanded.clear();
        expanded.addAll(remapped);
        if (currentFile != null) {
            String currentPath = currentFile.getAbsolutePath();
            if (currentPath.equals(oldPath)) {
                currentFile = to;
            } else if (currentPath.startsWith(oldPath + File.separator)) {
                currentFile = new File(newPath + currentPath.substring(oldPath.length()));
            }
        }
        Toast.makeText(context, context.getString(R.string.message_rename_success),
                Toast.LENGTH_SHORT).show();
        listener.onFileRenamed(from, to);
        refresh();
    }
}
