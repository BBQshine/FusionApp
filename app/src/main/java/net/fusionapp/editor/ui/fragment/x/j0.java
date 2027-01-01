package net.fusionapp.editor.ui.fragment.x;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager.widget.ViewPager;

import com.androlua.LuaUtil;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.project.ProjectPageInfo;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-project-page editor shell, restored from fusionapp-libs.jar.
 * It persists its page root/name in Fragment arguments so a process-death
 * restore can recreate ProjectPageInfo. onCreate/onViewCreated use the title
 * bridges because the restored fragment can run before EditorActivity installs
 * its ActionBar. These are the former PatchEditorRestoreGuard behaviors.
 */
public class j0 extends net.fusionapp.editor.ui.fragment.s {

    private ViewPager d;
    private net.fusionapp.e.c.c e;
    private List<Fragment> f;
    private ProjectPageInfo g;
    private net.fusionapp.e.c.a h;
    private net.fusionapp.ui.adapter.e i;

    public j0() {
    }

    public j0(ProjectPageInfo pageInfo) {
        this.g = pageInfo;
        ProjectPageStateBridge.install(this, this.g);
    }

    public static j0 B(ProjectPageInfo pageInfo) {
        return new j0(pageInfo);
    }

    private void C(List<String> names) {
        for (String name : names) {
            File file = new File(r().g().getAbsolutePath() + File.separatorChar + name);
            if (file.exists()) {
                LuaUtil.rmDir(file);
            }
        }
    }

    private void D(net.fusionapp.ui.e.s dialog) {
        List<String> pages = q();
        pages.remove(Loader.LAUNCH_PAGE);
        dialog.Q(pages);
    }

    private void E() {
        final net.fusionapp.editor.ui.fragment.u dialog =
                new net.fusionapp.editor.ui.fragment.u();
        dialog.s(() -> u(dialog));
        dialog.show(requireActivity().getSupportFragmentManager(), "newpagedialog");
    }

    private void F() {
        final net.fusionapp.ui.e.s dialog =
                new net.fusionapp.ui.e.s(requireActivity());
        dialog.H(R.string.page_remove);
        dialog.V(-1);
        D(dialog);
        dialog.E(R.string.remove, null);
        dialog.B(R.string.cancel, null);
        dialog.show();
        MaterialButton button = dialog.h();
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                ContextCompat.getColor(requireActivity(), R.color.lightRed)));
        button.setOnClickListener(view -> w(dialog, view));
        View row = LayoutInflater.from(requireActivity())
                .inflate(R.layout.list_item_text_check, (ViewGroup) null);
        dialog.d().addView(row, 2);
        ((TextView) row.findViewById(R.id.name)).setText(Loader.LAUNCH_PAGE);
        CheckBox check = row.findViewById(R.id.check_view);
        check.setButtonDrawable(R.drawable.ic_indeterminate_check_box_24);
        check.setChecked(true);
        check.setVisibility(View.VISIBLE);
        int itemPadding = getResources().getDimensionPixelOffset(R.dimen.item_padding);
        int smallPadding = getResources().getDimensionPixelOffset(R.dimen.small_padding);
        row.setPadding(row.getPaddingStart(), smallPadding,
                row.getPaddingStart(), smallPadding);
        LinearLayout.LayoutParams params =
                (LinearLayout.LayoutParams) row.getLayoutParams();
        params.leftMargin = itemPadding;
        params.rightMargin = itemPadding;
        row.setOnClickListener(view -> y(view));
    }

    private void G() {
        final net.fusionapp.ui.e.s dialog =
                new net.fusionapp.ui.e.s(requireActivity());
        dialog.H(R.string.page_switch);
        final List<String> pages = q();
        dialog.R(pages, pages.indexOf(n()));
        dialog.U((adapter, view, position) ->
                A(pages, dialog, adapter, view, position));
        dialog.show();
    }

    private void H(String pageName) {
        ((EditorActivity) requireActivity())
                .C(new ProjectPageInfo(r().j(), pageName));
    }

    private void l() {
        ViewPager pager = (ViewPager) getView().findViewById(R.id.view_pager);
        this.d = pager;
        pager.setAdapter(null);
        this.d.removeAllViews();
        String[] modules = getResources().getStringArray(R.array.project_view_modules);
        net.fusionapp.e.c.a model = this.h;
        if (model == null) {
            return;
        }
        model.e(modules);
        m().j(true);
        ArrayList<Fragment> pages = new ArrayList<>();
        this.f = pages;
        pages.add(h0.J());
        pages.add(net.fusionapp.editor.ui.fragment.viewedit.webco.k.I());
        pages.add(i0.L());
        pages.add(f0.L());
        pages.add(g0.t());
        net.fusionapp.ui.adapter.e adapter =
                new net.fusionapp.ui.adapter.e(getChildFragmentManager(), pages);
        this.i = adapter;
        this.d.setAdapter(adapter);
    }

    private EditorActivity m() {
        return (EditorActivity) requireActivity();
    }

    private String n() {
        return this.g.getPageName();
    }

    private List<String> q() {
        File[] files = r().g().listFiles();
        ArrayList<String> names = new ArrayList<>();
        for (File file : files) {
            names.add(file.getName());
        }
        return names;
    }

    public void u(net.fusionapp.editor.ui.fragment.u dialog) {
        H(dialog.m());
    }

    public void w(net.fusionapp.ui.e.s dialog, View view) {
        List<String> selected = dialog.N().d0();
        if (selected.size() == 0) {
            return;
        }
        if (selected.contains(n())) {
            H(Loader.LAUNCH_PAGE);
        }
        C(selected);
        D(dialog);
        net.fusionapp.g.p.c(requireActivity(), R.string.message_remove_success);
    }

    public void y(View view) {
        net.fusionapp.g.p.c(requireActivity(),
                R.string.message_start_page_cannot_be_delete);
    }

    public void A(List list, net.fusionapp.ui.e.s dialog,
                  com.chad.library.a.a.b adapter, View view, int position) {
        H((String) list.get(position));
        dialog.dismiss();
    }

    @Override
    public ViewPager getViewPager() {
        return this.d;
    }

    @Override
    public boolean i(int keyCode, KeyEvent event) {
        if (this.f == null) {
            return false;
        }
        return ((e0) this.f.get(this.d.getCurrentItem())).f(keyCode, event);
    }

    public void j() {
        net.fusionapp.ui.adapter.e adapter = this.i;
        if (adapter != null && adapter.b() != null && adapter.b().size() > 0) {
            adapter.c(new ArrayList());
        }
        if (this.d != null) {
            this.d.setAdapter(null);
            this.d.removeAllViews();
        }
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        ProjectPageInfo pageInfo = this.g;
        File configFile = pageInfo == null
                ? null : pageInfo.getViewConfigJsonFile();
        ViewConfig config = null;
        if (configFile != null && configFile.exists()) {
            config = new com.google.gson.e().i(
                    FileUtil.read(configFile), ViewConfig.class);
            if (config != null) {
                // Child fragments restored by super.onCreate() read this model
                // in their own onCreate(). Seed it before that restore happens;
                // otherwise i0/f0/g0 observe a null ViewConfig after process death.
                net.fusionapp.e.c.c model = new ViewModelProvider(this)
                        .get(net.fusionapp.e.c.c.class);
                this.e = model;
                model.c(configFile);
                model.e(config);
                model.d(pageInfo);
            }
        }
        super.onCreate(savedInstanceState);
        j();
        if (pageInfo == null) {
            return;
        }
        if (config == null) {
            net.fusionapp.g.p.c(requireContext(),
                    R.string.prompt_project_is_not_available);
            return;
        }
        this.h = new ViewModelProvider(requireActivity())
                .get(net.fusionapp.e.c.a.class);
        ProjectPageStateBridge.setTitleIfPresent(
                ((AppCompatActivity) requireActivity()).getSupportActionBar(),
                r().b().getName());
        setHasOptionsMenu(true);
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu,
                                    @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);
        menu.clear();
        inflater.inflate(R.menu.view_editor_menu, menu);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_view_editor, container, false);
    }

    @Override
    public void onDestroy() {
        j();
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_run) {
            net.fusionapp.project.e.b(requireActivity(),
                    r().j().getAbsolutePath(), this.g.getPageName());
        } else if (id == R.id.action_page_switch) {
            G();
        } else if (id == R.id.action_page_new) {
            E();
        } else if (id == R.id.action_page_remove) {
            F();
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (this.g == null) {
            return;
        }
        l();
        ProjectPageStateBridge.setSubtitleAndApplyTitle(
                m().getSupportActionBar(), this.g.getPageName());
        if (!m().z()) {
            m().j(true);
        }
    }

    public net.fusionapp.project.g r() {
        return this.h.c().getValue();
    }

    public ProjectPageInfo s() {
        return this.g;
    }

    @Override
    public void setArguments(Bundle args) {
        super.setArguments(args);
        this.g = ProjectPageStateBridge.restore(this, this.g);
    }
}
