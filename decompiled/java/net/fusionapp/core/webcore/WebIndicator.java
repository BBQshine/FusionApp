package net.fusionapp.core.webcore;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import androidx.annotation.Keep;
import androidx.annotation.Nullable;

/* loaded from: classes2.dex */
public class WebIndicator extends l implements BaseIndicatorSpec {
    private int d;

    /* renamed from: e, reason: collision with root package name */
    private Paint f2236e;

    /* renamed from: f, reason: collision with root package name */
    private Animator f2237f;

    /* renamed from: g, reason: collision with root package name */
    private int f2238g;

    /* renamed from: h, reason: collision with root package name */
    private int f2239h;

    /* renamed from: i, reason: collision with root package name */
    private int f2240i;

    /* renamed from: j, reason: collision with root package name */
    private int f2241j;

    /* renamed from: k, reason: collision with root package name */
    private int f2242k;
    private float l;
    public int m;
    private ValueAnimator.AnimatorUpdateListener n;
    private AnimatorListenerAdapter o;

    class a implements ValueAnimator.AnimatorUpdateListener {
        a() {
        }

        @Override // android.animation.ValueAnimator.AnimatorUpdateListener
        public void onAnimationUpdate(ValueAnimator valueAnimator) {
            WebIndicator.this.l = ((Float) valueAnimator.getAnimatedValue()).floatValue();
            WebIndicator.this.invalidate();
        }
    }

    class b extends AnimatorListenerAdapter {
        b() {
        }

        @Override // android.animation.AnimatorListenerAdapter, android.animation.Animator.AnimatorListener
        public void onAnimationEnd(Animator animator) {
            WebIndicator.this.d();
        }
    }

    public WebIndicator(Context context) {
        this(context, null);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void d() {
        if (this.f2242k == 2 && this.l == 100.0f) {
            setVisibility(8);
            this.l = 0.0f;
            setAlpha(1.0f);
        }
        this.f2242k = 0;
    }

    private void e(Context context, AttributeSet attributeSet, int i2) {
        this.f2236e = new Paint();
        this.d = Color.parseColor("#1aad19");
        this.f2236e.setAntiAlias(true);
        this.f2236e.setColor(this.d);
        this.f2236e.setDither(true);
        this.f2236e.setStrokeCap(Paint.Cap.SQUARE);
        this.f2238g = context.getResources().getDisplayMetrics().widthPixels;
        this.m = n.k(context, 3.0f);
    }

    private void f(boolean z) {
        float f2 = z ? 100.0f : 95.0f;
        Animator animator = this.f2237f;
        if (animator != null && animator.isStarted()) {
            this.f2237f.cancel();
        }
        float f3 = this.l;
        if (f3 == 0.0f) {
            f3 = 1.0E-8f;
        }
        this.l = f3;
        if (z) {
            ValueAnimator valueAnimator = null;
            if (f3 < 95.0f) {
                valueAnimator = ValueAnimator.ofFloat(f3, 95.0f);
                valueAnimator.setDuration((long) (((1.0f - (this.l / 100.0f)) - 0.05f) * this.f2240i));
                valueAnimator.setInterpolator(new DecelerateInterpolator());
                valueAnimator.addUpdateListener(this.n);
            }
            ObjectAnimator ofFloat = ObjectAnimator.ofFloat(this, "alpha", 1.0f, 0.0f);
            ofFloat.setDuration(this.f2241j);
            ValueAnimator ofFloat2 = ValueAnimator.ofFloat(95.0f, 100.0f);
            ofFloat2.setDuration(this.f2241j);
            ofFloat2.addUpdateListener(this.n);
            AnimatorSet animatorSet = new AnimatorSet();
            animatorSet.playTogether(ofFloat, ofFloat2);
            if (valueAnimator != null) {
                AnimatorSet animatorSet2 = new AnimatorSet();
                animatorSet2.play(animatorSet).after(valueAnimator);
                animatorSet = animatorSet2;
            }
            animatorSet.addListener(this.o);
            animatorSet.start();
            this.f2237f = animatorSet;
        } else {
            AnimatorSet animatorSet3 = new AnimatorSet();
            float f4 = f2 * 0.6f;
            ValueAnimator ofFloat3 = ValueAnimator.ofFloat(this.l, f4);
            ValueAnimator ofFloat4 = ValueAnimator.ofFloat(f4, f2);
            float f5 = (long) (((1.0f - (this.l / 100.0f)) - 0.05f) * this.f2239h);
            ofFloat3.setInterpolator(new AccelerateDecelerateInterpolator());
            ofFloat3.setDuration((long) (f5 * 0.4f));
            ofFloat3.addUpdateListener(this.n);
            ofFloat4.setInterpolator(new AccelerateDecelerateInterpolator());
            ofFloat4.setDuration((long) (0.6f * f5));
            ofFloat4.addUpdateListener(this.n);
            animatorSet3.play(ofFloat4).after(ofFloat3);
            animatorSet3.start();
            this.f2237f = animatorSet3;
        }
        this.f2242k = 1;
    }

    @Override // net.fusionapp.core.webcore.m0
    public FrameLayout.LayoutParams a() {
        return new FrameLayout.LayoutParams(-1, this.m);
    }

    @Override // android.view.ViewGroup, android.view.View
    protected void dispatchDraw(Canvas canvas) {
        canvas.drawRect(0.0f, 0.0f, (this.l / 100.0f) * Float.valueOf(getWidth()).floatValue(), getHeight(), this.f2236e);
    }

    @Override // net.fusionapp.core.webcore.l, net.fusionapp.core.webcore.BaseIndicatorSpec
    public void hide() {
        this.f2242k = 2;
    }

    @Override // android.view.ViewGroup, android.view.View
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        Animator animator = this.f2237f;
        if (animator == null || !animator.isStarted()) {
            return;
        }
        this.f2237f.cancel();
        this.f2237f = null;
    }

    @Override // android.view.View
    protected void onDraw(Canvas canvas) {
    }

    @Override // android.widget.FrameLayout, android.view.View
    protected void onMeasure(int i2, int i3) {
        int mode = View.MeasureSpec.getMode(i2);
        int size = View.MeasureSpec.getSize(i2);
        int mode2 = View.MeasureSpec.getMode(i3);
        int size2 = View.MeasureSpec.getSize(i3);
        if (mode == Integer.MIN_VALUE && size > getContext().getResources().getDisplayMetrics().widthPixels) {
            size = getContext().getResources().getDisplayMetrics().widthPixels;
        }
        if (mode2 == Integer.MIN_VALUE) {
            size2 = this.m;
        }
        setMeasuredDimension(size, size2);
    }

    @Override // android.view.View
    protected void onSizeChanged(int i2, int i3, int i4, int i5) {
        super.onSizeChanged(i2, i3, i4, i5);
        this.f2238g = getMeasuredWidth();
        int i6 = getContext().getResources().getDisplayMetrics().widthPixels;
        int i7 = this.f2238g;
        if (i7 >= i6) {
            this.f2240i = 200;
            this.f2239h = 2000;
            this.f2241j = 200;
        } else {
            float floatValue = i7 / Float.valueOf(i6).floatValue();
            this.f2239h = (int) (2000.0f * floatValue);
            this.f2240i = (int) (200.0f * floatValue);
            this.f2241j = (int) (floatValue * 300.0f);
        }
        n0.c("WebProgress", "CURRENT_MAX_UNIFORM_SPEED_DURATION" + this.f2239h);
    }

    @Override // net.fusionapp.core.webcore.l, net.fusionapp.core.webcore.BaseIndicatorSpec
    public void reset() {
        this.l = 0.0f;
        Animator animator = this.f2237f;
        if (animator == null || !animator.isStarted()) {
            return;
        }
        this.f2237f.cancel();
    }

    @Keep
    public void setColor(int i2) {
        this.d = i2;
        this.f2236e.setColor(i2);
    }

    public void setProgress(float f2) {
        if (getVisibility() == 8) {
            setVisibility(0);
        }
        if (f2 >= 95.0f && this.f2242k != 2) {
            f(true);
        }
    }

    @Override // net.fusionapp.core.webcore.l, net.fusionapp.core.webcore.BaseIndicatorSpec
    public void show() {
        if (getVisibility() == 8) {
            setVisibility(0);
            this.l = 0.0f;
            f(false);
        }
    }

    public WebIndicator(Context context, @Nullable AttributeSet attributeSet) {
        this(context, attributeSet, 0);
    }

    public WebIndicator(Context context, @Nullable AttributeSet attributeSet, int i2) {
        super(context, attributeSet, i2);
        this.f2238g = 0;
        this.f2239h = 2000;
        this.f2240i = 200;
        this.f2241j = 300;
        this.f2242k = 0;
        this.l = 0.0f;
        this.m = 3;
        this.n = new a();
        this.o = new b();
        e(context, attributeSet, i2);
    }

    public void setColor(String str) {
        setColor(Color.parseColor(str));
    }

    @Override // net.fusionapp.core.webcore.l, net.fusionapp.core.webcore.BaseIndicatorSpec
    public void setProgress(int i2) {
        setProgress(Float.valueOf(i2).floatValue());
    }
}
