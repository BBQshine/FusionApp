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

    // ---------- 从 Intent.data 载入的外部图片（作为内容层） ----------
    public android.graphics.Bitmap inputBitmap = null;

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    /** 把图标大小比例限制在 [20%, 80%] */
    public static float clampScale(float v) {
        return Math.max(ICON_SCALE_MIN, Math.min(ICON_SCALE_MAX, v));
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
    }
}
