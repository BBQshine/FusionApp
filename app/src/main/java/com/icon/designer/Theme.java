package com.icon.designer;

import android.content.Context;
import android.content.res.Configuration;

import com.google.android.material.color.MaterialColors;

/**
 * 图标设计器配色表：优先从宿主 Material 3 主题解析角色色（?attr/color*），
 * 跟随深浅色与动态取色；宿主主题未提供对应属性时回退到内置色板。
 *
 * 用法（每次取用都返回当前主题下的配色快照）：
 *   Theme t = Theme.of(context);
 *   view.setBackgroundColor(t.surface);
 */
public final class Theme {

    /** 当前是否深色模式 */
    public final boolean night;

    /** 主色（按钮、标签指示器、选中态） */
    public final int primary;
    /** 强调文字色 */
    public final int accent;
    /** 面板 / 弹窗底色（surfaceContainerLow） */
    public final int surface;
    /** 页面底色（surface） */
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
    /** 弹窗容器底色（色彩层级高于 surface） */
    public final int dialogSurface;

    private Theme(Context c, boolean night) {
        this.night = night;
        int fbPrimary = night ? 0xFF4DB6AC : 0xFF009688;
        int fbSurface = night ? 0xFF1E1E1E : 0xFFFFFFFF;
        int fbBackground = night ? 0xFF121212 : 0xFFF8F9FA;
        int fbText = night ? 0xFFE5E7EB : 0xFF212529;
        int fbTextSecondary = night ? 0xFF9CA3AF : 0xFF868E96;
        int fbDivider = night ? 0xFF333333 : 0xFFE9ECEF;
        int fbField = night ? 0xFF262626 : 0xFFF1F3F5;
        int fbChip = night ? 0xFF2C2C2C : 0xFFF1F3F5;
        int fbHint = night ? 0xFF6B7280 : 0xFFADB5BD;
        int fbChecker = night ? 0xFF242424 : 0xFFEEEEEE;

        primary = resolve(c, androidx.appcompat.R.attr.colorPrimary, fbPrimary);
        accent = primary;
        surface = resolve(c, com.google.android.material.R.attr.colorSurfaceContainerLow, fbSurface);
        background = resolve(c, com.google.android.material.R.attr.colorSurface, fbBackground);
        text = resolve(c, com.google.android.material.R.attr.colorOnSurface, fbText);
        textSecondary = resolve(c, com.google.android.material.R.attr.colorOnSurfaceVariant, fbTextSecondary);
        divider = resolve(c, com.google.android.material.R.attr.colorOutlineVariant, fbDivider);
        field = resolve(c, com.google.android.material.R.attr.colorSurfaceContainerHighest, fbField);
        chip = resolve(c, com.google.android.material.R.attr.colorSurfaceContainerHigh, fbChip);
        hint = resolve(c, com.google.android.material.R.attr.colorOnSurfaceVariant, fbHint);
        iconTint = resolve(c, com.google.android.material.R.attr.colorOnSurface,
                night ? 0xFFE5E7EB : 0xFF212529);
        checker = resolve(c, com.google.android.material.R.attr.colorSurfaceContainerHighest, fbChecker);
        onPrimary = resolve(c, com.google.android.material.R.attr.colorOnPrimary,
                night ? 0xFF00332E : 0xFFFFFFFF);
        dialogSurface = resolve(c, com.google.android.material.R.attr.colorSurfaceContainerHigh, fbSurface);
    }

    private static int resolve(Context c, int attr, int fallback) {
        try {
            return MaterialColors.getColor(c, attr, fallback);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    /** 系统当前是否深色（uiMode 判据，与宿主 App 完全一致） */
    public static boolean isNight(Context c) {
        if (c == null) return false;
        Configuration cf = c.getResources().getConfiguration();
        return (cf.uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    public static Theme of(Context c) {
        return new Theme(c, isNight(c));
    }
}
