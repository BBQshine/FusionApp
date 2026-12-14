package net.fusionapp.core.ui.fragment;

import android.content.Intent;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

/* compiled from: BaseFragment.java */
/* loaded from: classes2.dex */
public class k extends Fragment {
    private a d;

    /* compiled from: BaseFragment.java */
    public interface a {
        void a(int i2, int i3, @Nullable Intent intent);
    }

    public void f(a aVar) {
        this.d = aVar;
    }

    @Override // androidx.fragment.app.Fragment
    public void onActivityResult(int i2, int i3, @Nullable Intent intent) {
        super.onActivityResult(i2, i3, intent);
        a aVar = this.d;
        if (aVar != null) {
            aVar.a(i2, i3, intent);
            this.d = null;
        }
    }
}
