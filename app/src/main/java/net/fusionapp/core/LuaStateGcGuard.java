package net.fusionapp.core;

import android.util.Log;

import com.androlua.LuaGcable;
import com.luajava.LuaState;

/**
 * Safe cleanup bridge for net.fusionapp.core.h's lifecycle observer.
 *
 * A FusionActivity creates h before its loader/Lua environment is ready. If
 * initialization fails or is skipped, h's LuaState field is still null, yet
 * the Lifecycle observer is already registered and ON_DESTROY unconditionally
 * called j.gc(2, 1). That crashed the whole app during Activity preDestroyed.
 *
 * These helpers keep the original cleanup sequence but make a missing/partly
 * initialized runtime a successful no-op for Lua cleanup.
 */
public final class LuaStateGcGuard {

    private static final String TAG = "fa2";

    private LuaStateGcGuard() {
    }

    public static int gcIfPresent(LuaState state, int what, int arg) {
        if (state == null) {
            return 0;
        }
        try {
            return state.gc(what, arg);
        } catch (Throwable error) {
            Log.w(TAG, "skip Lua GC during destroy", error);
            return 0;
        }
    }

    public static void gcGcableIfPresent(LuaGcable gcable) {
        if (gcable == null) {
            return;
        }
        try {
            if (!gcable.isGc()) {
                gcable.gc();
            }
        } catch (Throwable error) {
            Log.w(TAG, "skip object GC during destroy", error);
        }
    }
}
