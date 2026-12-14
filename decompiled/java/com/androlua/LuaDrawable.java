package com.androlua;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaObject;

/* loaded from: classes.dex */
public class LuaDrawable extends Drawable {
    private final LuaContext mContext;
    private LuaObject mDraw;
    private LuaFunction mOnDraw;
    private Paint mPaint = new Paint();

    public LuaDrawable(LuaFunction luaFunction) {
        this.mDraw = luaFunction;
        this.mContext = this.mDraw.getLuaState().getContext();
    }

    @Override // android.graphics.drawable.Drawable
    public void draw(Canvas canvas) {
        Object call;
        try {
            if (this.mOnDraw == null && (call = this.mDraw.call(canvas, this.mPaint, this)) != null && (call instanceof LuaFunction)) {
                this.mOnDraw = (LuaFunction) call;
            }
            LuaFunction luaFunction = this.mOnDraw;
            if (luaFunction != null) {
                luaFunction.call(canvas);
            }
        } catch (LuaException e2) {
            this.mContext.sendError("onDraw", e2);
        }
    }

    @Override // android.graphics.drawable.Drawable
    public int getOpacity() {
        return 0;
    }

    public Paint getPaint() {
        return this.mPaint;
    }

    @Override // android.graphics.drawable.Drawable
    public void setAlpha(int i2) {
        this.mPaint.setAlpha(i2);
    }

    @Override // android.graphics.drawable.Drawable
    public void setColorFilter(ColorFilter colorFilter) {
        this.mPaint.setColorFilter(colorFilter);
    }
}
