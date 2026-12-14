package net.fusionapp.ui.adapter.viewholder;

import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.Keep;
import androidx.recyclerview.widget.RecyclerView;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;

@Keep
/* loaded from: classes2.dex */
public class MyBaseViewHolder extends BaseViewHolder {
    private View mItemRootView;

    public MyBaseViewHolder(View view) {
        super(view);
        this.mItemRootView = view;
    }

    public View getItemRootView() {
        return this.mItemRootView;
    }

    public void setItemMarginBottom(int i2) {
        ((ViewGroup.MarginLayoutParams) ((RecyclerView.LayoutParams) this.mItemRootView.getLayoutParams())).bottomMargin = i2;
    }

    public void setItemMarginTop(int i2) {
        ((ViewGroup.MarginLayoutParams) ((RecyclerView.LayoutParams) this.mItemRootView.getLayoutParams())).topMargin = i2;
    }
}
