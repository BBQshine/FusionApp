package net.fusionapp.ui;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import kotlin.z.c.i;

/* compiled from: BottomNavigationBehavior.kt */
/* loaded from: classes2.dex */
public final class BottomNavigationBehavior extends CoordinatorLayout.Behavior<View> {
    private ObjectAnimator a;
    private ObjectAnimator b;

    public BottomNavigationBehavior(Context context, AttributeSet attributeSet) {
        super(context, attributeSet);
    }

    @Override // androidx.coordinatorlayout.widget.CoordinatorLayout.Behavior
    public void onNestedPreScroll(CoordinatorLayout coordinatorLayout, View view, View view2, int i2, int i3, int[] iArr, int i4) {
        i.e(coordinatorLayout, "coordinatorLayout");
        i.e(view, "child");
        i.e(view2, "target");
        i.e(iArr, "consumed");
        super.onNestedPreScroll(coordinatorLayout, view, view2, i2, i3, iArr, i4);
        if (i3 > 0) {
            if (this.a == null) {
                ObjectAnimator ofFloat = ObjectAnimator.ofFloat(view, "translationY", 0.0f, view.getHeight());
                this.a = ofFloat;
                if (ofFloat != null) {
                    ofFloat.setDuration(200L);
                }
            }
            ObjectAnimator objectAnimator = this.a;
            i.c(objectAnimator);
            if (objectAnimator.isRunning() || view.getTranslationY() > 0) {
                return;
            }
            ObjectAnimator objectAnimator2 = this.a;
            i.c(objectAnimator2);
            objectAnimator2.start();
            return;
        }
        if (i3 < 0) {
            if (this.b == null) {
                ObjectAnimator ofFloat2 = ObjectAnimator.ofFloat(view, "translationY", view.getHeight(), 0.0f);
                this.b = ofFloat2;
                if (ofFloat2 != null) {
                    ofFloat2.setDuration(200L);
                }
            }
            ObjectAnimator objectAnimator3 = this.b;
            i.c(objectAnimator3);
            if (objectAnimator3.isRunning() || view.getTranslationY() < view.getHeight()) {
                return;
            }
            ObjectAnimator objectAnimator4 = this.b;
            i.c(objectAnimator4);
            objectAnimator4.start();
        }
    }

    @Override // androidx.coordinatorlayout.widget.CoordinatorLayout.Behavior
    public boolean onStartNestedScroll(CoordinatorLayout coordinatorLayout, View view, View view2, View view3, int i2, int i3) {
        i.e(coordinatorLayout, "coordinatorLayout");
        i.e(view, "child");
        i.e(view2, "directTargetChild");
        i.e(view3, "target");
        return i2 == 2;
    }
}
