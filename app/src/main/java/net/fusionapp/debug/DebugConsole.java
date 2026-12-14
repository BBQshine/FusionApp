package net.fusionapp.debug;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/**
 * Hub for the preview-only debug console.
 *
 * <p>The console is installed from {@code CoreTemplateProvider} (IDE process only) and attaches
 * itself to {@code net.fusionapp.core.FusionActivity}, which is the activity used by the IDE when
 * it runs a project preview. Packaged apps use a different dex (the template engine) which does
 * not contain these classes, so the console never ships with user builds.</p>
 */
public final class DebugConsole {

    private static final String TAG = "FA2Debug";
    private static final String PREVIEW_ACTIVITY = "net.fusionapp.core.FusionActivity";
    private static final int MAX_PENDING = 2000;

    private static final List<LogEntry> pending = new ArrayList<>();
    private static ConsoleOverlay active;
    private static boolean installed;
    private static volatile long lastErrorCapturedAt;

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
        ((Application) app).registerActivityLifecycleCallbacks(
                new Application.ActivityLifecycleCallbacks() {
                    @Override
                    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
                        if (PREVIEW_ACTIVITY.equals(activity.getClass().getName())) {
                            attach(activity);
                        }
                    }

                    @Override
                    public void onActivityStarted(Activity activity) {
                    }

                    @Override
                    public void onActivityResumed(Activity activity) {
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
                        if (active != null && active.activity() == activity) {
                            detach();
                        }
                    }
                });
    }

    private static void attach(Activity activity) {
        try {
            if (active != null && active.activity() != activity) {
                detach();
            }
            ConsoleOverlay overlay = new ConsoleOverlay(activity);
            active = overlay;
            overlay.addFirstSystem("调试控制台已启用（仅测试运行时显示）");
            synchronized (pending) {
                for (LogEntry entry : pending) {
                    overlay.add(entry, false);
                }
                pending.clear();
            }
            overlay.attachToWindow();
            overlay.render();
            Log.d(TAG, "debug console attached to " + activity.getClass().getName());
        } catch (Throwable t) {
            Log.w(TAG, "attach failed", t);
        }
    }

    private static void detach() {
        ConsoleOverlay overlay = active;
        active = null;
        if (overlay != null) {
            try {
                overlay.detachFromWindow();
            } catch (Throwable ignored) {
            }
        }
    }

    public static void logLua(boolean error, String message) {
        if (error) {
            lastErrorCapturedAt = SystemClock.uptimeMillis();
        }
        log(false, error, message);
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
                    system ? LogEntry.SOURCE_SYSTEM : LogEntry.SOURCE_LUA, error, text);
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
            // Console bookkeeping must never break the Lua VM or the preview.
            Log.w(TAG, "log failed", t);
        }
    }

    public static void onLuaHookInstalled() {
        logSystem("Lua 钩子已安装 (print / error / assert)");
    }
}
