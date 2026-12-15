package com.icon.designer;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewParent;

/**
 * HSV 颜色选择器：色相条(上) + 饱和度/明度面板(中) + 透明度条(下)。
 * 纯 Canvas 绘制，不使用任何 res 资源。
 *
 * 交互规则：
 *  1) 按下即锁定拖动区域，整个手势只修改该区域，滑出条外也不会跳变；
 *  2) 三个区域按「条与条的中线」划分，互不重叠，点间隙也能就近响应；
 *  3) 按下时禁止父容器（ScrollView 等）拦截手势，避免拖到一半被抢走；
 *  4) 光标用「深色粗环 + 白色细环」双描边，深浅背景都清晰可见。
 */
public class ColorPickerView extends View {

    public interface OnColorChangeListener {
        void onColorChanged(int color);
    }

    private static final int ZONE_NONE = 0;
    private static final int ZONE_HUE = 1;
    private static final int ZONE_SV = 2;
    private static final int ZONE_ALPHA = 3;

    private float hue = 0f;       // 0..360
    private float sat = 1f;       // 0..1
    private float val = 1f;       // 0..1
    private int alpha = 255;      // 0..255

    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringDark = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ringLight = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint checker = new Paint();

    private OnColorChangeListener listener;
    private int activeZone = ZONE_NONE;
    /** 底色：随深浅色取 surface，避免深色模式下露出白块 */
    private int baseColor = Color.WHITE;

    private static final int BAR_H = 30;     // 色相/透明度条高度 dp
    private static final int PAD = 14;       // 画布内边距 dp
    private static final float RADIUS = 14f; // 条与面板圆角 dp

    private final RectF hueRect = new RectF();
    private final RectF svRect = new RectF();
    private final RectF alphaRect = new RectF();
    private final Path clip = new Path();

    public ColorPickerView(Context c) { super(c); init(); }
    public ColorPickerView(Context c, AttributeSet a) { super(c, a); init(); }

    private void init() {
        ringDark.setStyle(Paint.Style.STROKE);
        ringDark.setStrokeWidth(dp(3.5f));
        ringDark.setColor(0x59000000);   // 半透明黑，浅底可见
        ringLight.setStyle(Paint.Style.STROKE);
        ringLight.setStrokeWidth(dp(2f));
        ringLight.setColor(Color.WHITE); // 白色内环，深底可见
        baseColor = Theme.of(getContext()).surface;
    }

    public void setOnColorChangeListener(OnColorChangeListener l) { listener = l; }

    /** 用 ARGB 颜色初始化选择器 */
    public void setColor(int color) {
        alpha = Color.alpha(color);
        float[] hsv = new float[3];
        Color.colorToHSV(color, hsv);
        hue = hsv[0]; sat = hsv[1]; val = hsv[2];
        invalidate();
    }

    public int getColor() { return Color.HSVToColor(alpha, new float[]{hue, sat, val}); }

    @Override protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        layoutRects(w, h);
    }

    /** 计算三个区域的矩形（高度不足时也保证 svRect 至少 1px，避免除零/负值） */
    private void layoutRects(int w, int h) {
        int pad = dp(PAD);
        int barH = dp(BAR_H);
        int alphaH = dp(BAR_H);
        hueRect.set(pad, pad, w - pad, pad + barH);
        alphaRect.set(pad, h - pad - alphaH, w - pad, h - pad);
        float svTop = hueRect.bottom + pad;
        float svBottom = alphaRect.top - pad;
        if (svBottom <= svTop) svBottom = svTop + 1f;
        svRect.set(pad, svTop, w - pad, svBottom);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        canvas.drawColor(baseColor);
        layoutRects(w, h);

        drawHue(canvas);
        drawSv(canvas);
        drawAlpha(canvas);

        // 色相光标
        float hx = hueRect.left + (hue / 360f) * hueRect.width();
        drawCursor(canvas, hx, hueRect.centerY(), dp(BAR_H) / 2f);

        // 明度/饱和度光标
        float sx = svRect.left + sat * svRect.width();
        float sy = svRect.top + (1f - val) * svRect.height();
        drawCursor(canvas, sx, sy, dp(10f));

        // 透明度光标
        float ax = alphaRect.left + (alpha / 255f) * alphaRect.width();
        drawCursor(canvas, ax, alphaRect.centerY(), dp(BAR_H) / 2f);
    }

    private void clipRound(Canvas c, RectF r) {
        clip.reset();
        clip.addRoundRect(r, dp(RADIUS), dp(RADIUS), Path.Direction.CW);
        c.save();
        c.clipPath(clip);
    }

    private void drawHue(Canvas c) {
        int[] colors = {
            Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
        };
        fill.setShader(new LinearGradient(hueRect.left, 0, hueRect.right, 0,
                colors, null, Shader.TileMode.CLAMP));
        clipRound(c, hueRect);
        c.drawRect(hueRect, fill);
        c.restore();
        fill.setShader(null);
    }

    private void drawSv(Canvas c) {
        if (svRect.height() <= 0) return;
        int base = Color.HSVToColor(new float[]{hue, 1f, 1f});
        clipRound(c, svRect);
        fill.setShader(null);
        fill.setColor(base);
        c.drawRect(svRect, fill);
        fill.setShader(new LinearGradient(svRect.left, 0, svRect.right, 0,
                Color.WHITE, Color.TRANSPARENT, Shader.TileMode.CLAMP));
        c.drawRect(svRect, fill);
        fill.setShader(new LinearGradient(0, svRect.top, 0, svRect.bottom,
                Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP));
        c.drawRect(svRect, fill);
        c.restore();
        fill.setShader(null);
    }

    private void drawAlpha(Canvas c) {
        if (alphaRect.height() <= 0) return;
        clipRound(c, alphaRect);
        // 棋盘格底（表现透明）
        int cell = dp(8);
        checker.setShader(null);
        int cols = (int) Math.ceil(alphaRect.width() / cell) + 1;
        int rows = (int) Math.ceil(alphaRect.height() / cell) + 1;
        for (int i = 0; i < cols; i++) {
            for (int j = 0; j < rows; j++) {
                checker.setColor(((i + j) % 2 == 0) ? Color.rgb(200, 200, 200) : Color.WHITE);
                float l = alphaRect.left + i * cell;
                float t = alphaRect.top + j * cell;
                c.drawRect(l, t,
                        Math.min(l + cell, alphaRect.right),
                        Math.min(t + cell, alphaRect.bottom), checker);
            }
        }
        int opaque = Color.HSVToColor(255, new float[]{hue, sat, val});
        fill.setShader(new LinearGradient(alphaRect.left, 0, alphaRect.right, 0,
                Color.TRANSPARENT, opaque, Shader.TileMode.CLAMP));
        c.drawRect(alphaRect, fill);
        c.restore();
        fill.setShader(null);
    }

    private void drawCursor(Canvas c, float x, float y, float radius) {
        c.drawCircle(x, y, radius, ringDark);
        c.drawCircle(x, y, radius, ringLight);
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        float x = e.getX(), y = e.getY();
        int w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return false;
        layoutRects(w, h);

        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                activeZone = zoneAt(y);
                if (activeZone == ZONE_NONE) return false;
                ViewParent p = getParent();
                if (p != null) p.requestDisallowInterceptTouchEvent(true);
                applyTouch(activeZone, x, y);
                return true;

            case MotionEvent.ACTION_MOVE:
                if (activeZone == ZONE_NONE) return false;
                applyTouch(activeZone, x, y);
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (activeZone == ZONE_NONE) return false;
                if (e.getActionMasked() == MotionEvent.ACTION_UP) performClick();
                activeZone = ZONE_NONE;
                ViewParent pp = getParent();
                if (pp != null) pp.requestDisallowInterceptTouchEvent(false);
                return true;

            default:
                return super.onTouchEvent(e);
        }
    }

    /** 依据 y 坐标判断落在哪个区域：用条与条的中线分界，覆盖完整且不重叠 */
    private int zoneAt(float y) {
        float hueEnd = (hueRect.bottom + svRect.top) / 2f;
        float svEnd = (svRect.bottom + alphaRect.top) / 2f;
        if (y < hueEnd) return ZONE_HUE;
        if (y < svEnd) return ZONE_SV;
        return ZONE_ALPHA;
    }

    private void applyTouch(int zone, float x, float y) {
        if (zone == ZONE_HUE) {
            if (hueRect.width() > 0) {
                hue = clamp01((x - hueRect.left) / hueRect.width()) * 360f;
            }
        } else if (zone == ZONE_SV) {
            if (svRect.width() > 0 && svRect.height() > 0) {
                sat = clamp01((x - svRect.left) / svRect.width());
                val = 1f - clamp01((y - svRect.top) / svRect.height());
            }
        } else if (zone == ZONE_ALPHA) {
            if (alphaRect.width() > 0) {
                alpha = Math.round(clamp01((x - alphaRect.left) / alphaRect.width()) * 255f);
            }
        }
        invalidate();
        if (listener != null) listener.onColorChanged(getColor());
    }

    @Override public boolean performClick() { return super.performClick(); }

    private float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
