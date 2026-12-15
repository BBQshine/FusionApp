package com.icon.designer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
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

    public DesignCanvas(Context c, DesignState state) {
        super(c);
        this.state = state;
        checkPaint.setColor(Theme.of(c).checker);
    }

    public DesignCanvas(Context c, AttributeSet a) {
        super(c, a);
        this.state = new DesignState();
        checkPaint.setColor(Theme.of(c).checker);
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
