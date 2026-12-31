package net.fusionapp.ui.f.e;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.appcompat.view.menu.MenuBuilder;
import androidx.appcompat.view.menu.MenuPopupHelper;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.androlua.LuaUtil;
import com.google.android.material.snackbar.Snackbar;

import net.fusionapp.MainActivity;
import net.fusionapp.R;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.project.ProjectDialogs;
import net.fusionapp.project.ProjectPin;
import net.fusionapp.project.RecycleBin;
import net.fusionapp.project.RecycleBinActivity;
import net.fusionapp.project.g;
import net.fusionapp.ui.e.m;
import net.fusionapp.ui.view.ProjectSectionDecoration;
import net.fusionapp.ui.view.ProjectSwipeLayout;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.List;
import java.util.Objects;

/**
 * Home page project list fragment, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.f.e.b and inner classes b$a..b$f, b$e$a).
 *
 * <p>ProjectListRefresh.refresh() is called directly from B(File) (retiring
 * PatchProjectListRefresh), and the pin menu/card decoration hooks now live in this
 * source file (retiring PatchProjectPin). The export flow keeps the original SAF
 * copy behaviour but uses a worker thread instead of the Kotlin coroutine state
 * machines that CFR could not reproduce cleanly.</p>
 */
public final class b extends net.fusionapp.ui.f.a
        implements com.chad.library.a.a.f.d {

    private c d;
    private net.fusionapp.ui.adapter.f e;
    private FrameLayout f;
    private int g;

    private void A(g info) {
        ProjectDialogs.confirmDelete(this, info, () -> x(info));
    }

    private void u(g info) {
        kotlin.z.c.i.d(info, "projectInfo");
        File file = info.j();
        kotlin.z.c.i.d(file, "projectInfo.projectDir");
        Intent intent = EditorActivity.p.a(requireActivity(), file.getAbsolutePath());
        requireActivity().startActivity(intent);
    }

    private void v() {
        View root = requireView();
        RecyclerView recycler = root.findViewById(R.id.recycler_view);
        recycler.setLayoutManager(new LinearLayoutManager(requireActivity()));
        c model = this.d;
        if (model == null) {
            throw new NullPointerException("projectViewModel");
        }
        LiveData<List<g>> projects = model.a();
        kotlin.z.c.i.d(projects, "projectViewModel!!.projects");
        this.e = new net.fusionapp.ui.adapter.f(R.layout.list_item_projects,
                projects.getValue());
        final ProjectSectionDecoration sections =
                new ProjectSectionDecoration(requireContext());
        sections.setProjects(projects.getValue());
        recycler.addItemDecoration(sections);
        projects.observe(getViewLifecycleOwner(), list -> {
            ProjectPin.applyOrder(b.this, list);
            sections.setProjects(list);
            kotlin.z.c.i.e(list, "projectInfos");
            y(list.isEmpty());
            net.fusionapp.ui.adapter.f adapter = b.this.e;
            if (adapter == null) {
                kotlin.z.c.i.t("adapter");
                return;
            }
            adapter.notifyDataSetChanged();
        });
        net.fusionapp.ui.adapter.f adapter = this.e;
        if (adapter == null) {
            kotlin.z.c.i.t("adapter");
            return;
        }
        adapter.setListener(new net.fusionapp.ui.adapter.f.Listener() {
            @Override
            public void onProjectClick(int position, g project) {
                u(project);
            }

            @Override
            public void onProjectLongPress(View anchor, int position, g project) {
                w(anchor, position);
            }

            @Override
            public void onProjectPin(int position, g project, View actionView) {
                ProjectDialogs.confirmTogglePin(b.this, project);
            }

            @Override
            public void onProjectDelete(int position, g project, View actionView) {
                A(project);
            }
        });
        recycler.setAdapter(adapter);
        recycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrollStateChanged(RecyclerView recyclerView, int newState) {
                if (newState != RecyclerView.SCROLL_STATE_IDLE) {
                    ProjectSwipeLayout.closeCurrent(true);
                }
            }
        });
    }

    @SuppressLint({"RestrictedApi"})
    private void w(View anchor, int position) {
        MenuBuilder menuBuilder = new MenuBuilder(requireActivity());
        String[] labels = requireActivity().getResources()
                .getStringArray(R.array.projects_menu);
        final String[] menuLabels = ProjectPin.decorateMenuLabels(this, position, labels);
        for (String label : menuLabels) {
            menuBuilder.add(label);
        }
        menuBuilder.setCallback(new MenuBuilder.Callback() {
            @Override
            public boolean onMenuItemSelected(MenuBuilder menu, MenuItem item) {
                kotlin.z.c.i.e(menu, "menu");
                kotlin.z.c.i.e(item, "item");
                String title = item.getTitle().toString();
                ProjectPin.handleMenu(b.this, menuLabels, position, title);
                if (kotlin.z.c.i.a(title, menuLabels[0])) {
                    List<g> current = null;
                    c model = b.this.d;
                    if (model != null && model.a() != null
                            && model.a().getValue() != null) {
                        current = model.a().getValue();
                    }
                    if (current != null && position >= 0 && position < current.size()) {
                        b.this.A(current.get(position));
                    }
                } else if (kotlin.z.c.i.a(title, menuLabels[1])) {
                    List<g> projects = null;
                    c model = b.this.d;
                    if (model != null && model.a() != null
                            && model.a().getValue() != null) {
                        projects = model.a().getValue();
                    }
                    g info = projects == null ? null : projects.get(position);
                    if (info != null) {
                        AppConfig config = info.b();
                        kotlin.z.c.i.d(config, "it.appConfig");
                        String fileName = config.getName() + "_"
                                + config.getVersionName() + ".fap";
                        Intent intent = net.fusionapp.core.util.g.b("*/*", fileName);
                        b.this.startActivityForResult(intent, 2);
                        b.this.g = position;
                    }
                }
                return false;
            }

            @Override
            public void onMenuModeChange(MenuBuilder menu) {
                kotlin.z.c.i.e(menu, "menu");
            }
        });
        new MenuPopupHelper(requireActivity(), menuBuilder, anchor).show();
    }

    private void x(g info) {
        if (info == null || info.j() == null || this.d == null || this.d.a() == null) {
            return;
        }
        LiveData<List<g>> live = this.d.a();
        List<g> projects = live.getValue();
        if (projects == null) {
            return;
        }
        int position = projects.indexOf(info);
        if (position < 0) {
            String path = info.j().getAbsolutePath();
            for (int i = 0; i < projects.size(); i++) {
                g candidate = projects.get(i);
                if (candidate != null && candidate.j() != null
                        && candidate.j().getAbsolutePath().equals(path)) {
                    position = i;
                    break;
                }
            }
        }
        if (position < 0 || position >= projects.size()) {
            return;
        }
        String path = info.j().getAbsolutePath();
        RecycleBin.Entry recycled;
        try {
            recycled = RecycleBin.moveToRecycleBin(requireContext(), info.j());
        } catch (Throwable error) {
            Toast.makeText(requireContext(),
                    "移入回收站失败：" + error.getMessage(), Toast.LENGTH_LONG).show();
            return;
        }
        ProjectPin.remove(requireContext(), path);
        projects.remove(position);
        // Called from the delete-dialog click on the main thread; this androidx
        // version keeps MutableLiveData.postValue protected, so setValue is used.
        if (live instanceof androidx.lifecycle.MutableLiveData) {
            ((androidx.lifecycle.MutableLiveData<List<g>>) live).setValue(projects);
        }
        MainActivity current = f();
        Snackbar snackbar = current == null
                ? Snackbar.make(requireView(), R.string.recycle_bin_moved, Snackbar.LENGTH_LONG)
                : current.z(R.string.recycle_bin_moved, Snackbar.LENGTH_LONG);
        snackbar.setAction("撤销", view -> {
            String restored = RecycleBin.restore(requireContext(), recycled);
            if (restored == null) {
                Toast.makeText(requireContext(), "恢复失败，请到回收站重试",
                        Toast.LENGTH_LONG).show();
                return;
            }
            Toast.makeText(requireContext(), "已恢复工程：" + restored,
                    Toast.LENGTH_SHORT).show();
            if (b.this.d != null) {
                ProjectListRefresh.refresh(b.this.d);
            }
        });
        snackbar.show();
    }

    private void y(boolean empty) {
        View emptyView = requireView().findViewById(R.id.empty_view);
        if (!empty) {
            if (emptyView != null) {
                emptyView.setVisibility(View.GONE);
            }
            return;
        }
        if (emptyView != null) {
            emptyView.setVisibility(View.VISIBLE);
            return;
        }
        View inflated = requireActivity().getLayoutInflater()
                .inflate(R.layout.empty_view, null, false);
        FrameLayout layout = this.f;
        if (layout != null) {
            layout.addView(inflated);
            int margin = requireActivity().getResources()
                    .getDimensionPixelOffset(R.dimen.view_general_spacing);
            ViewGroup.LayoutParams params = inflated.getLayoutParams();
            Objects.requireNonNull(params);
            ((FrameLayout.LayoutParams) params).setMargins(margin, margin, margin, margin);
            return;
        }
        kotlin.z.c.i.t("mLayout");
    }

    private void z() {
        new a().show(getChildFragmentManager(), null);
    }

    public final void B(File file) {
        kotlin.z.c.i.e(file, "file");
        ProjectListRefresh.refresh(this.d);
    }

    @Override
    public void g(View view) {
        z();
    }

    @Override
    public void h(com.chad.library.a.a.b<?, ?> adapter, View view, int position) {
        kotlin.z.c.i.e(adapter, "adapter");
        kotlin.z.c.i.e(view, "view");
        c model = this.d;
        if (model == null) {
            throw new NullPointerException("projectViewModel");
        }
        LiveData<List<g>> live = model.a();
        kotlin.z.c.i.d(live, "projectViewModel!!.projects");
        List<g> projects = live.getValue();
        Objects.requireNonNull(projects);
        g info = projects.get(position);
        kotlin.z.c.i.d(info, "projectInfo");
        u(info);
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != -1 || data == null || requestCode != 2) {
            return;
        }
        MainActivity main = f();
        if (main != null) {
            main.L();
        }
        if (this.f == null) {
            kotlin.z.c.i.t("mLayout");
            return;
        }
        final FragmentActivity activity = requireActivity();
        final int position = this.g;
        final List<g> projects = this.d != null && this.d.a() != null
                ? this.d.a().getValue() : null;
        final g info = projects == null ? null : projects.get(position);
        final java.io.File projectDir = info == null ? null : info.j();
        final Uri uri = data.getData();
        if (uri != null) {
            OutputStream opened = null;
            try {
                opened = activity.getContentResolver().openOutputStream(uri);
            } catch (Throwable ignored) {
                opened = null;
            }
            if (opened != null && projectDir != null) {
                final OutputStream output = opened;
                final java.io.File tempZip =
                        net.fusionapp.core.util.b.e(activity);
                new Thread(() -> {
                    boolean ok = false;
                    try {
                        LuaUtil.zip(projectDir.getAbsolutePath(),
                                tempZip.getParent(), tempZip.getName());
                        try {
                            org.apache.commons.io.b.f(tempZip, output);
                            ok = true;
                        } catch (Throwable error) {
                            ok = false;
                        }
                    } catch (Throwable error) {
                        ok = false;
                    } finally {
                        try {
                            output.close();
                        } catch (IOException ignored) {
                        }
                    }
                    final boolean success = ok;
                    activity.runOnUiThread(() -> {
                        if (success) {
                            MainActivity current = f();
                            if (current != null) {
                                Snackbar snackbar = current.z(
                                        R.string.message_export_success, -2);
                                if (snackbar != null) {
                                    snackbar.setAction(android.R.string.ok, null).show();
                                }
                            }
                        } else {
                            net.fusionapp.g.p.a.a(R.string.prompt_export_failed, activity);
                        }
                    });
                }).start();
                MainActivity current = f();
                if (current != null) {
                    current.D();
                }
            } else {
                try {
                    if (opened != null) {
                        opened.close();
                    }
                } catch (IOException ignored) {
                }
                try {
                    DocumentsContract.deleteDocument(
                            activity.getContentResolver(), uri);
                } catch (Throwable ignored) {
                }
                MainActivity current = f();
                if (current != null) {
                    current.D();
                }
            }
        } else {
            MainActivity current = f();
            if (current != null) {
                current.D();
            }
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.d = new ViewModelProvider(this).get(c.class);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        kotlin.z.c.i.e(inflater, "inflater");
        return inflater.inflate(R.layout.fragment_project, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        kotlin.z.c.i.e(view, "view");
        super.onViewCreated(view, savedInstanceState);
        View layout = view.findViewById(R.id.layout);
        kotlin.z.c.i.d(layout, "view.findViewById(R.id.layout)");
        this.f = (FrameLayout) layout;
        v();
    }
}
