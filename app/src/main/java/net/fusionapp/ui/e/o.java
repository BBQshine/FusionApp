package net.fusionapp.ui.e;

import android.app.Activity;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import net.fusionapp.R;

/* compiled from: ImagePickDialog.java */
public class o extends m {
    private Fragment p;
    private int q;
    private int r;
    private int s;
    private Activity t;

    public o(@NonNull Activity activity) {
        super(activity);
        this.s = 1;
        this.t = activity;
        M();
    }

    public o(Fragment fragment) {
        super(fragment.requireActivity());
        this.s = 1;
        this.p = fragment;
        M();
    }

    private void M() {
        I(R.layout.dialog_image_pick);
        View iconLibrary = findViewById(R.id.icon_library);
        View gallery = findViewById(R.id.gallery);
        if (iconLibrary != null) {
            iconLibrary.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    o.this.O(view);
                }
            });
        }
        if (gallery != null) {
            gallery.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    o.this.Q(view);
                }
            });
        }
    }

    private void N(View view) {
        Fragment fragment = this.p;
        net.fusionapp.d.a f2 = fragment == null
                ? net.fusionapp.d.a.f(this.t) : net.fusionapp.d.a.g(fragment);
        f2.d(K());
        f2.e();
        dismiss();
    }

    private void P(View view) {
        Fragment fragment = this.p;
        if (fragment == null) {
            net.fusionapp.g.m.a(this.t, this.r, L());
        } else {
            net.fusionapp.g.m.b(fragment, this.r, L());
        }
        dismiss();
    }

    public int K() {
        return this.q;
    }

    public int L() {
        return this.s;
    }

    public void O(View view) {
        N(view);
    }

    public void Q(View view) {
        P(view);
    }

    public o R(int i2) {
        this.r = i2;
        return this;
    }

    public o S(int i2) {
        this.q = i2;
        return this;
    }
}
