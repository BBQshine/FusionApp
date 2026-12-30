package net.fusionapp.ui.fragment.tools;

import android.os.Bundle;
import android.text.format.Formatter;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.project.g;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Tools -> DEX仓库.
 *
 * <p>First pick one of the IDE's projects, then select any number of DEX files from the
 * built-in {@code assets/dexmod.zip} catalog and copy them into the project's libs/ folder.</p>
 */
public class DexRepositoryActivity extends net.fusionapp.a {

    private static final String TAG = "FA2DexRepo";

    private View projectPicker;
    private View repoPanel;
    private RecyclerView projectList;
    private TextView projectEmpty;
    private RecyclerView dexList;
    private ProgressBar dexLoading;
    private TextView dexMessage;
    private TextView selectedProjectView;
    private TextView selectedPackageView;
    private TextView selectionSummary;
    private TextView selectAllView;
    private TextView addButton;
    private TextView changeProjectView;
    private View copyProgressRow;

    private ProjectAdapter projectAdapter;
    private DexAdapter dexAdapter;
    private g selectedProject;
    private final List<DexRepository.Entry> entries = new ArrayList<>();
    private final Set<String> selected = new HashSet<>();
    private boolean entriesLoading;
    private boolean entriesLoaded;
    private boolean copying;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dex_repository);

        Toolbar toolbar = findViewById(R.id.dex_toolbar);
        toolbar.setTitle(R.string.tool_dex_repository);
        setSupportActionBar(toolbar);

        projectPicker = findViewById(R.id.dex_project_picker);
        repoPanel = findViewById(R.id.dex_repo_panel);
        projectList = findViewById(R.id.dex_projects);
        projectEmpty = findViewById(R.id.dex_projects_empty);
        dexList = findViewById(R.id.dex_entries);
        dexLoading = findViewById(R.id.dex_loading);
        dexMessage = findViewById(R.id.dex_entries_message);
        selectedProjectView = findViewById(R.id.dex_selected_project);
        selectedPackageView = findViewById(R.id.dex_selected_package);
        selectionSummary = findViewById(R.id.dex_selection_summary);
        selectAllView = findViewById(R.id.dex_select_all);
        addButton = findViewById(R.id.dex_add_action);
        changeProjectView = findViewById(R.id.dex_change_project);
        copyProgressRow = findViewById(R.id.dex_copy_progress_row);

        projectList.setLayoutManager(new LinearLayoutManager(this));
        projectList.setItemAnimator(null);
        projectAdapter = new ProjectAdapter();
        projectList.setAdapter(projectAdapter);

        dexList.setLayoutManager(new LinearLayoutManager(this));
        dexList.setItemAnimator(null);
        dexAdapter = new DexAdapter();
        dexList.setAdapter(dexAdapter);

        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startAdd();
            }
        });
        changeProjectView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reselectProject();
            }
        });
        selectAllView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toggleSelectAll();
            }
        });

        loadProjects();
        loadDexEntries();
    }

    private void loadProjects() {
        List<g> projects;
        try {
            projects = net.fusionapp.project.f.a();
        } catch (Throwable error) {
            Log.e(TAG, "load projects failed", error);
            projects = null;
        }
        if (projects == null) {
            projects = new ArrayList<>();
        }
        projectAdapter.submit(projects);
        boolean empty = projects.isEmpty();
        projectEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        projectList.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void loadDexEntries() {
        if (entriesLoading || entriesLoaded) {
            return;
        }
        entriesLoading = true;
        if (repoPanel.getVisibility() == View.VISIBLE) {
            dexLoading.setVisibility(View.VISIBLE);
            dexMessage.setVisibility(View.GONE);
            dexList.setVisibility(View.GONE);
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<DexRepository.Entry> loaded = null;
                String error = null;
                try {
                    loaded = DexRepository.loadEntries(getApplicationContext());
                } catch (Throwable t) {
                    Log.e(TAG, "load dex repository failed", t);
                    error = t.getMessage() == null ? t.toString() : t.getMessage();
                }
                final List<DexRepository.Entry> finalLoaded = loaded;
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        entriesLoading = false;
                        dexLoading.setVisibility(View.GONE);
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (finalLoaded != null) {
                            entriesLoaded = true;
                            entries.clear();
                            entries.addAll(finalLoaded);
                            dexAdapter.notifyDataSetChanged();
                            if (entries.isEmpty()) {
                                dexList.setVisibility(View.GONE);
                                dexMessage.setText(R.string.dex_repo_empty);
                                dexMessage.setVisibility(View.VISIBLE);
                            } else if (repoPanel.getVisibility() == View.VISIBLE) {
                                dexList.setVisibility(View.VISIBLE);
                                dexMessage.setVisibility(View.GONE);
                            }
                            updateSelectionUi();
                        } else {
                            dexList.setVisibility(View.GONE);
                            dexMessage.setText(getString(R.string.dex_repo_load_failed,
                                    finalError == null ? "" : finalError));
                            dexMessage.setVisibility(View.VISIBLE);
                            updateSelectionUi();
                        }
                    }
                });
            }
        }, "dex-repo-load").start();
    }

    private void selectProject(g project) {
        if (copying) {
            return;
        }
        selectedProject = project;
        selected.clear();
        selectedProjectView.setText(getString(R.string.dex_repo_selected_project,
                projectTitle(project)));
        selectedPackageView.setText(projectPackage(project));
        projectPicker.setVisibility(View.GONE);
        repoPanel.setVisibility(View.VISIBLE);
        dexAdapter.notifyDataSetChanged();
        updateSelectionUi();
        if (entriesLoaded) {
            if (entries.isEmpty()) {
                dexList.setVisibility(View.GONE);
                dexMessage.setText(R.string.dex_repo_empty);
                dexMessage.setVisibility(View.VISIBLE);
            } else {
                dexList.setVisibility(View.VISIBLE);
                dexMessage.setVisibility(View.GONE);
            }
        } else if (entriesLoading) {
            dexList.setVisibility(View.GONE);
            dexMessage.setVisibility(View.GONE);
            dexLoading.setVisibility(View.VISIBLE);
        } else {
            loadDexEntries();
        }
    }

    private void reselectProject() {
        if (copying) {
            return;
        }
        selectedProject = null;
        selected.clear();
        repoPanel.setVisibility(View.GONE);
        projectPicker.setVisibility(View.VISIBLE);
        updateSelectionUi();
    }

    private void toggleSelectAll() {
        if (copying || entries.isEmpty()) {
            return;
        }
        if (selected.size() == entries.size()) {
            selected.clear();
        } else {
            selected.clear();
            for (DexRepository.Entry entry : entries) {
                selected.add(entry.name);
            }
        }
        dexAdapter.notifyDataSetChanged();
        updateSelectionUi();
    }

    private void updateSelectionUi() {
        int count = selected.size();
        selectionSummary.setText(getString(R.string.dex_repo_summary, count, entries.size()));
        boolean all = !entries.isEmpty() && count == entries.size();
        selectAllView.setText(all ? R.string.dex_repo_clear_all : R.string.dex_repo_select_all);
        selectAllView.setVisibility(entries.isEmpty() ? View.GONE : View.VISIBLE);
        boolean enabled = count > 0 && !copying && !entriesLoading;
        addButton.setEnabled(enabled);
        addButton.setAlpha(enabled ? 1f : 0.45f);
        selectAllView.setEnabled(!copying);
        changeProjectView.setEnabled(!copying);
        changeProjectView.setAlpha(copying ? 0.45f : 1f);
    }

    private void startAdd() {
        if (copying || selectedProject == null || selected.isEmpty()) {
            return;
        }
        final List<String> names = new ArrayList<>();
        for (DexRepository.Entry entry : entries) {
            if (selected.contains(entry.name)) {
                names.add(entry.name);
            }
        }
        if (names.isEmpty()) {
            return;
        }
        File libs = new File(selectedProject.j(), "libs");
        final List<String> existing = new ArrayList<>();
        for (String name : names) {
            if (new File(libs, name).isFile()) {
                existing.add(name);
            }
        }
        if (existing.isEmpty()) {
            performAdd(names);
            return;
        }
        StringBuilder sample = new StringBuilder();
        int shown = Math.min(5, existing.size());
        for (int i = 0; i < shown; i++) {
            if (i > 0) {
                sample.append('\n');
            }
            sample.append(existing.get(i));
        }
        if (existing.size() > shown) {
            sample.append("\n…");
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.dex_repo_overwrite_title)
                .setMessage(getString(R.string.dex_repo_overwrite_message, existing.size())
                        + "\n\n" + sample)
                .setPositiveButton(R.string.dex_repo_continue,
                        new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                performAdd(names);
                            }
                        })
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .show();
    }

    private void performAdd(final List<String> names) {
        if (copying || selectedProject == null) {
            return;
        }
        copying = true;
        copyProgressRow.setVisibility(View.VISIBLE);
        updateSelectionUi();
        final File projectDir = selectedProject.j();
        new Thread(new Runnable() {
            @Override
            public void run() {
                DexRepository.Result result = null;
                String error = null;
                try {
                    result = DexRepository.add(getApplicationContext(), projectDir, names);
                } catch (Throwable t) {
                    Log.e(TAG, "add dex failed", t);
                    error = t.getMessage() == null ? t.toString() : t.getMessage();
                }
                final DexRepository.Result finalResult = result;
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        copying = false;
                        copyProgressRow.setVisibility(View.GONE);
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        if (finalError != null) {
                            updateSelectionUi();
                            new MaterialAlertDialogBuilder(DexRepositoryActivity.this)
                                    .setTitle(R.string.dex_repo_error_title)
                                    .setMessage(getString(R.string.dex_repo_error, finalError))
                                    .setPositiveButton(android.R.string.ok, null)
                                    .show();
                            return;
                        }
                        if (finalResult.failed == 0) {
                            selected.clear();
                        } else {
                            Set<String> failed = new HashSet<>(finalResult.failedNames);
                            selected.retainAll(failed);
                        }
                        dexAdapter.notifyDataSetChanged();
                        updateSelectionUi();
                        showResult(finalResult);
                    }
                });
            }
        }, "dex-repo-add").start();
    }

    private void showResult(DexRepository.Result result) {
        StringBuilder message = new StringBuilder();
        if (result.totalOk() > 0) {
            message.append(getString(R.string.dex_repo_done, result.totalOk()));
            if (result.overwritten > 0) {
                message.append('\n').append(getString(R.string.dex_repo_overwritten,
                        result.overwritten));
            }
        }
        if (result.failed > 0) {
            if (message.length() > 0) {
                message.append("\n\n");
            }
            message.append(getString(R.string.dex_repo_failed, result.failed,
                    joinNames(result.failedNames, 8)));
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(result.totalOk() > 0
                        ? R.string.dex_repo_done_title : R.string.dex_repo_error_title)
                .setMessage(message.toString())
                .setPositiveButton(android.R.string.ok, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (copying) {
            return;
        }
        if (repoPanel != null && repoPanel.getVisibility() == View.VISIBLE) {
            reselectProject();
            return;
        }
        super.onBackPressed();
    }

    private static String joinNames(List<String> names, int limit) {
        StringBuilder builder = new StringBuilder();
        int count = Math.min(limit, names.size());
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append(", ");
            }
            builder.append(names.get(i));
        }
        if (names.size() > count) {
            builder.append("…");
        }
        return builder.toString();
    }

    private static String projectTitle(g project) {
        AppConfig config = project.b();
        String name = config != null && config.getName() != null
                ? config.getName() : project.j().getName();
        String version = config != null && config.getVersionName() != null
                ? config.getVersionName() : "";
        return version.isEmpty() ? name : name + " " + version;
    }

    private static String projectPackage(g project) {
        AppConfig config = project.b();
        return config != null && config.getPackageName() != null
                ? config.getPackageName() : "";
    }

    private final class ProjectAdapter extends RecyclerView.Adapter<ProjectViewHolder> {

        private List<g> items = new ArrayList<>();

        void submit(List<g> projects) {
            items = new ArrayList<>(projects);
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public ProjectViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_project_replace_project, parent, false);
            return new ProjectViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ProjectViewHolder holder, int position) {
            final g project = items.get(position);
            holder.name.setText(projectTitle(project));
            holder.pkg.setText(projectPackage(project));
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    selectProject(project);
                }
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }
    }

    private static final class ProjectViewHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView pkg;

        ProjectViewHolder(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.replace_project_name);
            pkg = itemView.findViewById(R.id.replace_project_package);
        }
    }

    private final class DexAdapter extends RecyclerView.Adapter<DexViewHolder> {

        @NonNull
        @Override
        public DexViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_dex_repository, parent, false);
            return new DexViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull DexViewHolder holder, int position) {
            final DexRepository.Entry entry = entries.get(position);
            final boolean checked = selected.contains(entry.name);
            holder.check.setChecked(checked);
            holder.name.setText(entry.name);
            holder.size.setText(Formatter.formatShortFileSize(
                    DexRepositoryActivity.this, entry.size));
            boolean exists = false;
            if (selectedProject != null) {
                exists = new File(new File(selectedProject.j(), "libs"),
                        entry.name).isFile();
            }
            holder.existing.setVisibility(exists ? View.VISIBLE : View.GONE);
            holder.itemView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (copying) {
                        return;
                    }
                    if (selected.contains(entry.name)) {
                        selected.remove(entry.name);
                    } else {
                        selected.add(entry.name);
                    }
                    notifyItemChanged(position);
                    updateSelectionUi();
                }
            });
        }

        @Override
        public int getItemCount() {
            return entries.size();
        }
    }

    private static final class DexViewHolder extends RecyclerView.ViewHolder {
        final android.widget.CheckBox check;
        final TextView name;
        final TextView size;
        final TextView existing;

        DexViewHolder(@NonNull View itemView) {
            super(itemView);
            check = itemView.findViewById(R.id.dex_entry_check);
            name = itemView.findViewById(R.id.dex_entry_name);
            size = itemView.findViewById(R.id.dex_entry_size);
            existing = itemView.findViewById(R.id.dex_entry_existing);
        }
    }
}
