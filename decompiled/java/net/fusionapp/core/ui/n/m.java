package net.fusionapp.core.ui.n;

import android.app.Activity;
import android.app.Dialog;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDialogFragment;
import java.io.FileNotFoundException;
import java.io.OutputStream;
import java.util.Objects;
import net.fusionapp.core.R;
import net.fusionapp.core.util.ThreadSupport;

/* compiled from: AlertImageDialogFragment.java */
/* loaded from: classes2.dex */
public class m extends AppCompatDialogFragment {
    private String d;

    /* renamed from: e, reason: collision with root package name */
    private AppCompatActivity f2201e;

    /* renamed from: f, reason: collision with root package name */
    private l f2202f;

    /* compiled from: AlertImageDialogFragment.java */
    class a implements Runnable {
        a() {
        }

        @Override // java.lang.Runnable
        public void run() {
            m.this.f2202f.e().hide();
        }
    }

    public m(AppCompatActivity appCompatActivity) {
        this.f2201e = appCompatActivity;
    }

    public static void g(final Bitmap bitmap, final Uri uri, final Activity activity, final Runnable runnable) {
        final ThreadSupport threadSupport = new ThreadSupport();
        threadSupport.setRunnable(new ThreadSupport.a() { // from class: net.fusionapp.core.ui.n.g
            @Override // net.fusionapp.core.util.ThreadSupport.a
            public final void a(ThreadSupport threadSupport2, Object[] objArr) {
                m.i(activity, uri, threadSupport, bitmap, runnable, threadSupport2, objArr);
            }
        });
        threadSupport.start(new Object[0]);
    }

    static /* synthetic */ void i(final Activity activity, Uri uri, ThreadSupport threadSupport, Bitmap bitmap, Runnable runnable, ThreadSupport threadSupport2, Object[] objArr) {
        try {
            ContentResolver contentResolver = activity.getContentResolver();
            Objects.requireNonNull(uri);
            OutputStream openOutputStream = contentResolver.openOutputStream(uri);
            if (openOutputStream == null) {
                threadSupport.call(new Runnable() { // from class: net.fusionapp.core.ui.n.f
                    @Override // java.lang.Runnable
                    public final void run() {
                        Toast.makeText(activity, "OutputStream is Null", 0).show();
                    }
                });
                DocumentsContract.deleteDocument(activity.getContentResolver(), uri);
            }
            net.fusionapp.core.util.f.b(bitmap, openOutputStream);
            threadSupport.call(new Runnable() { // from class: net.fusionapp.core.ui.n.e
                @Override // java.lang.Runnable
                public final void run() {
                    Toast.makeText(activity, R.string.toast_save_success, 0).show();
                }
            });
        } catch (Exception e2) {
            threadSupport.call(new Runnable() { // from class: net.fusionapp.core.ui.n.h
                @Override // java.lang.Runnable
                public final void run() {
                    Toast.makeText(activity, String.format("Save File : %s", e2.toString()), 0).show();
                }
            });
            e2.printStackTrace();
            try {
                DocumentsContract.deleteDocument(activity.getContentResolver(), uri);
            } catch (FileNotFoundException e3) {
                e3.printStackTrace();
            }
        }
        if (runnable != null) {
            threadSupport2.call(runnable);
        }
    }

    public m n(String str) {
        this.d = str;
        return this;
    }

    @Override // androidx.fragment.app.Fragment
    public void onActivityResult(int i2, int i3, @Nullable Intent intent) {
        Bitmap d;
        super.onActivityResult(i2, i3, intent);
        if (i3 != -1 || i2 != 5 || intent == null || (d = this.f2202f.d()) == null) {
            return;
        }
        this.f2202f.e().show();
        g(d, intent.getData(), this.f2201e, new a());
    }

    @Override // androidx.appcompat.app.AppCompatDialogFragment, androidx.fragment.app.DialogFragment
    @NonNull
    public Dialog onCreateDialog(@Nullable Bundle bundle) {
        l lVar = new l(this, R.style.Theme_MaterialComponents_NoActionBar);
        this.f2202f = lVar;
        lVar.s(this.d);
        return this.f2202f.create();
    }

    public void q() {
        show(this.f2201e.getSupportFragmentManager(), (String) null);
    }
}
