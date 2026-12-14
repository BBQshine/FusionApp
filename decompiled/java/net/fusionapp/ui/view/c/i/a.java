package net.fusionapp.ui.view.c.i;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.DimenRes;
import net.fusionapp.R;

/* compiled from: AbsCustomSlider.java */
/* loaded from: classes2.dex */
public abstract class a extends View {
    protected Bitmap d;

    /* renamed from: e, reason: collision with root package name */
    protected Canvas f2759e;

    /* renamed from: f, reason: collision with root package name */
    protected Bitmap f2760f;

    /* renamed from: g, reason: collision with root package name */
    protected Canvas f2761g;

    /* renamed from: h, reason: collision with root package name */
    protected d f2762h;

    /* renamed from: i, reason: collision with root package name */
    protected int f2763i;

    /* renamed from: j, reason: collision with root package name */
    protected int f2764j;

    /* renamed from: k, reason: collision with root package name */
    protected int f2765k;
    protected float l;
    protected boolean m;
    private boolean n;

    public a(Context context) {
        super(context);
        this.f2764j = 20;
        this.f2765k = 5;
        this.l = 1.0f;
        this.m = false;
        this.n = false;
        e(context, null);
    }

    private void e(Context context, AttributeSet attributeSet) {
        TypedArray obtainStyledAttributes = context.getTheme().obtainStyledAttributes(attributeSet, R.styleable.AbsCustomSlider, 0, 0);
        try {
            this.n = obtainStyledAttributes.getBoolean(0, this.n);
        } finally {
            obtainStyledAttributes.recycle();
        }
    }

    protected void a() {
        int width;
        int height;
        if (this.n) {
            width = getHeight();
            height = getWidth();
        } else {
            width = getWidth();
            height = getHeight();
        }
        this.f2760f = Bitmap.createBitmap(Math.max(width - (this.f2763i * 2), 1), this.f2765k, Bitmap.Config.ARGB_8888);
        this.f2761g = new Canvas(this.f2760f);
        Bitmap bitmap = this.d;
        if (bitmap != null && bitmap.getWidth() == width && this.d.getHeight() == height) {
            return;
        }
        Bitmap bitmap2 = this.d;
        if (bitmap2 != null) {
            bitmap2.recycle();
        }
        this.d = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        this.f2759e = new Canvas(this.d);
    }

    protected abstract void b(Canvas canvas);

    protected abstract void c(Canvas canvas, float f2, float f3);

    protected int d(@DimenRes int i2) {
        return getResources().getDimensionPixelSize(i2);
    }

    protected abstract void f(float f2);

    protected void g() {
        this.f2764j = d(R.dimen.default_slider_handler_radius);
        this.f2765k = d(R.dimen.default_slider_bar_height);
        this.f2763i = this.f2764j;
        if (this.f2760f == null) {
            a();
        }
        b(this.f2761g);
        invalidate();
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
        int width;
        int height;
        Canvas canvas2;
        super.onDraw(canvas);
        if (this.n) {
            width = getHeight();
            height = getWidth();
            canvas.rotate(-90.0f);
            canvas.translate(-width, 0.0f);
        } else {
            width = getWidth();
            height = getHeight();
        }
        if (this.f2760f == null || (canvas2 = this.f2759e) == null) {
            return;
        }
        canvas2.drawColor(0, PorterDuff.Mode.CLEAR);
        this.f2759e.drawBitmap(this.f2760f, this.f2763i, (height - r4.getHeight()) / 2, (Paint) null);
        c(this.f2759e, this.f2764j + (this.l * (width - (r3 * 2))), height / 2.0f);
        canvas.drawBitmap(this.d, 0.0f, 0.0f, (Paint) null);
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
        setMeasuredDimension(i2, i3);
    }

    @Override // android.view.View
    protected void onSizeChanged(int i2, int i3, int i4, int i5) {
        super.onSizeChanged(i2, i3, i4, i5);
        g();
    }

    /* JADX WARN: Code restructure failed: missing block: B:5:0x000a, code lost:
    
        if (r0 != 2) goto L19;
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
            if (r0 == 0) goto L1f
            if (r0 == r1) goto Ld
            r2 = 2
            if (r0 == r2) goto L1f
            goto L63
        Ld:
            float r4 = r3.l
            r3.f(r4)
            net.fusionapp.ui.view.c.i.d r4 = r3.f2762h
            if (r4 == 0) goto L1b
            float r0 = r3.l
            r4.a(r0)
        L1b:
            r3.invalidate()
            goto L63
        L1f:
            android.graphics.Bitmap r0 = r3.f2760f
            if (r0 == 0) goto L63
            boolean r0 = r3.n
            r2 = 1065353216(0x3f800000, float:1.0)
            if (r0 == 0) goto L3e
            float r4 = r4.getY()
            int r0 = r3.f2763i
            float r0 = (float) r0
            float r4 = r4 - r0
            android.graphics.Bitmap r0 = r3.f2760f
            int r0 = r0.getWidth()
            float r0 = (float) r0
            float r4 = r4 / r0
            float r4 = r2 - r4
            r3.l = r4
            goto L50
        L3e:
            float r4 = r4.getX()
            int r0 = r3.f2763i
            float r0 = (float) r0
            float r4 = r4 - r0
            android.graphics.Bitmap r0 = r3.f2760f
            int r0 = r0.getWidth()
            float r0 = (float) r0
            float r4 = r4 / r0
            r3.l = r4
        L50:
            r4 = 0
            float r0 = r3.l
            float r0 = java.lang.Math.min(r0, r2)
            float r4 = java.lang.Math.max(r4, r0)
            r3.l = r4
            r3.f(r4)
            r3.invalidate()
        L63:
            return r1
        */
        throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.ui.view.c.i.a.onTouchEvent(android.view.MotionEvent):boolean");
    }

    public void setOnValueChangedListener(d dVar) {
        this.f2762h = dVar;
    }

    public void setShowBorder(boolean z) {
        this.m = z;
    }
}
