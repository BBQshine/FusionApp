package net.fusionapp.ui.fragment.tools;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import android.content.Context;
import android.widget.ProgressBar;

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
import java.util.List;

/**
 * Tools -> 项目内替换.
 *
 * <p>Flow: warning dialog -> choose a project -> enter the search text and replacement text ->
 * replace every occurrence in all .lua / .aly files below the project.</p>
 */
public class ProjectReplaceActivity extends net.fusionapp.a {

    private static final String TAG = "FA2Replace";

    private LinearLayout pickerView;
    private ScrollView formView;
    private RecyclerView projectListView;
    private TextView projectEmptyView;
    private TextView selectedProjectView;
    private EditText targetInput;
    private EditText replacementInput;
    private TextView actionButton;
    private TextView reselectButton;
    private LinearLayout progressRow;
    private ProgressBar progressBar;

    private ProjectAdapter adapter;
    private g selectedProject;
    private boolean replacing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
        setContentView(R.layout.activity_project_replace);

        Toolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setTitle(R.string.tool_project_replace);
        setSupportActionBar(toolbar);

        pickerView = findViewById(R.id.replace_picker);
        formView = findViewById(R.id.replace_form);
        projectListView = findViewById(R.id.replace_projects);
        projectEmptyView = findViewById(R.id.replace_empty);
        selectedProjectView = findViewById(R.id.replace_selected_project);
        targetInput = findViewById(R.id.replace_target);
        replacementInput = findViewById(R.id.replace_replacement);
        actionButton = findViewById(R.id.replace_action);
        reselectButton = findViewById(R.id.replace_reselect);
        progressRow = findViewById(R.id.replace_progress_row);
        progressBar = findViewById(R.id.replace_progress);

        projectListView.setLayoutManager(new LinearLayoutManager(this));
        projectListView.setItemAnimator(null);
        adapter = new ProjectAdapter();
        projectListView.setAdapter(adapter);

        actionButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performReplace();
            }
        });
        reselectButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                reselectProject();
            }
        });

        showWarning();
    }

    private void showWarning() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tool_project_replace)
                .setMessage(R.string.project_replace_warning)
                .setCancelable(false)
                .setNegativeButton(R.string.project_replace_cancel,
                        new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                finish();
                            }
                        })
                .setPositiveButton(R.string.project_replace_ack,
                        new android.content.DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(android.content.DialogInterface dialog, int which) {
                                loadProjects();
                            }
                        })
                .show();
    }

    private void loadProjects() {
        List<g> projects;
        try {
            projects = net.fusionapp.project.f.a();
        } catch (Throwable t) {
            Log.e(TAG, "load projects failed", t);
            projects = null;
        }
        if (projects == null) {
            projects = new ArrayList<>();
        }
        adapter.submit(projects);
        boolean empty = projects.isEmpty();
        projectEmptyView.setVisibility(empty ? View.VISIBLE : View.GONE);
        projectListView.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void selectProject(g project) {
        if (replacing) {
            return;
        }
        selectedProject = project;
        AppConfig config = project.b();
        String name = project.j().getName();
        if (config != null && config.getName() != null) {
            name = config.getName();
        }
        selectedProjectView.setText(getString(R.string.project_replace_selected, name));
        targetInput.setText("");
        replacementInput.setText("");
        pickerView.setVisibility(View.GONE);
        formView.setVisibility(View.VISIBLE);
        formView.scrollTo(0, 0);
    }

    private void reselectProject() {
        if (replacing) {
            return;
        }
        selectedProject = null;
        hideKeyboard();
        formView.setVisibility(View.GONE);
        pickerView.setVisibility(View.VISIBLE);
        loadProjects();
    }

    private void hideKeyboard() {
        View focus = getCurrentFocus();
        if (focus == null) {
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(focus.getWindowToken(), 0);
        }
    }

    private void performReplace() {
        if (replacing || selectedProject == null) {
            return;
        }
        final String target = targetInput.getText().toString();
        final String replacement = replacementInput.getText().toString();
        if (target.isEmpty()) {
            Toast.makeText(this, R.string.project_replace_empty_target, Toast.LENGTH_SHORT).show();
            targetInput.requestFocus();
            return;
        }
        if (target.equals(replacement)) {
            Toast.makeText(this, R.string.project_replace_same, Toast.LENGTH_SHORT).show();
            return;
        }

        replacing = true;
        actionButton.setEnabled(false);
        actionButton.setAlpha(0.5f);
        reselectButton.setEnabled(false);
        reselectButton.setAlpha(0.5f);
        progressRow.setVisibility(View.VISIBLE);
        progressBar.setVisibility(View.VISIBLE);
        hideKeyboard();

        final File projectDir = selectedProject.j();
        new Thread(new Runnable() {
            @Override
            public void run() {
                ProjectReplacer.Result result = null;
                String error = null;
                try {
                    result = ProjectReplacer.replace(projectDir, target, replacement);
                } catch (Throwable t) {
                    Log.e(TAG, "replace failed", t);
                    error = t.getMessage() == null ? t.toString() : t.getMessage();
                }
                final ProjectReplacer.Result finalResult = result;
                final String finalError = error;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (isFinishing() || isDestroyed()) {
                            return;
                        }
                        replacing = false;
                        actionButton.setEnabled(true);
                        actionButton.setAlpha(1f);
                        reselectButton.setEnabled(true);
                        reselectButton.setAlpha(1f);
                        progressRow.setVisibility(View.GONE);
                        if (finalError != null) {
                            showError(finalError);
                        } else {
                            showResult(finalResult);
                        }
                    }
                });
            }
        }, "project-replace").start();
    }

    private void showResult(ProjectReplacer.Result result) {
        String message;
        if (result == null || result.scannedFiles == 0) {
            message = getString(R.string.project_replace_no_text_files);
        } else if (result.replacements == 0) {
            message = getString(R.string.project_replace_none);
        } else {
            message = getString(R.string.project_replace_result, result.scannedFiles,
                    result.changedFiles, result.replacements);
        }
        if (result != null && result.failedFiles > 0) {
            message = message + "\n" + getString(R.string.project_replace_failed_files,
                    result.failedFiles);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_replace_done_title)
                .setMessage(message)
                .setPositiveButton(R.string.project_replace_ok, null)
                .show();
    }

    private void showError(String error) {
        String message = error == null ? "" : error;
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.project_replace_error)
                .setMessage(message)
                .setPositiveButton(R.string.project_replace_ok, null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (replacing) {
            return;
        }
        if (formView != null && formView.getVisibility() == View.VISIBLE) {
            reselectProject();
            return;
        }
        super.onBackPressed();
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
}
