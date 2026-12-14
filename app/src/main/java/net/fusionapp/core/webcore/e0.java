package net.fusionapp.core.webcore;

import android.view.ViewGroup;
import android.webkit.WebView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/* compiled from: IWebLayout.java */
/* loaded from: classes2.dex */
public interface e0<T extends WebView, V extends ViewGroup> {
    @NonNull
    V a();

    @Nullable
    T getWebView();
}
