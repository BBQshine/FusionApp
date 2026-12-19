package net.fusionapp.project;

import android.content.Context;

import androidx.preference.PreferenceManager;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * IDE setting for the performance-first APK layout: image/audio/video/font assets are
 * stored uncompressed in the ZIP and their data starts at a 4096-byte boundary.
 *
 * <p>This trades APK size for CPU/IO at runtime. It is intentionally opt-in through the
 * "APK优化" switch in the IDE's 设置 → 构建 page (same default SharedPreferences store as
 * the other packaging switches).</p>
 */
public final class ApkPerformanceOptimizer {

    public static final String PREF_KEY = "apk_performance_optimize";

    private static final Set<String> MEDIA_EXTENSIONS = new HashSet<>(Arrays.asList(
            // Images (compiled drawables or raw files in assets/Project pages)
            "png", "jpg", "jpeg", "webp", "gif", "bmp", "ico", "tif", "tiff",
            "avif", "heic", "heif", "svg",
            // Audio
            "mp3", "ogg", "oga", "opus", "wav", "m4a", "aac", "flac", "amr",
            "mid", "midi", "wma", "ape",
            // Video
            "mp4", "m4v", "webm", "mkv", "mov", "3gp", "avi", "flv",
            // Fonts
            "ttf", "otf", "woff", "woff2"
    ));

    private ApkPerformanceOptimizer() {
    }

    public static boolean isEnabled(Context context) {
        return context != null
                && PreferenceManager.getDefaultSharedPreferences(context)
                        .getBoolean(PREF_KEY, false);
    }

    /** True only for entries with one of the media/font extensions above. */
    static boolean isOptimizableName(String name) {
        if (name == null || name.isEmpty() || name.endsWith("/")
                || name.startsWith("META-INF/")) {
            return false;
        }
        int slash = name.lastIndexOf('/');
        int dot = name.lastIndexOf('.');
        if (dot <= slash + 1 || dot == name.length() - 1) {
            return false;
        }
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        return MEDIA_EXTENSIONS.contains(extension);
    }
}
