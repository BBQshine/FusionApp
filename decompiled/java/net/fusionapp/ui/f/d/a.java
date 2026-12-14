package net.fusionapp.ui.f.d;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.TextView;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.imageview.ShapeableImageView;
import java.util.ArrayList;
import java.util.List;
import kotlin.z.c.i;
import net.fusionapp.R;
import net.fusionapp.c.a;
import net.fusionapp.c.f.f;
import net.fusionapp.core.util.g;
import net.fusionapp.devutil.design.IconDesignerActivity;
import net.fusionapp.devutil.library.IconsLibraryActivity;
import net.fusionapp.g.j;
import net.fusionapp.g.v;
import net.fusionapp.ui.GeneralActivity;
import net.fusionapp.ui.adapter.bean.ListItemBean;
import net.fusionapp.ui.adapter.viewholder.MyBaseViewHolder;
import net.fusionapp.ui.fragment.manual.ManualActivity;
import net.fusionapp.user.data.LoginDataSource;
import net.fusionapp.user.login.LoginActivity;

/* compiled from: MineFragment.kt */
/* loaded from: classes2.dex */
public final class a extends net.fusionapp.ui.f.a implements com.chad.library.a.a.f.d {
    private net.fusionapp.ui.f.d.b d;

    /* renamed from: e, reason: collision with root package name */
    private TextView f2690e;

    /* renamed from: f, reason: collision with root package name */
    private ShapeableImageView f2691f;

    /* compiled from: MineFragment.kt */
    /* renamed from: net.fusionapp.ui.f.d.a$a, reason: collision with other inner class name */
    public static final class C0150a extends com.chad.library.a.a.a<ListItemBean, MyBaseViewHolder> {
        public C0150a(List<ListItemBean> list) {
            super(list);
            a0(1, R.layout.list_item_icon_text_general);
            a0(2, R.layout.list_item_switch);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: c0, reason: merged with bridge method [inline-methods] */
        public void m(MyBaseViewHolder myBaseViewHolder, ListItemBean listItemBean) {
            i.e(myBaseViewHolder, "holder");
            i.e(listItemBean, "item");
            myBaseViewHolder.setText(R.id.name, listItemBean.getTitle());
            myBaseViewHolder.setImageDrawable(R.id.icon, listItemBean.getIcon());
            if (myBaseViewHolder.getAdapterPosition() == 3) {
                myBaseViewHolder.setItemMarginTop(v.b(t(), 8.0f));
            } else {
                myBaseViewHolder.setItemMarginTop(0);
            }
            if (listItemBean.getItemType() == 2) {
                ((CompoundButton) myBaseViewHolder.getView(R.id.list_switch)).setChecked(listItemBean.isChecked);
            }
        }
    }

    /* compiled from: MineFragment.kt */
    static final class b<T> implements Observer<ArrayList<ListItemBean>> {
        final /* synthetic */ RecyclerView b;

        b(RecyclerView recyclerView) {
            this.b = recyclerView;
        }

        @Override // androidx.lifecycle.Observer
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public final void onChanged(ArrayList<ListItemBean> arrayList) {
            C0150a c0150a = new C0150a(arrayList);
            c0150a.V(a.this);
            this.b.setAdapter(c0150a);
        }
    }

    /* compiled from: MineFragment.kt */
    static final class c implements View.OnClickListener {
        c() {
        }

        @Override // android.view.View.OnClickListener
        public final void onClick(View view) {
            if (net.fusionapp.user.data.c.c.b() == null) {
                Intent intent = new Intent();
                intent.setClass(a.this.requireActivity(), LoginActivity.class);
                a.this.startActivity(intent);
            } else {
                GeneralActivity.a aVar = GeneralActivity.f2673e;
                FragmentActivity requireActivity = a.this.requireActivity();
                i.d(requireActivity, "requireActivity()");
                aVar.a(requireActivity, 1);
            }
        }
    }

    /* compiled from: MineFragment.kt */
    public static final class d implements a.InterfaceC0119a<net.fusionapp.user.data.model.b> {

        /* compiled from: MineFragment.kt */
        /* renamed from: net.fusionapp.ui.f.d.a$d$a, reason: collision with other inner class name */
        static final class RunnableC0151a implements Runnable {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ net.fusionapp.user.data.model.b f2692e;

            RunnableC0151a(net.fusionapp.user.data.model.b bVar) {
                this.f2692e = bVar;
            }

            @Override // java.lang.Runnable
            public final void run() {
                a.this.m(this.f2692e);
            }
        }

        d() {
        }

        @Override // net.fusionapp.c.a.InterfaceC0119a
        /* renamed from: a, reason: merged with bridge method [inline-methods] */
        public void onChanged(net.fusionapp.user.data.model.b bVar) {
            i.e(bVar, "data");
            if (net.fusionapp.g.c.a.b()) {
                a.this.m(bVar);
            } else {
                a.this.requireActivity().runOnUiThread(new RunnableC0151a(bVar));
            }
        }
    }

    /* compiled from: MineFragment.kt */
    public static final class e extends Thread {
        e() {
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            super.run();
            net.fusionapp.user.data.c a = net.fusionapp.user.data.c.c.a(new LoginDataSource());
            i.c(a);
            a.g();
        }
    }

    private final void j() {
        if (net.fusionapp.user.data.c.c.b() != null) {
            new e().start();
        }
    }

    private final void l(net.fusionapp.user.data.model.b bVar) {
        if (bVar != null) {
            i.c(this.f2690e);
            bVar.a().b();
            throw null;
        }
        TextView textView = this.f2690e;
        i.c(textView);
        textView.setText(R.string.title_no_login);
        ShapeableImageView shapeableImageView = this.f2691f;
        i.c(shapeableImageView);
        shapeableImageView.setImageResource(R.drawable.ic_account_circle_black_24);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void m(net.fusionapp.user.data.model.b bVar) {
        l(bVar);
    }

    @Override // net.fusionapp.ui.f.a
    public void g(View view) {
    }

    @Override // com.chad.library.a.a.f.d
    public void h(com.chad.library.a.a.b<?, ?> bVar, View view, int i2) {
        LiveData<ArrayList<ListItemBean>> a;
        LiveData<ArrayList<ListItemBean>> a2;
        ArrayList<ListItemBean> value;
        i.e(bVar, "adapter");
        i.e(view, "view");
        if (i2 == 0) {
            f.b(IconDesignerActivity.class, this);
            return;
        }
        if (i2 == 1) {
            Intent a3 = IconsLibraryActivity.f2405f.a(requireActivity(), false);
            FragmentActivity requireActivity = requireActivity();
            i.d(requireActivity, "requireActivity()");
            f.a(a3, requireActivity);
            return;
        }
        if (i2 == 2) {
            Intent c2 = g.c(requireActivity(), ManualActivity.class);
            i.d(c2, "IntentUtil.fromActivity(…nualActivity::class.java)");
            Context requireContext = requireContext();
            i.d(requireContext, "requireContext()");
            f.a(c2, requireContext);
            return;
        }
        if (i2 == 5) {
            GeneralActivity.a aVar = GeneralActivity.f2673e;
            FragmentActivity requireActivity2 = requireActivity();
            i.d(requireActivity2, "requireActivity()");
            aVar.a(requireActivity2, 4);
            return;
        }
        if (i2 != 4) {
            if (i2 == 3) {
                GeneralActivity.a aVar2 = GeneralActivity.f2673e;
                FragmentActivity requireActivity3 = requireActivity();
                i.d(requireActivity3, "requireActivity()");
                aVar2.a(requireActivity3, 9);
                return;
            }
            return;
        }
        j jVar = j.a;
        FragmentActivity requireActivity4 = requireActivity();
        i.d(requireActivity4, "requireActivity()");
        boolean c3 = true ^ jVar.c(requireActivity4);
        jVar.e(c3);
        net.fusionapp.ui.f.d.b bVar2 = this.d;
        ArrayList<ListItemBean> arrayList = null;
        ListItemBean listItemBean = (bVar2 == null || (a2 = bVar2.a()) == null || (value = a2.getValue()) == null) ? null : value.get(i2);
        if (listItemBean != null) {
            listItemBean.isChecked = c3;
            net.fusionapp.ui.f.d.b bVar3 = this.d;
            if (bVar3 != null) {
                if (bVar3 != null && (a = bVar3.a()) != null) {
                    arrayList = a.getValue();
                }
                bVar3.b(arrayList);
            }
            bVar.notifyDataSetChanged();
        }
        requireActivity().recreate();
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        LiveData<ArrayList<ListItemBean>> a;
        i.e(layoutInflater, "inflater");
        View inflate = layoutInflater.inflate(R.layout.fragment_mine, viewGroup, false);
        this.d = (net.fusionapp.ui.f.d.b) new ViewModelProvider(requireActivity()).get(net.fusionapp.ui.f.d.b.class);
        View findViewById = inflate.findViewById(R.id.recycler_view);
        i.d(findViewById, "root.findViewById(R.id.recycler_view)");
        RecyclerView recyclerView = (RecyclerView) findViewById;
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        net.fusionapp.ui.f.d.b bVar = this.d;
        if (bVar != null && (a = bVar.a()) != null) {
            a.observe(getViewLifecycleOwner(), new b(recyclerView));
        }
        View findViewById2 = inflate.findViewById(R.id.account_header_cly);
        findViewById2.setOnClickListener(new c());
        this.f2690e = (TextView) findViewById2.findViewById(R.id.account_name);
        this.f2691f = (ShapeableImageView) findViewById2.findViewById(R.id.account_avatar);
        net.fusionapp.c.b.b().a(net.fusionapp.user.data.model.b.class).b(new d());
        return inflate;
    }

    @Override // androidx.fragment.app.Fragment, net.fusionapp.core.ui.fragment.IFusionPage
    public void onResume() {
        j();
        super.onResume();
    }
}
