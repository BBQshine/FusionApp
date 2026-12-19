package net.fusionapp.ui.fragment.tools;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.DocumentsContract;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.fusionapp.R;
import net.fusionapp.project.g;
import net.fusionapp.ui.f.e.ProjectListRefresh;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Tools -> 备份源码. Lists all projects, lets the user pick any subset (or all),
 * and writes the selected project directories into one ZIP chosen through SAF.
 */
public class SourceBackupActivity extends net.fusionapp.a {
    private static final String TAG = "FA2SourceBackup";
    private static final int REQUEST_SAVE_ZIP = 5521;
    private static final int REQUEST_RESTORE_ZIP = 5522;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<BackupProject> projects = new ArrayList<>();
    private final Set<String> selected = new LinkedHashSet<>();

    private RecyclerView list;
    private BackupAdapter adapter;
    private TextView summaryView;
    private TextView selectAllView;
    private TextView actionView;
    private TextView restoreView;
    private TextView emptyView;
    private View progressRow;
    private ProgressBar progressBar;
    private TextView progressText;

    private final List<String> pendingDirs = new ArrayList<>();
    private String pendingName = "";
    private boolean working;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_source_backup);

        Toolbar toolbar = findViewById(R.id.source_backup_toolbar);
        toolbar.setTitle(R.string.tool_source_backup);
        setSupportActionBar(toolbar);

        list = findViewById(R.id.source_backup_projects);
        summaryView = findViewById(R.id.source_backup_summary);
        selectAllView = findViewById(R.id.source_backup_select_all);
        actionView = findViewById(R.id.source_backup_action);
        restoreView = findViewById(R.id.source_backup_restore);
        emptyView = findViewById(R.id.source_backup_empty);
        progressRow = findViewById(R.id.source_backup_progress_row);
        progressBar = progressRow.findViewById(R.id.source_backup_progress_bar);
        progressText = findViewById(R.id.source_backup_progress_text);

        list.setLayoutManager(new LinearLayoutManager(this));
        list.setItemAnimator(null);
        adapter = new BackupAdapter();
        list.setAdapter(adapter);

        selectAllView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                if (working || projects.isEmpty()) {
                    return;
                }
                if (selected.size() == projects.size()) {
                    selected.clear();
                } else {
                    for (BackupProject project : projects) {
                        selected.add(project.key);
                    }
                }
                adapter.notifyDataSetChanged();
                updateControls();
            }
        });

        actionView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseSaveLocation();
            }
        });
        restoreView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                chooseRestoreFile();
            }
        });

        loadProjects();
    }

    private void loadProjects() {
        projects.clear();
        selected.clear();
        List<g> all = net.fusionapp.project.f.a();
        if (all != null) {
            for (g item : all) {
                File dir;
                try {
                    dir = item.j();
                } catch (Throwable error) {
                    continue;
                }
                if (dir == null || !dir.isDirectory()) {
                    continue;
                }
                int pages = 0;
                try {
                    List<File> pageDirs = item.f();
                    pages = pageDirs == null ? 0 : pageDirs.size();
                } catch (Throwable ignored) {
                }
                projects.add(new BackupProject(dir.getName(), dir,
                        readPackageName(dir), pages));
            }
        }
        adapter.notifyDataSetChanged();
        boolean empty = projects.isEmpty();
        list.setVisibility(empty ? View.GONE : View.VISIBLE);
        emptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        updateControls();
    }

    private void updateControls() {
        int count = selected.size();
        summaryView.setText(getString(R.string.source_backup_summary, count, projects.size()));
        boolean all = !projects.isEmpty() && count == projects.size();
        selectAllView.setText(all ? R.string.source_backup_clear_all
                : R.string.source_backup_select_all);
        selectAllView.setEnabled(!working && !projects.isEmpty());
        selectAllView.setAlpha(working || projects.isEmpty() ? 0.45f : 1f);

        actionView.setText(count > 0
                ? getString(R.string.source_backup_action_count, count)
                : getString(R.string.source_backup_action));
        actionView.setEnabled(!working && count > 0);
        actionView.setAlpha(!working && count > 0 ? 1f : 0.45f);
        restoreView.setEnabled(!working);
        restoreView.setAlpha(!working ? 1f : 0.45f);

        if (working) {
            progressRow.setVisibility(View.VISIBLE);
        } else {
            progressRow.setVisibility(View.GONE);
            progressBar.setVisibility(View.GONE);
        }
    }

    private void toggle(BackupProject project) {
        if (working) {
            return;
        }
        if (!selected.remove(project.key)) {
            selected.add(project.key);
        }
        adapter.notifyDataSetChanged();
        updateControls();
    }

    private void chooseSaveLocation() {
        if (working) {
            return;
        }
        if (selected.isEmpty()) {
            toast(R.string.source_backup_no_selection);
            return;
        }
        pendingDirs.clear();
        for (BackupProject project : projects) {
            if (selected.contains(project.key)) {
                pendingDirs.add(project.dir.getAbsolutePath());
            }
        }
        if (pendingDirs.isEmpty()) {
            toast(R.string.source_backup_no_selection);
            return;
        }
        pendingName = "FusionApp_源码备份_"
                + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".zip";
        working = true;
        progressText.setText(R.string.source_backup_preparing);
        progressBar.setVisibility(View.VISIBLE);
        updateControls();

        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("application/zip");
        intent.putExtra(Intent.EXTRA_TITLE, pendingName);
        try {
            Uri download = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", "primary:Download");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, download);
            }
        } catch (Throwable ignored) {
        }
        try {
            startActivityForResult(intent, REQUEST_SAVE_ZIP);
        } catch (Throwable error) {
            working = false;
            updateControls();
            toast(getString(R.string.source_backup_open_failed, message(error)));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_RESTORE_ZIP) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                working = false;
                updateControls();
                return;
            }
            Uri source = data.getData();
            startRestore(source, displayName(source));
            return;
        }
        if (requestCode != REQUEST_SAVE_ZIP) {
            return;
        }
        if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
            working = false;
            updateControls();
            return;
        }
        Uri target = data.getData();
        startZip(target);
    }

    private void startZip(final Uri target) {
        final List<File> dirs = new ArrayList<>();
        for (String path : pendingDirs) {
            dirs.add(new File(path));
        }
        final String fileName = pendingName;
        if (dirs.isEmpty()) {
            working = false;
            updateControls();
            return;
        }
        final Context app = getApplicationContext();
        final File workDir = new File(app.getCacheDir(),
                "source_backup_work_" + System.nanoTime());
        final List<String> names = new ArrayList<>();
        for (File dir : dirs) {
            names.add(dir.getName());
        }
        working = true;
        progressRow.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        progressText.setText(R.string.source_backup_preparing);
        updateControls();

        new Thread(new Runnable() {
            @Override
            public void run() {
                SourceBackup.Result result = null;
                Throwable failure = null;
                try {
                    OutputStream output = app.getContentResolver().openOutputStream(target, "w");
                    if (output == null) {
                        throw new IOException("无法打开输出流");
                    }
                    result = SourceBackup.writeZip(output, dirs, workDir,
                            new SourceBackup.Progress() {
                        @Override
                        public void onProgress(final int filesDone, long bytesDone,
                                                String current) {
                            mainHandler.post(new Runnable() {
                                @Override
                                public void run() {
                                    if (isFinishing() || isDestroyed()) {
                                        return;
                                    }
                                    progressText.setText(getString(
                                            R.string.source_backup_working, filesDone));
                                }
                            });
                        }
                    });
                } catch (Throwable error) {
                    Log.w(TAG, "source backup failed", error);
                    failure = error;
                    try {
                        DocumentsContract.deleteDocument(app.getContentResolver(), target);
                    } catch (Throwable ignored) {
                    }
                } finally {
                    deleteTree(workDir);
                }
                final SourceBackup.Result finalResult = result;
                final Throwable finalFailure = failure;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        working = false;
                        progressBar.setVisibility(View.GONE);
                        updateControls();
                        if (finalFailure != null) {
                            toast(getString(R.string.source_backup_failed,
                                    message(finalFailure)));
                            return;
                        }
                        String message = getString(R.string.source_backup_success,
                                names.size(), finalResult == null ? 0 : finalResult.files);
                        if (fileName != null && !fileName.isEmpty()) {
                            message += "\n" + getString(R.string.source_backup_saved_name,
                                    fileName);
                        }
                        Toast.makeText(SourceBackupActivity.this, message,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "fa2-source-backup").start();
    }

    private void chooseRestoreFile() {
        if (working) {
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        try {
            Uri download = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", "primary:Download");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, download);
            }
        } catch (Throwable ignored) {
        }
        working = true;
        progressRow.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        progressText.setText(R.string.source_restore_preparing);
        updateControls();
        try {
            startActivityForResult(intent, REQUEST_RESTORE_ZIP);
        } catch (Throwable error) {
            working = false;
            updateControls();
            toast(getString(R.string.source_restore_open_failed, message(error)));
        }
    }

    private String displayName(Uri uri) {
        String name = null;
        try (Cursor cursor = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (index >= 0) {
                    name = cursor.getString(index);
                }
            }
        } catch (Throwable ignored) {
        }
        if (name == null || name.trim().isEmpty()) {
            name = uri.getLastPathSegment();
        }
        return name == null ? "" : name;
    }

    private void startRestore(final Uri source, final String fileName) {
        final Context app = getApplicationContext();
        final File workDir = new File(app.getCacheDir(),
                "source_restore_work_" + System.nanoTime());
        working = true;
        progressRow.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        progressText.setText(R.string.source_restore_preparing);
        updateControls();
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<SourceRestore.Plan> plans = null;
                Throwable failure = null;
                try {
                    if (!workDir.isDirectory() && !workDir.mkdirs()) {
                        throw new IOException("无法创建还原临时目录");
                    }
                    File selected = new File(workDir, "selected_backup.bin");
                    InputStream sourceStream = app.getContentResolver().openInputStream(source);
                    if (sourceStream == null) {
                        throw new IOException("无法读取所选备份文件");
                    }
                    try (InputStream input = sourceStream;
                         OutputStream output = new FileOutputStream(selected)) {
                        byte[] buffer = new byte[64 * 1024];
                        int read;
                        while ((read = input.read(buffer)) != -1) {
                            output.write(buffer, 0, read);
                        }
                    }
                    plans = SourceRestore.prepare(selected, fileName, workDir);
                    if (plans.isEmpty()) {
                        throw new IOException(app.getString(R.string.source_restore_invalid_archive));
                    }
                } catch (Throwable error) {
                    Log.w(TAG, "source restore prepare failed", error);
                    failure = error;
                }
                final List<SourceRestore.Plan> finalPlans = plans;
                final Throwable finalFailure = failure;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            deleteTree(workDir);
                            return;
                        }
                        if (finalFailure != null) {
                            working = false;
                            progressBar.setVisibility(View.GONE);
                            updateControls();
                            deleteTree(workDir);
                            toast(getString(R.string.source_restore_failed,
                                    message(finalFailure)));
                            return;
                        }
                        final List<String> conflicts = new ArrayList<>();
                        File projectsRoot = net.fusionapp.project.d.b();
                        if (projectsRoot != null) {
                            for (SourceRestore.Plan plan : finalPlans) {
                                if (new File(projectsRoot, plan.name).exists()) {
                                    conflicts.add(plan.name);
                                }
                            }
                        }
                        if (conflicts.isEmpty()) {
                            runRestore(workDir, finalPlans);
                            return;
                        }
                        progressText.setText(R.string.source_restore_waiting_confirm);
                        new AlertDialog.Builder(SourceBackupActivity.this)
                                .setTitle(R.string.source_restore_conflict_title)
                                .setMessage(getString(R.string.source_restore_conflict_message,
                                        joinNames(conflicts)))
                                .setPositiveButton(R.string.source_restore_confirm,
                                        (dialog, which) -> runRestore(workDir, finalPlans))
                                .setNegativeButton(R.string.source_restore_cancel,
                                        (dialog, which) -> cancelRestore(workDir))
                                .setOnCancelListener(dialog -> cancelRestore(workDir))
                                .show();
                    }
                });
            }
        }, "fa2-source-restore-prepare").start();
    }

    private static String joinNames(List<String> names) {
        StringBuilder builder = new StringBuilder();
        for (String name : names) {
            if (builder.length() > 0) {
                builder.append("、");
            }
            builder.append(name);
        }
        return builder.toString();
    }

    private void cancelRestore(File workDir) {
        deleteTree(workDir);
        working = false;
        progressBar.setVisibility(View.GONE);
        updateControls();
        toast(R.string.source_restore_cancelled);
    }

    private void runRestore(final File workDir, final List<SourceRestore.Plan> plans) {
        final File projectsRoot = net.fusionapp.project.d.b();
        if (projectsRoot == null) {
            deleteTree(workDir);
            working = false;
            progressBar.setVisibility(View.GONE);
            updateControls();
            toast(getString(R.string.source_restore_failed, "找不到工程目录"));
            return;
        }
        working = true;
        progressRow.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        progressText.setText(R.string.source_restore_preparing);
        updateControls();
        new Thread(new Runnable() {
            @Override
            public void run() {
                SourceRestore.Result result = null;
                Throwable failure = null;
                try {
                    result = SourceRestore.restore(projectsRoot, plans,
                            new SourceRestore.Progress() {
                                @Override
                                public void onProgress(final int filesDone, long bytesDone,
                                                        String current) {
                                    mainHandler.post(new Runnable() {
                                        @Override
                                        public void run() {
                                            if (isFinishing() || isDestroyed()) {
                                                return;
                                            }
                                            if (working) {
                                                progressText.setText(getString(
                                                        R.string.source_restore_working, filesDone));
                                            }
                                        }
                                    });
                                }
                            });
                } catch (Throwable error) {
                    Log.w(TAG, "source restore failed", error);
                    failure = error;
                } finally {
                    deleteTree(workDir);
                }
                final SourceRestore.Result finalResult = result;
                final Throwable finalFailure = failure;
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        working = false;
                        progressBar.setVisibility(View.GONE);
                        updateControls();
                        if (finalFailure != null) {
                            toast(getString(R.string.source_restore_failed,
                                    message(finalFailure)));
                            return;
                        }
                        loadProjects();
                        ProjectListRefresh.refreshHome();
                        String message = getString(R.string.source_restore_success,
                                finalResult == null ? 0 : finalResult.projects,
                                finalResult == null ? 0 : finalResult.files);
                        Toast.makeText(SourceBackupActivity.this, message,
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        }, "fa2-source-restore").start();
    }

    private void toast(int res) {
        Toast.makeText(this, res, Toast.LENGTH_SHORT).show();
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private static String message(Throwable error) {
        String message = error == null ? null : error.getMessage();
        return message == null || message.isEmpty()
                ? (error == null ? "未知错误" : error.getClass().getSimpleName()) : message;
    }

    private static void deleteTree(File file) {
        if (file == null) {
            return;
        }
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) {
                deleteTree(child);
            }
        }
        if (!file.delete() && file.exists()) {
            Log.w(TAG, "unable to delete temp file: " + file.getAbsolutePath());
        }
    }

    private static String readPackageName(File projectDir) {
        File file = new File(projectDir, "app.json");
        if (!file.isFile()) {
            return "";
        }
        try (InputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            JSONObject json = new JSONObject(output.toString(StandardCharsets.UTF_8.name()));
            return json.optString("packageName", "");
        } catch (Throwable ignored) {
            return "";
        }
    }

    private static final class BackupProject {
        final String name;
        final File dir;
        final String key;
        final String packageName;
        final int pages;

        BackupProject(String name, File dir, String packageName, int pages) {
            this.name = name;
            this.dir = dir;
            this.key = dir.getAbsolutePath();
            this.packageName = packageName == null ? "" : packageName;
            this.pages = pages;
        }
    }

    private final class BackupAdapter extends RecyclerView.Adapter<BackupHolder> {
        @NonNull
        @Override
        public BackupHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new BackupHolder(LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_source_backup_project, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull BackupHolder holder, int position) {
            final BackupProject project = projects.get(position);
            holder.name.setText(project.name);
            String detail = project.packageName;
            String pages = getString(R.string.source_backup_pages, project.pages);
            holder.detail.setText(detail.isEmpty() ? pages : detail + " · " + pages);
            holder.check.setChecked(selected.contains(project.key));
            holder.card.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    toggle(project);
                }
            });
        }

        @Override
        public int getItemCount() {
            return projects.size();
        }
    }

    private static final class BackupHolder extends RecyclerView.ViewHolder {
        final View card;
        final CheckBox check;
        final TextView name;
        final TextView detail;

        BackupHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.source_backup_project_card);
            check = itemView.findViewById(R.id.source_backup_project_check);
            name = itemView.findViewById(R.id.source_backup_project_name);
            detail = itemView.findViewById(R.id.source_backup_project_detail);
        }
    }
}
