package net.fusionapp.ui.fragment.about;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import androidx.webkit.ProxyConfig;
import com.bumptech.glide.Glide;
import com.chad.library.a.a.f.d;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import java.util.List;
import kotlin.e0.p;
import kotlin.z.c.i;
import net.fusionapp.R;
import net.fusionapp.c.f.f;
import net.fusionapp.g.e;
import net.fusionapp.ui.e.m;
import net.fusionapp.ui.fragment.about.ContributeDataModel;

/* compiled from: ContributeDialog.kt */
/* loaded from: classes2.dex */
public final class c {
    private m a;
    private Activity b;

    /* compiled from: ContributeDialog.kt */
    static final class a implements d {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ List f2718e;

        a(List list) {
            this.f2718e = list;
        }

        @Override // com.chad.library.a.a.f.d
        public final void h(com.chad.library.a.a.b<?, ?> bVar, View view, int i2) {
            boolean y;
            i.e(bVar, "<anonymous parameter 0>");
            i.e(view, "<anonymous parameter 1>");
            String str = ((ContributeDataModel.DataBean) this.f2718e.get(i2)).url;
            if (str != null) {
                y = p.y(str, ProxyConfig.MATCH_HTTP, false, 2, null);
                if (y) {
                    e eVar = new e(c.this.b);
                    eVar.a(str);
                    eVar.b();
                } else {
                    Intent intent = new Intent("android.intent.action.VIEW");
                    intent.setData(Uri.parse(str));
                    f.a(intent, c.this.b);
                }
            }
        }
    }

    /* compiled from: ContributeDialog.kt */
    public static final class b extends com.chad.library.a.a.b<ContributeDataModel.DataBean, BaseViewHolder> {
        b(int i2) {
            super(i2, null, 2, null);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: a0, reason: merged with bridge method [inline-methods] */
        public void m(BaseViewHolder baseViewHolder, ContributeDataModel.DataBean dataBean) {
            i.e(baseViewHolder, "holder");
            i.e(dataBean, "item");
            baseViewHolder.setText(R.id.name, dataBean.name);
            baseViewHolder.setText(R.id.summary, dataBean.summary);
            baseViewHolder.setGone(R.id.arrow, !net.fusionapp.c.f.d.d(dataBean.url));
            ImageView imageView = (ImageView) baseViewHolder.getView(R.id.avatar);
            if (net.fusionapp.c.f.d.d(dataBean.avatar_url)) {
                Glide.with(c.this.b).load2(dataBean.avatar_url).into(imageView);
            }
            net.fusionapp.c.f.i.e(imageView, net.fusionapp.c.f.d.d(dataBean.avatar_url));
        }
    }

    public c(Activity activity) {
        i.e(activity, "activity");
        this.b = activity;
        m mVar = new m(this.b);
        this.a = mVar;
        mVar.setTitle(R.string.label_contribute);
        this.a.x(R.drawable.ic_local_florist_24);
    }

    public final void b(List<? extends ContributeDataModel.DataBean> list) {
        i.e(list, "list");
        b bVar = new b(R.layout.list_item_contribute);
        bVar.V(new a(list));
        bVar.R(list);
        this.a.u(bVar);
        this.a.show();
    }

    public final void c() {
        this.a.show();
    }
}
