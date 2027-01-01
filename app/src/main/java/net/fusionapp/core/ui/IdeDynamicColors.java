package net.fusionapp.core.ui;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.util.TypedValue;

import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.color.DynamicColors;

import net.fusionapp.R;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Material You ("动态取色") support for the IDE.
 *
 * <p>Material's {@code DynamicColors} only rewrites theme attributes such as
 * {@code colorPrimary}. Much of FusionApp's UI - and especially the legacy
 * {@code fusionapp-libs.jar} widgets - reads the concrete color resources
 * {@code @color/md3_primary}, {@code @color/windowBackground}, ... instead.
 * This helper mirrors the dynamic role colors onto the {@code md3_light_*} /
 * {@code md3_dark_*} resources of an Activity, so both styles of references
 * follow the system wallpaper palette.</p>
 *
 * <p>The application theme is a fixed Material3 Light theme (night mode is
 * driven by AppCompatDelegate), so the stock dynamic overlay would always use
 * the light scheme. Here the overlay is picked from the Activity's effective
 * configuration instead, keeping the generated colors consistent with the
 * dark/light resources the UI is actually using.</p>
 */
public final class IdeDynamicColors {

    private static final String TAG = "FusionDynamic";
    private static final Object LOCK = new Object();
    private static final WeakHashMap<Resources, Applied> APPLIED = new WeakHashMap<>();
    /** Dynamic-color state an Activity was created with ("0" or "1:dark"). */
    private static final WeakHashMap<Activity, String> ACTIVITY_STATE = new WeakHashMap<>();

    /** md3 role suffix -> Material theme attribute name. */
    private static final String[][] ROLE_ATTRS = {
            {"background", null}, // android.R.attr.colorBackground
            {"on_background", "colorOnBackground"},
            {"primary", "colorPrimary"},
            {"on_primary", "colorOnPrimary"},
            {"primary_container", "colorPrimaryContainer"},
            {"on_primary_container", "colorOnPrimaryContainer"},
            {"secondary", "colorSecondary"},
            {"on_secondary", "colorOnSecondary"},
            {"secondary_container", "colorSecondaryContainer"},
            {"on_secondary_container", "colorOnSecondaryContainer"},
            {"tertiary", "colorTertiary"},
            {"on_tertiary", "colorOnTertiary"},
            {"tertiary_container", "colorTertiaryContainer"},
            {"on_tertiary_container", "colorOnTertiaryContainer"},
            {"error", "colorError"},
            {"on_error", "colorOnError"},
            {"error_container", "colorErrorContainer"},
            {"on_error_container", "colorOnErrorContainer"},
            {"surface", "colorSurface"},
            {"on_surface", "colorOnSurface"},
            {"surface_variant", "colorSurfaceVariant"},
            {"on_surface_variant", "colorOnSurfaceVariant"},
            {"outline", "colorOutline"},
            {"outline_variant", "colorOutlineVariant"},
            {"inverse_surface", "colorSurfaceInverse"},
            {"inverse_on_surface", "colorOnSurfaceInverse"},
            {"inverse_primary", "colorPrimaryInverse"},
            {"surface_bright", "colorSurfaceBright"},
            {"surface_dim", "colorSurfaceDim"},
            {"surface_container", "colorSurfaceContainer"},
            {"surface_container_low", "colorSurfaceContainerLow"},
            {"surface_container_high", "colorSurfaceContainerHigh"},
            {"surface_container_lowest", "colorSurfaceContainerLowest"},
            {"surface_container_highest", "colorSurfaceContainerHighest"},
    };

    private IdeDynamicColors() {
    }

    private static final class Applied {
        final Object loader;
        final String key;

        Applied(Object loader, String key) {
            this.loader = loader;
            this.key = key;
        }
    }

    /** Installs the lifecycle hook. Call once from Application.onCreate(). */
    public static void install(Application application) {
        application.registerActivityLifecycleCallbacks(
                new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityPreCreated(Activity activity, Bundle savedInstanceState) {
                        apply(activity);
                    }

                    @Override
                    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                    }

                    @Override
                    public void onActivityStarted(Activity activity) {
                    }

                    @Override
                    public void onActivityResumed(Activity activity) {
                        // The toggle lives in a separate Activity; when the
                        // user returns, recreate if the effective mode changed
                        // so already-inflated views pick up the new palette.
                        String desired = state(activity);
                        String previous = ACTIVITY_STATE.get(activity);
                        if (previous != null && !previous.equals(desired)) {
                            ACTIVITY_STATE.put(activity, desired);
                            activity.recreate();
                        }
                    }

                    @Override
                    public void onActivityPaused(Activity activity) {
                    }

                    @Override
                    public void onActivityStopped(Activity activity) {
                    }

                    @Override
                    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
                    }

                    @Override
                    public void onActivityDestroyed(Activity activity) {
                    }
                });
    }

    private static void apply(Activity activity) {
        String state = state(activity);
        try {
            applyLocked(activity, state);
        } finally {
            ACTIVITY_STATE.put(activity, state);
        }
    }

    /** "0" when dynamic colors are off/unsupported, else "1:dark"/"1:light". */
    private static String state(Activity activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || activity.getClass().getName().startsWith("net.fusionapp.core.")) {
            return "0";
        }
        if (!PreferenceManager.getDefaultSharedPreferences(activity)
                .getBoolean("md3_dynamic_color", false)) {
            return "0";
        }
        boolean dark = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        return dark ? "1:dark" : "1:light";
    }

    private static void applyLocked(Activity activity, String state) {
        // Dynamic color resources only exist on Android 12+; the resource
        // loader (Android 11+) is needed to mirror them onto the md3_* roles.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return;
        }
        Resources resources = activity.getResources();
        boolean enabled = !"0".equals(state);
        if (!enabled) {
            // Leaving the toggle off must restore the static palette even when
            // the process reuses the same Resources instance across Activities.
            remove(resources);
            return;
        }
        if (!DynamicColors.isDynamicColorAvailable()) {
            remove(resources);
            return;
        }
        try {
            boolean dark = (resources.getConfiguration().uiMode
                    & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
            int overlay = dark
                    ? R.style.ThemeOverlay_Material3_DynamicColors_Dark
                    : R.style.ThemeOverlay_Material3_DynamicColors_Light;
            activity.getTheme().applyStyle(overlay, true);

            String packageName = activity.getPackageName();
            int probe = resources.getIdentifier("md3_light_primary", "color", packageName);
            if (probe == 0) {
                remove(resources);
                return;
            }
            String resourcePackage = resources.getResourcePackageName(probe);

            Resources.Theme theme = activity.getTheme();
            Map<String, Integer> roles = new HashMap<>();
            for (String[] pair : ROLE_ATTRS) {
                int attrId = pair[1] == null
                        ? android.R.attr.colorBackground
                        : resources.getIdentifier(pair[1], "attr", packageName);
                int color = resolveColor(activity, theme, attrId);
                if (color != 0) {
                    roles.put(pair[0], color);
                }
            }
            Integer primary = roles.get("primary");
            if (primary == null) {
                remove(resources);
                return;
            }
            // Roles not governed by the dynamic theme overlay.
            roles.put("seed", primary);
            roles.put("ripple", Color.argb(0x1F, Color.red(primary),
                    Color.green(primary), Color.blue(primary)));
            roles.put("scrim", Color.BLACK);

            Map<Integer, Integer> mapping = new HashMap<>();
            for (String prefix : new String[]{"md3_light_", "md3_dark_"}) {
                for (Map.Entry<String, Integer> entry : roles.entrySet()) {
                    int id = resources.getIdentifier(prefix + entry.getKey(),
                            "color", resourcePackage);
                    if (id != 0) {
                        mapping.put(id, entry.getValue());
                    }
                }
            }
            if (mapping.isEmpty()) {
                remove(resources);
                return;
            }
            installMapping(activity, resources, mapping, resourcePackage,
                    (dark ? "dark:" : "light:") + mapping.size() + ":" + mapping.hashCode());
        } catch (Throwable error) {
            Log.w(TAG, "Dynamic color mapping skipped", error);
        }
    }

    private static int resolveColor(Activity activity, Resources.Theme theme, int attrId) {
        if (attrId == 0) {
            return 0;
        }
        TypedValue value = new TypedValue();
        if (!theme.resolveAttribute(attrId, value, true)) {
            return 0;
        }
        if (value.type >= TypedValue.TYPE_FIRST_COLOR_INT
                && value.type <= TypedValue.TYPE_LAST_COLOR_INT) {
            return value.data;
        }
        if (value.resourceId != 0) {
            return ContextCompat.getColor(activity, value.resourceId);
        }
        return 0;
    }

    private static void installMapping(Activity activity, Resources resources,
                                       Map<Integer, Integer> mapping, String resourcePackage,
                                       String key) {
        synchronized (LOCK) {
            Applied current = APPLIED.get(resources);
            if (current != null && current.key.equals(key)) {
                return;
            }
            removeLocked(resources);
            try {
                ContextWrapper context = new ContextWrapper(activity) {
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
                Class<?> loaderClass = Class.forName("android.content.res.loader.ResourcesLoader");
                Object loaderArray = Array.newInstance(loaderClass, 1);
                Array.set(loaderArray, 0, loader);
                Method addLoaders = Resources.class.getMethod("addLoaders",
                        Array.newInstance(loaderClass, 0).getClass());
                addLoaders.invoke(resources, loaderArray);
                APPLIED.put(resources, new Applied(loader, key));
            } catch (Throwable error) {
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                Log.w(TAG, "Dynamic color resources overlay unavailable", cause);
            }
        }
    }

    private static void remove(Resources resources) {
        synchronized (LOCK) {
            removeLocked(resources);
        }
    }

    private static void removeLocked(Resources resources) {
        Applied current = APPLIED.remove(resources);
        if (current == null) {
            return;
        }
        try {
            Class<?> loaderClass = Class.forName("android.content.res.loader.ResourcesLoader");
            Object loaderArray = Array.newInstance(loaderClass, 1);
            Array.set(loaderArray, 0, current.loader);
            Method removeLoaders = Resources.class.getMethod("removeLoaders",
                    Array.newInstance(loaderClass, 0).getClass());
            removeLoaders.invoke(resources, loaderArray);
        } catch (Throwable error) {
            Log.w(TAG, "Unable to remove dynamic color overlay", error);
        }
    }
}
