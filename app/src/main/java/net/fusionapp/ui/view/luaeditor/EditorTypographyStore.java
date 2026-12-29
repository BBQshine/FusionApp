package net.fusionapp.ui.view.luaeditor;

import android.content.Context;

import androidx.preference.PreferenceManager;

import java.util.Locale;

/**
 * Typography preferences for the project code editor. Sizes are in sp,
 * spacing is a line-height multiplier and anti-word-breaking only matters
 * while automatic word wrap is enabled from the editor's overflow menu.
 */
public final class EditorTypographyStore {

    public static final String PREF_FONT_SIZE = "editor_font_size";
    public static final String PREF_LINE_SPACING = "editor_line_spacing";
    public static final String PREF_ANTI_WORD_BREAK = "editor_anti_word_break";

    public static final int DEFAULT_FONT_SIZE = 15;
    public static final int MIN_FONT_SIZE = 10;
    public static final int MAX_FONT_SIZE = 32;
    public static final float DEFAULT_LINE_SPACING = 1.0f;
    public static final float MIN_LINE_SPACING = 0.8f;
    public static final float MAX_LINE_SPACING = 2.0f;
    public static final float LINE_SPACING_STEP = 0.1f;

    private EditorTypographyStore() {
    }

    public static int getFontSize(Context context) {
        try {
            int value = PreferenceManager.getDefaultSharedPreferences(context)
                    .getInt(PREF_FONT_SIZE, DEFAULT_FONT_SIZE);
            return Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, value));
        } catch (Throwable ignored) {
            return DEFAULT_FONT_SIZE;
        }
    }

    public static void setFontSize(Context context, int size) {
        int clamped = Math.max(MIN_FONT_SIZE, Math.min(MAX_FONT_SIZE, size));
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putInt(PREF_FONT_SIZE, clamped).apply();
    }

    public static float getLineSpacing(Context context) {
        try {
            float value = PreferenceManager.getDefaultSharedPreferences(context)
                    .getFloat(PREF_LINE_SPACING, DEFAULT_LINE_SPACING);
            return Math.max(MIN_LINE_SPACING, Math.min(MAX_LINE_SPACING, value));
        } catch (Throwable ignored) {
            return DEFAULT_LINE_SPACING;
        }
    }

    public static void setLineSpacing(Context context, float multiplier) {
        float clamped = Math.max(MIN_LINE_SPACING,
                Math.min(MAX_LINE_SPACING, multiplier));
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putFloat(PREF_LINE_SPACING, clamped).apply();
    }

    public static boolean isAntiWordBreakingEnabled(Context context) {
        try {
            return PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(PREF_ANTI_WORD_BREAK, true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static void setAntiWordBreakingEnabled(Context context, boolean enabled) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putBoolean(PREF_ANTI_WORD_BREAK, enabled).apply();
    }

    public static int lineSpacingProgress(float multiplier) {
        int steps = Math.round((multiplier - MIN_LINE_SPACING) / LINE_SPACING_STEP);
        return Math.max(0, Math.min(lineSpacingSteps(), steps));
    }

    public static float lineSpacingFromProgress(int progress) {
        float value = MIN_LINE_SPACING + progress * LINE_SPACING_STEP;
        return Math.round(value * 10f) / 10f;
    }

    public static int lineSpacingSteps() {
        return Math.round((MAX_LINE_SPACING - MIN_LINE_SPACING) / LINE_SPACING_STEP);
    }

    public static String formatLineSpacing(float multiplier) {
        String value = String.format(Locale.US, "%.1f", multiplier);
        if (value.endsWith(".0")) {
            value = value.substring(0, value.length() - 2);
        }
        return value + "倍";
    }
}
