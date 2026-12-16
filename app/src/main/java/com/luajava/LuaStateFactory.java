package com.luajava;

import java.util.HashMap;
import java.util.Map;

/**
 * Replacement for the engine's state factory (the jar copy is dropped at build time).
 *
 * <p>New states are created as {@link DebugLuaState} so the preview debug console can hook the
 * print/error/assert globals. Everything else behaves exactly like the original factory.</p>
 */
public final class LuaStateFactory {

    private static final Map<Long, LuaState> states = new HashMap<>();

    private LuaStateFactory() {
    }

    public static synchronized LuaState getExistingState(long pointer) {
        LuaState state = states.get(pointer);
        if (state == null) {
            state = new LuaState(pointer);
            states.put(pointer, state);
        }
        return state;
    }

    public static synchronized long insertLuaState(LuaState state) {
        states.put(state.getPointer(), state);
        return state.getPointer();
    }

    public static synchronized LuaState newLuaState() {
        LuaState state = new DebugLuaState();
        states.put(state.getPointer(), state);
        return state;
    }

    /** Creates a state without the preview debug console hooks (used by MCP test tools). */
    public static synchronized LuaState newPlainLuaState() {
        LuaState state = new PlainLuaState();
        states.put(state.getPointer(), state);
        return state;
    }

    public static synchronized void removeLuaState(long pointer) {
        states.put(pointer, null);
    }
}
