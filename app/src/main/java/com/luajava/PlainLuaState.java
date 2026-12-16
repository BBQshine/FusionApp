package com.luajava;

/**
 * A Lua state without the preview console hooks.
 *
 * <p>Used by the MCP Lua tools so test code never pollutes the preview debug console. The
 * instance is registered by {@link LuaStateFactory#newPlainLuaState()}.</p>
 */
public class PlainLuaState extends LuaState {

    public PlainLuaState() {
        super();
    }

    /**
     * LuaState.close() sets the native pointer to 0 but its inherited finalizer still calls
     * close(), which would pass 0 into native _close and crash during finalization. Guards the
     * second close for MCP test states that are explicitly released.
     */
    @Override
    public synchronized void close() {
        if (getPointer() != 0L) {
            super.close();
        }
    }
}
