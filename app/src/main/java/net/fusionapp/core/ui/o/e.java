package net.fusionapp.core.ui.o;

import android.view.View;
import androidx.viewpager.widget.ViewPager;

/* compiled from: RotateDownTransformer.java */
/* loaded from: classes2.dex */
public class e implements ViewPager.PageTransformer {
    @Override // androidx.viewpager.widget.ViewPager.PageTransformer
    public void transformPage(View view, float f2) {
        view.setPivotX(view.getWidth() * 0.5f);
        view.setPivotY(0.0f);
        view.setTranslationX(0.0f);
        view.setRotation(f2 * (-15.0f));
    }
}
