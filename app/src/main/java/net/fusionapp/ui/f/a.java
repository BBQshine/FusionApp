package net.fusionapp.ui.f;

import android.view.View;
import androidx.fragment.app.Fragment;
import net.fusionapp.MainActivity;

/* compiled from: BaseFragment.java */
/* loaded from: classes2.dex */
public abstract class a extends Fragment {
    public MainActivity f() {
        return (MainActivity) getActivity();
    }

    public abstract void g(View view);
}
