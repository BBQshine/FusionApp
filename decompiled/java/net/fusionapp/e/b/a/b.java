package net.fusionapp.e.b.a;

import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import net.fusionapp.R;
import org.json.JSONArray;
import org.json.JSONException;

/* compiled from: ArrayColorsAdapter.java */
/* loaded from: classes2.dex */
public class b extends RecyclerView.Adapter<a> {
    private JSONArray a;

    /* compiled from: ArrayColorsAdapter.java */
    public static class a extends RecyclerView.ViewHolder {
        private ImageView a;

        public a(@NonNull View view) {
            super(view);
            this.a = (ImageView) view.findViewById(R.id.value);
        }

        public ImageView a() {
            return this.a;
        }
    }

    public b(JSONArray jSONArray) {
        this.a = jSONArray;
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    /* renamed from: c, reason: merged with bridge method [inline-methods] */
    public void onBindViewHolder(@NonNull a aVar, int i2) {
        ColorDrawable colorDrawable;
        try {
            colorDrawable = new ColorDrawable(Color.parseColor(this.a.getString(i2)));
        } catch (JSONException e2) {
            e2.printStackTrace();
            colorDrawable = null;
        }
        aVar.a().setImageDrawable(colorDrawable);
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    @NonNull
    /* renamed from: d, reason: merged with bridge method [inline-methods] */
    public a onCreateViewHolder(@NonNull ViewGroup viewGroup, int i2) {
        return new a(LayoutInflater.from(viewGroup.getContext()).inflate(R.layout.list_item_circle_image, viewGroup, false));
    }

    public void e(JSONArray jSONArray) {
        this.a = null;
        this.a = jSONArray;
        notifyDataSetChanged();
    }

    @Override // androidx.recyclerview.widget.RecyclerView.Adapter
    public int getItemCount() {
        return this.a.length();
    }
}
