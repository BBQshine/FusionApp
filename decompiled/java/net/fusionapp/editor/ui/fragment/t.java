package net.fusionapp.editor.ui.fragment;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.graphics.Canvas;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import com.google.android.material.snackbar.Snackbar;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import net.fusionapp.R;
import net.fusionapp.data.Model;
import net.fusionapp.editor.ui.fragment.viewedit.webco.TextEditorActivity;

/* compiled from: LocalHistoryFragment.kt */
/* loaded from: classes2.dex */
public final class t extends net.fusionapp.ui.c {

    /* renamed from: e, reason: collision with root package name */
    private String f2463e = "";

    /* compiled from: LocalHistoryFragment.kt */
    static final class a implements com.chad.library.a.a.f.d {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ Model f2464e;

        a(Model model) {
            this.f2464e = model;
        }

        @Override // com.chad.library.a.a.f.d
        public final void h(com.chad.library.a.a.b<?, ?> bVar, View view, int i2) {
            kotlin.z.c.i.e(bVar, "<anonymous parameter 0>");
            kotlin.z.c.i.e(view, "<anonymous parameter 1>");
            Model model = this.f2464e;
            if (model != null) {
                Model.Item item = model.getList().get(i2);
                File e2 = net.fusionapp.core.util.b.e(t.this.requireContext());
                String data = item.getData();
                kotlin.z.c.i.c(data);
                org.apache.commons.io.b.s(e2, data);
                Intent t = TextEditorActivity.t(t.this.requireContext(), e2, false);
                kotlin.z.c.i.d(t, "TextEditorActivity.getIn…ntext(), tempFile, false)");
                FragmentActivity requireActivity = t.this.requireActivity();
                kotlin.z.c.i.d(requireActivity, "requireActivity()");
                net.fusionapp.c.f.f.a(t, requireActivity);
            }
        }
    }

    /* compiled from: LocalHistoryFragment.kt */
    public static final class b implements com.chad.library.a.a.f.e {
        b() {
        }

        @Override // com.chad.library.a.a.f.e
        public void a(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        @Override // com.chad.library.a.a.f.e
        public void b(RecyclerView.ViewHolder viewHolder, int i2, RecyclerView.ViewHolder viewHolder2, int i3) {
        }

        @Override // com.chad.library.a.a.f.e
        public void c(RecyclerView.ViewHolder viewHolder, int i2) {
        }
    }

    /* compiled from: LocalHistoryFragment.kt */
    public static final class c implements com.chad.library.a.a.f.g {
        final /* synthetic */ Model b;
        final /* synthetic */ d c;
        final /* synthetic */ net.fusionapp.data.b d;

        /* compiled from: LocalHistoryFragment.kt */
        public static final class a extends Snackbar.Callback {
            final /* synthetic */ kotlin.z.c.k a;
            final /* synthetic */ c b;

            a(kotlin.z.c.k kVar, c cVar, int i2, Model.Item item) {
                this.a = kVar;
                this.b = cVar;
            }

            /* JADX WARN: Can't rename method to resolve collision */
            @Override // com.google.android.material.snackbar.Snackbar.Callback, com.google.android.material.snackbar.BaseTransientBottomBar.BaseCallback
            public void onDismissed(Snackbar snackbar, int i2) {
                super.onDismissed(snackbar, i2);
                if (this.a.element) {
                    return;
                }
                c cVar = this.b;
                cVar.d.k(cVar.b);
            }
        }

        /* compiled from: LocalHistoryFragment.kt */
        static final class b implements View.OnClickListener {
            final /* synthetic */ kotlin.z.c.k d;

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ c f2465e;

            /* renamed from: f, reason: collision with root package name */
            final /* synthetic */ int f2466f;

            /* renamed from: g, reason: collision with root package name */
            final /* synthetic */ Model.Item f2467g;

            b(kotlin.z.c.k kVar, c cVar, int i2, Model.Item item) {
                this.d = kVar;
                this.f2465e = cVar;
                this.f2466f = i2;
                this.f2467g = item;
            }

            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                this.f2465e.b.getList().add(this.f2466f, this.f2467g);
                this.d.element = true;
                this.f2465e.c.u().add(this.f2466f, this.f2467g);
                this.f2465e.c.notifyItemInserted(this.f2466f);
            }
        }

        c(Model model, d dVar, net.fusionapp.data.b bVar) {
            this.b = model;
            this.c = dVar;
            this.d = bVar;
        }

        @Override // com.chad.library.a.a.f.g
        public void a(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        @Override // com.chad.library.a.a.f.g
        public void b(Canvas canvas, RecyclerView.ViewHolder viewHolder, float f2, float f3, boolean z) {
        }

        @Override // com.chad.library.a.a.f.g
        public void c(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        @Override // com.chad.library.a.a.f.g
        public void d(RecyclerView.ViewHolder viewHolder, int i2) {
            List<Model.Item> list;
            Model model = this.b;
            Model.Item item = (model == null || (list = model.getList()) == null) ? null : list.get(i2);
            if (item != null) {
                this.b.getList().remove(item);
                this.c.O(item);
                kotlin.z.c.k kVar = new kotlin.z.c.k();
                kVar.element = false;
                Snackbar.make(t.this.requireView(), R.string.delete_success, 0).addCallback(new a(kVar, this, i2, item)).setAction(R.string.edit_undo, new b(kVar, this, i2, item)).show();
            }
        }
    }

    /* compiled from: LocalHistoryFragment.kt */
    public static final class d extends com.chad.library.a.a.b<Model.Item, BaseViewHolder> {
        d(int i2) {
            super(i2, null, 2, null);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: a0, reason: merged with bridge method [inline-methods] */
        public void m(BaseViewHolder baseViewHolder, Model.Item item) {
            kotlin.z.c.i.e(baseViewHolder, "holder");
            kotlin.z.c.i.e(item, "item");
            String timestamp = item.getTimestamp();
            if (timestamp != null) {
                baseViewHolder.setText(R.id.name, t.this.n(Long.parseLong(timestamp)));
                StringBuilder sb = new StringBuilder();
                String data = item.getData();
                sb.append(data != null ? Integer.valueOf(data.length()) : null);
                sb.append(" / ");
                sb.append(item.getMd5());
                baseViewHolder.setText(R.id.info, sb.toString());
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    @SuppressLint({"SimpleDateFormat"})
    public final String n(long j2) {
        String format = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss").format(new Date(j2));
        kotlin.z.c.i.d(format, "date");
        return format;
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        Bundle arguments = getArguments();
        this.f2463e = String.valueOf(arguments != null ? arguments.getString("local_history_name_key") : null);
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        kotlin.z.c.i.e(layoutInflater, "inflater");
        return layoutInflater.inflate(R.layout.recycler_view, viewGroup, false);
    }

    @Override // net.fusionapp.ui.c, androidx.fragment.app.Fragment
    public void onViewCreated(View view, Bundle bundle) {
        String str;
        List<Model.Item> list;
        String file;
        kotlin.z.c.i.e(view, "view");
        super.onViewCreated(view, bundle);
        j(R.string.title_local_history);
        RecyclerView recyclerView = (RecyclerView) view.findViewById(R.id.recycler_view);
        kotlin.z.c.i.d(recyclerView, "recyclerView");
        recyclerView.setLayoutManager(new LinearLayoutManager(requireActivity()));
        if (TextUtils.isEmpty(this.f2463e)) {
            return;
        }
        net.fusionapp.data.b bVar = new net.fusionapp.data.b();
        Model j2 = bVar.j(this.f2463e);
        Toolbar g2 = g();
        if (j2 == null || (file = j2.getFile()) == null) {
            str = null;
        } else {
            File b2 = net.fusionapp.project.d.b();
            kotlin.z.c.i.d(b2, "ProjectConfig.getProjectDir()");
            String absolutePath = b2.getAbsolutePath();
            kotlin.z.c.i.d(absolutePath, "ProjectConfig.getProjectDir().absolutePath");
            str = kotlin.e0.p.u(file, absolutePath, "", false, 4, null);
        }
        g2.setSubtitle(str);
        if (j2 != null && (list = j2.getList()) != null) {
            kotlin.v.t.s(list);
        }
        d dVar = new d(R.layout.list_item_project_code_cache);
        dVar.R(j2 != null ? j2.getList() : null);
        dVar.V(new a(j2));
        recyclerView.setAdapter(dVar);
        net.fusionapp.g.q.a(recyclerView, new b(), new c(j2, dVar, bVar));
    }
}
