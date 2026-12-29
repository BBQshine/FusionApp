package net.fusionapp.debug;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Hub for the preview-only debug console.
 *
 * <p>The console is installed from {@code CoreTemplateProvider} (IDE process only) and attaches
 * itself to each {@code net.fusionapp.core.FusionActivity}, which is the activity used by the IDE
 * when it runs a project preview. Each page opened with {@code newActivity(page)} is a separate
 * FusionActivity; keep one overlay per activity (and switch the logging target on
 * start/resume), otherwise opening a second page detaches the first page's overlay and returning
 * to it leaves no debugger UI. Packaged apps use a different dex (the template engine) which does
 * not contain these classes, so the console never ships with user builds.</p>
 */
public final class DebugConsole {

    private static final String TAG = "FA2Debug";
    private static final String PREVIEW_ACTIVITY = "net.fusionapp.core.FusionActivity";
    private static final int MAX_PENDING = 2000;
    private static final int MAX_HISTORY = 2000;
    private static final String PREF_PRINT_TOAST = "print_toast";
    private static volatile String currentRunId = "";

    private static final List<LogEntry> pending = new ArrayList<>();
    private static final List<LogEntry> history = new ArrayList<>();
    private static final Map<Activity, ConsoleOverlay> overlays = new WeakHashMap<>();
    private static volatile ConsoleOverlay active;
    private static boolean installed;
    private static volatile long lastErrorCapturedAt;
    private static volatile Context appContext;
    private static volatile Handler mainHandler;

    private DebugConsole() {
    }

    public static void install(Context context) {
        if (installed) {
            return;
        }
        Context app = context == null ? null : context.getApplicationContext();
        if (!(app instanceof Application)) {
            return;
        }
        installed = true;
        appContext = app.getApplicationContext();
        mainHandler = new Handler(Looper.getMainLooper());
        ((Application) app).registerActivityLifecycleCallbacks(
                new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                        if (isPreviewActivity(activity)) {
                            attach(activity);
                        }
                    }

                    @Override
                    public void onActivityStarted(Activity activity) {
                        if (isPreviewActivity(activity)) {
                            activate(activity);
                        }
                    }

                    @Override
                    public void onActivityResumed(Activity activity) {
                        if (isPreviewActivity(activity)) {
                            activate(activity);
                        }
                    }

                    @Override
                    public void onActivityPaused(Activity activity) {
                    }

                    @Override
                    public void onActivityStopped(Activity activity) {
                        if (isPreviewActivity(activity)) {
                            deactivate(activity);
                        }
                    }

                    @Override
                    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
                    }

                    @Override
                    public void onActivityDestroyed(Activity activity) {
                        if (isPreviewActivity(activity)) {
                            detach(activity);
                        }
                    }
                });
    }

    private static boolean isPreviewActivity(Activity activity) {
        return activity != null && PREVIEW_ACTIVITY.equals(activity.getClass().getName());
    }

    private static void attach(Activity activity) {
        try {
            if (overlays.containsKey(activity)) {
                overlays.get(activity).attachToWindow();
                return;
            }
            ConsoleOverlay overlay = new ConsoleOverlay(activity);
            overlays.put(activity, overlay);
            overlay.addFirstSystem("调试控制台已启用（仅测试运行时显示）");
            overlay.attachToWindow();
            overlay.render();
            Log.d(TAG, "debug console attached to " + activity.getClass().getName());
        } catch (Throwable t) {
            Log.w(TAG, "attach failed", t);
        }
    }

    private static void activate(Activity activity) {
        ConsoleOverlay overlay = overlays.get(activity);
        if (overlay == null) {
            attach(activity);
            overlay = overlays.get(activity);
        }
        if (overlay == null) {
            return;
        }
        try {
            overlay.attachToWindow();
        } catch (Throwable ignored) {
        }
        active = overlay;
        drainPending(overlay);
        overlay.render();
    }

    private static void deactivate(Activity activity) {
        ConsoleOverlay overlay = overlays.get(activity);
        if (overlay != null && active == overlay) {
            active = null;
        }
    }

    private static void detach(Activity activity) {
        ConsoleOverlay overlay = overlays.remove(activity);
        if (overlay == null) {
            return;
        }
        if (active == overlay) {
            active = null;
        }
        try {
            overlay.detachFromWindow();
        } catch (Throwable ignored) {
        }
    }

    private static void drainPending(ConsoleOverlay overlay) {
        synchronized (pending) {
            if (pending.isEmpty()) {
                return;
            }
            for (LogEntry entry : pending) {
                overlay.add(entry, false);
            }
            pending.clear();
        }
    }

    public static void logLua(boolean error, String message) {
        if (error) {
            lastErrorCapturedAt = SystemClock.uptimeMillis();
        }
        log(false, error, message);
    }

    /**
     * The preview engine replaces the original Lua print function so the text can be
     * captured by the debug console. Keep the original LuaBaseActivity print behaviour
     * as well: each print also shows a short Toast. Called only from DebugLuaState's
     * print replacement, so console entries and runtime_log are not changed.
     */
    public static void showPrintToast(String message) {
        final Context context = appContext;
        final Handler handler = mainHandler;
        if (context == null || handler == null) {
            return;
        }
        boolean enabled = true;
        try {
            // Default matches the original IDE behaviour: every Lua print
            // shows a short Toast unless the user explicitly turns it off.
            enabled = PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(PREF_PRINT_TOAST, true);
        } catch (Throwable ignored) {
        }
        if (!enabled) {
            return;
        }
        final String text = message == null ? "" : message;
        Runnable show = new Runnable() {
            @Override
            public void run() {
                try {
                    Toast.makeText(context, text, Toast.LENGTH_SHORT).show();
                } catch (Throwable ignored) {
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            show.run();
        } else {
            handler.post(show);
        }
    }

    /**
     * Engine error display hook. The IDE's patched engine calls this instead of building its own
     * Toast (see {@code tools/PatchEngineToast.java}). Right after the console captured a Lua
     * error we stay silent: the message is already in the panel and a system toast would cover
     * the preview. Packaged apps use the untouched template engine, so they keep the toast.
     */
    public static void showEngineError(Context context, String where, Exception error) {
        if (SystemClock.uptimeMillis() - lastErrorCapturedAt < 1500) {
            Log.d(TAG, "engine error toast suppressed (already captured): " + where);
            return;
        }
        try {
            String detail = error == null ? "" : ":" + error.getMessage();
            Toast.makeText(context, where + detail, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    static void logSystem(String message) {
        log(true, false, message);
    }

    private static String lastErrorMessage;
    private static long lastErrorTime;

    /** Same error reported twice (explicit error() then its propagating pcall) is one entry. */
    private static boolean isDuplicateError(String message) {
        long now = SystemClock.uptimeMillis();
        if (lastErrorMessage != null && now - lastErrorTime < 800) {
            if (message.equals(lastErrorMessage)
                    || message.contains(lastErrorMessage)
                    || lastErrorMessage.contains(message)) {
                return true;
            }
        }
        lastErrorMessage = message;
        lastErrorTime = now;
        return false;
    }

    private static void log(boolean system, boolean error, String message) {
        try {
            String text = message == null ? "" : message;
            if (error && isDuplicateError(text)) {
                return;
            }
            LogEntry entry = new LogEntry(System.currentTimeMillis(),
                    system ? LogEntry.SOURCE_SYSTEM : LogEntry.SOURCE_LUA, error, text,
                    currentRunId);
            synchronized (history) {
                history.add(entry);
                while (history.size() > MAX_HISTORY) {
                    history.remove(0);
                }
            }
            dispatch(entry);
        } catch (Throwable t) {
            // Console bookkeeping must never break the Lua VM or the preview.
            Log.w(TAG, "log failed", t);
        }
    }

    /**
     * Console views may only be mutated on the main thread. Lua print from a worker thread,
     * asynchronous Lua callbacks and MCP worker threads all reach this hub off the UI thread;
     * rendering the overlay directly there threw CalledFromWrongThreadException after the
     * history entry was added, which looked like a Toast-only print in the open console.
     */
    private static void dispatch(final LogEntry entry) {
        Handler handler = mainHandler;
        if (handler != null && Looper.myLooper() != Looper.getMainLooper()) {
            try {
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        dispatchOnMain(entry);
                    }
                });
            } catch (Throwable t) {
                Log.w(TAG, "console dispatch failed", t);
            }
            return;
        }
        dispatchOnMain(entry);
    }

    private static void dispatchOnMain(LogEntry entry) {
        try {
            ConsoleOverlay overlay = active;
            if (overlay != null) {
                overlay.add(entry, true);
                return;
            }
            synchronized (pending) {
                pending.add(entry);
                while (pending.size() > MAX_PENDING) {
                    pending.remove(0);
                }
            }
        } catch (Throwable t) {
            Log.w(TAG, "console update failed", t);
        }
    }

    public static void onLuaHookInstalled() {
        logSystem("Lua 钩子已安装 (print / error / assert)");
    }

    public static String getCurrentRunId() {
        return currentRunId;
    }

    public static void setCurrentRunId(String runId) {
        currentRunId = runId == null ? "" : runId;
    }

    /** Adds a system message to the same history used by runtime_log (used for run markers). */
    public static void addSystemMarker(String message) {
        logSystem(message);
    }

    /** Returns up to {@code limit} captured entries, oldest first. */
    public static List<LogEntry> historySnapshot(int limit, boolean errorsOnly, String runId) {
        List<LogEntry> result = new ArrayList<>();
        String wantedRun = runId == null ? "" : runId;
        synchronized (history) {
            for (int i = history.size() - 1; i >= 0 && result.size() < limit; i--) {
                LogEntry entry = history.get(i);
                if ((!errorsOnly || entry.error)
                        && (wantedRun.isEmpty() || wantedRun.equals(entry.runId))) {
                    result.add(entry);
                }
            }
        }
        Collections.reverse(result);
        return result;
    }

    /** Clears all of the MCP-captured history, or only one run batch. Returns removed count. */
    public static int clearHistory(String runId) {
        String wantedRun = runId == null ? "" : runId;
        int cleared = 0;
        synchronized (history) {
            for (int i = history.size() - 1; i >= 0; i--) {
                if (wantedRun.isEmpty() || wantedRun.equals(history.get(i).runId)) {
                    history.remove(i);
                    cleared++;
                }
            }
        }
        synchronized (pending) {
            for (int i = pending.size() - 1; i >= 0; i--) {
                if (wantedRun.isEmpty() || wantedRun.equals(pending.get(i).runId)) {
                    pending.remove(i);
                }
            }
        }
        return cleared;
    }
}
