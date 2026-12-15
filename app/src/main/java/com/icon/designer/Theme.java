package com.icon.designer;

import android.content.Context;
import android.content.res.Configuration;

/**
 * 深浅色配色表（不依赖任何 res 资源）。
 *
 * 普通自适应方案，与宿主 App 同源：只读系统的
 * {@code Configuration.uiMode} 判断当前是深色还是浅色，然后在两套固定色板间切换。
 * 宿主跟随系统切深色时，Configuration 变化 → Activity 重建 → 这里自然取到深色色板，
 * 不需要监听、不需要状态位、也不做任何颜色派生计算。
 *
 * 用法（每次取用都返回同一个静态实例，不产生对象）：
 *   Theme t = Theme.of(context);
 *   view.setBackgroundColor(t.surface);
 */
public final class Theme {

    private static final Theme LIGHT = new Theme(false);
    private static final Theme DARK = new Theme(true);

    /** 当前是否深色模式 */
    public final boolean night;

    /** 主色（按钮、标签指示器、选中态） */
    public final int primary;
    /** 强调文字色 */
    public final int accent;
    /** 应用栏 / 面板 / 弹窗底色 */
    public final int surface;
    /** 页面底色 */
    public final int background;
    /** 主文字 */
    public final int text;
    /** 次要文字 */
    public final int textSecondary;
    /** 分隔线 */
    public final int divider;
    /** 输入框、次级块底色 */
    public final int field;
    /** 未选中的 chip 底色 */
    public final int chip;
    /** 输入框 placeholder */
    public final int hint;
    /** 网格中图标的默认着色 */
    public final int iconTint;
    /** 预览区棋盘格（另一个格子用 surface 透出） */
    public final int checker;
    /** 主色上的文字 */
    public final int onPrimary;

    private Theme(boolean night) {
        this.night = night;
        if (night) {
            primary       = 0xFF4DB6AC;
            accent        = 0xFF26A69A;
            surface       = 0xFF1E1E1E;
            background    = 0xFF121212;
            text          = 0xFFE5E7EB;
            textSecondary = 0xFF9CA3AF;
            divider       = 0xFF333333;
            field         = 0xFF262626;
            chip          = 0xFF2C2C2C;
            hint          = 0xFF6B7280;
            iconTint      = 0xFFE5E7EB;
            checker       = 0xFF242424;
        } else {
            primary       = 0xFF009688;
            accent        = 0xFF00796B;
            surface       = 0xFFFFFFFF;
            background    = 0xFFF8F9FA;
            text          = 0xFF212529;
            textSecondary = 0xFF868E96;
            divider       = 0xFFE9ECEF;
            field         = 0xFFF1F3F5;
            chip          = 0xFFF1F3F5;
            hint          = 0xFFADB5BD;
            iconTint      = 0xFF212529;
            checker       = 0xFFEEEEEE;
        }
        onPrimary = 0xFFFFFFFF;
    }

    /** 系统当前是否深色（uiMode 判据，与宿主 App 完全一致） */
    public static boolean isNight(Context c) {
        if (c == null) return false;
        Configuration cf = c.getResources().getConfiguration();
        return (cf.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Theme of(Context c) {
        return isNight(c) ? DARK : LIGHT;
    }
}
