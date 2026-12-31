package net.fusionapp.ui.fragment.about;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.text.HtmlCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.chad.library.a.a.f.d;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;
import net.fusionapp.ui.GeneralActivity;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import i.f0;

/**
 * About page, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.fragment.about.a and its nested classes).
 *
 * <p>The action list's first item keeps the former PatchAboutProjectUrl
 * behavior: its icon was changed to ic_public_24dp and selecting it calls
 * ProjectUrl.open() directly instead of fetching group data.</p>
 *
 * <p>The original nested enum was named {@code a} (binary name
 * about.a$a). Java forbids a member type with the same simple name as its
 * enclosing class, so it is named {@code Action} here; it has no external
 * users. The generated switch-map class about.b is consequently unnecessary.</p>
 */
public final class a extends net.fusionapp.ui.c implements d {

    public static final b j = new b();
    private List<? extends GroupModel.DataBean.GroupsBean> e;
    private String f = "";
    private String g = "";
    private List<? extends ContributeDataModel.DataBean> h;
    private final ArrayList<c> i = new ArrayList<>();

    private void A() {
        net.fusionapp.ui.fragment.about.c dialog =
                new net.fusionapp.ui.fragment.about.c(requireActivity());
        List<? extends ContributeDataModel.DataBean> data =
                Objects.requireNonNull(this.h);
        dialog.b(data);
        dialog.c();
    }

    private void B(final List<? extends GroupModel.DataBean.GroupsBean> groups) {
        ArrayList<String> titles = new ArrayList<>();
        for (GroupModel.DataBean.GroupsBean group : groups) {
            titles.add(group.title);
        }
        new MaterialAlertDialogBuilder(requireActivity())
                .setTitle(R.string.label_add_group)
                .setItems(titles.toArray(new String[0]),
                        (dialog, position) -> {
                            Intent intent = new Intent();
                            intent.setData(Uri.parse(groups.get(position).uri));
                            requireActivity().startActivity(intent);
                        })
                .show();
    }

    private void y(final String type) {
        final net.fusionapp.g.h request =
                new net.fusionapp.g.h(net.fusionapp.g.h.b.d);
        request.f(net.fusionapp.c.e.b.a.a(type));
        request.e(new net.fusionapp.g.h.a() {
            @Override
            public void a(String error) {
                requireActivity().runOnUiThread(() ->
                        net.fusionapp.g.p.e(a.this.getActivity(), error, 0));
            }

            @Override
            public void g(f0 response, String data) {
                try {
                    JSONObject json = new JSONObject(data);
                    if (json.getInt("code") != 0) {
                        return;
                    }
                    if (type.equals("groups")) {
                        GroupModel model = new com.google.gson.e()
                                .i(data, GroupModel.class);
                        List<GroupModel.DataBean.GroupsBean> groups = model.data.groups;
                        if (groups != null) {
                            a.this.e = groups;
                            a.this.B(Objects.requireNonNull(a.this.e));
                            return;
                        }
                        net.fusionapp.g.p.e(a.this.getActivity(), "data error", 0);
                        return;
                    }
                    if (type.equals("contact")) {
                        a.this.f = json.getString("data");
                        a.this.z(a.this.f);
                        return;
                    }
                    if (type.equals("share_content")) {
                        a.this.g = json.getString("data");
                        net.fusionapp.g.c.a.c(a.this.requireActivity(),
                                a.this.g);
                        return;
                    }
                    if (type.equals("contribute")) {
                        ContributeDataModel model = new com.google.gson.e()
                                .i(data, ContributeDataModel.class);
                        if (model == null || model.data == null) {
                            net.fusionapp.g.p.e(a.this.getActivity(),
                                    "data error", 0);
                            return;
                        }
                        a.this.h = model.data;
                        a.this.A();
                    }
                } catch (Exception ignored) {
                }
            }
        });
        request.c();
    }

    private void z(String html) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireActivity())
                .setTitle(R.string.label_contact)
                .setMessage(HtmlCompat.fromHtml(html,
                        HtmlCompat.FROM_HTML_MODE_LEGACY))
                .setPositiveButton(android.R.string.ok, null)
                .create();
        dialog.show();
        TextView content = net.fusionapp.c.f.a.d(dialog);
        if (content != null) {
            content.setMovementMethod(LinkMovementMethod.getInstance());
        }
    }

    @Override
    public void h(com.chad.library.a.a.b<?, ?> adapter, View view, int position) {
        c item = this.i.get(position);
        Action action = item.b();
        if (action == null) {
            return;
        }
        switch (action) {
            case d:
                ProjectUrl.open(requireActivity());
                return;
            case f:
                if (TextUtils.isEmpty(this.f)) {
                    y("contact");
                } else {
                    z(this.f);
                }
                break;
            case e:
                if (this.g.length() == 0) {
                    y("share_content");
                } else {
                    net.fusionapp.g.c.a.c(requireActivity(), this.g);
                }
                break;
            case g:
                if (this.h == null || this.h.isEmpty()) {
                    y("contribute");
                } else {
                    A();
                }
                break;
            default:
                break;
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_about, container, false);
    }

    @Override
    public void onViewCreated(View view, Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        this.j(R.string.title_about);
        RecyclerView recyclerView = view.findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireActivity()));
        com.chad.library.a.a.b<c, BaseViewHolder> adapter =
                new com.chad.library.a.a.b<c, BaseViewHolder>(
                        R.layout.list_item_about_actions) {
                    @Override
                    protected void m(BaseViewHolder holder, c item) {
                        holder.setText(R.id.name, item.d());
                        holder.setImageResource(R.id.icon, item.a());
                        if (item.c() != null) {
                            holder.setText(R.id.summary, item.c().intValue());
                            holder.setGone(R.id.summary, false);
                        } else {
                            holder.setText(R.id.summary, "");
                            holder.setGone(R.id.summary, true);
                        }
                    }

                    @Override
                    public BaseViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
                        return L(parent, viewType);
                    }

                    @Override
                    public void onBindViewHolder(BaseViewHolder holder, int position) {
                        I(holder, position);
                    }
                };

        c first = new c();
        first.e(R.drawable.ic_public_24dp);
        first.h(R.string.label_add_group);
        first.g(R.string.summary_add_group);
        first.f(Action.d);
        this.i.add(first);

        c share = new c();
        share.e(R.drawable.ic_share_white_24);
        share.h(R.string.label_share_fusion_app);
        share.f(Action.e);
        this.i.add(share);

        c contact = new c();
        contact.e(R.drawable.ic_baseline_email_24);
        contact.h(R.string.label_contact);
        contact.f(Action.f);
        this.i.add(contact);

        c contribute = new c();
        contribute.f(Action.g);
        contribute.h(R.string.label_contribute);
        contribute.e(R.drawable.ic_local_florist_24);
        this.i.add(contribute);

        adapter.R(this.i);
        adapter.V(this);
        recyclerView.setAdapter(adapter);

        view.findViewById(R.id.open_source).setOnClickListener(clicked ->
                GeneralActivity.e.a(requireContext(), 6));
        view.findViewById(R.id.privacy_policy).setOnClickListener(clicked -> {
            net.fusionapp.g.e browser = new net.fusionapp.g.e(requireContext());
            browser.a("http://www.fusionapp.net/docs/privacy.html");
            browser.b();
        });
        view.findViewById(R.id.terms).setOnClickListener(clicked -> {
            net.fusionapp.g.e browser = new net.fusionapp.g.e(requireContext());
            browser.a("http://www.fusionapp.net/docs/terms.html");
            browser.b();
        });
    }

    public enum Action {
        d, e, f, g, h
    }

    public static final class b {
        private b() {
        }

        public final a a() {
            return new a();
        }
    }

    public static final class c {
        private int a;
        private int b;
        private Integer c;
        private Action d = Action.h;

        public final int a() {
            return this.a;
        }

        public final Action b() {
            return this.d;
        }

        public final Integer c() {
            return this.c;
        }

        public final int d() {
            return this.b;
        }

        public final void e(int value) {
            this.a = value;
        }

        public final void f(Action value) {
            this.d = value;
        }

        public final void g(Integer value) {
            this.c = value;
        }

        public final void h(int value) {
            this.b = value;
        }
    }
}
