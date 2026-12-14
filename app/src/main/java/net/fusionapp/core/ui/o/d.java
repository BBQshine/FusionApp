package net.fusionapp.core.ui.o;

import android.view.View;
import androidx.viewpager.widget.ViewPager;

/* compiled from: ForegroundToBackgroundTransformer.java */
/* loaded from: classes2.dex */
public class d implements ViewPager.PageTransformer {
    @Override // androidx.viewpager.widget.ViewPager.PageTransformer
    public void transformPage(View view, float f2) {
        float height = view.getHeight();
        float width = view.getWidth();
        float min = Math.min(f2 > 0.0f ? 1.0f : Math.abs(f2 + 1.0f), 1.0f);
        view.setScaleX(min);
        view.setScaleY(min);
        view.setPivotX(width * 0.5f);
        view.setPivotY(height * 0.5f);
        view.setTranslationX(f2 > 0.0f ? width * f2 : (-width) * f2 * 0.25f);
    }
}
