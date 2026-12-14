package net.fusionapp.devutil.apireader;

import android.app.Activity;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.List;
import net.fusionapp.R;

/* compiled from: JavaClassAdapter.kt */
/* loaded from: classes2.dex */
public class h extends RecyclerView.Adapter<e> {
    private List<g> a;
    private d b;
    private Activity c;
    private List<? extends g> d;

    public h(Activity activity, List<? extends g> list) {
        kotlin.z.c.i.e(activity, "activity");
        kotlin.z.c.i.e(list, "data");
        this.c = activity;
        this.d = list;
        this.a = new ArrayList();
        for (g gVar : this.d) {
            d a = i.a();
            Class<?> cls = gVar.a;
            kotlin.z.c.i.d(cls, "it.targetClass");
            if (a.a(cls)) {
                this.a.add(gVar);
            }
        }
    }

    public final List<g> c() {
        return this.a;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    /* renamed from: d, reason: merged with bridge method [inline-methods] */
    public void onBindViewHolder(e eVar, int i2) {
        kotlin.z.c.i.e(eVar, "holder");
        g gVar = c().get(i2);
        TextView textView = eVar.a;
        kotlin.z.c.i.d(textView, "holder.name");
        textView.setText(gVar.c);
        TextView textView2 = eVar.b;
        kotlin.z.c.i.d(textView2, "holder.summary");
        textView2.setText(gVar.b);
        TextView textView3 = eVar.c;
        kotlin.z.c.i.d(textView3, "holder.tag");
        textView3.setVisibility(gVar.d < 0 ? 8 : 0);
        int i3 = gVar.d;
        if (i3 > 0) {
            eVar.c.setText(i3);
            return;
        }
        TextView textView4 = eVar.c;
        kotlin.z.c.i.d(textView4, "holder.tag");
        textView4.setText("");
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    /* renamed from: e, reason: merged with bridge method [inline-methods] */
    public e onCreateViewHolder(ViewGroup viewGroup, int i2) {
        return e(viewGroup, i2);
    }

    /* 原始 dex 里 onCreateViewHolder 的实现方法名就是 e，子类 a$c$a 覆盖的是 e */
    public e e(ViewGroup viewGroup, int i2) {
        kotlin.z.c.i.e(viewGroup, "parent");
        return new e(this.c.getLayoutInflater().inflate(R.layout.list_item_class_details, viewGroup, false));
    }

    public final void f(List<? extends g> list) {
        kotlin.z.c.i.e(list, "<set-?>");
        this.d = list;
    }

    public final void g(d dVar) {
        this.b = dVar;
        this.a.clear();
        this.a = new ArrayList();
        if (dVar != null) {
            for (g gVar : this.d) {
                Class<?> cls = gVar.a;
                kotlin.z.c.i.d(cls, "it.targetClass");
                if (dVar.a(cls)) {
                    this.a.add(gVar);
                }
            }
        } else {
            for (g gVar2 : this.d) {
                d a = i.a();
                Class<?> cls2 = gVar2.a;
                kotlin.z.c.i.d(cls2, "it.targetClass");
                if (a.a(cls2)) {
                    this.a.add(gVar2);
                }
            }
        }
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return c().size();
    }
}
