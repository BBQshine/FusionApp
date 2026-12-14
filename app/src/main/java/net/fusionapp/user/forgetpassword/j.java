package net.fusionapp.user.forgetpassword;

import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDialogFragment;
import androidx.lifecycle.ViewModelProvider;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputLayout;
import net.fusionapp.R;
import net.fusionapp.g.p;
import net.fusionapp.g.v;
import net.fusionapp.user.data.f;
import net.fusionapp.user.forgetpassword.j;

/* compiled from: CaptchaDialogFragment.java */
/* loaded from: classes2.dex */
public class j extends AppCompatDialogFragment implements DialogInterface.OnShowListener {
    private net.fusionapp.user.data.f d;

    /* renamed from: e, reason: collision with root package name */
    private ImageView e;

    /* renamed from: f, reason: collision with root package name */
    private String f;

    /* renamed from: g, reason: collision with root package name */
    private AlertDialog g;

    /* renamed from: h, reason: collision with root package name */
    private k h;

    /* compiled from: CaptchaDialogFragment.java */
    class a implements f.c {
        a() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: c, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void d(Bitmap bitmap) {
            j.this.r(bitmap);
        }

        @Override // net.fusionapp.user.data.f.c
        public void a(String str) {
            p.d(j.this.requireActivity(), str);
        }

        @Override // net.fusionapp.user.data.f.c
        public void b(String str, final Bitmap bitmap) {
            j.this.f = str;
            j.this.getActivity().runOnUiThread(new Runnable() { // from class: net.fusionapp.user.forgetpassword.a
                @Override // java.lang.Runnable
                public final void run() {
                    j.a.this.d(bitmap);
                }
            });
        }
    }

    private void i(String str) {
        i iVar = new i();
        iVar.c(this.f);
        iVar.d(str);
        this.h.b().setValue(iVar);
    }

    private void j() {
        net.fusionapp.user.data.f q = net.fusionapp.user.data.f.q(requireContext());
        this.d = q;
        q.p(new a());
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: l, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void m(EditText editText, TextInputLayout textInputLayout, View view) {
        String obj = editText.getText().toString();
        if (!net.fusionapp.f.b.d.f(obj)) {
            textInputLayout.setError(requireActivity().getString(R.string.error_verification_code_format));
        } else {
            i(obj);
            dismiss();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: n, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void q(View view) {
        this.d.o();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void r(Bitmap bitmap) {
        net.fusionapp.g.d.b(this.e);
        this.e.setImageBitmap(bitmap);
    }

    @Override // androidx.fragment.app.DialogFragment, androidx.fragment.app.Fragment
    public void onCreate(@Nullable Bundle bundle) {
        super.onCreate(bundle);
        this.h = (k) new ViewModelProvider(requireActivity()).get(k.class);
        j();
    }

    @Override // androidx.appcompat.app.AppCompatDialogFragment, androidx.fragment.app.DialogFragment
    @NonNull
    public Dialog onCreateDialog(@Nullable Bundle bundle) {
        AlertDialog create = new MaterialAlertDialogBuilder(requireActivity()).setView(R.layout.dialog_verification).setTitle(R.string.title_confirm_robot).setPositiveButton(R.string.complete, (DialogInterface.OnClickListener) null).setNegativeButton(R.string.cancel, (DialogInterface.OnClickListener) null).create();
        this.g = create;
        create.setOnShowListener(this);
        return this.g;
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        super.onDestroy();
        net.fusionapp.g.d.b(this.e);
    }

    @Override // android.content.DialogInterface.OnShowListener
    public void onShow(DialogInterface dialogInterface) {
        final EditText editText = (EditText) requireDialog().findViewById(R.id.verification);
        final TextInputLayout textInputLayout = (TextInputLayout) requireDialog().findViewById(R.id.input_layout);
        this.e = (ImageView) requireDialog().findViewById(R.id.verification_image);
        this.g.getButton(-1).setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.user.forgetpassword.c
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                j.this.m(editText, textInputLayout, view);
            }
        });
        this.e.setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.user.forgetpassword.b
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                j.this.q(view);
            }
        });
        this.d.n();
        v.e(requireActivity(), editText);
    }
}
