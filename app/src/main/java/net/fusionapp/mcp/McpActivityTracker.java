package net.fusionapp.mcp;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import java.lang.ref.WeakReference;

/**
 * Tracks the resumed activity for MCP tools that need an Activity (editor state, build/preview,
 * window screenshot). Uses weak references so finished activities do not leak.
 */
public final class McpActivityTracker {

    private static boolean installed;
    private static WeakReference<Activity> resumed;

    private McpActivityTracker() {
    }

    public static synchronized void install(Application application) {
        if (installed || application == null) {
            return;
        }
        installed = true;
        application.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override
            public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
            }

            @Override
            public void onActivityStarted(Activity activity) {
            }

            @Override
            public void onActivityResumed(Activity activity) {
                resumed = new WeakReference<>(activity);
            }

            @Override
            public void onActivityPaused(Activity activity) {
                Activity current = getResumedActivity();
                if (current == activity) {
                    resumed = null;
                }
            }

            @Override
            public void onActivityStopped(Activity activity) {
            }

            @Override
            public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
            }

            @Override
            public void onActivityDestroyed(Activity activity) {
                Activity current = getResumedActivity();
                if (current == activity) {
                    resumed = null;
                }
            }
        });
    }

    public static Activity getResumedActivity() {
        WeakReference<Activity> reference = resumed;
        return reference == null ? null : reference.get();
    }
}
