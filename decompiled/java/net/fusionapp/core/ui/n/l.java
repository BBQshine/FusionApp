package net.fusionapp.core.ui.n;

import android.app.Activity;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.text.format.Formatter;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.URLUtil;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.widget.ContentLoadingProgressBar;
import androidx.fragment.app.Fragment;
import com.androlua.LuaUtil;
import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.request.target.ImageViewTarget;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import it.sephiroth.android.library.imagezoom.ImageViewTouch;
import it.sephiroth.android.library.imagezoom.a;
import java.io.File;
import net.fusionapp.core.R;
import net.fusionapp.core.util.ThreadSupport;
import net.fusionapp.core.util.UiUtil;

/* compiled from: AlertImageDialogBuilder.java */
/* loaded from: classes2.dex */
class l extends AlertDialog.Builder {
    private ImageViewTouch a;
    private Activity b;
    private ContentLoadingProgressBar c;
    private Bitmap d;

    /* renamed from: e, reason: collision with root package name */
    private String f2198e;

    /* renamed from: f, reason: collision with root package name */
    private File f2199f;

    /* renamed from: g, reason: collision with root package name */
    private Fragment f2200g;

    /* compiled from: AlertImageDialogBuilder.java */
    class a extends ImageViewTarget<Bitmap> {
        a(ImageView imageView) {
            super(imageView);
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.bumptech.glide.request.target.ImageViewTarget
        public void setResource(@Nullable Bitmap bitmap) {
            l.this.d = bitmap;
            l.this.a.setImageBitmap(bitmap);
        }
    }

    public l(@NonNull Fragment fragment, int i2) {
        super(fragment.requireActivity(), i2);
        this.b = fragment.requireActivity();
        this.f2200g = fragment;
        f();
    }

    private File c() {
        if (this.f2199f == null) {
            this.f2199f = r();
        }
        return this.f2199f;
    }

    private void f() {
        View inflate = this.b.getLayoutInflater().inflate(R.layout.dialog_image_info, (ViewGroup) null, false);
        setView(inflate);
        ImageViewTouch imageViewTouch = (ImageViewTouch) inflate.findViewById(R.id.image);
        this.a = imageViewTouch;
        imageViewTouch.setDisplayType(a.d.FIT_TO_SCREEN);
        inflate.findViewById(R.id.info).setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.core.ui.n.k
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                l.this.o(view);
            }
        });
        inflate.findViewById(R.id.save).setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.core.ui.n.i
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                l.this.p(view);
            }
        });
        inflate.findViewById(R.id.share).setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.core.ui.n.j
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                l.this.q(view);
            }
        });
        this.c = (ContentLoadingProgressBar) inflate.findViewById(R.id.progressbar);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: g, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void h(File file) {
        this.f2200g.startActivity(net.fusionapp.core.util.g.a(this.b, file));
        this.c.hide();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: i, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void j(String str, String str2) {
        new MaterialAlertDialogBuilder(this.b).setTitle(R.string.title_image_info).setMessage((CharSequence) this.b.getString(R.string.image_info, new Object[]{this.f2198e, str, String.format("%dx%d", Integer.valueOf(this.d.getWidth()), Integer.valueOf(this.d.getHeight())), str2})).setPositiveButton(android.R.string.ok, (DialogInterface.OnClickListener) null).show();
        this.c.hide();
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: k, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void l(ThreadSupport threadSupport, Object[] objArr) {
        File c = c();
        final String formatFileSize = Formatter.formatFileSize(this.b, c.length());
        final String fileMD5 = LuaUtil.getFileMD5(c);
        threadSupport.call(new Runnable() { // from class: net.fusionapp.core.ui.n.c
            @Override // java.lang.Runnable
            public final void run() {
                l.this.j(formatFileSize, fileMD5);
            }
        });
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: m, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void n(ThreadSupport threadSupport, Object[] objArr) {
        final File c = c();
        threadSupport.call(new Runnable() { // from class: net.fusionapp.core.ui.n.d
            @Override // java.lang.Runnable
            public final void run() {
                l.this.h(c);
            }
        });
    }

    private File r() {
        if (this.d == null) {
            return null;
        }
        File e2 = net.fusionapp.core.util.b.e(this.b);
        net.fusionapp.core.util.f.a(this.d, e2);
        return e2;
    }

    public Bitmap d() {
        return this.d;
    }

    public ContentLoadingProgressBar e() {
        return this.c;
    }

    public void o(View view) {
        ThreadSupport threadSupport = new ThreadSupport();
        this.c.show();
        threadSupport.setRunnable(new ThreadSupport.a() { // from class: net.fusionapp.core.ui.n.b
            @Override // net.fusionapp.core.util.ThreadSupport.a
            public final void a(ThreadSupport threadSupport2, Object[] objArr) {
                l.this.l(threadSupport2, objArr);
            }
        });
        threadSupport.start(new Object[0]);
    }

    public void p(View view) {
        String guessFileName = URLUtil.guessFileName(this.f2198e, null, null);
        if (guessFileName == null) {
            guessFileName = System.currentTimeMillis() + ".jpg";
        }
        this.f2200g.startActivityForResult(net.fusionapp.core.util.g.b("image/*", guessFileName), 5);
    }

    public void q(View view) {
        ThreadSupport threadSupport = new ThreadSupport();
        this.c.show();
        threadSupport.setRunnable(new ThreadSupport.a() { // from class: net.fusionapp.core.ui.n.a
            @Override // net.fusionapp.core.util.ThreadSupport.a
            public final void a(ThreadSupport threadSupport2, Object[] objArr) {
                l.this.n(threadSupport2, objArr);
            }
        });
        threadSupport.start(new Object[0]);
    }

    public AlertDialog.Builder s(String str) {
        if (str == null) {
            return this;
        }
        this.f2198e = str;
        Glide.with(this.b).asBitmap().load2(str).into((RequestBuilder<Bitmap>) new a(this.a));
        return this;
    }

    @Override // androidx.appcompat.app.AlertDialog.Builder
    public AlertDialog show() {
        AlertDialog show = super.show();
        Window window = show.getWindow();
        UiUtil.setTranslucentStatus(window);
        window.setWindowAnimations(android.R.style.Animation.Dialog);
        WindowManager.LayoutParams attributes = window.getAttributes();
        attributes.width = -1;
        attributes.height = -1;
        window.setAttributes(attributes);
        return show;
    }
}
