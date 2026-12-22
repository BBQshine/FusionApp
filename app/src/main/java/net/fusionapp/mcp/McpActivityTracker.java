package net.fusionapp.mcp;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.os.SystemClock;

import net.fusionapp.editor.ui.activity.EditorActivity;

import java.lang.ref.WeakReference;

/**
 * Tracks the resumed activity for MCP tools that need an Activity (editor state, build/preview,
 * window screenshot). Uses weak references so finished activities do not leak.
 */
public final class McpActivityTracker {

    private static final String MAIN_ACTIVITY = "net.fusionapp.MainActivity";
    private static boolean installed;
    private static WeakReference<Activity> resumed;
    private static volatile WeakReference<Activity> mainActivity;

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
                trackMainActivity(activity);
            }

            @Override
            public void onActivityStarted(Activity activity) {
                McpAutoStart.onActivityStarted(activity);
            }

            @Override
            public void onActivityResumed(Activity activity) {
                resumed = new WeakReference<>(activity);
                trackMainActivity(activity);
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
                McpAutoStart.onActivityStopped(activity);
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
                Activity main = getMainActivity();
                if (main == activity) {
                    mainActivity = null;
                }
            }
        });
    }

    private static void trackMainActivity(Activity activity) {
        if (activity != null && MAIN_ACTIVITY.equals(activity.getClass().getName())) {
            mainActivity = new WeakReference<>(activity);
        }
    }

    public static Activity getResumedActivity() {
        WeakReference<Activity> reference = resumed;
        return reference == null ? null : reference.get();
    }

    /** Returns the most recently created MainActivity, even if it is paused behind another page. */
    public static Activity getMainActivity() {
        WeakReference<Activity> reference = mainActivity;
        return reference == null ? null : reference.get();
    }

    /**
     * AI file edits must happen while the project editor page is closed.
     * Otherwise the editor's onPause/onStop auto-save can write its stale
     * in-memory buffer over the MCP edit. Finish the resumed EditorActivity,
     * wait until it is destroyed (so its final save completed), then wait for
     * the IDE screen underneath to become resumed again. That screen is
     * normally MainActivity, but may be McpSettingsActivity when MCP was
     * enabled from 我的 → MCP 服务 before opening a project.
     *
     * @return true when an EditorActivity was closed and another IDE activity
     * resumed; false when no EditorActivity was resumed.
     */
    public static boolean leaveEditorForAiEdit() {
        Activity current = getResumedActivity();
        if (!(current instanceof EditorActivity)
                || current.isFinishing() || current.isDestroyed()) {
            return false;
        }
        final EditorActivity editor = (EditorActivity) current;
        editor.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                if (!editor.isFinishing() && !editor.isDestroyed()) {
                    editor.finish();
                }
            }
        });
        long destroyDeadline = SystemClock.uptimeMillis() + 5000L;
        while (!editor.isDestroyed() && SystemClock.uptimeMillis() < destroyDeadline) {
            SystemClock.sleep(30L);
        }
        if (!editor.isDestroyed()) {
            throw new IllegalStateException("AI 修改前无法退出项目页，请稍后重试");
        }
        long mainDeadline = SystemClock.uptimeMillis() + 3000L;
        while (SystemClock.uptimeMillis() < mainDeadline) {
            Activity resumed = getResumedActivity();
            if (resumed != null && !resumed.isFinishing() && !resumed.isDestroyed()
                    && !(resumed instanceof EditorActivity)) {
                return true;
            }
            SystemClock.sleep(30L);
        }
        throw new IllegalStateException("项目页已关闭，但 IDE 未返回可操作页面");
    }
}
