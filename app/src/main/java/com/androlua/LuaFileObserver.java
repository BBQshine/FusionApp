package com.androlua;

import android.os.FileObserver;

/* loaded from: classes.dex */
public class LuaFileObserver extends FileObserver {
    private OnEventListener mOnEventListener;

    public interface OnEventListener {
        void onEvent(int i2, String str);
    }

    public LuaFileObserver(String str) {
        super(str);
    }

    @Override // android.os.FileObserver
    public void onEvent(int i2, String str) {
        OnEventListener onEventListener = this.mOnEventListener;
        if (onEventListener != null) {
            onEventListener.onEvent(i2, str);
        }
    }

    public void setOnEventListener(OnEventListener onEventListener) {
        this.mOnEventListener = onEventListener;
    }

    public LuaFileObserver(String str, int i2) {
        super(str, i2);
    }
}
