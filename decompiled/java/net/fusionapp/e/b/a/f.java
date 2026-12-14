package net.fusionapp.e.b.a;

import android.widget.ImageView;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import java.util.List;
import net.fusionapp.R;

/* compiled from: PagesConfigAdapter.java */
/* loaded from: classes2.dex */
public class f extends com.chad.library.a.a.a<net.fusionapp.editor.bean.a, BaseViewHolder> {
    public f(List<net.fusionapp.editor.bean.a> list) {
        super(list);
        a0(1, R.layout.list_item_hic_text_value);
        a0(4, R.layout.list_item_text_value);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.chad.library.a.a.b
    /* renamed from: c0, reason: merged with bridge method [inline-methods] */
    public void m(BaseViewHolder baseViewHolder, net.fusionapp.editor.bean.a aVar) {
        ImageView imageView;
        if (aVar.getItemType() == 1 && (imageView = (ImageView) baseViewHolder.findView(R.id.icon)) != null) {
            Glide.with(t()).load2(aVar.b()).skipMemoryCache(true).diskCacheStrategy(DiskCacheStrategy.NONE).into(imageView);
        }
        baseViewHolder.setText(R.id.name, aVar.e()).setText(R.id.value, aVar.g());
    }
}
