package net.fusionapp.mcp;

import android.content.Context;
import android.util.Log;

/**
 * Implements the optional "start MCP when the app opens" preference.
 *
 * McpPrefs.auto_start defaults to false. When enabled, entering the foreground
 * (the first Activity start after all app activities were stopped) starts the
 * foreground MCP service if it is not already running. Merely keeping the
 * service-running "enabled" flag from the previous session is not enough:
 * Android does not restart a force-stopped service by itself.
 */
public final class McpAutoStart {

    private static final String TAG = "FusionMcp";
    private static int sStartedActivities;

    private McpAutoStart() {
    }

    /** Called from McpActivityTracker's ActivityLifecycleCallbacks. */
    public static void onActivityStarted(Context context) {
        boolean openingApp = sStartedActivities == 0;
        sStartedActivities++;
        if (!openingApp || context == null) {
            return;
        }
        Context app = context.getApplicationContext();
        if (!McpPrefs.isAutoStartEnabled(app)) {
            return;
        }
        if (McpServerService.isRunning() || McpServerService.isStarting()) {
            return;
        }
        startNow(app);
    }

    public static void onActivityStopped(Context context) {
        if (sStartedActivities > 0) {
            sStartedActivities--;
        }
    }

    /**
     * Set the desired running state and start the MCP foreground service.
     * Returns false (and rolls the state back) if this process is not allowed
     * to start a foreground service at the moment.
     */
    public static boolean startNow(Context context) {
        Context app = context.getApplicationContext();
        McpPrefs.setEnabled(app, true);
        try {
            McpServerService.start(app);
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "MCP auto-start failed", error);
            McpPrefs.setEnabled(app, false);
            return false;
        }
    }
}
