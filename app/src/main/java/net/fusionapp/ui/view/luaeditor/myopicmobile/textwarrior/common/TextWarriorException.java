package net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common;

import android.util.Log;

/* loaded from: classes2.dex */
public class TextWarriorException extends Exception {
    private static final long serialVersionUID = -8393914265675038931L;

    public static void a(boolean z, String str) {
        if (z) {
            return;
        }
        System.err.print("TextWarrior assertion failed: ");
        System.err.println(str);
        Log.i("lua", str);
    }

    public static void b(String str) {
        a(false, str);
    }
}
