package net.fusionapp.editor.ui.fragment.x;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Checkable;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import java.io.File;
import java.util.ArrayList;
import net.fusionapp.R;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.FixedImageNames;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.ui.adapter.viewholder.MyBaseViewHolder;

/* compiled from: ProjectOtherViewEditFragment.java */
/* loaded from: classes2.dex */
public class g0 extends e0 {
    private ViewConfig d;

    /* renamed from: e, reason: collision with root package name */
    private net.fusionapp.e.c.c f2569e;

    /* renamed from: f, reason: collision with root package name */
    private ArrayList<net.fusionapp.editor.bean.a> f2570f;

    /* renamed from: g, reason: collision with root package name */
    private net.fusionapp.project.g f2571g;

    /* renamed from: h, reason: collision with root package name */
    private c f2572h;

    /* renamed from: i, reason: collision with root package name */
    com.chad.library.a.a.f.d f2573i = new a();

    /* renamed from: j, reason: collision with root package name */
    private String f2574j = "";

    /* compiled from: ProjectOtherViewEditFragment.java */
    class a implements com.chad.library.a.a.f.d {
        a() {
        }

        @Override // com.chad.library.a.a.f.d
        public void h(@NonNull com.chad.library.a.a.b<?, ?> bVar, @NonNull View view, int i2) {
            if (i2 == 0) {
                boolean isEnabled = true ^ g0.this.d.getFab().isEnabled();
                ((Checkable) view.findViewById(R.id.list_switch)).setChecked(isEnabled);
                ((net.fusionapp.editor.bean.a) g0.this.f2570f.get(0)).i(isEnabled);
                g0.this.d.getFab().setEnabled(isEnabled);
                g0.this.f2569e.e(g0.this.d);
                return;
            }
            if (i2 == 1) {
                net.fusionapp.ui.e.o oVar = new net.fusionapp.ui.e.o(g0.this);
                oVar.S(1);
                oVar.R(2);
                oVar.H(R.string.select_icon);
                oVar.show();
            }
        }
    }

    /* compiled from: ProjectOtherViewEditFragment.java */
    class b extends c {
        private File C;

        b(Activity activity) {
            super(activity);
            this.C = g0.this.f2571g.e(Loader.FIXED_APP_IMAGE);
        }

        @Override // net.fusionapp.editor.ui.fragment.x.g0.c
        public File b0(String str) {
            return FixedImageNames.resolve(this.C, str);
        }
    }

    /* compiled from: ProjectOtherViewEditFragment.java */
    private static class c extends com.chad.library.a.a.b<String, MyBaseViewHolder> {
        private String[] A;
        private Activity B;

        public c(Activity activity) {
            super(R.layout.list_item_icon_text_general);
            this.B = activity;
            activity.getResources().getDimensionPixelOffset(R.dimen.view_general_spacing);
            this.B.getResources().getDimensionPixelOffset(R.dimen.normal_size);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        @NonNull
        public MyBaseViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            // The jar superclass's actual implementation is L(); its
            // onCreateViewHolder is only a synthetic bridge, which javac does
            // not accept as the concrete Adapter implementation for VH.
            return super.L(parent, viewType);
        }

        @Override // androidx.recyclerview.widget.RecyclerView.Adapter
        public void onBindViewHolder(@NonNull MyBaseViewHolder holder, int position) {
            // I() is the real bind entry used by the superclass's synthetic
            // RecyclerView.ViewHolder bridge; it dispatches to m() below.
            super.I(holder, position);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: a0, reason: merged with bridge method [inline-methods] */
        public void m(MyBaseViewHolder myBaseViewHolder, String str) {
            int adapterPosition = myBaseViewHolder.getAdapterPosition();
            ImageView imageView = (ImageView) myBaseViewHolder.findView(R.id.icon);
            File b0 = b0(str);
            if (b0 == null || !b0.exists()) {
                imageView.setImageResource(net.fusionapp.core.loader.a.c().b(str));
            } else {
                Glide.with(this.B).load(b0).diskCacheStrategy(DiskCacheStrategy.NONE).skipMemoryCache(true).into(imageView);
            }
            imageView.setColorFilter(-9079435);
            myBaseViewHolder.setText(R.id.name, this.A[adapterPosition]);
        }

        public File b0(String str) {
            throw null;
        }

        public void c0(String[] strArr) {
            this.A = strArr;
        }
    }

    private void m() {
        if (this.f2570f != null) {
            return;
        }
        this.f2570f = new ArrayList<>();
        net.fusionapp.editor.bean.a aVar = new net.fusionapp.editor.bean.a(7);
        aVar.i(this.d.getFab().isEnabled());
        aVar.l(R.drawable.ic_tune_24);
        aVar.n(R.string.project_item_enable_fab);
        aVar.j(requireActivity().getString(R.string.project_item_enable_fab_description));
        this.f2570f.add(aVar);
        net.fusionapp.editor.bean.a aVar2 = new net.fusionapp.editor.bean.a(3);
        aVar2.i(this.d.getFab().isEnabled());
        aVar2.l(R.drawable.ic_baseline_add_circle_24);
        aVar2.n(R.string.project_item_set_fab_icon);
        this.f2570f.add(aVar2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: n, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void q(String[] strArr, com.chad.library.a.a.b bVar, View view, int i2) {
        this.f2574j = strArr[i2];
        net.fusionapp.ui.e.o oVar = new net.fusionapp.ui.e.o(this);
        oVar.S(3);
        oVar.R(4);
        oVar.H(R.string.select_icon);
        oVar.show();
    }

    private void r() {
        RecyclerView recyclerView = (RecyclerView) requireView().findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireActivity()));
        net.fusionapp.e.b.a.d dVar = new net.fusionapp.e.b.a.d(this.f2570f);
        recyclerView.setAdapter(dVar);
        dVar.V(this.f2573i);
        net.fusionapp.e.b.b.e.a(recyclerView);
    }

    private void s() {
        RecyclerView recyclerView = (RecyclerView) requireView().findViewById(R.id.fixed_icons_recycler_view);
        String[] stringArray = requireActivity().getResources().getStringArray(R.array.fixed_icon_names);
        b bVar = new b(requireActivity());
        this.f2572h = bVar;
        bVar.R(net.fusionapp.data.a.b(FixedImageNames.KEYS));
        this.f2572h.c0(stringArray);
        this.f2572h.V(new com.chad.library.a.a.f.d() { // from class: net.fusionapp.editor.ui.fragment.x.i
            @Override // com.chad.library.a.a.f.d
            public final void h(com.chad.library.a.a.b bVar2, View view, int i2) {
                g0.this.q(FixedImageNames.KEYS, bVar2, view, i2);
            }
        });
        recyclerView.setAdapter(this.f2572h);
        recyclerView.setLayoutManager(new LinearLayoutManager(requireActivity()));
    }

    public static g0 t() {
        return new g0();
    }

    @Override // net.fusionapp.editor.ui.fragment.x.e0
    public boolean f(int i2, KeyEvent keyEvent) {
        return false;
    }

    @Override // androidx.fragment.app.Fragment
    public void onActivityResult(int i2, int i3, @Nullable Intent intent) {
        File file;
        if (intent == null) {
            return;
        }
        File file2 = null;
        if (i2 == 1 && i3 == -1) {
            file2 = net.fusionapp.d.a.c(intent);
            file = null;
        } else if (i2 == 2 && i3 == -1) {
            file = null;
            file2 = new File(com.zhihu.matisse.a.g(intent).get(0));
        } else {
            file = i2 == 4 ? new File(com.zhihu.matisse.a.g(intent).get(0)) : i2 == 3 ? net.fusionapp.d.a.c(intent) : null;
        }
        if (file2 != null) {
            if (file2.length() > net.fusionapp.e.b.b.d.a()) {
                net.fusionapp.g.p.c(requireActivity(), R.string.file_is_too_large);
                return;
            }
            net.fusionapp.e.b.b.e.f(requireActivity(), file2, this.f2571g);
            this.d.getFab().setSrc(file2.getName());
            this.f2569e.e(this.d);
            net.fusionapp.g.p.c(requireActivity(), R.string.save_success);
        } else if (file != null) {
            if (file.length() > net.fusionapp.e.b.b.d.a()) {
                net.fusionapp.g.p.c(requireActivity(), R.string.file_is_too_large);
                return;
            }
            File fixedDir = this.f2571g.e(Loader.FIXED_APP_IMAGE);
            if (!fixedDir.isDirectory()) {
                fixedDir.mkdirs();
            }
            // Repository icons are still rasterized by EditorHelper into PNG;
            // the project-side filename is standardized to .png. The fixed-icon
            // gallery path uses the same key so one lookup rule covers both.
            net.fusionapp.e.b.b.e.e(requireActivity(), file, this.f2571g,
                    FixedImageNames.canonicalName(this.f2574j));
            File canonical = FixedImageNames.canonicalFile(fixedDir, this.f2574j);
            if (canonical.isFile()) {
                // Remove previous-round .svg and older extensionless overrides
                // so no stale file can shadow the new canonical .png.
                FixedImageNames.removeLegacyOverrides(fixedDir, this.f2574j);
            }
            this.f2569e.e(this.d);
            net.fusionapp.g.p.c(requireActivity(), R.string.save_success);
            net.fusionapp.g.f.a(requireContext());
            this.f2572h.notifyDataSetChanged();
        }
        super.onActivityResult(i2, i3, intent);
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        net.fusionapp.e.c.c cVar = (net.fusionapp.e.c.c) new ViewModelProvider(requireParentFragment()).get(net.fusionapp.e.c.c.class);
        this.f2569e = cVar;
        this.d = cVar.b().getValue();
        this.f2571g = ((net.fusionapp.e.c.a) new ViewModelProvider(requireActivity()).get(net.fusionapp.e.c.a.class)).c().getValue();
        m();
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        return layoutInflater.inflate(R.layout.fragment_project_other_view_edit, viewGroup, false);
    }

    @Override // androidx.fragment.app.Fragment
    public void onViewCreated(@NonNull View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        r();
        s();
    }
}
