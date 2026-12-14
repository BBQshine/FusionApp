package net.fusionapp.core.ui.o;

import android.view.View;
import androidx.viewpager.widget.ViewPager;

/* compiled from: RotateUpTransformer.java */
/* loaded from: classes2.dex */
public class f implements ViewPager.PageTransformer {
    @Override // androidx.viewpager.widget.ViewPager.PageTransformer
    public void transformPage(View view, float f2) {
        float width = view.getWidth();
        float height = view.getHeight();
        view.setPivotX(width * 0.5f);
        view.setPivotY(height);
        view.setRotation(f2 * (-15.0f) * (-1.25f));
    }
}
