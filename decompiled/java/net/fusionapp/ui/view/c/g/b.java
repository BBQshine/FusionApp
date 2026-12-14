package net.fusionapp.ui.view.c.g;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.ColorDrawable;
import android.text.InputFilter;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.appcompat.app.AlertDialog;
import net.fusionapp.R;
import net.fusionapp.ui.view.c.c;
import net.fusionapp.ui.view.c.f;

/* compiled from: ColorPickerDialogBuilder.java */
/* loaded from: classes2.dex */
public class b {
    private AlertDialog.Builder a;
    private LinearLayout b;
    private net.fusionapp.ui.view.c.c c;
    private net.fusionapp.ui.view.c.i.c d;

    /* renamed from: e, reason: collision with root package name */
    private net.fusionapp.ui.view.c.i.b f2747e;

    /* renamed from: f, reason: collision with root package name */
    private EditText f2748f;

    /* renamed from: g, reason: collision with root package name */
    private LinearLayout f2749g;

    /* renamed from: h, reason: collision with root package name */
    private boolean f2750h;

    /* renamed from: i, reason: collision with root package name */
    private boolean f2751i;

    /* renamed from: j, reason: collision with root package name */
    private boolean f2752j;

    /* renamed from: k, reason: collision with root package name */
    private boolean f2753k;
    private boolean l;
    private int m;
    private int n;
    private int o;
    private Integer[] p;

    /* compiled from: ColorPickerDialogBuilder.java */
    class a implements DialogInterface.OnClickListener {
        final /* synthetic */ net.fusionapp.ui.view.c.g.a d;

        a(net.fusionapp.ui.view.c.g.a aVar) {
            this.d = aVar;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public void onClick(DialogInterface dialogInterface, int i2) {
            b.this.h(dialogInterface, this.d);
        }
    }

    private b(Context context) {
        this(context, 0);
    }

    private static int d(Context context, int i2) {
        return (int) (context.getResources().getDimension(i2) + 0.5f);
    }

    private int e(Integer[] numArr) {
        Integer f2 = f(numArr);
        if (f2 == null) {
            return -1;
        }
        return numArr[f2.intValue()].intValue();
    }

    private Integer f(Integer[] numArr) {
        int i2 = 0;
        int i3 = 0;
        while (i2 < numArr.length && numArr[i2] != null) {
            i2++;
            i3 = Integer.valueOf(i2 / 2);
        }
        return i3;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void h(DialogInterface dialogInterface, net.fusionapp.ui.view.c.g.a aVar) {
        aVar.a(this, this.c.getSelectedColor(), this.c.getAllColors());
    }

    public static b p(Context context) {
        return new b(context);
    }

    public AlertDialog b() {
        Context context = this.a.getContext();
        net.fusionapp.ui.view.c.c cVar = this.c;
        Integer[] numArr = this.p;
        cVar.i(numArr, f(numArr).intValue());
        this.c.setShowBorder(this.f2752j);
        if (this.f2750h) {
            LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, d(context, R.dimen.default_slider_height));
            net.fusionapp.ui.view.c.i.c cVar2 = new net.fusionapp.ui.view.c.i.c(context);
            this.d = cVar2;
            cVar2.setLayoutParams(layoutParams);
            this.b.addView(this.d);
            this.c.setLightnessSlider(this.d);
            this.d.setColor(e(this.p));
            this.d.setShowBorder(this.f2752j);
        }
        if (this.f2751i) {
            LinearLayout.LayoutParams layoutParams2 = new LinearLayout.LayoutParams(-1, d(context, R.dimen.default_slider_height));
            net.fusionapp.ui.view.c.i.b bVar = new net.fusionapp.ui.view.c.i.b(context);
            this.f2747e = bVar;
            bVar.setLayoutParams(layoutParams2);
            this.b.addView(this.f2747e);
            this.c.setAlphaSlider(this.f2747e);
            this.f2747e.setColor(e(this.p));
            this.f2747e.setShowBorder(this.f2752j);
        }
        if (this.f2753k) {
            LinearLayout.LayoutParams layoutParams3 = new LinearLayout.LayoutParams(-1, -2);
            EditText editText = (EditText) View.inflate(context, R.layout.flask_color_picker_edit, null);
            this.f2748f = editText;
            editText.setFilters(new InputFilter[]{new InputFilter.AllCaps()});
            this.f2748f.setSingleLine();
            this.f2748f.setVisibility(8);
            this.f2748f.setFilters(new InputFilter[]{new InputFilter.LengthFilter(this.f2751i ? 9 : 7)});
            this.b.addView(this.f2748f, layoutParams3);
            this.f2748f.setText(f.e(e(this.p), this.f2751i));
            this.c.setColorEdit(this.f2748f);
        }
        if (this.l) {
            LinearLayout linearLayout = (LinearLayout) View.inflate(context, R.layout.flask_color_preview, null);
            this.f2749g = linearLayout;
            linearLayout.setVisibility(8);
            this.b.addView(this.f2749g);
            if (this.p.length != 0) {
                int i2 = 0;
                while (true) {
                    Integer[] numArr2 = this.p;
                    if (i2 >= numArr2.length || i2 >= this.m || numArr2[i2] == null) {
                        break;
                    }
                    LinearLayout linearLayout2 = (LinearLayout) View.inflate(context, R.layout.flask_color_selector, null);
                    ((ImageView) linearLayout2.findViewById(R.id.image_preview)).setImageDrawable(new ColorDrawable(this.p[i2].intValue()));
                    this.f2749g.addView(linearLayout2);
                    i2++;
                }
            } else {
                ((ImageView) View.inflate(context, R.layout.flask_color_selector, null)).setImageDrawable(new ColorDrawable(-1));
            }
            this.f2749g.setVisibility(0);
            this.c.g(this.f2749g, f(this.p));
        }
        return this.a.create();
    }

    public EditText c() {
        return this.f2748f;
    }

    public b g(int i2) {
        this.p[0] = Integer.valueOf(i2);
        return this;
    }

    public b i(int i2) {
        this.c.setColorEditTextColor(i2);
        return this;
    }

    public b j(int i2, DialogInterface.OnClickListener onClickListener) {
        this.a.setNegativeButton(i2, onClickListener);
        return this;
    }

    public b k(int i2, DialogInterface.OnClickListener onClickListener) {
        this.a.setNeutralButton(i2, onClickListener);
        return this;
    }

    public b l(int i2, net.fusionapp.ui.view.c.g.a aVar) {
        this.a.setPositiveButton(i2, new a(aVar));
        return this;
    }

    public b m(int i2) {
        this.a.setTitle(i2);
        return this;
    }

    public b n(boolean z) {
        this.f2753k = z;
        return this;
    }

    public b o(c.EnumC0161c enumC0161c) {
        this.c.setRenderer(c.a(enumC0161c));
        return this;
    }

    private b(Context context, int i2) {
        this.f2750h = true;
        this.f2751i = true;
        this.f2752j = true;
        this.f2753k = false;
        this.l = false;
        this.m = 1;
        this.n = 0;
        this.o = 0;
        this.p = new Integer[]{null, null, null, null, null};
        this.n = d(context, R.dimen.default_slider_margin);
        this.o = d(context, R.dimen.default_margin_top);
        this.a = new AlertDialog.Builder(context, i2);
        LinearLayout linearLayout = new LinearLayout(context);
        this.b = linearLayout;
        linearLayout.setOrientation(1);
        this.b.setGravity(1);
        LinearLayout linearLayout2 = this.b;
        int i3 = this.n;
        linearLayout2.setPadding(i3, this.o, i3, 0);
        LinearLayout.LayoutParams layoutParams = new LinearLayout.LayoutParams(-1, 0);
        layoutParams.weight = 1.0f;
        net.fusionapp.ui.view.c.c cVar = new net.fusionapp.ui.view.c.c(context);
        this.c = cVar;
        this.b.addView(cVar, layoutParams);
        this.a.setView(this.b);
    }
}
