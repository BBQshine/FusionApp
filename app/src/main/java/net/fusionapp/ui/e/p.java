package net.fusionapp.ui.e;

import android.app.Activity;
import android.app.Dialog;
import android.view.LayoutInflater;

import androidx.annotation.NonNull;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import net.fusionapp.R;

/* compiled from: InputDialog.java */
public class p extends m {
    private TextInputLayout p;
    private TextInputEditText q;

    public interface a {
        void a(Dialog dialog, String str);
    }

    public p(@NonNull Activity activity) {
        super(activity);
        android.view.View root = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_sheet_input, null);
        this.p = root.findViewById(R.id.text_input_layout);
        this.q = root.findViewById(R.id.text_input);
        setView(root);
        H(R.string.title_text_enter);
    }

    @Override
    public void show() {
        super.show();
        if (this.q != null) {
            this.q.requestFocus();
            getWindow().getDecorView().postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (!isShowing() || q == null) {
                        return;
                    }
                    q.requestFocus();
                    android.view.inputmethod.InputMethodManager imm =
                            (android.view.inputmethod.InputMethodManager)
                                    getContext().getSystemService(
                                            android.content.Context.INPUT_METHOD_SERVICE);
                    if (imm != null) {
                        imm.showSoftInput(q,
                                android.view.inputmethod.InputMethodManager.SHOW_IMPLICIT);
                    }
                }
            }, 200L);
        }
    }

    public TextInputEditText K() {
        return this.q;
    }

    public String L() {
        return this.q.getText().toString();
    }

    public p Q(String str) {
        this.p.setHint(str);
        return this;
    }

    public p R(int i2, final a aVar) {
        S(this.d.getString(i2), aVar);
        return this;
    }

    public p S(String str, final a aVar) {
        F(str, (dialogInterface, i2) -> {
            if (aVar != null) {
                aVar.a(this, L());
            }
        });
        return this;
    }

    public p T(String str) {
        if (str == null) {
            return this;
        }
        this.q.setText(str);
        this.q.setSelection(str.length());
        return this;
    }
}
