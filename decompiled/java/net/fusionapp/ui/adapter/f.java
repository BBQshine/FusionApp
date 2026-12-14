package net.fusionapp.ui.adapter;

import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import java.util.List;
import net.fusionapp.R;
import net.fusionapp.project.g;

/* compiled from: ProjectAdapter.java */
/* loaded from: classes2.dex */
public class f extends com.chad.library.a.a.b<g, BaseViewHolder> {
    public f(int i2, List<g> list) {
        super(i2, list);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.chad.library.a.a.b
    /* renamed from: a0, reason: merged with bridge method [inline-methods] */
    public void m(BaseViewHolder baseViewHolder, g gVar) {
        ImageView imageView = (ImageView) baseViewHolder.findView(R.id.icon);
        if (imageView != null) {
            Glide.with(t()).load2(gVar.d()).placeholder(R.drawable.icon).into(imageView);
        }
        baseViewHolder.setText(R.id.name, String.format("%s %s", gVar.b().getName(), gVar.b().getVersionName()));
        baseViewHolder.setText(R.id.info, gVar.b().getPackageName());
    }
}
