package net.fusionapp.editor.ui.fragment;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import net.fusionapp.R;

import java.io.File;

/**
 * The original bottom-sheet "文件" entry now hosts the same project tree as
 * the new left and right file drawers. It occupies most of the screen height
 * like the UI reference while keeping the familiar bottom-sheet gesture.
 */
public class ProjectFileTreeDialog extends BottomSheetDialogFragment {

    private static final String ARG_ROOT = "project_root";
    private static final String ARG_CURRENT = "current_file";
    private ProjectFileTreeController controller;
    private ProjectFileTreeController.Listener delegate;

    public static ProjectFileTreeDialog newInstance(File root, File current) {
        ProjectFileTreeDialog dialog = new ProjectFileTreeDialog();
        Bundle args = new Bundle();
        args.putString(ARG_ROOT, root.getAbsolutePath());
        if (current != null) {
            args.putString(ARG_CURRENT, current.getAbsolutePath());
        }
        dialog.setArguments(args);
        return dialog;
    }

    public void setListener(ProjectFileTreeController.Listener listener) {
        this.delegate = listener;
    }

    public void updateCurrentFile(File file) {
        if (this.controller != null) {
            this.controller.setCurrentFile(file);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.view_project_file_tree, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        int height = (int) (getResources().getDisplayMetrics().heightPixels * 0.78f);
        ViewGroup.LayoutParams params = view.getLayoutParams();
        if (params != null) {
            params.height = height;
            view.setLayoutParams(params);
        } else {
            view.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, height));
        }
        controller = new ProjectFileTreeController(view,
                new ProjectFileTreeController.Listener() {
                    @Override
                    public void onFilePicked(File file) {
                        if (delegate != null) {
                            delegate.onFilePicked(file);
                        }
                    }

                    @Override
                    public void onFileCreated(File file) {
                        if (delegate != null) {
                            delegate.onFileCreated(file);
                        }
                    }

                    @Override
                    public void onFileRenamed(File oldFile, File newFile) {
                        if (delegate != null) {
                            delegate.onFileRenamed(oldFile, newFile);
                        }
                    }

                    @Override
                    public void onFilesDeleted(java.util.List<File> files) {
                        if (delegate != null) {
                            delegate.onFilesDeleted(files);
                        }
                    }

                    @Override
                    public void onImportFilesRequested(File directory) {
                        if (delegate != null) {
                            delegate.onImportFilesRequested(directory);
                        }
                    }

                    @Override
                    public void onCloseRequested() {
                        dismissAllowingStateLoss();
                    }
                });
        Bundle args = getArguments();
        if (args != null && args.getString(ARG_ROOT) != null) {
            File root = new File(args.getString(ARG_ROOT));
            String currentPath = args.getString(ARG_CURRENT);
            File current = currentPath == null ? null : new File(currentPath);
            controller.setProject(root, current);
        }
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog instanceof BottomSheetDialog && getView() != null) {
            View sheet = ((BottomSheetDialog) dialog)
                    .findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        }
    }

    @Override
    public void onDestroyView() {
        this.controller = null;
        super.onDestroyView();
    }

    public void onFilesImported(File folder) {
        if (this.controller != null) {
            this.controller.onFilesImported(folder);
        }
    }
}
