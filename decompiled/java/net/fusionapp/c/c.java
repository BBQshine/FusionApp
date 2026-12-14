package net.fusionapp.c;

import android.app.Activity;
import android.content.DialogInterface;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import java.util.ArrayList;
import net.fusionapp.R;
import net.fusionapp.ui.e.m;

/* compiled from: PermissionUIModule.java */
/* loaded from: classes2.dex */
public class c {
    private final Activity a;
    private DialogInterface.OnClickListener b;
    private DialogInterface.OnClickListener c;
    private ArrayList<b> d;

    /* renamed from: e, reason: collision with root package name */
    private m f2101e;

    /* compiled from: PermissionUIModule.java */
    class a extends com.chad.library.a.a.b<b, BaseViewHolder> {
        a(c cVar, int i2) {
            super(i2);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: a0, reason: merged with bridge method [inline-methods] */
        public void m(BaseViewHolder baseViewHolder, b bVar) {
            baseViewHolder.setText(R.id.title, bVar.b());
            baseViewHolder.setImageResource(R.id.icon, bVar.a());
            baseViewHolder.setText(R.id.summary_tvw, bVar.c());
        }
    }

    /* compiled from: PermissionUIModule.java */
    public static class b {
        private int a;
        private int b;
        private int c;

        public int a() {
            return this.c;
        }

        public int b() {
            return this.a;
        }

        public int c() {
            return this.b;
        }

        public void d(int i2) {
            this.c = i2;
        }

        public void e(int i2) {
            this.a = i2;
        }

        public void f(int i2) {
            this.b = i2;
        }
    }

    public c(Activity activity) {
        this.a = activity;
    }

    private void a() {
        m mVar = new m(this.a);
        this.f2101e = mVar;
        mVar.H(R.string.permission_request);
        this.f2101e.E(R.string.label_agree, this.b);
        this.f2101e.B(R.string.label_later, this.c);
        a aVar = new a(this, R.layout.list_item_permission);
        ArrayList<b> arrayList = this.d;
        if (arrayList != null) {
            aVar.R(arrayList);
        }
        int dimensionPixelOffset = this.a.getResources().getDimensionPixelOffset(R.dimen.small_padding);
        int i2 = dimensionPixelOffset * 4;
        this.f2101e.i().setPadding(i2, dimensionPixelOffset * 2, i2, dimensionPixelOffset);
        this.f2101e.u(aVar);
    }

    public static c b(Activity activity, DialogInterface.OnClickListener onClickListener) {
        ArrayList<b> arrayList = new ArrayList<>();
        b bVar = new b();
        bVar.d(R.drawable.ic_baseline_save_24);
        bVar.e(R.string.permission_name_storage);
        bVar.f(R.string.permission_storage_summary);
        arrayList.add(bVar);
        c cVar = new c(activity);
        cVar.d(onClickListener);
        cVar.e(arrayList);
        cVar.a();
        return cVar;
    }

    public m c() {
        return this.f2101e;
    }

    public void d(DialogInterface.OnClickListener onClickListener) {
        this.b = onClickListener;
    }

    public void e(ArrayList<b> arrayList) {
        this.d = arrayList;
        a();
    }

    public void f() {
        if (this.f2101e == null) {
            a();
        }
        this.f2101e.show();
    }
}
