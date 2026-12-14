package com.androlua;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;

/* loaded from: classes.dex */
public class LoadingDrawable extends Drawable {
    static final int STATE_FAIL = -1;
    static final int STATE_LOADING = 0;
    static final int STATE_SUCCESS = 1;
    private final DisplayMetrics dm;
    private int mState;
    private Paint p;
    private int n = 0;
    private int m = 0;
    private int x = 0;
    private int y = 0;
    private int sn = 3;
    private int sm = 1;

    public LoadingDrawable(Context context) {
        this.dm = context.getResources().getDisplayMetrics();
        Paint paint = new Paint();
        this.p = paint;
        paint.setStyle(Paint.Style.STROKE);
        this.p.setAntiAlias(true);
        this.p.setStrokeWidth(dp(8.0f));
        this.p.setColor(-2004318072);
    }

    private int dp(float f2) {
        return (int) TypedValue.applyDimension(1, f2, this.dm);
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        Rect rect = new Rect(getBounds());
        int i2 = rect.right - r1;
        int i3 = rect.bottom - r1;
        rect.right = r1;
        rect.bottom = r1;
        canvas.save();
        canvas.translate(i2 / 2, i3 / 2);
        float f2 = r1;
        float f3 = 0.15f * f2;
        float f4 = f2 * 0.85f;
        RectF rectF = new RectF(f3, f3, f4, f4);
        int i4 = this.n;
        if (i4 >= 360 && this.mState == 0) {
            this.sm = 8;
            this.sn = -6;
        } else if (i4 <= 6) {
            this.sn = 6;
            this.sm = 2;
        }
        if (i4 < 360 || this.mState == 0) {
            if (this.mState == 0) {
                this.n = i4 + this.sn;
                int i5 = this.m + this.sm;
                this.m = i5;
                this.m = i5 % 360;
            } else {
                this.n = i4 + (this.sn * 2);
                int i6 = this.m + (this.sm * 2);
                this.m = i6;
                this.m = i6 % 360;
            }
        }
        canvas.drawArc(rectF, this.m, this.n, false, this.p);
        if (this.n >= 360) {
            this.sn = -6;
            this.sm = 8;
            int i7 = this.mState;
            if (i7 == 1) {
                Path path = new Path();
                path.moveTo(rect.right * 0.3f, rect.bottom * 0.5f);
                path.lineTo(rect.right * 0.45f, rect.bottom * 0.7f);
                path.lineTo(rect.right * 0.75f, rect.bottom * 0.4f);
                canvas.drawPath(path, this.p);
            } else if (i7 == -1) {
                int i8 = rect.right;
                int i9 = rect.bottom;
                canvas.drawLine(i8 / 2, 0.25f * i9, i8 / 2, i9 * 0.65f, this.p);
                int i10 = rect.right;
                int i11 = rect.bottom;
                canvas.drawLine(i10 / 2, i11 * 0.7f, i10 / 2, i11 * 0.75f, this.p);
            }
        }
        canvas.restore();
        invalidateSelf();
    }

    void fail() {
        this.mState = -1;
    }

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return 0;
    }

    void loading() {
        reset();
    }

    void reset() {
        this.mState = 0;
        this.sn = 3;
        this.sm = 1;
        this.n = 0;
        this.m = 0;
        this.x = 0;
        this.y = 0;
        invalidateSelf();
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int i2) {
        this.p.setAlpha(i2);
    }

    public void setColor(int i2) {
        this.p.setColor(i2);
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter colorFilter) {
        this.p.setColorFilter(colorFilter);
    }

    public void setState(int i2) {
        this.mState = i2;
    }

    public void setStrokeWidth(float f2) {
        this.p.setStrokeWidth(f2);
    }

    void succe() {
        this.mState = 1;
    }
}
