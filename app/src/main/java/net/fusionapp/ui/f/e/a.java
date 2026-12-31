package net.fusionapp.ui.f.e;

import android.app.Dialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;

import androidx.fragment.app.Fragment;

import net.fusionapp.R;
import net.fusionapp.editor.ui.fragment.r;
import net.fusionapp.ui.e.m;

import java.io.File;
import java.util.Objects;

/**
 * New-project bottom sheet, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.ui.f.e.a and inner classes a$a..a$c).
 *
 * <p>The default package prefix "com.example.%s" (PatchDefaultProjectPackage) and
 * the empty-name fallback "com.example.app" (PatchDefaultProjectPackageFallback)
 * are now part of this source file.</p>
 */
public final class a extends r {

    private TextView g;
    private EditText h;
    private EditText i;
    private final String j = "com.example.%s";
    /** 0 means "no validation error"; only a non-zero string res is set as error. */
    private final int k = 0;

    private final TextWatcher l = new TextWatcher() {
        @Override
        public void afterTextChanged(Editable s) {
            kotlin.z.c.i.e(s, "s");
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            kotlin.z.c.i.e(s, "s");
        }

        @Override
        public void onTextChanged(CharSequence s, int start, int before, int count) {
            kotlin.z.c.i.e(s, "s");
            String pinyin = e.b.a.a.b.e(s.toString(), "");
            EditText packageEdit = a.this.i;
            kotlin.z.c.i.c(packageEdit);
            pinyin = net.fusionapp.g.t.b(pinyin);
            kotlin.z.c.i.d(pinyin, "TextUtils.matchEnglish(pinyin)");
            Objects.requireNonNull(pinyin,
                    "null cannot be cast to non-null type java.lang.String");
            String lower = pinyin.toLowerCase();
            kotlin.z.c.i.d(lower, "(this as java.lang.String).toLowerCase()");
            String packageName = String.format(a.this.j, lower);
            kotlin.z.c.i.d(packageName, "java.lang.String.format(format, *args)");
            if ("com.example.".equals(packageName)) {
                packageName = "com.example.app";
            }
            packageEdit.setText(packageName);
        }
    };

    private int q(String projectName) {
        return net.fusionapp.project.d.c(projectName).exists()
                ? R.string.error_project_already_exists : this.k;
    }

    private void r(View view) {
        EditText nameEdit = this.h;
        kotlin.z.c.i.c(nameEdit);
        String projectName = nameEdit.getText().toString();
        EditText packageEdit = this.i;
        kotlin.z.c.i.c(packageEdit);
        String packageName = packageEdit.getText().toString();
        File templateDir = f();
        int error = q(projectName);
        if (error == this.k) {
            File projectDir = net.fusionapp.project.d.c(projectName);
            if (new net.fusionapp.project.b(projectDir)
                    .c(requireActivity(), projectName, packageName, templateDir)) {
                net.fusionapp.g.p.c(requireActivity(), R.string.create_success);
                Fragment parent = requireParentFragment();
                Objects.requireNonNull(parent,
                        "null cannot be cast to non-null type "
                                + "net.fusionapp.ui.fragment.project.ProjectFragment");
                ((net.fusionapp.ui.f.e.b) parent).B(projectDir);
                dismiss();
            }
        } else {
            EditText edit = this.h;
            kotlin.z.c.i.c(edit);
            edit.setError(requireActivity().getString(error));
        }
    }

    @Override
    public void i(String text) {
        kotlin.z.c.i.e(text, "text");
        TextView template = this.g;
        kotlin.z.c.i.c(template);
        template.setText(text);
    }

    @Override
    public Dialog onCreateDialog(Bundle savedInstanceState) {
        m dialog = new m(requireActivity());
        dialog.H(R.string.create_app);
        dialog.x(R.drawable.ic_baseline_add_circle_24);
        dialog.I(R.layout.dialog_new_project);
        dialog.E(R.string.create, null);
        this.g = dialog.findViewById(R.id.template);
        View templateSelect = dialog.findViewById(R.id.ui_template_select);
        if (templateSelect != null) {
            templateSelect.setOnClickListener(v -> j());
        }
        this.h = dialog.findViewById(R.id.edit_text);
        this.i = dialog.findViewById(R.id.package_edit_text);
        dialog.h().setOnClickListener(v -> r(v));
        EditText nameEdit = this.h;
        kotlin.z.c.i.c(nameEdit);
        nameEdit.addTextChangedListener(this.l);
        return dialog;
    }
}
