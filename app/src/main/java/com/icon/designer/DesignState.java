package com.icon.designer;

import android.graphics.Color;

/**
 * 图标设计器的全部可调状态。
 * 蒙版 = 图标背景；图标居中叠在蒙版上。
 * 纯 Java 数据类，不引用任何 res 资源。
 */
public class DesignState {

    // 画布（导出）基准尺寸
    public int canvasSize = 512;

    // ---------- 蒙版（背景） ----------
    public int maskBgColor = Color.rgb(63, 81, 181);       // 纯色 / 渐变起点
    public int maskBgColorEnd = Color.rgb(0, 150, 136);    // 渐变终点
    public boolean maskGradient = false;
    public int maskGradientType = 0;                       // 0=线性 1=径向
    public int maskGradientAngle = 0;                      // 线性渐变角度：0=水平 90=垂直
    public int maskAlpha = 255;                            // 0..255
    public float maskCorner = 0.22f;                       // 圆角比例：半径 = 半边长 * 该值
    public boolean maskEnabled = true;
    public float maskInset = 0.0f;                         // 蒙版相对画布的内缩比例

    // ---------- 图标 ----------
    public IconEntry icon = null;
    public int iconColor = Color.WHITE;                    // 纯色 / 渐变起点
    public int iconColorEnd = Color.WHITE;                 // 渐变终点
    public boolean iconGradient = false;
    public int iconGradientType = 0;                       // 0=线性 1=径向
    public int iconGradientAngle = 90;                     // 竖直渐变
    public int iconAlpha = 255;                            // 0..255
    // 图标占蒙版短边的比例，合法范围 0.20 ~ 0.80（渲染层强制 clamp）
    public static final float ICON_SCALE_MIN = 0.20f;
    public static final float ICON_SCALE_MAX = 0.80f;
    public float iconScale = 0.50f;                        // 默认 50%
    public float iconRotation = 0f;                        // 旋转角度（-180..180）
    public float iconOffsetX = 0f;                         // 水平偏移，按画布半边比例 -1..1
    public float iconOffsetY = 0f;                         // 垂直偏移，按画布半边比例 -1..1
    public boolean shadowEnabled = false;   // 高级功能，默认关闭
    public int shadowColor = 0x55000000;                   // 带 alpha
    public float shadowRadius = 18f;                       // px（按 512 画布）
    public float shadowDx = 0f;
    public float shadowDy = 8f;

    // ---------- 长阴影（按图标轮廓沿角度挤出，可裁切到蒙版） ----------
    public boolean longShadowEnabled = false;
    public float longShadowAngle = 45f;                    // 0=右 90=下 45=右下
    public float longShadowLength = 0.60f;                 // 相对蒙版边长（0..1）
    public int longShadowColor = 0xFF000000;               // 纯色 / 渐变起点（RGB，不透明）
    public int longShadowColorEnd = 0xFF000000;            // 渐变终点（RGB，不透明）
    public boolean longShadowGradient = false;             // false=纯色 true=渐变
    public int longShadowAlpha = 80;                       // 0..255
    public int longShadowClip = 0;                         // 0=裁切到蒙版 1=仅画布边界
    public static final float LONG_SHADOW_LENGTH_MIN = 0f;
    public static final float LONG_SHADOW_LENGTH_MAX = 1f;

    // ---------- 从 Intent.data 载入的外部图片（作为内容层） ----------
    public android.graphics.Bitmap inputBitmap = null;

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** 把图标大小比例限制在 [20%, 80%] */
    public static float clampScale(float v) {
        return Math.max(ICON_SCALE_MIN, Math.min(ICON_SCALE_MAX, v));
    }

    /** 恢复到默认参数的浅拷贝（保留当前图标与外部图片） */
    public DesignState copy() {
        DesignState s = new DesignState();
        s.copyFrom(this);
        return s;
    }

    /** 用另一份状态的参数覆盖当前状态（图标与外部图片按引用复制） */
    public void copyFrom(DesignState o) {
        if (o == null) return;
        canvasSize = o.canvasSize;
        maskBgColor = o.maskBgColor;
        maskBgColorEnd = o.maskBgColorEnd;
        maskGradient = o.maskGradient;
        maskGradientType = o.maskGradientType;
        maskGradientAngle = o.maskGradientAngle;
        maskAlpha = o.maskAlpha;
        maskCorner = o.maskCorner;
        maskEnabled = o.maskEnabled;
        maskInset = o.maskInset;
        icon = o.icon;
        iconColor = o.iconColor;
        iconColorEnd = o.iconColorEnd;
        iconGradient = o.iconGradient;
        iconGradientType = o.iconGradientType;
        iconGradientAngle = o.iconGradientAngle;
        iconAlpha = o.iconAlpha;
        iconScale = o.iconScale;
        iconRotation = o.iconRotation;
        iconOffsetX = o.iconOffsetX;
        iconOffsetY = o.iconOffsetY;
        shadowEnabled = o.shadowEnabled;
        shadowColor = o.shadowColor;
        shadowRadius = o.shadowRadius;
        shadowDx = o.shadowDx;
        shadowDy = o.shadowDy;
        longShadowEnabled = o.longShadowEnabled;
        longShadowAngle = o.longShadowAngle;
        longShadowLength = o.longShadowLength;
        longShadowColor = o.longShadowColor;
        longShadowColorEnd = o.longShadowColorEnd;
        longShadowGradient = o.longShadowGradient;
        longShadowAlpha = o.longShadowAlpha;
        longShadowClip = o.longShadowClip;
        inputBitmap = o.inputBitmap;
    }

    /** 比较两份状态的参数是否完全一致（用于历史记录去重） */
    public boolean sameAs(DesignState o) {
        if (o == null) return false;
        return canvasSize == o.canvasSize
                && maskBgColor == o.maskBgColor
                && maskBgColorEnd == o.maskBgColorEnd
                && maskGradient == o.maskGradient
                && maskGradientType == o.maskGradientType
                && maskGradientAngle == o.maskGradientAngle
                && maskAlpha == o.maskAlpha
                && Float.compare(maskCorner, o.maskCorner) == 0
                && maskEnabled == o.maskEnabled
                && Float.compare(maskInset, o.maskInset) == 0
                && icon == o.icon
                && iconColor == o.iconColor
                && iconColorEnd == o.iconColorEnd
                && iconGradient == o.iconGradient
                && iconGradientType == o.iconGradientType
                && iconGradientAngle == o.iconGradientAngle
                && iconAlpha == o.iconAlpha
                && Float.compare(iconScale, o.iconScale) == 0
                && Float.compare(iconRotation, o.iconRotation) == 0
                && Float.compare(iconOffsetX, o.iconOffsetX) == 0
                && Float.compare(iconOffsetY, o.iconOffsetY) == 0
                && shadowEnabled == o.shadowEnabled
                && shadowColor == o.shadowColor
                && Float.compare(shadowRadius, o.shadowRadius) == 0
                && Float.compare(shadowDx, o.shadowDx) == 0
                && Float.compare(shadowDy, o.shadowDy) == 0
                && longShadowEnabled == o.longShadowEnabled
                && Float.compare(longShadowAngle, o.longShadowAngle) == 0
                && Float.compare(longShadowLength, o.longShadowLength) == 0
                && longShadowColor == o.longShadowColor
                && longShadowColorEnd == o.longShadowColorEnd
                && longShadowGradient == o.longShadowGradient
                && longShadowAlpha == o.longShadowAlpha
                && longShadowClip == o.longShadowClip
                && inputBitmap == o.inputBitmap;
    }

    /** 恢复全部参数为默认值（保留当前图标与外部图片） */
    public void reset() {
        canvasSize = 512;
        maskBgColor = Color.rgb(63, 81, 181);
        maskBgColorEnd = Color.rgb(0, 150, 136);
        maskGradient = false;
        maskGradientType = 0;
        maskGradientAngle = 0;
        maskAlpha = 255;
        maskCorner = 0.22f;
        maskEnabled = true;
        maskInset = 0f;
        iconColor = Color.WHITE;
        iconColorEnd = Color.WHITE;
        iconGradient = false;
        iconGradientType = 0;
        iconGradientAngle = 90;
        iconAlpha = 255;
        iconScale = 0.50f;
        iconRotation = 0f;
        iconOffsetX = 0f;
        iconOffsetY = 0f;
        shadowEnabled = false;
        shadowColor = 0x55000000;
        shadowRadius = 18f;
        shadowDx = 0f;
        shadowDy = 8f;
        longShadowEnabled = false;
        longShadowAngle = 45f;
        longShadowLength = 0.60f;
        longShadowColor = 0xFF000000;
        longShadowColorEnd = 0xFF000000;
        longShadowGradient = false;
        longShadowAlpha = 80;
        longShadowClip = 0;
    }

    /** 只复位长阴影参数（保留启用开关，供分组内“参数复位”使用） */
    public void resetLongShadow() {
        longShadowAngle = 45f;
        longShadowLength = 0.60f;
        longShadowColor = 0xFF000000;
        longShadowColorEnd = 0xFF000000;
        longShadowGradient = false;
        longShadowAlpha = 80;
        longShadowClip = 0;
    }
}
