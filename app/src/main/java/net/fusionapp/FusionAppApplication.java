package net.fusionapp;

import androidx.appcompat.app.AppCompatDelegate;
import com.androlua.LuaApplication;
import net.fusionapp.crash.CrashHandler;
import net.fusionapp.g.j;
import net.fusionapp.mcp.McpActivityTracker;

/* compiled from: FusionAppApplication.kt */
/* loaded from: classes2.dex */
public final class FusionAppApplication extends LuaApplication {
    @Override // com.androlua.LuaApplication, android.app.Application
    public void onCreate() {
        // Must run before Lua states are created: targetSdk 34 otherwise blocks
        // luajava.bindClass/new/override access to non-SDK framework members.
        net.fusionapp.core.HiddenApiCompat.install();
        super.onCreate();
        net.fusionapp.ui.IdeEdgeToEdge.install(this);
        McpActivityTracker.install(this);
        net.fusionapp.update.AppUpdateCenter.install(this);
        CrashHandler.install(this);
        if (j.a.c(this)) {
            AppCompatDelegate.setDefaultNightMode(2);
        } else {
            AppCompatDelegate.setDefaultNightMode(1);
        }
    }
}
