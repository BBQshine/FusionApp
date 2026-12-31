package net.fusionapp.editor.ui.fragment.x;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Canvas;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import net.fusionapp.R;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.ui.e.r;

import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Project-page properties fragment, restored from fusionapp-libs.jar.
 * G() refreshes its ViewConfig through ViewConfigRestoreGuard, uses the
 * safe pager view, and onViewCreated installs observeWhenReady; these are the
 * former PatchEditorRestoreGuard hooks.
 *
 * <p>The old synthetic lambda classes are replaced by anonymous classes and
 * lambdas. The public t/v/x/z/B/D/F entry points remain so the still-present
 * package helper classes k/n/j/m/l/o/p keep valid method references.</p>
 */
public class h0 extends e0 {

    private net.fusionapp.e.b.a.d d;
    private net.fusionapp.e.c.c e;
    List<net.fusionapp.editor.bean.a> f;
    List<net.fusionapp.editor.bean.a> g = new ArrayList<>();
    private String[] h;
    private String[] i;
    private ImageView j;
    private File k;
    private net.fusionapp.project.g l;
    private TextView m;
    private net.fusionapp.e.b.a.f n;
    private ViewConfig o;
    private final String[] p = {"indStyle", "indGravity", null, null, "transformer"};
    private String[] q;
    private final com.chad.library.a.a.f.d r =
            (adapter, view, position) -> t(adapter, view, position);

    private void G() {
        this.o = ViewConfigRestoreGuard.preferConfig(this.o,
                this.e.b().getValue());
        List<net.fusionapp.editor.bean.a> rows = this.g;
        if (rows != null && !rows.isEmpty()) {
            rows.clear();
            this.n.R(null);
        }
        int type = q();
        Iterator<ViewConfig.ViewPagerBean.PagesBean> iterator =
                ViewConfigRestoreGuard.safeViewPager(this.o).getPages().iterator();
        while (iterator.hasNext()) {
            this.g.add(I(type, iterator.next(), null));
        }
        this.n.R(this.g);
    }

    private net.fusionapp.editor.bean.a H(int icon, int title, String summary) {
        net.fusionapp.editor.bean.a item = new net.fusionapp.editor.bean.a(1);
        item.l(icon);
        item.n(title);
        item.p(summary);
        return item;
    }

    public static h0 J() {
        return new h0();
    }

    private void K() {
        net.fusionapp.e.c.c model = this.e;
        model.e(model.b().getValue());
    }

    private void L(String name, Object value) {
        try {
            Field field = ViewConfig.ViewPagerBean.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(this.o.getViewPager(), value);
            field.setAccessible(false);
        } catch (Exception error) {
            net.fusionapp.g.p.d(requireActivity(), error.toString());
            error.printStackTrace();
        }
    }

    private void M(File file) {
        net.fusionapp.e.b.b.e.d(this.j, this.m, file);
    }

    @SuppressLint({"RestrictedApi"})
    private void N(final ViewConfig.ViewPagerBean.PagesBean page) {
        final ViewConfig config = this.e.b().getValue();
        Objects.requireNonNull(config);
        final ViewConfig.ViewPagerBean pager = config.getViewPager();
        final net.fusionapp.ui.e.m dialog =
                new net.fusionapp.ui.e.m(requireActivity());
        dialog.H(R.string.project_item_browser_page_add);
        dialog.I(R.layout.dialog_project_add_page);
        dialog.x(R.drawable.ic_public_24dp);
        final EditText urlInput = dialog.findViewById(R.id.url_input);
        final EditText nameInput = dialog.findViewById(R.id.name_input);
        LinearLayout iconParent = dialog.findViewById(R.id.icon_parent);
        this.j = iconParent.findViewById(R.id.icon);
        this.m = iconParent.findViewById(R.id.name);
        dialog.E(R.string.complete, null);
        dialog.h().setOnClickListener(view ->
                z(page, urlInput, pager, nameInput, config, dialog, view));
        dialog.show();
        if (page != null) {
            urlInput.setText(page.getUrl());
            nameInput.setText(page.getIndTitle());
            String icon = page.getIndIcon();
            if (icon != null) {
                File file = this.l.e(icon);
                this.k = file;
                M(file);
            }
            net.fusionapp.g.k.b(requireActivity(), dialog)
                    .setOnClickListener(view ->
                            B(pager, page, config, dialog, view));
        }
        if (net.fusionapp.project.h.a(
                this.e.b().getValue().getViewPager().getIndStyle())) {
            iconParent.setOnClickListener(view -> D(view));
        } else {
            Objects.requireNonNull(iconParent);
            iconParent.setVisibility(View.GONE);
        }
    }

    private ViewConfig n() {
        return this.e.b().getValue();
    }

    private int q() {
        ViewConfig config = this.o;
        if (config == null) {
            return -1;
        }
        return net.fusionapp.project.h.a(config.getViewPager().getIndStyle()) ? 1 : 4;
    }

    private void r() {
        if (this.f != null || n() == null) {
            return;
        }
        String limit = requireActivity().getString(R.string.num_page,
                n().getViewPager().getOffscreenPageLimit());
        ArrayList<net.fusionapp.editor.bean.a> rows = new ArrayList<>();
        this.f = rows;
        rows.add(H(R.drawable.ic_style_24dp, R.string.project_item_indicator_style,
                this.h[n().getViewPager().getIndStyle()]));
        rows.add(H(R.drawable.ic_pin_drop_24dp,
                R.string.project_item_indicator_gravity,
                this.i[this.e.b().getValue().getViewPager().getIndGravity()]));
        rows.add(H(R.drawable.ic_restore_page_24,
                R.string.config_item_offscreen_page_limit, limit));
        net.fusionapp.editor.bean.a swipe = new net.fusionapp.editor.bean.a(5);
        swipe.l(R.drawable.ic_touch_24dp);
        swipe.n(R.string.project_item_user_swipe);
        swipe.i(this.o.getViewPager().isUserInputEnabled());
        rows.add(swipe);
        this.q = requireActivity().getResources()
                .getStringArray(R.array.project_transform_names);
        net.fusionapp.editor.bean.a transform =
                net.fusionapp.e.b.b.b.a(8,
                        R.string.project_item_transform_anim,
                        R.drawable.ic_transform_24,
                        this.q[this.o.getViewPager().getTransformer()]);
        transform.j(requireActivity().getString(
                R.string.project_item_description_transfromer));
        rows.add(transform);
    }

    public void t(com.chad.library.a.a.b adapter, View view, int position) {
        N(this.o.getViewPager().getPages().get(position));
    }

    public void v(View view) {
        N(null);
    }

    public void x(com.chad.library.a.a.b adapter, View view, int position) {
        net.fusionapp.editor.bean.a item = this.f.get(position);
        if (this.p[position] != null) {
            if (position == 0) {
                final boolean selected = net.fusionapp.project.h.a(
                        this.o.getViewPager().getIndStyle());
                O(item.c(), item.f(), this.h,
                        this.o.getViewPager().getIndStyle(), position,
                        (dialog, which) -> {
                            if (selected != net.fusionapp.project.h.a(which)) {
                                G();
                            }
                        });
            } else if (position == 1) {
                O(item.c(), item.f(), this.i,
                        this.o.getViewPager().getIndGravity(), position, null);
            } else if (position == 4) {
                O(item.c(), item.f(), this.q,
                        this.o.getViewPager().getTransformer(), position, null);
            }
            return;
        }
        if (position == 3) {
            boolean enabled = !item.h();
            item.i(enabled);
            this.o.getViewPager().setUserInputEnabled(enabled);
            this.e.e(this.o);
            ((CompoundButton) view.findViewById(R.id.list_switch))
                    .setChecked(enabled);
            adapter.notifyItemChanged(position);
            return;
        }
        if (position == 2) {
            int size = this.o.getViewPager().getPages().size();
            if (size <= 1) {
                net.fusionapp.g.p.c(requireActivity(),
                        R.string.message_off_screen_page_limit_no_page);
                return;
            }
            net.fusionapp.ui.e.r dialog =
                    new net.fusionapp.ui.e.r(requireActivity());
            dialog.R(R.string.num_page);
            dialog.P(size - 1);
            dialog.T(this.o.getViewPager().getOffscreenPageLimit());
            dialog.S(android.R.string.ok, (dlg, value) -> {
                this.o.getViewPager().setOffscreenPageLimit(value);
                this.e.e(this.o);
                item.p(requireActivity().getString(R.string.num_page, value));
                adapter.notifyItemRangeChanged(position, 1);
            });
            dialog.show();
        }
    }

    public void z(ViewConfig.ViewPagerBean.PagesBean page, EditText urlInput,
                  ViewConfig.ViewPagerBean pager, EditText nameInput,
                  ViewConfig config, net.fusionapp.ui.e.m dialog, View view) {
        if (page == null) {
            page = new ViewConfig.ViewPagerBean.PagesBean();
        }
        Objects.requireNonNull(urlInput);
        String url = urlInput.getText().toString();
        if (!net.fusionapp.b.a.e.b().e(url)
                && !url.startsWith("file://")
                && !url.equals("about:blank")
                && !url.equals("about:none")
                && !url.equals("about:empty")) {
            urlInput.setError(requireActivity().getResources().getString(
                    R.string.url_is_illegal));
            return;
        }
        if (net.fusionapp.project.h.a(pager.getIndStyle())) {
            if (this.k == null) {
                net.fusionapp.g.p.c(requireActivity(),
                        R.string.indicator_icon_not_selected);
                return;
            }
            net.fusionapp.e.b.b.e.f(requireActivity(), this.k, this.l);
            page.setIndIcon(this.k.getName());
        }
        String name = nameInput.getText().toString();
        if (name.trim().isEmpty()
                && !net.fusionapp.project.h.b(pager.getIndStyle())) {
            nameInput.setError(requireActivity().getResources().getString(
                    R.string.not_allowed_to_be_empty));
            return;
        }
        page.setUrl(url);
        page.setIndTitle(name);
        if (pager.getPages().contains(page)) {
            int index = pager.getPages().indexOf(page);
            I(q(), page, this.g.get(index));
            this.n.notifyItemChanged(index);
        } else {
            pager.getPages().add(page);
            net.fusionapp.editor.bean.a item = I(q(), page, null);
            this.g.add(item);
            this.n.f(item);
        }
        this.e.e(config);
        this.k = null;
        dialog.dismiss();
    }

    public void B(ViewConfig.ViewPagerBean pager,
                  ViewConfig.ViewPagerBean.PagesBean page, ViewConfig config,
                  net.fusionapp.ui.e.m dialog, View view) {
        net.fusionapp.g.p.c(requireActivity(), R.string.delete_success);
        int index = pager.getPages().indexOf(page);
        if (index != -1) {
            pager.getPages().remove(page);
            this.n.P(index);
            this.g.remove(index);
            this.e.e(config);
        }
        dialog.dismiss();
    }

    public void D(View view) {
        net.fusionapp.ui.e.o dialog = new net.fusionapp.ui.e.o(this);
        dialog.S(2);
        dialog.R(3);
        dialog.H(R.string.select_icon);
        dialog.show();
    }

    public void F(int option, String[] values,
                  DialogInterface.OnClickListener listener,
                  net.fusionapp.ui.e.s dialog,
                  com.chad.library.a.a.b adapter, View view, int selected) {
        L(this.p[option], selected);
        this.e.e(this.o);
        this.f.get(option).p(values[selected]);
        this.d.notifyItemChanged(option);
        if (listener != null) {
            listener.onClick(dialog, selected);
        }
        dialog.dismiss();
    }

    public net.fusionapp.editor.bean.a I(int type,
                                         ViewConfig.ViewPagerBean.PagesBean page,
                                         net.fusionapp.editor.bean.a item) {
        if (item == null) {
            item = new net.fusionapp.editor.bean.a(type);
        }
        item.o(page.getIndTitle());
        if (page.getIndIcon() != null && !page.getIndIcon().isEmpty()
                && type == 1) {
            item.k(this.l.e(page.getIndIcon()).getAbsolutePath());
        }
        item.p(page.getUrl());
        return item;
    }

    public void O(int icon, int title, final String[] values, int selected,
                  final int option, final DialogInterface.OnClickListener listener) {
        final net.fusionapp.ui.e.s dialog =
                new net.fusionapp.ui.e.s(requireActivity());
        dialog.H(title);
        dialog.x(icon);
        dialog.R(Arrays.asList(values), selected);
        dialog.U((adapter, view, position) ->
                F(option, values, listener, dialog, adapter, view, position));
        dialog.show();
    }

    @Override
    public boolean f(int keyCode, KeyEvent event) {
        return false;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode,
                                 @Nullable Intent intent) {
        if (requestCode == 2 && resultCode == -1) {
            File file = net.fusionapp.d.a.c(intent);
            this.k = file;
            M(file);
        } else if (requestCode == 3 && resultCode == -1) {
            File file = new File(com.zhihu.matisse.a.g(intent).get(0));
            if (file.length() > net.fusionapp.e.b.b.d.a()) {
                net.fusionapp.g.p.c(requireActivity(),
                        R.string.file_is_too_large);
                return;
            }
            this.k = file;
            M(file);
        }
        super.onActivityResult(requestCode, resultCode, intent);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        this.h = getResources().getStringArray(R.array.indicator_styles);
        this.i = getResources().getStringArray(R.array.indicator_gravity);
        this.e = new ViewModelProvider(requireParentFragment())
                .get(net.fusionapp.e.c.c.class);
        this.l = new ViewModelProvider(requireActivity())
                .get(net.fusionapp.e.c.a.class).c().getValue();
        this.o = this.e.b().getValue();
        r();
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_editor_view_pager,
                container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view,
                              @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        RecyclerView top = getView().findViewById(R.id.recycler_view);
        top.setLayoutManager(new LinearLayoutManager(getActivity()));
        this.d = new net.fusionapp.e.b.a.d(this.f);
        net.fusionapp.e.b.b.e.a(top);
        top.setAdapter(this.d);
        view.findViewById(R.id.add_browse_page)
                .setOnClickListener(clicked -> this.v(clicked));
        RecyclerView pages = getView().findViewById(R.id.pages_recycler_view);
        pages.setLayoutManager(new LinearLayoutManager(requireActivity()));
        this.n = new net.fusionapp.e.b.a.f(new ArrayList<>());
        pages.setAdapter(this.n);
        G();
        this.n.V(this.r);
        net.fusionapp.g.q.a(pages,
                new com.chad.library.a.a.f.e() {
                    private int start;

                    @Override
                    public void a(RecyclerView.ViewHolder holder, int target) {
                        h0.this.f = h0.this.d.u();
                        Collections.swap(h0.this.e.b().getValue()
                                .getViewPager().getPages(), this.start, target);
                        h0.this.K();
                    }

                    @Override
                    public void b(RecyclerView.ViewHolder holder, int from,
                                  RecyclerView.ViewHolder target, int to) {
                    }

                    @Override
                    public void c(RecyclerView.ViewHolder holder, int position) {
                        this.start = position;
                    }
                },
                new com.chad.library.a.a.f.g() {
                    @Override
                    public void a(RecyclerView.ViewHolder holder, int position) {
                    }

                    @Override
                    public void b(Canvas canvas, RecyclerView.ViewHolder holder,
                                  float dx, float dy, boolean swiping) {
                    }

                    @Override
                    public void c(RecyclerView.ViewHolder holder, int position) {
                    }

                    @Override
                    public void d(RecyclerView.ViewHolder holder, int position) {
                        h0.this.f = h0.this.d.u();
                        h0.this.e.b().getValue().getViewPager().getPages()
                                .remove(position);
                        h0.this.K();
                        net.fusionapp.g.p.c(h0.this.requireActivity(),
                                R.string.message_remove_success);
                    }
                });
        this.d.V((adapter, clicked, position) ->
                x(adapter, clicked, position));
        ViewConfigRestoreGuard.observeWhenReady(this);
    }
}
