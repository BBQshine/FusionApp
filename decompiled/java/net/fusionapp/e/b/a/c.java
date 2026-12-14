package net.fusionapp.e.b.a;

import java.util.List;
import net.fusionapp.R;
import net.fusionapp.ui.adapter.viewholder.MyBaseViewHolder;

/* compiled from: CodeSymbolAdapter.java */
/* loaded from: classes2.dex */
public class c extends com.chad.library.a.a.b<String, MyBaseViewHolder> {
    public c(int i2, List<String> list) {
        super(i2, list);
    }

    /* JADX INFO: Access modifiers changed from: protected */
    @Override // com.chad.library.a.a.b
    /* renamed from: a0, reason: merged with bridge method [inline-methods] */
    public void m(MyBaseViewHolder myBaseViewHolder, String str) {
        myBaseViewHolder.setText(R.id.text, str);
    }
}
