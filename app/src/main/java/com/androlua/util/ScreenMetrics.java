package com.androlua.util;

import android.app.Activity;
import android.util.DisplayMetrics;
import android.view.Display;

/* loaded from: classes.dex */
public class ScreenMetrics {
    private static int deviceScreenDensity;
    private static int deviceScreenHeight;
    private static int deviceScreenWidth;
    private static Display display;
    private static boolean initialized;
    private int mDesignHeight;
    private int mDesignWidth;

    public ScreenMetrics(int i2, int i3) {
        this.mDesignWidth = i2;
        this.mDesignHeight = i3;
    }

    public static int getDeviceScreenDensity() {
        return deviceScreenDensity;
    }

    public static int getDeviceScreenHeight() {
        return deviceScreenHeight;
    }

    public static int getDeviceScreenWidth() {
        return deviceScreenWidth;
    }

    public static void initIfNeeded(Activity activity) {
        if (initialized) {
            return;
        }
        DisplayMetrics displayMetrics = new DisplayMetrics();
        activity.getWindowManager().getDefaultDisplay().getRealMetrics(displayMetrics);
        deviceScreenHeight = displayMetrics.heightPixels;
        deviceScreenWidth = displayMetrics.widthPixels;
        deviceScreenDensity = displayMetrics.densityDpi;
        display = activity.getWindowManager().getDefaultDisplay();
        initialized = true;
    }

    public static int rescaleX(int i2, int i3) {
        return (i3 == 0 || !initialized) ? i2 : (i2 * i3) / deviceScreenWidth;
    }

    public static int rescaleY(int i2, int i3) {
        return (i3 == 0 || !initialized) ? i2 : (i2 * i3) / deviceScreenHeight;
    }

    public static int scaleX(int i2, int i3) {
        return (i3 == 0 || !initialized) ? i2 : (i2 * deviceScreenWidth) / i3;
    }

    public static int scaleY(int i2, int i3) {
        return (i3 == 0 || !initialized) ? i2 : (i2 * deviceScreenHeight) / i3;
    }

    public void setDesignHeight(int i2) {
        this.mDesignHeight = i2;
    }

    public void setDesignWidth(int i2) {
        this.mDesignWidth = i2;
    }

    public void setScreenMetrics(int i2, int i3) {
        this.mDesignWidth = i2;
        this.mDesignHeight = i3;
    }

    public int rescaleX(int i2) {
        return rescaleX(i2, this.mDesignWidth);
    }

    public int rescaleY(int i2) {
        return rescaleY(i2, this.mDesignHeight);
    }

    public int scaleX(int i2) {
        return scaleX(i2, this.mDesignWidth);
    }

    public int scaleY(int i2) {
        return scaleY(i2, this.mDesignHeight);
    }

    public ScreenMetrics() {
    }
}
