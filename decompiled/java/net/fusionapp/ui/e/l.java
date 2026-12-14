package net.fusionapp.ui.e;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import androidx.annotation.NonNull;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.Objects;
import net.fusionapp.R;
import net.fusionapp.g.v;

/* compiled from: BaseBottomSheetDialog.java */
/* loaded from: classes2.dex */
public class l extends BottomSheetDialog {
    Activity d;

    /* renamed from: e, reason: collision with root package name */
    private View f2683e;

    public l(@NonNull Activity activity) {
        super(activity, R.style.BottomSheetDialog);
        this.d = activity;
    }

    public void a() {
        Window window = getWindow();
        Objects.requireNonNull(window);
        int c = v.c(window);
        View findViewById = getDelegate().findViewById(R.id.design_bottom_sheet);
        Objects.requireNonNull(findViewById);
        BottomSheetBehavior.from(findViewById).setPeekHeight(c);
    }

    @Override // com.google.android.material.bottomsheet.BottomSheetDialog, androidx.appcompat.app.AppCompatDialog, android.app.Dialog
    public void setContentView(int i2) {
        View inflate = this.d.getLayoutInflater().inflate(i2, (ViewGroup) null);
        this.f2683e = inflate;
        super.setContentView(inflate);
    }

    @Override // android.app.Dialog
    public void show() {
        super.show();
        ((ViewGroup) this.f2683e.getParent()).setBackgroundColor(0);
    }

    @Override // com.google.android.material.bottomsheet.BottomSheetDialog, androidx.appcompat.app.AppCompatDialog, android.app.Dialog
    public void setContentView(View view) {
        this.f2683e = view;
        super.setContentView(view);
    }
}
