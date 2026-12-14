package com.androlua;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/* loaded from: classes.dex */
public class NineBitmapDrawable extends Drawable implements LuaGcable {
    private Bitmap mBitmap;
    private boolean mGc;
    private Paint mPaint;
    private Rect mRect1;
    private Rect mRect2;
    private Rect mRect3;
    private Rect mRect4;
    private Rect mRect5;
    private Rect mRect6;
    private Rect mRect7;
    private Rect mRect8;
    private Rect mRect9;
    private int mX1;
    private int mX2;
    private int mY1;
    private int mY2;

    public NineBitmapDrawable(String str) {
        this(LuaBitmap.getLocalBitmap(str));
    }

    private void init(Bitmap bitmap, int i2, int i3, int i4, int i5) {
        this.mBitmap = bitmap;
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        this.mX1 = i2;
        this.mY1 = i3;
        this.mX2 = i4;
        this.mY2 = i5;
        int i6 = width - i4;
        int i7 = height - i5;
        this.mRect1 = new Rect(1, 1, i2, i3);
        this.mRect2 = new Rect(i2, 1, i6, i3);
        int i8 = width - 1;
        this.mRect3 = new Rect(i6, 1, i8, i3);
        this.mRect4 = new Rect(1, i3, i2, i7);
        this.mRect5 = new Rect(i2, i3, i6, i7);
        this.mRect6 = new Rect(i6, i3, i8, i7);
        int i9 = height - 1;
        this.mRect7 = new Rect(1, i7, i2, i9);
        this.mRect8 = new Rect(i2, i7, i6, i9);
        this.mRect9 = new Rect(i6, i7, i8, i9);
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int i2 = bounds.right;
        int i3 = bounds.bottom;
        Rect rect = new Rect(0, 0, this.mX1, this.mY1);
        Rect rect2 = new Rect(this.mX1, 0, i2 - this.mX2, this.mY1);
        Rect rect3 = new Rect(i2 - this.mX2, 0, i2, this.mY1);
        Rect rect4 = new Rect(0, this.mY1, this.mX1, i3 - this.mY2);
        Rect rect5 = new Rect(this.mX1, this.mY1, i2 - this.mX2, i3 - this.mY2);
        Rect rect6 = new Rect(i2 - this.mX2, this.mY1, i2, i3 - this.mY2);
        Rect rect7 = new Rect(0, i3 - this.mY2, this.mX1, i3);
        Rect rect8 = new Rect(this.mX1, i3 - this.mY2, i2 - this.mX2, i3);
        Rect rect9 = new Rect(i2 - this.mX2, i3 - this.mY2, i2, i3);
        canvas.drawBitmap(this.mBitmap, this.mRect1, rect, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect2, rect2, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect3, rect3, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect4, rect4, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect5, rect5, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect6, rect6, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect7, rect7, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect8, rect8, this.mPaint);
        canvas.drawBitmap(this.mBitmap, this.mRect9, rect9, this.mPaint);
    }

    @Override // com.androlua.LuaGcable
    public void gc() {
        try {
            this.mBitmap.recycle();
            this.mGc = true;
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return 0;
    }

    @Override // com.androlua.LuaGcable
    public boolean isGc() {
        return this.mGc;
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int i2) {
        this.mPaint.setAlpha(i2);
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter colorFilter) {
        this.mPaint.setColorFilter(colorFilter);
    }

    public NineBitmapDrawable(Bitmap bitmap) {
        int i2;
        int i3;
        int i4;
        this.mPaint = new Paint();
        int width = bitmap.getWidth();
        int height = bitmap.getHeight();
        int i5 = 0;
        int i6 = 0;
        while (true) {
            if (i6 >= width) {
                i2 = 0;
                break;
            } else {
                if (bitmap.getPixel(i6, 0) == -16777216) {
                    i2 = i6;
                    break;
                }
                i6++;
            }
        }
        if (i2 == 0 || i2 == width - 1) {
            throw new IllegalArgumentException("not found x1");
        }
        int i7 = i2;
        while (true) {
            if (i7 >= width) {
                i3 = 0;
                break;
            } else {
                if (bitmap.getPixel(i7, 0) != -16777216) {
                    i3 = width - i7;
                    break;
                }
                i7++;
            }
        }
        if (i3 == 0 || i3 == 1) {
            throw new IllegalArgumentException("not found x2");
        }
        int i8 = 0;
        while (true) {
            if (i8 >= height) {
                i4 = 0;
                break;
            } else {
                if (bitmap.getPixel(0, i8) == -16777216) {
                    i4 = i8;
                    break;
                }
                i8++;
            }
        }
        if (i4 == 0 || i4 == height - 1) {
            throw new IllegalArgumentException("not found y1");
        }
        int i9 = i4;
        while (true) {
            if (i9 >= height) {
                break;
            }
            if (bitmap.getPixel(0, i9) != -16777216) {
                i5 = height - i9;
                break;
            }
            i9++;
        }
        int i10 = i5;
        if (i10 == 0 || i10 == 1) {
            throw new IllegalArgumentException("not found y2");
        }
        init(bitmap, i2, i4, i3, i10);
    }

    public NineBitmapDrawable(Bitmap bitmap, int i2, int i3, int i4, int i5) {
        this.mPaint = new Paint();
        init(bitmap, i2, i3, i4, i5);
    }
}
