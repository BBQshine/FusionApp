package com.androlua.util;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.annotation.TargetApi;
import android.graphics.Path;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.ViewConfiguration;
import androidx.annotation.RequiresApi;

@RequiresApi(api = 24)
/* loaded from: classes.dex */
public class GlobalActionAutomator {
    private Handler mHandler;
    private ScreenMetrics mScreenMetrics;
    private AccessibilityService mService;

    @TargetApi(24)
    public GlobalActionAutomator(AccessibilityService accessibilityService, Handler handler) {
        this.mService = accessibilityService;
        this.mHandler = handler;
    }

    private boolean gesturesWithHandler(GestureDescription gestureDescription) {
        final VolatileDispose volatileDispose = new VolatileDispose();
        Log.i("GlobalActionAutomator", "dispatchGesture");
        return this.mService.dispatchGesture(gestureDescription, new AccessibilityService.GestureResultCallback() { // from class: com.androlua.util.GlobalActionAutomator.1
            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCancelled(GestureDescription gestureDescription2) {
                Log.i("GlobalActionAutomator", "onCancelled");
                volatileDispose.setAndNotify(Boolean.FALSE);
            }

            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCompleted(GestureDescription gestureDescription2) {
                Log.i("GlobalActionAutomator", "onCompleted");
                volatileDispose.setAndNotify(Boolean.TRUE);
            }
        }, this.mHandler);
    }

    private boolean gesturesWithoutHandler(GestureDescription gestureDescription) {
        prepareLooperIfNeeded();
        final VolatileBox volatileBox = new VolatileBox(Boolean.FALSE);
        this.mService.dispatchGesture(gestureDescription, new AccessibilityService.GestureResultCallback() { // from class: com.androlua.util.GlobalActionAutomator.2
            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCancelled(GestureDescription gestureDescription2) {
                volatileBox.set(Boolean.FALSE);
                GlobalActionAutomator.this.quitLoop();
            }

            @Override // android.accessibilityservice.AccessibilityService.GestureResultCallback
            public void onCompleted(GestureDescription gestureDescription2) {
                volatileBox.set(Boolean.TRUE);
                GlobalActionAutomator.this.quitLoop();
            }
        }, new Handler(Looper.myLooper()));
        Looper.loop();
        return ((Boolean) volatileBox.get()).booleanValue();
    }

    @TargetApi(16)
    private boolean performGlobalAction(int i2) {
        AccessibilityService accessibilityService = this.mService;
        if (accessibilityService == null) {
            return false;
        }
        return accessibilityService.performGlobalAction(i2);
    }

    private Path pointsToPath(int[][] iArr) {
        Path path = new Path();
        path.moveTo(scaleX(iArr[0][0]), scaleY(iArr[0][1]));
        for (int i2 = 1; i2 < iArr.length; i2++) {
            int[] iArr2 = iArr[i2];
            path.lineTo(scaleX(iArr2[0]), scaleY(iArr2[1]));
        }
        return path;
    }

    private void prepareLooperIfNeeded() {
        if (Looper.myLooper() == null) {
            Looper.prepare();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void quitLoop() {
        Looper myLooper = Looper.myLooper();
        if (myLooper != null) {
            myLooper.quit();
        }
    }

    private int scaleX(int i2) {
        ScreenMetrics screenMetrics = this.mScreenMetrics;
        return screenMetrics == null ? i2 : screenMetrics.scaleX(i2);
    }

    private int scaleY(int i2) {
        ScreenMetrics screenMetrics = this.mScreenMetrics;
        return screenMetrics == null ? i2 : screenMetrics.scaleY(i2);
    }

    public boolean back() {
        return performGlobalAction(1);
    }

    public boolean click(int i2, int i3) {
        return press(i2, i3, ViewConfiguration.getTapTimeout());
    }

    public boolean gesture(long j2, long j3, Path path) {
        return gestures(new GestureDescription.StrokeDescription(path, j2, j3));
    }

    public void gestureAsync(long j2, long j3, int[]... iArr) {
        gesturesAsync(new GestureDescription.StrokeDescription(pointsToPath(iArr), j2, j3));
    }

    public boolean gestures(GestureDescription.StrokeDescription... strokeDescriptionArr) {
        if (this.mService == null) {
            return false;
        }
        GestureDescription.Builder builder = new GestureDescription.Builder();
        for (GestureDescription.StrokeDescription strokeDescription : strokeDescriptionArr) {
            builder.addStroke(strokeDescription);
        }
        return this.mHandler == null ? gesturesWithoutHandler(builder.build()) : gesturesWithHandler(builder.build());
    }

    public void gesturesAsync(GestureDescription.StrokeDescription... strokeDescriptionArr) {
        if (this.mService == null) {
            return;
        }
        GestureDescription.Builder builder = new GestureDescription.Builder();
        for (GestureDescription.StrokeDescription strokeDescription : strokeDescriptionArr) {
            builder.addStroke(strokeDescription);
        }
        this.mService.dispatchGesture(builder.build(), null, null);
    }

    public boolean home() {
        return performGlobalAction(2);
    }

    public boolean longClick(int i2, int i3) {
        return gesture(0L, ViewConfiguration.getLongPressTimeout() + 200, new int[]{i2, i3});
    }

    public boolean notifications() {
        return performGlobalAction(4);
    }

    public boolean powerDialog() {
        return performGlobalAction(6);
    }

    public boolean press(int i2, int i3, int i4) {
        return gesture(0L, i4, new int[]{i2, i3});
    }

    public boolean quickSettings() {
        return performGlobalAction(5);
    }

    public boolean recents() {
        return performGlobalAction(3);
    }

    public void setScreenMetrics(ScreenMetrics screenMetrics) {
        this.mScreenMetrics = screenMetrics;
    }

    public void setService(AccessibilityService accessibilityService) {
        this.mService = accessibilityService;
    }

    public boolean splitScreen() {
        return performGlobalAction(7);
    }

    public boolean swipe(int i2, int i3, int i4, int i5, int i6) {
        return gesture(0L, i6, new int[]{i2, i3}, new int[]{i4, i5});
    }

    public boolean gesture(long j2, long j3, int[]... iArr) {
        return gestures(new GestureDescription.StrokeDescription(pointsToPath(iArr), j2, j3));
    }
}
