package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewStub;
import android.webkit.WebView;
import android.widget.FrameLayout;
import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import net.fusionapp.core.R;

/* JADX WARN: Unexpected interfaces in signature: [java.lang.Object<net.fusionapp.core.webcore.e>] */
/* compiled from: WebParentLayout.java */
/* loaded from: classes2.dex */
public class b1 extends FrameLayout {

    /* renamed from: j, reason: collision with root package name */
    private static final String j = b1.class.getSimpleName();
    private e d;

    /* renamed from: e, reason: collision with root package name */
    @LayoutRes
    private int e;

    /* renamed from: f, reason: collision with root package name */
    @IdRes
    private int f;

    /* renamed from: g, reason: collision with root package name */
    private View g;

    /* renamed from: h, reason: collision with root package name */
    private WebView h;

    /* renamed from: i, reason: collision with root package name */
    private FrameLayout i;

    /* compiled from: WebParentLayout.java */
    class a implements View.OnClickListener {
        final /* synthetic */ View d;

        a(View view) {
            this.d = view;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            if (b1.this.getWebView() != null) {
                this.d.setClickable(false);
                b1.this.getWebView().reload();
            }
        }
    }

    /* compiled from: WebParentLayout.java */
    class b implements View.OnClickListener {
        final /* synthetic */ FrameLayout d;

        b(FrameLayout frameLayout) {
            this.d = frameLayout;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            if (b1.this.getWebView() != null) {
                this.d.setClickable(false);
                b1.this.getWebView().reload();
            }
        }
    }

    b1(@NonNull Context context) {
        this(context, null);
        n0.c(j, "WebParentLayout");
    }

    private void c() {
        FrameLayout frameLayout = new FrameLayout(getContext());
        frameLayout.setBackgroundColor(-1);
        frameLayout.setId(R.id.mainframe_error_container_id);
        View view = this.g;
        if (view == null) {
            LayoutInflater from = LayoutInflater.from(getContext());
            n0.c(j, "mErrorLayoutRes:" + this.e);
            from.inflate(this.e, (ViewGroup) frameLayout, true);
        } else {
            frameLayout.addView(view);
        }
        View view2 = (ViewStub) findViewById(R.id.mainframe_error_viewsub_id);
        int indexOfChild = indexOfChild(view2);
        removeViewInLayout(view2);
        ViewGroup.LayoutParams layoutParams = getLayoutParams();
        if (layoutParams != null) {
            this.i = frameLayout;
            addView(frameLayout, indexOfChild, layoutParams);
        } else {
            this.i = frameLayout;
            addView(frameLayout, indexOfChild);
        }
        frameLayout.setVisibility(0);
        int i2 = this.f;
        if (i2 != -1) {
            View findViewById = frameLayout.findViewById(i2);
            if (findViewById != null) {
                findViewById.setOnClickListener(new a(findViewById));
                return;
            } else if (n0.d()) {
                n0.a(j, "ClickView is null , cannot bind accurate view to refresh or reload .");
            }
        }
        frameLayout.setOnClickListener(new b(frameLayout));
    }

    void a(e eVar) {
        this.d = eVar;
        eVar.b(this, (Activity) getContext());
    }

    void b(WebView webView) {
        if (this.h == null) {
            this.h = webView;
        }
    }

    void d() {
        View findViewById = findViewById(R.id.mainframe_error_container_id);
        if (findViewById != null) {
            findViewById.setVisibility(8);
        }
    }

    public e e() {
        return this.d;
    }

    void f(@LayoutRes int i2, @IdRes int i3) {
        this.f = i3;
        if (i3 <= 0) {
            this.f = -1;
        }
        this.e = i2;
        if (i2 <= 0) {
            this.e = R.layout.web_error_page;
        }
    }

    void g() {
        View findViewById;
        FrameLayout frameLayout = this.i;
        if (frameLayout != null) {
            frameLayout.setVisibility(0);
        } else {
            c();
            frameLayout = this.i;
        }
        int i2 = this.f;
        if (i2 == -1 || (findViewById = frameLayout.findViewById(i2)) == null) {
            frameLayout.setClickable(true);
        } else {
            findViewById.setClickable(true);
        }
    }

    WebView getWebView() {
        return this.h;
    }

    void setErrorView(@NonNull View view) {
        this.g = view;
    }

    b1(@NonNull Context context, @Nullable AttributeSet attributeSet) {
        this(context, attributeSet, -1);
    }

    b1(@NonNull Context context, @Nullable AttributeSet attributeSet, int i2) {
        super(context, attributeSet, i2);
        this.d = null;
        this.f = -1;
        this.i = null;
        if (context instanceof Activity) {
            this.e = R.layout.web_error_page;
            return;
        }
        throw new IllegalArgumentException("WebParentLayout context must be activity or activity sub class .");
    }
}
