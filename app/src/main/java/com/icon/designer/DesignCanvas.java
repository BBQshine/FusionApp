package com.icon.designer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/**
 * 设计预览画布：绘制蒙版（背景）与居中的图标（内容），并支持渲染成 Bitmap 导出。
 * 所有绘制参数来自 DesignState，纯代码、无 res 资源。
 */
public class DesignCanvas extends View {

    private final DesignState state;
    private final Paint maskPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint iconPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checkPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint longShadowStampPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint longShadowTintPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint longShadowBitmapPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    // 长阴影离屏层：先把轮廓沿方向挤出成白色剪影，再用 SRC_IN 上色（纯色/渐变），
    // 避免半透明逐次叠加造成颜色发黑。
    private Bitmap longShadowLayer;
    private Canvas longShadowLayerCanvas;
    private int longShadowLayerW;
    private int longShadowLayerH;

    public DesignCanvas(Context c, DesignState state) {
        super(c);
        this.state = state;
        checkPaint.setColor(Theme.of(c).checker);
        longShadowBitmapPaint.setColorFilter(
                new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
    }

    public DesignCanvas(Context c, AttributeSet a) {
        super(c, a);
        this.state = new DesignState();
        checkPaint.setColor(Theme.of(c).checker);
        longShadowBitmapPaint.setColorFilter(
                new PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN));
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        longShadowLayer = null;
        longShadowLayerCanvas = null;
        longShadowLayerW = 0;
        longShadowLayerH = 0;
    }

    public void refresh() { invalidate(); }

    /**
     * 内容区占正方形画布的比例。
     * 必须为 1.0：背景（蒙版）是图标最底层，要铺满整张导出图。
     * 早期 0.72 的留白用于预览展示阴影/棋盘格，但导出也沿用时会在 PNG 四周
     * 留下 28% 透明边距，被宿主的白色底透出成「白边」。
     * 需要给阴影留空间时，改用 maskInset 调整，而不是整体内缩内容区。
     */
    private static final float CONTENT_RATIO = 1.0f;

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        drawChecker(canvas, w, h);

        // 预览正方形居中，四周留白比例与导出一致（CONTENT_RATIO）
        float size = Math.min(w, h);
        float cx = w / 2f, cy = h / 2f;
        RectF bounds = new RectF(cx - size / 2f, cy - size / 2f,
                                 cx + size / 2f, cy + size / 2f);
        renderInto(canvas, bounds, state);
    }

    /** 棋盘格背景，用于表现透明区域 */
    private void drawChecker(Canvas canvas, int w, int h) {
        int cell = 20;
        for (int y = 0; y < h; y += cell) {
            for (int x = 0; x < w; x += cell) {
                if (((x / cell) + (y / cell)) % 2 == 0) {
                    canvas.drawRect(x, y, Math.min(x + cell, w), Math.min(y + cell, h), checkPaint);
                }
            }
        }
    }

    /**
     * 把设计渲染到指定画布。
     * @param canvasSquare 正方形画布区域；内部按 CONTENT_RATIO 内缩得到内容区，
     *                     预览与导出用同一套规则，保证所见即所得 + 阴影不被裁。
     */
    private void renderInto(Canvas canvas, RectF canvasSquare, DesignState s) {
        // 内容区：按固定比例内缩，四周留白给阴影，导出与预览一致
        float side = Math.min(canvasSquare.width(), canvasSquare.height());
        float contentSide = side * CONTENT_RATIO;
        float cx = canvasSquare.centerX(), cy = canvasSquare.centerY();
        RectF area = new RectF(cx - contentSide / 2f, cy - contentSide / 2f,
                               cx + contentSide / 2f, cy + contentSide / 2f);

        // ---- 蒙版 ----
        Path maskPath = null;
        if (s.maskEnabled) {
            float inset = area.width() * s.maskInset;
            RectF mask = new RectF(area.left + inset, area.top + inset,
                                   area.right - inset, area.bottom - inset);
            float radius = Math.min(mask.width(), mask.height()) / 2f * s.maskCorner;
            maskPaint.reset();
            maskPaint.setAntiAlias(true);
            maskPaint.setAlpha(s.maskAlpha);
            Shader sh = makeShader(s.maskBgColor, s.maskBgColorEnd,
                    s.maskGradientType, s.maskGradientAngle, mask);
            if (s.maskGradient && sh != null) maskPaint.setShader(sh);
            else maskPaint.setColor(s.maskBgColor);
            canvas.drawRoundRect(mask, radius, radius, maskPaint);
            maskPath = new Path();
            maskPath.addRoundRect(mask, radius, radius, Path.Direction.CW);
        }

        // ---- 长阴影：在蒙版之上、图标之下，按图标轮廓沿角度挤出 ----
        boolean hasContent = s.inputBitmap != null
                || (s.icon != null && !s.icon.getPaths().isEmpty());
        if (s.longShadowEnabled && hasContent && s.longShadowAlpha > 0
                && s.longShadowLength > 0.001f) {
            drawLongShadow(canvas, area, maskPath, s);
        }

        // ---- 内容层：外部图片 与 矢量图标 二选一，避免重叠 ----
        if (s.inputBitmap != null) {
            float avail = Math.min(area.width(), area.height()) * 0.86f;
            float bw = s.inputBitmap.getWidth(), bh = s.inputBitmap.getHeight();
            float scale = Math.min(avail / bw, avail / bh);
            float dw = bw * scale, dh = bh * scale;
            RectF dst = new RectF(area.centerX() - dw / 2f, area.centerY() - dh / 2f,
                                  area.centerX() + dw / 2f, area.centerY() + dh / 2f);
            Paint bp = new Paint(Paint.ANTI_ALIAS_FLAG);
            canvas.drawBitmap(s.inputBitmap, null, dst, bp);
        } else if (s.icon != null && !s.icon.getPaths().isEmpty()) {
            // 图标大小：占蒙版短边的百分比，强制限制在 20% ~ 80%
            float ratio = Math.max(0.20f, Math.min(0.80f, s.iconScale));
            float minSide = Math.min(area.width(), area.height());
            float iconSize = minSide * ratio;
            float vbW = s.icon.viewWidth(), vbH = s.icon.viewHeight();
            float scale = Math.min(iconSize / vbW, iconSize / vbH);

            // 图标主画笔：颜色/渐变/透明度（阴影不放在这里，避免与 shader 冲突）
            iconPaint.reset();
            iconPaint.setAntiAlias(true);
            iconPaint.setAlpha(s.iconAlpha);
            Shader sh = makeShader(s.iconColor, s.iconColorEnd,
                    s.iconGradientType, s.iconGradientAngle, new RectF(0, 0, vbW, vbH));
            if (s.iconGradient && sh != null) iconPaint.setShader(sh);
            else iconPaint.setColor(s.iconColor);

            // 阴影画笔：必须与 shader 分离，否则渐变+阴影时阴影不显示
            boolean doShadow = s.shadowEnabled && s.shadowRadius > 0f;
            if (doShadow) {
                shadowPaint.reset();
                shadowPaint.setAntiAlias(true);
                shadowPaint.setColor(s.iconColor);
                shadowPaint.setAlpha(s.iconAlpha);
                // 阴影参数以 512 基准画布定义；先折算到当前画布，再抵消 scale 变换
                float base = side / 512f;
                float inv = 1f / scale;
                shadowPaint.setShadowLayer(s.shadowRadius * base * inv,
                        s.shadowDx * base * inv, s.shadowDy * base * inv, s.shadowColor);
                setLayerType(View.LAYER_TYPE_SOFTWARE, null);
            }

            canvas.save();
            // 先平移到中心 + 用户偏移，再旋转，最后缩放并居中到 viewBox
            float offX = s.iconOffsetX * area.width() / 2f;
            float offY = s.iconOffsetY * area.height() / 2f;
            canvas.translate(area.centerX() + offX, area.centerY() + offY);
            canvas.rotate(s.iconRotation);
            canvas.scale(scale, scale);
            canvas.translate(-vbW / 2f, -vbH / 2f);
            // 阴影层先画（纯色填充被下层覆盖，只保留边缘阴影）
            if (doShadow) for (Path p : s.icon.getPaths()) canvas.drawPath(p, shadowPaint);
            for (Path p : s.icon.getPaths()) canvas.drawPath(p, iconPaint);
            canvas.restore();
        }
    }

    /** 长阴影离屏层按目标画布尺寸复用，尺寸变化时重建。 */
    private Bitmap ensureLongShadowLayer(int w, int h) {
        if (longShadowLayer != null
                && (longShadowLayerW != w || longShadowLayerH != h)) {
            longShadowLayer = null;
            longShadowLayerCanvas = null;
        }
        if (longShadowLayer == null) {
            longShadowLayer = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            longShadowLayerCanvas = new Canvas(longShadowLayer);
            longShadowLayerW = w;
            longShadowLayerH = h;
        }
        return longShadowLayer;
    }

    /**
     * 按图标轮廓生成斜向长投影：
     * 1. 将轮廓沿 direction 以 1.5px 步长重复绘制到离屏层，形成连续挤出剪影；
     * 2. 用 SRC_IN 对整个层上色（纯色或沿方向的线性渐变），避免半透明叠加发黑；
     * 3. 按「裁切范围」裁切到蒙版或仅画布边界后合成到主画布。
     */
    private void drawLongShadow(Canvas canvas, RectF area, Path maskPath, DesignState s) {
        int cw = canvas.getWidth();
        int ch = canvas.getHeight();
        if (cw <= 0 || ch <= 0) return;
        Bitmap layer = ensureLongShadowLayer(cw, ch);
        Canvas lc = longShadowLayerCanvas;
        lc.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);

        double rad = Math.toRadians(s.longShadowAngle);
        float dirX = (float) Math.cos(rad);
        float dirY = (float) Math.sin(rad);
        float ratioLen = Math.max(DesignState.LONG_SHADOW_LENGTH_MIN,
                Math.min(DesignState.LONG_SHADOW_LENGTH_MAX, s.longShadowLength));
        float lengthPx = ratioLen * area.width();
        int steps = Math.max(1, Math.min(220, (int) Math.ceil(lengthPx / 1.5f)));

        longShadowStampPaint.reset();
        longShadowStampPaint.setAntiAlias(true);
        longShadowStampPaint.setStyle(Paint.Style.FILL);
        longShadowStampPaint.setColor(Color.WHITE);
        longShadowStampPaint.setAlpha(255);

        RectF silhouetteBounds = new RectF();
        if (s.inputBitmap != null) {
            float avail = Math.min(area.width(), area.height()) * 0.86f;
            float bw = Math.max(1f, s.inputBitmap.getWidth());
            float bh = Math.max(1f, s.inputBitmap.getHeight());
            float scale = Math.min(avail / bw, avail / bh);
            float dw = bw * scale, dh = bh * scale;
            RectF base = new RectF(area.centerX() - dw / 2f, area.centerY() - dh / 2f,
                    area.centerX() + dw / 2f, area.centerY() + dh / 2f);
            silhouetteBounds.set(base);
            RectF tmp = new RectF();
            for (int i = 0; i <= steps; i++) {
                float t = lengthPx * i / steps;
                tmp.set(base.left + dirX * t, base.top + dirY * t,
                        base.right + dirX * t, base.bottom + dirY * t);
                lc.drawBitmap(s.inputBitmap, null, tmp, longShadowBitmapPaint);
            }
        } else if (s.icon != null && !s.icon.getPaths().isEmpty()) {
            float ratio = Math.max(0.20f, Math.min(0.80f, s.iconScale));
            float minSide = Math.min(area.width(), area.height());
            float iconSize = minSide * ratio;
            float vbW = s.icon.viewWidth(), vbH = s.icon.viewHeight();
            float scale = Math.min(iconSize / vbW, iconSize / vbH);
            float offX = s.iconOffsetX * area.width() / 2f;
            float offY = s.iconOffsetY * area.height() / 2f;
            float centerX = area.centerX() + offX;
            float centerY = area.centerY() + offY;

            // 轮廓在画布坐标系下的包围盒（供渐变范围使用）
            RectF pathBounds = null;
            for (Path p : s.icon.getPaths()) {
                RectF b = new RectF();
                p.computeBounds(b, true);
                if (pathBounds == null) {
                    pathBounds = new RectF(b);
                } else {
                    pathBounds.union(b);
                }
            }
            if (pathBounds != null && !pathBounds.isEmpty()) {
                Matrix m = new Matrix();
                m.postTranslate(-vbW / 2f, -vbH / 2f);
                m.postScale(scale, scale);
                m.postRotate(s.iconRotation);
                m.postTranslate(centerX, centerY);
                m.mapRect(silhouetteBounds, pathBounds);
            } else {
                silhouetteBounds.set(centerX - iconSize / 2f, centerY - iconSize / 2f,
                        centerX + iconSize / 2f, centerY + iconSize / 2f);
            }

            for (int i = 0; i <= steps; i++) {
                float t = lengthPx * i / steps;
                lc.save();
                lc.translate(centerX + dirX * t, centerY + dirY * t);
                lc.rotate(s.iconRotation);
                lc.scale(scale, scale);
                lc.translate(-vbW / 2f, -vbH / 2f);
                for (Path p : s.icon.getPaths()) {
                    lc.drawPath(p, longShadowStampPaint);
                }
                lc.restore();
            }
        } else {
            return;
        }

        int alpha = Math.max(0, Math.min(255, s.longShadowAlpha));
        int startColor = DesignState.withAlpha(s.longShadowColor, alpha);
        int endColor = DesignState.withAlpha(s.longShadowColorEnd, alpha);

        longShadowTintPaint.reset();
        longShadowTintPaint.setAntiAlias(true);
        longShadowTintPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_IN));
        if (s.longShadowGradient) {
            float minProj = Float.MAX_VALUE, maxProj = -Float.MAX_VALUE;
            float[] xs = {silhouetteBounds.left, silhouetteBounds.right,
                    silhouetteBounds.right, silhouetteBounds.left};
            float[] ys = {silhouetteBounds.top, silhouetteBounds.top,
                    silhouetteBounds.bottom, silhouetteBounds.bottom};
            for (int i = 0; i < 4; i++) {
                float proj = xs[i] * dirX + ys[i] * dirY;
                minProj = Math.min(minProj, proj);
                maxProj = Math.max(maxProj, proj);
            }
            if (minProj == Float.MAX_VALUE) {
                minProj = 0f;
                maxProj = 0f;
            }
            float span = Math.max(1f, (maxProj - minProj) + lengthPx);
            float x0 = dirX * minProj, y0 = dirY * minProj;
            float x1 = dirX * (minProj + span), y1 = dirY * (minProj + span);
            longShadowTintPaint.setShader(new LinearGradient(
                    x0, y0, x1, y1, startColor, endColor, Shader.TileMode.CLAMP));
        } else {
            longShadowTintPaint.setShader(null);
            longShadowTintPaint.setColor(startColor);
        }
        lc.drawRect(0, 0, cw, ch, longShadowTintPaint);

        canvas.save();
        if (s.longShadowClip == 0 && maskPath != null) {
            canvas.clipPath(maskPath);
        }
        canvas.drawBitmap(layer, 0, 0, null);
        canvas.restore();
    }

    /** 构造线性或径向渐变；angle：0=左到右，90=上到下 */
    private static Shader makeShader(int c0, int c1, int type, int angle, RectF r) {
        if (type == 1) {
            float cx = r.centerX(), cy = r.centerY();
            float radius = Math.max(r.width(), r.height()) / 2f;
            return new RadialGradient(cx, cy, radius, c0, c1, Shader.TileMode.CLAMP);
        }
        float[] pts = gradientEndpoints(r, angle);
        return new LinearGradient(pts[0], pts[1], pts[2], pts[3], c0, c1, Shader.TileMode.CLAMP);
    }

    private static float[] gradientEndpoints(RectF r, int angleDeg) {
        double a = Math.toRadians(angleDeg % 180);
        float cx = r.centerX(), cy = r.centerY();
        float dx = (float) (Math.cos(a) * r.width() / 2f);
        float dy = (float) (Math.sin(a) * r.height() / 2f);
        return new float[]{cx - dx, cy - dy, cx + dx, cy + dy};
    }

    /** 把当前设计渲染成指定尺寸的 PNG Bitmap（透明背景） */
    public Bitmap renderToBitmap(int size) {
        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR);
        RectF area = new RectF(0, 0, size, size);
        renderInto(c, area, state);
        return bmp;
    }
}
