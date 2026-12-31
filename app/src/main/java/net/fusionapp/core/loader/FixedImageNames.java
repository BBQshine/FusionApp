package net.fusionapp.core.loader;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * Namings shared by the fixed app-image overrides.
 *
 * <p>Icons selected from the icon repository are written into
 * {@code project/images/private_app/<key>.png}. The project keeps rasterized PNG
 * content in that file. Projects from the previous naming round may still have
 * {@code <key>.svg}, and older projects may have an extensionless {@code <key>}
 * override. Readers therefore prefer {@code .png}, then {@code .svg}, then the
 * legacy extensionless file.</p>
 */
public final class FixedImageNames {
    public static final String PNG_SUFFIX = ".png";
    public static final String LEGACY_SVG_SUFFIX = ".svg";
    public static final String[] KEYS = {
            "menu", "more_vert", "search", "delete", "arrow_left"
    };

    private FixedImageNames() {
    }

    public static String canonicalName(String key) {
        return key + PNG_SUFFIX;
    }

    public static File canonicalFile(File directory, String key) {
        return new File(directory, canonicalName(key));
    }

    public static File legacyFile(File directory, String key) {
        return new File(directory, key);
    }

    public static File legacySvgFile(File directory, String key) {
        return new File(directory, key + LEGACY_SVG_SUFFIX);
    }

    /**
     * Returns the canonical {@code <key>.png} file when it exists, otherwise the
     * previous-round {@code <key>.svg}, then the legacy extensionless override.
     * If none exists, the legacy path is returned so callers can keep using
     * {@link File#exists()} as the fallback test.
     */
    public static File resolve(File directory, String key) {
        File png = canonicalFile(directory, key);
        if (png.isFile()) {
            return png;
        }
        File svg = legacySvgFile(directory, key);
        if (svg.isFile()) {
            return svg;
        }
        return legacyFile(directory, key);
    }

    /** Removes old override spellings after a new canonical .png was written. */
    public static void removeLegacyOverrides(File directory, String key) {
        legacySvgFile(directory, key).delete();
        legacyFile(directory, key).delete();
    }

    /**
     * The packaged-app engine used by the current template still reads only the
     * legacy extensionless fixed-image names. Add those aliases inside the
     * generated APK assets only; the IDE project keeps its canonical .png (and
     * legacy .svg) files. This also covers template-provided fixed images such as
     * {@code private_app/drawer_avatar}.
     */
    public static void addLegacyAliasesForPackaging(File directory) {
        if (directory == null || !directory.isDirectory()) {
            return;
        }
        // .png wins over .svg for the same base name.
        copyAliases(directory, PNG_SUFFIX, true);
        copyAliases(directory, LEGACY_SVG_SUFFIX, false);
    }

    private static void copyAliases(File directory, String suffix, boolean canonical) {
        File[] files = directory.listFiles();
        if (files == null) {
            return;
        }
        for (File source : files) {
            if (source == null || !source.isFile() || !source.getName().endsWith(suffix)) {
                continue;
            }
            String base = source.getName().substring(0, source.getName().length() - suffix.length());
            if (base.isEmpty()) {
                continue;
            }
            if (!canonical && canonicalFile(directory, base).isFile()) {
                continue;
            }
            try {
                copy(source, legacyFile(directory, base));
            } catch (IOException ignored) {
                // The final packaged app will fall back to the built-in icon.
            }
        }
    }

    private static void copy(File source, File target) throws IOException {
        try (InputStream input = new FileInputStream(source);
             OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) >= 0) {
                output.write(buffer, 0, read);
            }
        }
    }
}
