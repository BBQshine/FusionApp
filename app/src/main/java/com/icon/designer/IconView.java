package com.icon.designer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** 用 Canvas 直接绘制 SVG Path 的图标视图，不依赖 ImageView / res 资源。 */
public class IconView extends View {
    public static final int BG_NONE = 0;
    public static final int BG_CIRCLE = 1;
    public static final int BG_ROUNDED = 2;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private IconEntry entry;
    private int iconColor = Color.BLACK;
    private int bgColor = Color.TRANSPARENT;
    private int bgShape = BG_NONE;

    public IconView(Context c) { super(c); init(); }
    public IconView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() { paint.setStyle(Paint.Style.FILL); }

    public void setIcon(IconEntry e) { entry = e; invalidate(); requestLayout(); }
    public void setIconColor(int color) { iconColor = color; invalidate(); }
    public void setBackgroundStyle(int shape, int color) {
        bgShape = shape;
        bgColor = color;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        float size = Math.min(w, h);

        if (bgShape != BG_NONE && bgColor != Color.TRANSPARENT) {
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            bp.setColor(bgColor);
            bp.setStyle(Paint.Style.FILL);
            float cx = w / 2f, cy = h / 2f, r = size / 2f * 0.92f;
            if (bgShape == BG_CIRCLE) {
                canvas.drawCircle(cx, cy, r, bp);
            } else {
                canvas.drawRoundRect(new RectF(cx - r, cy - r, cx + r, cy + r),
                        r * 0.22f, r * 0.22f, bp);
            }
        }

        if (entry == null) return;
        float inset = size * 0.12f;
        float drawSize = size - inset * 2f;
        float vbW = entry.viewWidth();
        float vbH = entry.viewHeight();
        if (vbW <= 0 || vbH <= 0) return;

        canvas.save();
        canvas.translate((w - drawSize) / 2f, (h - drawSize) / 2f);
        // 按各自 viewBox 等比缩放并居中（保持宽高比）
        float scale = Math.min(drawSize / vbW, drawSize / vbH);
        float offsetX = (drawSize - vbW * scale) / 2f;
        float offsetY = (drawSize - vbH * scale) / 2f;
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        paint.setColor(iconColor);
        for (Path p : entry.getPaths()) canvas.drawPath(p, paint);
        canvas.restore();
    }
}
