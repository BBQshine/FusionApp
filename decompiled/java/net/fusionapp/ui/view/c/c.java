package net.fusionapp.ui.view.c;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import java.util.ArrayList;
import java.util.Iterator;
import net.fusionapp.R;
import net.fusionapp.ui.view.c.g.d;

/* compiled from: ColorPickerView.java */
/* loaded from: classes2.dex */
public class c extends View {
    private LinearLayout A;
    private net.fusionapp.ui.view.c.h.c B;
    private int C;
    private int D;
    private Bitmap d;

    /* renamed from: e, reason: collision with root package name */
    private Canvas f2738e;

    /* renamed from: f, reason: collision with root package name */
    private Bitmap f2739f;

    /* renamed from: g, reason: collision with root package name */
    private Canvas f2740g;

    /* renamed from: h, reason: collision with root package name */
    private boolean f2741h;

    /* renamed from: i, reason: collision with root package name */
    private int f2742i;

    /* renamed from: j, reason: collision with root package name */
    private float f2743j;

    /* renamed from: k, reason: collision with root package name */
    private float f2744k;
    private int l;
    private Integer[] m;
    private int n;
    private Integer o;
    private Integer p;
    private Paint q;
    private Paint r;
    private Paint s;
    private net.fusionapp.ui.view.c.a t;
    private ArrayList<d> u;
    private ArrayList<e> v;
    private net.fusionapp.ui.view.c.i.c w;
    private net.fusionapp.ui.view.c.i.b x;
    private EditText y;
    private TextWatcher z;

    /* compiled from: ColorPickerView.java */
    class a implements TextWatcher {
        a() {
        }

        @Override // android.text.TextWatcher
        public void afterTextChanged(Editable editable) {
        }

        @Override // android.text.TextWatcher
        public void beforeTextChanged(CharSequence charSequence, int i2, int i3, int i4) {
        }

        @Override // android.text.TextWatcher
        public void onTextChanged(CharSequence charSequence, int i2, int i3, int i4) {
            try {
                c.this.f(Color.parseColor(charSequence.toString()), false);
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        }
    }

    /* compiled from: ColorPickerView.java */
    class b implements View.OnClickListener {
        b() {
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            Object tag;
            if (view == null || (tag = view.getTag()) == null || !(tag instanceof Integer)) {
                return;
            }
            c.this.setSelectedColor(((Integer) tag).intValue());
        }
    }

    /* compiled from: ColorPickerView.java */
    /* renamed from: net.fusionapp.ui.view.c.c$c, reason: collision with other inner class name */
    public enum EnumC0161c {
        FLOWER,
        CIRCLE;

        public static EnumC0161c d(int i2) {
            return i2 != 0 ? i2 != 1 ? FLOWER : CIRCLE : FLOWER;
        }
    }

    public c(Context context) {
        super(context);
        this.f2742i = 8;
        this.f2743j = 1.0f;
        this.f2744k = 1.0f;
        this.l = 0;
        this.m = new Integer[]{null, null, null, null, null};
        this.n = 0;
        d.b c = net.fusionapp.ui.view.c.g.d.c();
        c.b(0);
        this.q = c.a();
        d.b c2 = net.fusionapp.ui.view.c.g.d.c();
        c2.b(0);
        this.r = c2.a();
        this.s = net.fusionapp.ui.view.c.g.d.c().a();
        this.u = new ArrayList<>();
        this.v = new ArrayList<>();
        this.z = new a();
        e(context, null);
    }

    private void b() {
        this.f2738e.drawColor(0, PorterDuff.Mode.CLEAR);
        this.f2740g.drawColor(0, PorterDuff.Mode.CLEAR);
        if (this.B == null) {
            return;
        }
        float width = this.f2738e.getWidth() / 2.0f;
        float f2 = (width - 1.5374999f) - (width / this.f2742i);
        net.fusionapp.ui.view.c.h.b a2 = this.B.a();
        a2.a = this.f2742i;
        a2.b = f2;
        a2.c = (f2 / (r4 - 1)) / 2.0f;
        a2.d = 1.5374999f;
        a2.f2755e = this.f2744k;
        a2.f2756f = this.f2743j;
        a2.f2757g = this.f2738e;
        this.B.c(a2);
        this.B.d();
    }

    private net.fusionapp.ui.view.c.a c(int i2) {
        Color.colorToHSV(i2, new float[3]);
        char c = 1;
        char c2 = 0;
        double cos = r0[1] * Math.cos((r0[0] * 3.141592653589793d) / 180.0d);
        double sin = r0[1] * Math.sin((r0[0] * 3.141592653589793d) / 180.0d);
        net.fusionapp.ui.view.c.a aVar = null;
        double d = Double.MAX_VALUE;
        for (net.fusionapp.ui.view.c.a aVar2 : this.B.b()) {
            float[] b2 = aVar2.b();
            double d2 = sin;
            double cos2 = cos - (b2[c] * Math.cos((b2[c2] * 3.141592653589793d) / 180.0d));
            double sin2 = d2 - (b2[1] * Math.sin((b2[0] * 3.141592653589793d) / 180.0d));
            double d3 = (cos2 * cos2) + (sin2 * sin2);
            if (d3 < d) {
                d = d3;
                aVar = aVar2;
            }
            c2 = 0;
            sin = d2;
            c = 1;
        }
        return aVar;
    }

    private net.fusionapp.ui.view.c.a d(float f2, float f3) {
        net.fusionapp.ui.view.c.a aVar = null;
        double d = Double.MAX_VALUE;
        for (net.fusionapp.ui.view.c.a aVar2 : this.B.b()) {
            double g2 = aVar2.g(f2, f3);
            if (d > g2) {
                aVar = aVar2;
                d = g2;
            }
        }
        return aVar;
    }

    private void e(Context context, AttributeSet attributeSet) {
        TypedArray obtainStyledAttributes = context.obtainStyledAttributes(attributeSet, R.styleable.ColorPickerPreference);
        this.f2742i = obtainStyledAttributes.getInt(3, 10);
        this.o = Integer.valueOf(obtainStyledAttributes.getInt(4, -1));
        this.p = Integer.valueOf(obtainStyledAttributes.getInt(10, -1));
        net.fusionapp.ui.view.c.h.c a2 = net.fusionapp.ui.view.c.g.c.a(EnumC0161c.d(obtainStyledAttributes.getInt(12, 0)));
        this.C = obtainStyledAttributes.getResourceId(1, 0);
        this.D = obtainStyledAttributes.getResourceId(6, 0);
        setRenderer(a2);
        setDensity(this.f2742i);
        h(this.o.intValue(), true);
        obtainStyledAttributes.recycle();
    }

    private void j() {
        int measuredWidth = getMeasuredWidth();
        int measuredHeight = getMeasuredHeight();
        if (measuredHeight < measuredWidth) {
            measuredWidth = measuredHeight;
        }
        if (measuredWidth <= 0) {
            return;
        }
        Bitmap bitmap = this.d;
        if (bitmap == null || bitmap.getWidth() != measuredWidth) {
            this.d = Bitmap.createBitmap(measuredWidth, measuredWidth, Bitmap.Config.ARGB_8888);
            this.f2738e = new Canvas(this.d);
            this.s.setShader(net.fusionapp.ui.view.c.g.d.b(26));
        }
        Bitmap bitmap2 = this.f2739f;
        if (bitmap2 == null || bitmap2.getWidth() != measuredWidth) {
            this.f2739f = Bitmap.createBitmap(measuredWidth, measuredWidth, Bitmap.Config.ARGB_8888);
            this.f2740g = new Canvas(this.f2739f);
        }
        b();
        invalidate();
    }

    private void setColorPreviewColor(int i2) {
        Integer[] numArr;
        int i3;
        LinearLayout linearLayout = this.A;
        if (linearLayout == null || (numArr = this.m) == null || (i3 = this.n) > numArr.length || numArr[i3] == null || linearLayout.getChildCount() == 0 || this.A.getVisibility() != 0) {
            return;
        }
        View childAt = this.A.getChildAt(this.n);
        if (childAt instanceof LinearLayout) {
            ((ImageView) ((LinearLayout) childAt).findViewById(R.id.image_preview)).setImageDrawable(new net.fusionapp.ui.view.c.b(i2));
        }
    }

    private void setColorText(int i2) {
        EditText editText = this.y;
        if (editText == null) {
            return;
        }
        editText.setText(f.e(i2, this.x != null));
    }

    private void setColorToSliders(int i2) {
        net.fusionapp.ui.view.c.i.c cVar = this.w;
        if (cVar != null) {
            cVar.setColor(i2);
        }
        net.fusionapp.ui.view.c.i.b bVar = this.x;
        if (bVar != null) {
            bVar.setColor(i2);
        }
    }

    private void setHighlightedColor(int i2) {
        int childCount = this.A.getChildCount();
        if (childCount == 0 || this.A.getVisibility() != 0) {
            return;
        }
        for (int i3 = 0; i3 < childCount; i3++) {
            View childAt = this.A.getChildAt(i3);
            if (childAt instanceof LinearLayout) {
                LinearLayout linearLayout = (LinearLayout) childAt;
                if (i3 == i2) {
                    linearLayout.setBackgroundColor(-1);
                } else {
                    linearLayout.setBackgroundColor(0);
                }
            }
        }
    }

    protected void a(int i2, int i3) {
        ArrayList<d> arrayList = this.u;
        if (arrayList == null || i2 == i3) {
            return;
        }
        Iterator<d> it2 = arrayList.iterator();
        while (it2.hasNext()) {
            try {
                it2.next().a(i3);
            } catch (Exception e2) {
                e2.printStackTrace();
            }
        }
    }

    public void f(int i2, boolean z) {
        h(i2, z);
        j();
        invalidate();
    }

    public void g(LinearLayout linearLayout, Integer num) {
        if (linearLayout == null) {
            return;
        }
        this.A = linearLayout;
        if (num == null) {
            num = 0;
        }
        int childCount = linearLayout.getChildCount();
        if (childCount == 0 || linearLayout.getVisibility() != 0) {
            return;
        }
        for (int i2 = 0; i2 < childCount; i2++) {
            View childAt = linearLayout.getChildAt(i2);
            if (childAt instanceof LinearLayout) {
                LinearLayout linearLayout2 = (LinearLayout) childAt;
                if (i2 == num.intValue()) {
                    linearLayout2.setBackgroundColor(-1);
                }
                ImageView imageView = (ImageView) linearLayout2.findViewById(R.id.image_preview);
                imageView.setClickable(true);
                imageView.setTag(Integer.valueOf(i2));
                imageView.setOnClickListener(new b());
            }
        }
    }

    public Integer[] getAllColors() {
        return this.m;
    }

    public int getSelectedColor() {
        net.fusionapp.ui.view.c.a aVar = this.t;
        return f.a(this.f2744k, aVar != null ? f.c(aVar.a(), this.f2743j) : 0);
    }

    public void h(int i2, boolean z) {
        float[] fArr = new float[3];
        Color.colorToHSV(i2, fArr);
        this.f2744k = f.d(i2);
        this.f2743j = fArr[2];
        this.m[this.n] = Integer.valueOf(i2);
        this.o = Integer.valueOf(i2);
        setColorPreviewColor(i2);
        setColorToSliders(i2);
        if (this.y != null && z) {
            setColorText(i2);
        }
        this.t = c(i2);
    }

    public void i(Integer[] numArr, int i2) {
        this.m = numArr;
        this.n = i2;
        Integer num = numArr[i2];
        if (num == null) {
            num = -1;
        }
        h(num.intValue(), true);
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        net.fusionapp.ui.view.c.a aVar;
        super.onDraw(canvas);
        canvas.drawColor(this.l);
        float width = ((canvas.getWidth() / 1.025f) / this.f2742i) / 2.0f;
        if (this.d == null || (aVar = this.t) == null) {
            return;
        }
        this.q.setColor(Color.HSVToColor(aVar.c(this.f2743j)));
        this.q.setAlpha((int) (this.f2744k * 255.0f));
        float f2 = 4.0f + width;
        this.f2740g.drawCircle(this.t.d(), this.t.e(), f2, this.s);
        this.f2740g.drawCircle(this.t.d(), this.t.e(), f2, this.q);
        d.b c = net.fusionapp.ui.view.c.g.d.c();
        c.b(-1);
        c.e(Paint.Style.STROKE);
        c.d(0.5f * width);
        c.f(PorterDuff.Mode.CLEAR);
        this.r = c.a();
        if (this.f2741h) {
            this.f2738e.drawCircle(this.t.d(), this.t.e(), (this.r.getStrokeWidth() / 2.0f) + width, this.r);
        }
        canvas.drawBitmap(this.d, 0.0f, 0.0f, (Paint) null);
        this.f2740g.drawCircle(this.t.d(), this.t.e(), width + (this.r.getStrokeWidth() / 2.0f), this.r);
        canvas.drawBitmap(this.f2739f, 0.0f, 0.0f, (Paint) null);
    }

    @Override // android.view.View
    protected void onLayout(boolean z, int i2, int i3, int i4, int i5) {
        super.onLayout(z, i2, i3, i4, i5);
        if (this.C != 0) {
            setAlphaSlider((net.fusionapp.ui.view.c.i.b) getRootView().findViewById(this.C));
        }
        if (this.D != 0) {
            setLightnessSlider((net.fusionapp.ui.view.c.i.c) getRootView().findViewById(this.D));
        }
        j();
        this.t = c(this.o.intValue());
    }

    @Override // android.view.View
    protected void onMeasure(int i2, int i3) {
        super.onMeasure(i2, i3);
        int mode = View.MeasureSpec.getMode(i2);
        if (mode != 0) {
            i2 = mode == Integer.MIN_VALUE ? View.MeasureSpec.getSize(i2) : mode == 1073741824 ? View.MeasureSpec.getSize(i2) : 0;
        }
        int mode2 = View.MeasureSpec.getMode(i3);
        if (mode2 != 0) {
            i3 = mode2 == Integer.MIN_VALUE ? View.MeasureSpec.getSize(i3) : mode2 == 1073741824 ? View.MeasureSpec.getSize(i3) : 0;
        }
        if (i3 < i2) {
            i2 = i3;
        }
        setMeasuredDimension(i2, i2);
    }

    @Override // android.view.View
    protected void onSizeChanged(int i2, int i3, int i4, int i5) {
        super.onSizeChanged(i2, i3, i4, i5);
        j();
    }

    /* JADX WARN: Code restructure failed: missing block: B:5:0x000a, code lost:
    
        if (r0 != 2) goto L20;
     */
    @Override // android.view.View
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public boolean onTouchEvent(android.view.MotionEvent r4) {
        /*
            r3 = this;
            int r0 = r4.getAction()
            r1 = 1
            if (r0 == 0) goto L3b
            if (r0 == r1) goto Ld
            r2 = 2
            if (r0 == r2) goto L3b
            goto L63
        Ld:
            int r4 = r3.getSelectedColor()
            java.util.ArrayList<net.fusionapp.ui.view.c.e> r0 = r3.v
            if (r0 == 0) goto L2e
            java.util.Iterator r0 = r0.iterator()
        L19:
            boolean r2 = r0.hasNext()
            if (r2 == 0) goto L2e
            java.lang.Object r2 = r0.next()
            net.fusionapp.ui.view.c.e r2 = (net.fusionapp.ui.view.c.e) r2
            r2.a(r4)     // Catch: java.lang.Exception -> L29
            goto L19
        L29:
            r2 = move-exception
            r2.printStackTrace()
            goto L19
        L2e:
            r3.setColorToSliders(r4)
            r3.setColorText(r4)
            r3.setColorPreviewColor(r4)
            r3.invalidate()
            goto L63
        L3b:
            int r0 = r3.getSelectedColor()
            float r2 = r4.getX()
            float r4 = r4.getY()
            net.fusionapp.ui.view.c.a r4 = r3.d(r2, r4)
            r3.t = r4
            int r4 = r3.getSelectedColor()
            r3.a(r0, r4)
            java.lang.Integer r0 = java.lang.Integer.valueOf(r4)
            r3.o = r0
            r3.setColorToSliders(r4)
            r3.j()
            r3.invalidate()
        L63:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.ui.view.c.c.onTouchEvent(android.view.MotionEvent):boolean");
    }

    @Override // android.view.View
    public void onWindowFocusChanged(boolean z) {
        super.onWindowFocusChanged(z);
        j();
        this.t = c(this.o.intValue());
    }

    public void setAlphaSlider(net.fusionapp.ui.view.c.i.b bVar) {
        this.x = bVar;
        if (bVar != null) {
            bVar.setColorPicker(this);
            this.x.setColor(getSelectedColor());
        }
    }

    public void setAlphaValue(float f2) {
        Integer num;
        int selectedColor = getSelectedColor();
        this.f2744k = f2;
        Integer valueOf = Integer.valueOf(Color.HSVToColor(f.b(f2), this.t.c(this.f2743j)));
        this.o = valueOf;
        EditText editText = this.y;
        if (editText != null) {
            editText.setText(f.e(valueOf.intValue(), this.x != null));
        }
        net.fusionapp.ui.view.c.i.c cVar = this.w;
        if (cVar != null && (num = this.o) != null) {
            cVar.setColor(num.intValue());
        }
        a(selectedColor, this.o.intValue());
        j();
        invalidate();
    }

    public void setColorEdit(EditText editText) {
        this.y = editText;
        if (editText != null) {
            editText.setVisibility(0);
            this.y.addTextChangedListener(this.z);
            setColorEditTextColor(this.p.intValue());
        }
    }

    public void setColorEditTextColor(int i2) {
        this.p = Integer.valueOf(i2);
        EditText editText = this.y;
        if (editText != null) {
            editText.setTextColor(i2);
        }
    }

    public void setDensity(int i2) {
        this.f2742i = Math.max(2, i2);
        invalidate();
    }

    public void setLightness(float f2) {
        Integer num;
        int selectedColor = getSelectedColor();
        this.f2743j = f2;
        if (this.t != null) {
            Integer valueOf = Integer.valueOf(Color.HSVToColor(f.b(this.f2744k), this.t.c(f2)));
            this.o = valueOf;
            EditText editText = this.y;
            if (editText != null) {
                editText.setText(f.e(valueOf.intValue(), this.x != null));
            }
            net.fusionapp.ui.view.c.i.b bVar = this.x;
            if (bVar != null && (num = this.o) != null) {
                bVar.setColor(num.intValue());
            }
            a(selectedColor, this.o.intValue());
            j();
            invalidate();
        }
    }

    public void setLightnessSlider(net.fusionapp.ui.view.c.i.c cVar) {
        this.w = cVar;
        if (cVar != null) {
            cVar.setColorPicker(this);
            this.w.setColor(getSelectedColor());
        }
    }

    public void setRenderer(net.fusionapp.ui.view.c.h.c cVar) {
        this.B = cVar;
        invalidate();
    }

    public void setSelectedColor(int i2) {
        Integer[] numArr = this.m;
        if (numArr == null || numArr.length < i2) {
            return;
        }
        this.n = i2;
        setHighlightedColor(i2);
        Integer num = this.m[i2];
        if (num == null) {
            return;
        }
        f(num.intValue(), true);
    }

    public void setShowBorder(boolean z) {
        this.f2741h = z;
    }
}
