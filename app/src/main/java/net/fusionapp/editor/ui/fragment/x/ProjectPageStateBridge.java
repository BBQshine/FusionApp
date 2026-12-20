package net.fusionapp.editor.ui.fragment.x;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.ActionBar;

import net.fusionapp.project.g;
import net.fusionapp.project.ProjectPageInfo;

import java.io.File;

/**
 * j0 (the per-page editor fragment) is normally constructed with
 * {@code new j0(ProjectPageInfo)}. Its project/page fields are not arguments,
 * so a process-death restore used the no-arg constructor and left g==null.
 * Its child fragments (页与指示器 h0 / 浏览器与脚本 webco.k etc.) were still
 * restored by FragmentManager and crashed on the missing ViewConfig / page info.
 *
 * Persist only the two strings needed to recreate ProjectPageInfo in Fragment
 * arguments. They survive process death through FragmentManager state.
 */
public final class ProjectPageStateBridge {

    private static final String KEY_PAGE_ROOT = "__fa2_restore_page_root";
    private static final String KEY_PAGE_NAME = "__fa2_restore_page_name";
    private static volatile File sPendingProjectRoot;
    private static volatile CharSequence sPendingTitle;

    private ProjectPageStateBridge() {
    }

    /** Called from the patched j0(ProjectPageInfo) constructor. */
    public static void install(j0 fragment, ProjectPageInfo info) {
        if (fragment == null || info == null || info.getRootDir() == null
                || info.getPageName() == null || info.getPageName().isEmpty()) {
            return;
        }
        Bundle arguments = fragment.getArguments();
        if (arguments == null) {
            arguments = new Bundle();
        } else {
            arguments = new Bundle(arguments);
        }
        arguments.putString(KEY_PAGE_ROOT, info.getRootDir().getAbsolutePath());
        arguments.putString(KEY_PAGE_NAME, info.getPageName());
        fragment.setArguments(arguments);
    }

    /** Called at the start of j0.onCreate before its normal state loading. */
    public static ProjectPageInfo restore(j0 fragment, ProjectPageInfo current) {
        if (current != null || fragment == null) {
            return current;
        }
        Bundle arguments = fragment.getArguments();
        if (arguments == null) {
            return null;
        }
        String root = arguments.getString(KEY_PAGE_ROOT);
        String page = arguments.getString(KEY_PAGE_NAME);
        if (root == null || root.isEmpty() || page == null || page.isEmpty()) {
            return null;
        }
        sPendingProjectRoot = new File(root);
        return new ProjectPageInfo(sPendingProjectRoot, page);
    }

    /**
     * The restored j0 fragment runs during FragmentActivity.onCreate, before
     * EditorActivity's own onCreate body creates project.g / stores it in the
     * activity-scoped tab ViewModel. j0.r() reads that ViewModel right away.
     * Seed its project LiveData with a model rebuilt from the persisted page
     * root. EditorActivity later replaces it with the same project loaded from
     * its intent. The pending root is consumed at most once.
     */
    public static g takePendingProject() {
        File root = sPendingProjectRoot;
        sPendingProjectRoot = null;
        if (root == null) {
            return null;
        }
        try {
            return new g(root);
        } catch (Throwable error) {
            Log.w("FusionEditor", "could not rebuild project for restored editor", error);
            return null;
        }
    }

    /**
     * j0.onCreate runs inside FragmentActivity.onCreate's super call after a
     * process-death restore. At that point EditorActivity has not yet called
     * setSupportActionBar, so getSupportActionBar() is null and the original
     * unconditional setTitle crashes. Once the Activity body finishes the
     * normal page title is applied by the rest of the restored UI flow.
     */
    public static void setTitleIfPresent(ActionBar bar, CharSequence title) {
        if (title == null) {
            return;
        }
        if (bar != null) {
            bar.setTitle(title);
        } else {
            // EditorActivity has not installed its Toolbar yet (the restored
            // fragment is created inside FragmentActivity.onCreate's super).
            // j0.onViewCreated runs after the Activity body; apply it there.
            sPendingTitle = title;
        }
    }

    /** Called from j0.onViewCreated in place of ActionBar.setSubtitle. */
    public static void setSubtitleAndApplyTitle(ActionBar bar, CharSequence subtitle) {
        if (bar == null) {
            return;
        }
        if (subtitle != null) {
            bar.setSubtitle(subtitle);
        }
        CharSequence pending = sPendingTitle;
        sPendingTitle = null;
        if (pending != null) {
            bar.setTitle(pending);
        }
    }
}
