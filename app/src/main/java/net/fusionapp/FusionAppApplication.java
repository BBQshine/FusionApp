package net.fusionapp;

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
        // Dark/light use an explicit AppCompat mode; "follow system" (-1) keeps the
        // FOLLOW_SYSTEM delegate so system night-mode changes apply while running.
        j.a.h();
        // Material You is opt-in (md3_dynamic_color=false by default) and
        // Android 12+ only. The helper mirrors the dynamic role colors onto the
        // md3_* resources as well as applying the correct dark/light overlay;
        // the embedded preview engine (net.fusionapp.core.*) is excluded so a
        // project's theme JSON stays authoritative.
        net.fusionapp.core.ui.IdeDynamicColors.install(this);
    }
}
