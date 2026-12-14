package net.fusionapp.core.ui.view;

import androidx.annotation.NonNull;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;
import net.fusionapp.core.ui.view.a;

/* loaded from: classes2.dex */
class CycleView$1 implements LifecycleEventObserver {
    final /* synthetic */ a d;

    @Override // androidx.lifecycle.LifecycleEventObserver
    public void onStateChanged(@NonNull LifecycleOwner lifecycleOwner, @NonNull Lifecycle.Event event) {
        switch (a.C0126a.a[event.ordinal()]) {
            case 1:
                this.d.a();
                throw null;
            case 2:
                this.d.f();
                throw null;
            case 3:
                this.d.c();
                throw null;
            case 4:
                this.d.e();
                throw null;
            case 5:
                this.d.d();
                throw null;
            case 6:
                this.d.b();
                throw null;
            default:
                return;
        }
    }
}
