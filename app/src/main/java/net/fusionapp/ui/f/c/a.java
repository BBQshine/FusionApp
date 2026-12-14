package net.fusionapp.ui.f.c;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import net.fusionapp.R;

/* compiled from: MarketFragment.java */
/* loaded from: classes2.dex */
public class a extends net.fusionapp.ui.f.a {
    @Override // net.fusionapp.ui.f.a
    public void g(View view) {
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(@NonNull LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        return layoutInflater.inflate(R.layout.fragment_dashboard, viewGroup, false);
    }
}
