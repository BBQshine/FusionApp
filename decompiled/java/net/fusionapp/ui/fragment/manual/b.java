package net.fusionapp.ui.fragment.manual;

import android.content.Context;
import com.google.gson.e;
import i.f0;
import kotlin.z.c.i;
import net.fusionapp.R;
import net.fusionapp.g.h;
import net.fusionapp.g.p;
import net.fusionapp.ui.fragment.manual.model.ArticleDataModel;

/* compiled from: ArticleRequester.kt */
/* loaded from: classes2.dex */
public final class b implements h.a {
    private int d;

    /* renamed from: e, reason: collision with root package name */
    private a f2728e;

    /* renamed from: f, reason: collision with root package name */
    private Context f2729f;

    /* compiled from: ArticleRequester.kt */
    public interface a {
        void d(String str);

        void onError(String str);
    }

    public b(Context context) {
        i.e(context, "context");
        this.f2729f = context;
    }

    @Override // net.fusionapp.g.h.a
    public void a(String str) {
        i.e(str, "error");
        a aVar = this.f2728e;
        if (aVar != null) {
            aVar.onError(str);
        }
    }

    public final void b() {
        h hVar = new h(h.b.NORMAL);
        hVar.f("http://api.fusionapp.net/api/article/list?id=" + this.d);
        hVar.e(this);
        hVar.c();
    }

    public final void c(int i2) {
        this.d = i2;
    }

    public final void d(a aVar) {
        this.f2728e = aVar;
    }

    @Override // net.fusionapp.g.h.a
    public void g(f0 f0Var, String str) {
        ArticleDataModel.DataBean dataBean;
        String str2;
        i.e(f0Var, "response");
        i.e(str, "data");
        try {
            ArticleDataModel articleDataModel = (ArticleDataModel) new e().i(str, ArticleDataModel.class);
            Integer num = articleDataModel.status;
            if (num != null && num.intValue() == 0 && (dataBean = articleDataModel.data) != null && (str2 = dataBean.content) != null) {
                a aVar = this.f2728e;
                if (aVar != null) {
                    i.d(str2, "articleDataModel.data.content");
                    aVar.d(str2);
                }
            }
            p.a.a(R.string.toast_load_failed, this.f2729f);
        } catch (Exception e2) {
            p.f(this.f2729f, e2.toString(), 0, 4, null);
        }
    }
}
