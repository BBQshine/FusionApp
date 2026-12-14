package net.fusionapp.user.forgetpassword;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

/* compiled from: ForgetViewModelFactory.java */
/* loaded from: classes2.dex */
public class l implements ViewModelProvider.Factory {
    @Override // androidx.lifecycle.ViewModelProvider.Factory
    @NonNull
    public <T extends ViewModel> T create(@NonNull Class<T> cls) {
        if (cls.isAssignableFrom(k.class)) {
            return new k(new m());
        }
        throw new IllegalArgumentException("Unknown ViewModel class");
    }
}
