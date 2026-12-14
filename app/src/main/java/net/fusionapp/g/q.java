package net.fusionapp.g;

import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.RecyclerView;

/* compiled from: RecyclerViewUtils.java */
/* loaded from: classes2.dex */
public class q {
    public static void a(RecyclerView recyclerView, com.chad.library.a.a.f.e eVar, com.chad.library.a.a.f.g gVar) {
        RecyclerView.Adapter adapter = recyclerView.getAdapter();
        if (adapter instanceof com.chad.library.a.a.b) {
            com.chad.library.a.a.h.a aVar = new com.chad.library.a.a.h.a((com.chad.library.a.a.b) adapter);
            aVar.r(eVar);
            if (gVar != null) {
                aVar.s(gVar);
                aVar.t(true);
            }
            aVar.q(true);
            new ItemTouchHelper(new com.chad.library.a.a.d.a(aVar)).attachToRecyclerView(recyclerView);
        }
    }
}
