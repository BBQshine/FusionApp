package net.fusionapp.devutil.apireader;

import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import net.fusionapp.R;

/* compiled from: ClassViewHolder.java */
/* loaded from: classes2.dex */
public class e extends RecyclerView.ViewHolder {
    public TextView a;
    public TextView b;
    public TextView c;

    public e(@NonNull View view) {
        super(view);
        this.a = (TextView) view.findViewById(R.id.name);
        this.b = (TextView) view.findViewById(R.id.summary);
        this.c = (TextView) view.findViewById(R.id.tag);
    }
}
