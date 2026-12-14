package net.fusionapp.core.ui.adapter;

import android.app.Activity;
import android.view.ViewGroup;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import net.fusionapp.core.R;
import net.fusionapp.core.config.ThemeConfig;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.ui.ViewShader;

/* loaded from: classes2.dex */
public class DrawerListAdapter extends RecyclerView.Adapter<b> implements e {
    private List<List<ViewConfig.DrawerBean.ListBean>> d;

    /* renamed from: e, reason: collision with root package name */
    private Activity e;

    /* renamed from: f, reason: collision with root package name */
    private Loader f;

    /* renamed from: g, reason: collision with root package name */
    private ThemeConfig.DrawerStyleBean g;

    /* renamed from: h, reason: collision with root package name */
    private ViewShader h;

    /* renamed from: i, reason: collision with root package name */
    private e i;

    public DrawerListAdapter(Activity activity, List<List<ViewConfig.DrawerBean.ListBean>> list, Loader loader, ThemeConfig.DrawerStyleBean drawerStyleBean, ViewShader viewShader) {
        this.e = activity;
        this.d = list;
        this.f = loader;
        this.g = drawerStyleBean;
        this.h = viewShader;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    /* renamed from: c, reason: merged with bridge method [inline-methods] */
    public void onBindViewHolder(@NonNull b bVar, int i2) {
        List<ViewConfig.DrawerBean.ListBean> list = this.d.get(i2);
        RecyclerView a = bVar.a();
        a.setLayoutManager(new LinearLayoutManager(this.e));
        a aVar = new a(this.e, list, this.f, this.g, this.h);
        aVar.setOnDrawerItemClickListener(this);
        aVar.g(i2);
        a.setAdapter(aVar);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    @NonNull
    /* renamed from: d, reason: merged with bridge method [inline-methods] */
    public b onCreateViewHolder(@NonNull ViewGroup viewGroup, int i2) {
        return new b(this.e.getLayoutInflater().inflate(R.layout.recycler, viewGroup, false));
    }

    public void e(List<List<ViewConfig.DrawerBean.ListBean>> list) {
        this.d = list;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.d.size();
    }

    @Override // net.fusionapp.core.ui.adapter.e
    public void onDrawerItemClick(List<List<ViewConfig.DrawerBean.ListBean>> list, int i2, int i3) {
        e eVar = this.i;
        if (eVar != null) {
            eVar.onDrawerItemClick(this.d, i2, i3);
        }
    }

    @Keep
    public void setOnDrawerItemClickListener(e eVar) {
        this.i = eVar;
    }
}
