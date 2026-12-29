package net.fusionapp.ui;

import android.app.Activity;
import android.app.Application;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;

import androidx.drawerlayout.widget.DrawerLayout;

import java.util.WeakHashMap;

/**
 * Shared edge-to-edge layout for IDE pages only.
 *
 * <p>The page background is drawn behind the gesture navigation area. Pages
 * reserve the status-bar inset at the top, except that only the home page's
 * BottomNavigationView also reserves the gesture inset for its items. Runtime
 * preview activities (the template's net.fusionapp.core.* pages and
 * dynamically loaded Lua apps) are deliberately excluded.</p>
 */
public final class IdeEdgeToEdge implements Application.ActivityLifecycleCallbacks {
    private static final WeakHashMap<View, int[]> ORIGINAL_PADDING = new WeakHashMap<>();
    private static final WeakHashMap<View, Boolean> TOP_INSET_BOUND = new WeakHashMap<>();

    private IdeEdgeToEdge() {
    }

    public static void install(Application application) {
        application.registerActivityLifecycleCallbacks(new IdeEdgeToEdge());
    }

    private static boolean shouldApply(Activity activity) {
        if (activity == null) {
            return false;
        }
        String name = activity.getClass().getName();
        // IDE windows and IDE-owned tool screens.
        boolean ide = name.startsWith("net.fusionapp.") || name.startsWith("com.icon.designer.");
        if (!ide) {
            return false;
        }
        // Runtime preview / template engine: never change its system bars or layout.
        if (name.startsWith("net.fusionapp.core.") || name.startsWith("com.androlua.")) {
            return false;
        }
        // Transparent, crash and one-shot permission onboarding windows are not pages.
        return !name.equals("net.fusionapp.SplashActivity")
                && !name.equals("net.fusionapp.ImportActivity")
                && !name.equals("net.fusionapp.crash.ErrorActivity")
                && !name.contains(".andpermission.")
                && !name.contains(".permission.bridge.")
                && !name.equals("net.fusionapp.mcp.McpServerService");
    }

    private static boolean isNight(Activity activity) {
        int mode = activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    private static void apply(Activity activity) {
        if (!shouldApply(activity)) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }
        View decor = window.getDecorView();
        boolean night = isNight(activity);
        if (activity.getClass().getName().equals("net.fusionapp.MainActivity")) {
            // Home: only the bottom navigation bar is extended. Its own opaque
            // background is painted down to the physical screen bottom, while
            // its item content receives the gesture inset as extra bottom padding.
            window.setStatusBarColor(activity.getColor(net.fusionapp.R.color.colorPrimaryDark));
            int flags = decor.getSystemUiVisibility();
            flags &= ~View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
            flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
            if (night) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (night) {
                    flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                } else {
                    flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
            }
            decor.setSystemUiVisibility(flags);
            // LAYOUT_HIDE_NAVIGATION lets the activity draw behind the bottom
            // bar but removes its previous automatic status-bar inset. Reserve
            // the top only so AppBar/Toolbar stays below the status bar; bottom
            // remains with BottomNavigationView, never on the Coordinator.
            installTopInset(activity);
            installBottomBarInset(activity);
            return;
        }
        // Other IDE pages: the system gesture backdrop stays transparent and
        // the page's own background naturally shows through it.
        window.setStatusBarColor(activity.getColor(net.fusionapp.R.color.colorPrimaryDark));
        // Keep the status bar reserved as before. Other pages only need a
        // transparent gesture backdrop: do NOT reserve bottom padding here,
        // because their root/window background can be white while the visible
        // page content is dark. Their own content/background must draw to the
        // physical bottom edge underneath the transparent gesture line.
        int flags = decor.getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        int lightIcons = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            lightIcons |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        if (night) {
            flags &= ~lightIcons;
        } else {
            flags |= lightIcons;
        }
        decor.setSystemUiVisibility(flags);

        installTopInset(activity);
    }

    private static void installTopInset(Activity activity) {
        View content = activity.findViewById(android.R.id.content);
        if (!(content instanceof ViewGroup)) {
            return;
        }
        ViewGroup group = (ViewGroup) content;
        if (group.getChildCount() == 0) {
            return;
        }
        final View root = group.getChildAt(0);
        // DrawerLayout ignores its own padding when positioning its children.
        // Put the top inset on each direct child (main content and side panels)
        // instead, otherwise a root-level padding is silently ineffective and
        // the toolbar ends up underneath the status bar.
        final View[] targets;
        if (root instanceof DrawerLayout) {
            ViewGroup drawer = (ViewGroup) root;
            if (drawer.getChildCount() == 0) {
                return;
            }
            targets = new View[drawer.getChildCount()];
            for (int i = 0; i < targets.length; i++) {
                targets[i] = drawer.getChildAt(i);
            }
        } else {
            targets = new View[]{root};
        }
        final int[][] originals = new int[targets.length][];
        synchronized (TOP_INSET_BOUND) {
            if (!TOP_INSET_BOUND.containsKey(root)) {
                TOP_INSET_BOUND.put(root, Boolean.TRUE);
                for (int i = 0; i < targets.length; i++) {
                    originals[i] = new int[]{
                            targets[i].getPaddingLeft(), targets[i].getPaddingTop(),
                            targets[i].getPaddingRight(), targets[i].getPaddingBottom()
                    };
                }
                root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                    @Override
                    public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                        int top = insets.getSystemWindowInsetTop();
                        for (int i = 0; i < targets.length; i++) {
                            targets[i].setPadding(originals[i][0], originals[i][1] + top,
                                    originals[i][2], originals[i][3]);
                        }
                        return insets;
                    }
                });
            }
        }
        root.requestApplyInsets();
    }

    /** MainActivity: BottomNavigationView background goes under the gesture bar;
     *  only its content is lifted by adding the gesture inset to its bottom padding. */
    private static void installBottomBarInset(Activity activity) {
        final View nav = activity.findViewById(net.fusionapp.R.id.nav_view);
        if (nav == null) {
            return;
        }
        synchronized (ORIGINAL_PADDING) {
            if (!ORIGINAL_PADDING.containsKey(nav)) {
                final int[] original = new int[]{
                        nav.getPaddingLeft(), nav.getPaddingTop(),
                        nav.getPaddingRight(), nav.getPaddingBottom()
                };
                ORIGINAL_PADDING.put(nav, original);
                nav.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                    @Override
                    public WindowInsets onApplyWindowInsets(View view, WindowInsets insets) {
                        int bottom = insets.getSystemWindowInsetBottom();
                        view.setPadding(original[0], original[1], original[2],
                                original[3] + bottom);
                        return insets;
                    }
                });
            }
        }
        nav.requestApplyInsets();
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
        apply(activity);
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityResumed(Activity activity) {
        // Some pre-existing pages recolor the navigation bar in their own
        // onCreate/onResume; reaffirm the shared transparent backdrop after them.
        apply(activity);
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
}
