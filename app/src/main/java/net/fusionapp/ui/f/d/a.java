package net.fusionapp.ui.f.d;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;

import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.imageview.ShapeableImageView;

import net.fusionapp.R;
import net.fusionapp.devutil.design.IconDesignerActivity;
import net.fusionapp.devutil.library.IconsLibraryActivity;
import net.fusionapp.g.j;
import net.fusionapp.mcp.McpEntry;
import net.fusionapp.settings.MineNightModeSync;
import net.fusionapp.ui.GeneralActivity;
import net.fusionapp.ui.adapter.bean.ListItemBean;
import net.fusionapp.ui.adapter.viewholder.MyBaseViewHolder;
import net.fusionapp.ui.fragment.manual.LuaManualActivity;
import net.fusionapp.user.data.LoginDataSource;
import net.fusionapp.user.login.LoginActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * "我的" tab fragment, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.f.d.a and its inner classes a$a..a$e). The source version
 * contains the behaviour that used to be applied by PatchMineManualRedirect,
 * PatchMcpEntry and PatchMineNightModeSync, so those patches are retired.
 */
public final class a extends net.fusionapp.ui.f.a
        implements com.chad.library.a.a.f.d {

    private b d;
    private TextView e;
    private ShapeableImageView f;

    private void j() {
        if (net.fusionapp.user.data.c.c.b() != null) {
            new Thread(() -> {
                net.fusionapp.user.data.c data =
                        net.fusionapp.user.data.c.c.a(new LoginDataSource());
                kotlin.z.c.i.c(data);
                data.g();
            }).start();
        }
    }

    /** Original jar profile-update method. The user model is a stub that throws. */
    private void l(net.fusionapp.user.data.model.b data) {
        if (data == null) {
            TextView name = this.e;
            kotlin.z.c.i.c(name);
            name.setText(R.string.title_no_login);
            ShapeableImageView avatar = this.f;
            kotlin.z.c.i.c(avatar);
            avatar.setImageResource(R.drawable.ic_account_circle_black_24);
            return;
        }
        kotlin.z.c.i.c(this.e);
        data.a().b();
        // Unreachable in practice because net.fusionapp.user.data.model.a#b() is a
        // decompiled stub that always throws. Kept so this method matches the old
        // jar bytecode even if that model is implemented later.
        throw null;
    }

    private void m(net.fusionapp.user.data.model.b data) {
        l(data);
    }

    @Override
    public void g(View view) {
    }

    @Override
    public void h(com.chad.library.a.a.b<?, ?> adapter, View view, int position) {
        if (position == 6) {
            McpEntry.openFromMine(view);
            return;
        }
        kotlin.z.c.i.e(adapter, "adapter");
        kotlin.z.c.i.e(view, "view");
        if (position == 0) {
            net.fusionapp.c.f.f.b(IconDesignerActivity.class, this);
        } else if (position == 1) {
            Intent intent = IconsLibraryActivity.f.a(requireActivity(), false);
            net.fusionapp.c.f.f.a(intent, requireActivity());
        } else if (position == 2) {
            Intent intent = net.fusionapp.core.util.g.c(requireActivity(),
                    LuaManualActivity.class);
            net.fusionapp.c.f.f.a(intent, requireContext());
        } else if (position == 5) {
            GeneralActivity.e.a(requireActivity(), 4);
        } else if (position == 4) {
            boolean newDark = !j.a.c(requireActivity());
            j.a.e(newDark);
            b model = this.d;
            ListItemBean item = null;
            if (model != null && model.a() != null && model.a().getValue() != null) {
                item = model.a().getValue().get(position);
            }
            if (item != null) {
                item.isChecked = newDark;
                b current = this.d;
                if (current != null) {
                    ArrayList<ListItemBean> list = null;
                    if (current.a() != null && current.a().getValue() != null) {
                        list = current.a().getValue();
                    }
                    current.b(list);
                }
                adapter.notifyDataSetChanged();
            }
            requireActivity().recreate();
        } else if (position == 3) {
            GeneralActivity.e.a(requireActivity(), 9);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        kotlin.z.c.i.e(inflater, "inflater");
        View root = inflater.inflate(R.layout.fragment_mine, container, false);
        this.d = new ViewModelProvider(requireActivity()).get(b.class);
        RecyclerView recycler = root.findViewById(R.id.recycler_view);
        recycler.setHasFixedSize(true);
        recycler.setItemAnimator(new DefaultItemAnimator());
        recycler.setLayoutManager(new LinearLayoutManager(getActivity()));
        if (this.d != null && this.d.a() != null) {
            this.d.a().observe(getViewLifecycleOwner(), items -> {
                MineAdapter adapter = new MineAdapter(items);
                adapter.V(a.this);
                recycler.setAdapter(adapter);
            });
        }
        View header = root.findViewById(R.id.account_header_cly);
        header.setOnClickListener(v -> {
            if (net.fusionapp.user.data.c.c.b() == null) {
                Intent intent = new Intent();
                intent.setClass(requireActivity(), LoginActivity.class);
                startActivity(intent);
            } else {
                GeneralActivity.e.a(requireActivity(), 1);
            }
        });
        this.e = header.findViewById(R.id.account_name);
        this.f = header.findViewById(R.id.account_avatar);
        net.fusionapp.c.b.b().a(net.fusionapp.user.data.model.b.class).b(data -> {
            kotlin.z.c.i.e(data, "data");
            if (!net.fusionapp.g.c.a.b()) {
                final net.fusionapp.user.data.model.b event = data;
                requireActivity().runOnUiThread(() -> m(event));
            } else {
                m(data);
            }
        });
        return root;
    }

    @Override
    public void onResume() {
        MineNightModeSync.sync(this);
        j();
        super.onResume();
    }

    private static final class MineAdapter
            extends com.chad.library.a.a.a<ListItemBean, MyBaseViewHolder> {

        MineAdapter(List<ListItemBean> items) {
            super(items);
            a0(1, R.layout.list_item_icon_text_general);
            a0(2, R.layout.list_item_switch);
        }

        @Override
        public MyBaseViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            // The original compiled adapter inherited this from BaseQuickAdapter; an
            // explicit override keeps javac happy about the generic erased method.
            return L(parent, viewType);
        }

        @Override
        public void onBindViewHolder(MyBaseViewHolder holder, int position) {
            // BaseQuickAdapter's raw onBindViewHolder(ViewHolder,int) only delegates
            // to this public binder; Java sees the adapter's generic abstract method
            // as a different signature, so delegate explicitly.
            I(holder, position);
        }

        @Override
        protected void m(MyBaseViewHolder holder, ListItemBean item) {
            kotlin.z.c.i.e(holder, "holder");
            kotlin.z.c.i.e(item, "item");
            holder.setText(R.id.name, item.getTitle());
            holder.setImageDrawable(R.id.icon, item.getIcon());
            if (holder.getAdapterPosition() == 3) {
                holder.setItemMarginTop(net.fusionapp.g.v.b(t(), 8.0f));
            } else {
                holder.setItemMarginTop(0);
            }
            if (item.getItemType() == ListItemBean.SWITCH) {
                ((CompoundButton) holder.getView(R.id.list_switch))
                        .setChecked(item.isChecked);
            }
        }
    }
}
