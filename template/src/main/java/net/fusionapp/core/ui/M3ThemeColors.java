package net.fusionapp.core.ui;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.util.Log;
import android.view.View;
import android.view.Window;

import androidx.core.graphics.ColorUtils;

import com.google.android.material.color.utilities.DynamicScheme;
import com.google.android.material.color.utilities.Hct;
import com.google.android.material.color.utilities.MaterialDynamicColors;
import com.google.android.material.color.utilities.SchemeTonalSpot;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Derives the full Material 3 color scheme from a project's theme JSON.
 *
 * <p>FusionApp projects describe their palette with five legacy colors
 * ({@code colorPrimary}, {@code colorAccent}, {@code textColorPrimary},
 * {@code textColorSecondary}, {@code windowBackground}). Material 3 widgets read
 * the M3 role attributes from the Activity theme instead, so without this bridge
 * only explicitly tinted legacy widgets followed the project palette.</p>
 *
 * <p>On Android 11+ the derived role colors are installed as a per-Activity
 * {@code ResourcesLoader} overlay for the {@code md3_light_*} / {@code md3_dark_*}
 * color resources. The overlay is applied before {@code FusionActivity.onCreate
 * </code> creates any views. Older releases keep the static M3 palette plus the
 * engine's existing programmatic accent tinting.</p>
 */
public final class M3ThemeColors {

    private static final String TAG = "FusionM3Theme";
    private static final Object LOCK = new Object();
    private static final WeakHashMap<Resources, String> APPLIED = new WeakHashMap<>();

    private M3ThemeColors() {
    }

    /**
     * Makes the system gesture / navigation bar follow the project's window
     * background and luminance. This is needed both for preview and generated
     * apps because setTheme() at runtime does not re-apply the window's
     * navigationBarColor that was resolved from the manifest's AppTheme.
     */
    public static void applyNavigationBar(Activity activity, int color) {
        if (activity == null) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        window.setNavigationBarColor(color);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            View decor = window.getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (ColorUtils.calculateLuminance(color) > 0.5) {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    /**
     * @param accent theme JSON {@code colors.colorAccent} (the M3 seed/primary)
     * @param textPrimary theme JSON {@code colors.textColorPrimary}
     * @param textSecondary theme JSON {@code colors.textColorSecondary}
     * @param windowBackground theme JSON {@code colors.windowBackground}
     * @param nightMode theme JSON {@code nightMode}
     */
    public static void applyToActivity(Activity activity, String accent, String textPrimary,
                                       String textSecondary, String windowBackground,
                                       boolean nightMode) {
        if (activity == null || Build.VERSION.SDK_INT < 30) {
            return;
        }
        try {
            int defaultAccent = nightMode ? 0xFFB4C5FF : 0xFF3F5FCC;
            int defaultText = nightMode ? 0xFFE5E1E9 : 0xFF1B1B21;
            int defaultSecondary = nightMode ? 0xFFC6C5D0 : 0xFF45464F;
            int defaultSurface = nightMode ? 0xFF131318 : 0xFFFBF8FF;
            int accentColor = parse(accent, defaultAccent);
            int textPrimaryColor = parse(textPrimary, defaultText);
            int textSecondaryColor = parse(textSecondary, defaultSecondary);
            int surfaceColor = parse(windowBackground, defaultSurface);

            Map<String, Integer> roles = buildRoles(accentColor, textPrimaryColor,
                    textSecondaryColor, surfaceColor, nightMode);
            Resources resources = activity.getResources();
            String packageName = resolveResourcePackage(activity, resources);
            if (packageName == null) {
                Log.w(TAG, "M3 color resources not found; keeping static palette");
                return;
            }
            Map<Integer, Integer> mapping = new HashMap<>();
            for (String prefix : new String[]{"md3_light_", "md3_dark_"}) {
                for (Map.Entry<String, Integer> entry : roles.entrySet()) {
                    int id = resources.getIdentifier(prefix + entry.getKey(),
                            "color", packageName);
                    if (id != 0) {
                        mapping.put(id, entry.getValue());
                    }
                }
            }
            if (mapping.isEmpty()) {
                return;
            }
            applyMapping(activity, mapping, packageName);
        } catch (Throwable error) {
            Log.w(TAG, "M3 theme colors skipped", error);
        }
    }

    private static int parse(String value, int fallback) {
        if (value == null || value.trim().isEmpty()) {
            return fallback;
        }
        try {
            return Color.parseColor(value.trim()) | 0xFF000000;
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }

    /**
     * Generated apps keep the template's resource package ({@code net.fusionapp.core})
     * even though their applicationId is the project package, while the IDE's own
     * resource package is its applicationId. Probe a known M3 color to get the real
     * resource package instead of assuming {@code context.getPackageName()}.
     */
    private static String resolveResourcePackage(Context context, Resources resources) {
        String[] candidates = {context.getPackageName(), "net.fusionapp.core", "net.fusionapp"};
        for (String candidate : candidates) {
            int id = resources.getIdentifier("md3_light_primary", "color", candidate);
            if (id != 0) {
                return resources.getResourcePackageName(id);
            }
        }
        int id = resources.getIdentifier("md3_light_primary", "color", null);
        return id == 0 ? null : resources.getResourcePackageName(id);
    }

    private static void applyMapping(Activity activity, Map<Integer, Integer> mapping,
                                     String resourcePackage) {
        String hash = mapping.size() + ":" + mapping.hashCode();
        synchronized (LOCK) {
            if (hash.equals(APPLIED.get(activity.getResources()))) {
                return;
            }
        }
        try {
            // Material 1.13's internal loader creator turns a target-resource ->
            // ARGB map into an in-memory color resources overlay. The plugin's
            // context wrapper only fixes the package name for generated apps.
            Context context = new ContextWrapper(activity) {
                @Override
                public String getPackageName() {
                    return resourcePackage;
                }
            };
            Class<?> creator = Class.forName(
                    "com.google.android.material.color.ColorResourcesLoaderCreator");
            Method create = creator.getDeclaredMethod("create", Context.class, Map.class);
            create.setAccessible(true);
            Object loader = create.invoke(null, context, mapping);
            if (loader == null) {
                return;
            }
            Class<?> loaderClass = Class.forName(
                    "android.content.res.loader.ResourcesLoader");
            Object loaderArray = Array.newInstance(loaderClass, 1);
            Array.set(loaderArray, 0, loader);
            Method addLoaders = Resources.class.getMethod("addLoaders",
                    Array.newInstance(loaderClass, 0).getClass());
            addLoaders.invoke(activity.getResources(), loaderArray);
            synchronized (LOCK) {
                APPLIED.put(activity.getResources(), hash);
            }
            Log.i(TAG, "M3 theme colors applied: " + mapping.size() + " resources");
        } catch (Throwable error) {
            Throwable cause = error.getCause() != null ? error.getCause() : error;
            Log.w(TAG, "M3 theme resources overlay unavailable", cause);
        }
    }

    private static Map<String, Integer> buildRoles(int accent, int textPrimary,
                                                  int textSecondary, int surface,
                                                  boolean night) {
        DynamicScheme scheme = new SchemeTonalSpot(Hct.fromInt(accent), night, 0.0);
        MaterialDynamicColors material = new MaterialDynamicColors();
        Map<String, Integer> roles = new HashMap<>();
        roles.put("seed", accent);
        roles.put("primary", accent);
        roles.put("on_primary", onColor(accent));
        roles.put("primary_container", material.primaryContainer().getArgb(scheme));
        roles.put("on_primary_container", material.onPrimaryContainer().getArgb(scheme));
        roles.put("secondary", material.secondary().getArgb(scheme));
        roles.put("on_secondary", material.onSecondary().getArgb(scheme));
        roles.put("secondary_container", material.secondaryContainer().getArgb(scheme));
        roles.put("on_secondary_container", material.onSecondaryContainer().getArgb(scheme));
        roles.put("tertiary", material.tertiary().getArgb(scheme));
        roles.put("on_tertiary", material.onTertiary().getArgb(scheme));
        roles.put("tertiary_container", material.tertiaryContainer().getArgb(scheme));
        roles.put("on_tertiary_container", material.onTertiaryContainer().getArgb(scheme));
        roles.put("error", material.error().getArgb(scheme));
        roles.put("on_error", material.onError().getArgb(scheme));
        roles.put("error_container", material.errorContainer().getArgb(scheme));
        roles.put("on_error_container", material.onErrorContainer().getArgb(scheme));

        // The five project colors are authoritative for surfaces and text.
        roles.put("background", surface);
        roles.put("on_background", textPrimary);
        roles.put("surface", surface);
        roles.put("on_surface", textPrimary);
        roles.put("surface_variant", ColorUtils.blendARGB(surface, textSecondary, 0.14f));
        roles.put("on_surface_variant", textSecondary);
        roles.put("outline", ColorUtils.blendARGB(surface, textSecondary, 0.62f));
        roles.put("outline_variant", ColorUtils.blendARGB(surface, textSecondary, 0.30f));
        if (night) {
            roles.put("surface_container_lowest",
                    ColorUtils.blendARGB(surface, Color.BLACK, 0.15f));
            roles.put("surface_container_low",
                    ColorUtils.blendARGB(surface, textPrimary, 0.02f));
            roles.put("surface_container",
                    ColorUtils.blendARGB(surface, textPrimary, 0.04f));
            roles.put("surface_container_high",
                    ColorUtils.blendARGB(surface, textPrimary, 0.08f));
            roles.put("surface_container_highest",
                    ColorUtils.blendARGB(surface, textPrimary, 0.12f));
            roles.put("surface_bright",
                    ColorUtils.blendARGB(surface, textPrimary, 0.18f));
            roles.put("surface_dim",
                    ColorUtils.blendARGB(surface, Color.BLACK, 0.15f));
        } else {
            roles.put("surface_container_lowest",
                    ColorUtils.blendARGB(surface, Color.WHITE, 0.08f));
            roles.put("surface_container_low",
                    ColorUtils.blendARGB(surface, Color.WHITE, 0.04f));
            roles.put("surface_container",
                    ColorUtils.blendARGB(surface, textPrimary, 0.02f));
            roles.put("surface_container_high",
                    ColorUtils.blendARGB(surface, textPrimary, 0.05f));
            roles.put("surface_container_highest",
                    ColorUtils.blendARGB(surface, textPrimary, 0.09f));
            roles.put("surface_bright",
                    ColorUtils.blendARGB(surface, Color.WHITE, 0.12f));
            roles.put("surface_dim",
                    ColorUtils.blendARGB(surface, textPrimary, 0.10f));
        }
        roles.put("inverse_surface", material.inverseSurface().getArgb(scheme));
        roles.put("inverse_on_surface", material.inverseOnSurface().getArgb(scheme));
        roles.put("inverse_primary", material.inversePrimary().getArgb(scheme));
        roles.put("scrim", Color.BLACK);
        roles.put("ripple", Color.argb(0x1F, Color.red(accent), Color.green(accent),
                Color.blue(accent)));
        return roles;
    }

    private static int onColor(int background) {
        return ColorUtils.calculateLuminance(background) > 0.5
                ? Color.BLACK : Color.WHITE;
    }
}
