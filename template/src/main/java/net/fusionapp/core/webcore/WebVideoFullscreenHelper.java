package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.Window;
import android.view.inputmethod.InputMethodManager;

import java.util.WeakHashMap;

/**
 * Immersive-mode support for WebChromeClient.onShowCustomView().
 *
 * AgentWeb's video implementation already rotates the activity and covers the content
 * view, but it leaves the status bar and navigation bar visible. The helper hides both
 * bars while the custom view is active and restores the activity's previous system UI
 * flags and requested orientation afterwards. It is safe to call enter() more than once
 * and exit() only acts when a matching enter() was recorded.
 */
public final class WebVideoFullscreenHelper {

    private static final WeakHashMap<Activity, FullscreenState> STATES =
            new WeakHashMap<Activity, FullscreenState>();

    private WebVideoFullscreenHelper() {
    }

    public static void enter(Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        synchronized (STATES) {
            FullscreenState state = STATES.get(activity);
            if (state == null) {
                state = new FullscreenState();
                state.orientation = activity.getRequestedOrientation();
                state.systemUiVisibility = decor.getSystemUiVisibility();
                STATES.put(activity, state);
            }
        }

        // Hide the IME as well; otherwise a focused page input can keep it over the video.
        InputMethodManager imm = (InputMethodManager) activity.getSystemService(
                Context.INPUT_METHOD_SERVICE);
        if (imm != null) {
            imm.hideSoftInputFromWindow(decor.getWindowToken(), 0);
        }

        int flags = decor.getSystemUiVisibility();
        flags |= View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        decor.setSystemUiVisibility(flags);
    }

    public static void exit(Activity activity) {
        if (activity == null) {
            return;
        }
        FullscreenState state;
        synchronized (STATES) {
            state = STATES.remove(activity);
        }
        if (state == null) {
            return;
        }
        Window window = activity.getWindow();
        if (window == null) {
            return;
        }
        View decor = window.getDecorView();
        decor.setSystemUiVisibility(state.systemUiVisibility);
        if (activity.getRequestedOrientation() != state.orientation) {
            activity.setRequestedOrientation(state.orientation);
        }
    }

    static final class FullscreenState {
        int orientation;
        int systemUiVisibility;

        FullscreenState() {
        }
    }
}
