package net.fusionapp.update;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.lang.ref.WeakReference;

/**
 * Checks GitHub Releases when the IDE home page resumes. A newer release is
 * offered once in a BottomSheetDialog; "skip this version" is persisted so the
 * same tag is not offered again. All network and parsing work is off the UI thread.
 */
public final class AppUpdateCenter implements Application.ActivityLifecycleCallbacks {

    private static final String TAG = "FusionUpdate";
    private static final long CHECK_INTERVAL_MS = 10 * 60 * 1000L;
    private static AppUpdateCenter instance;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Context appContext;
    private WeakReference<Activity> resumedHome;
    private boolean checking;
    private boolean dialogShowing;
    private UpdateInfo latest;
    private long lastAttemptRealtime;
    private String dismissedTag = "";

    private AppUpdateCenter(Context context) {
        appContext = context.getApplicationContext();
    }

    public static void install(Application application) {
        if (instance != null) {
            return;
        }
        instance = new AppUpdateCenter(application);
        application.registerActivityLifecycleCallbacks(instance);
    }

    private static boolean isHome(Activity activity) {
        return activity != null
                && "net.fusionapp.MainActivity".equals(activity.getClass().getName());
    }

    private Activity currentHome() {
        WeakReference<Activity> reference = resumedHome;
        return reference == null ? null : reference.get();
    }

    @Override
    public void onActivityResumed(final Activity activity) {
        if (!isHome(activity)) {
            return;
        }
        resumedHome = new WeakReference<>(activity);
        mainHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                maybeAutoCheck(activity);
            }
        }, 650L);
    }

    @Override
    public void onActivityPaused(Activity activity) {
        if (currentHome() == activity) {
            resumedHome = null;
        }
    }

    private void maybeAutoCheck(final Activity activity) {
        if (activity.isFinishing() || currentHome() != activity || dialogShowing) {
            return;
        }
        if (!UpdatePreferences.isAutoCheckEnabled(appContext)) {
            return;
        }
        long now = SystemClock.elapsedRealtime();
        if (lastAttemptRealtime > 0 && now - lastAttemptRealtime < CHECK_INTERVAL_MS) {
            if (latest != null) {
                maybeShow(activity, latest);
            }
            return;
        }
        if (checking) {
            return;
        }
        checking = true;
        lastAttemptRealtime = now;
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                final UpdateInfo fetched;
                try {
                    fetched = GitHubUpdateClient.fetchLatest(appContext);
                } catch (final Throwable error) {
                    Log.w(TAG, "GitHub update check failed: " + error.getMessage());
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            checking = false;
                        }
                    });
                    return;
                }
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        checking = false;
                        int currentCode = UpdatePreferences.currentVersionCode(appContext);
                        String currentName = UpdatePreferences.currentVersionName(appContext);
                        boolean newer = fetched.isNewerThan(currentCode, currentName);
                        latest = newer ? fetched : null;
                        Log.i(TAG, "update check: current=" + currentName + "(" + currentCode
                                + ") latest=" + fetched.tagName + " newer=" + newer);
                        Activity home = currentHome();
                        if (newer && home == activity && !activity.isFinishing()) {
                            maybeShow(activity, fetched);
                        }
                    }
                });
            }
        }, "FusionUpdateCheck");
        thread.setDaemon(true);
        thread.start();
    }

    private void maybeShow(Activity activity, final UpdateInfo info) {
        if (dialogShowing || info == null) {
            return;
        }
        if (info.tagName.equals(UpdatePreferences.skippedTag(appContext))
                || info.tagName.equals(dismissedTag)) {
            return;
        }
        dialogShowing = true;
        final String shownTag = info.tagName;
        UpdateDialog.show(activity, info, new Runnable() {
            @Override
            public void run() {
                dialogShowing = false;
                dismissedTag = shownTag;
            }
        });
    }

    @Override
    public void onActivityCreated(Activity activity, Bundle savedInstanceState) {
    }

    @Override
    public void onActivityStarted(Activity activity) {
    }

    @Override
    public void onActivityStopped(Activity activity) {
    }

    @Override
    public void onActivitySaveInstanceState(Activity activity, Bundle outState) {
    }

    @Override
    public void onActivityDestroyed(Activity activity) {
        if (currentHome() == activity) {
            resumedHome = null;
        }
    }
}
