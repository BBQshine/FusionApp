package com.luajava;

import net.fusionapp.debug.DebugConsole;

/**
 * Lua state that installs the preview debug console hooks when the engine registers its globals.
 *
 * <p>Only created by the IDE build (see {@link LuaStateFactory}); the packaged app uses the
 * untouched engine dex, so it never hooks anything.</p>
 */
public class DebugLuaState extends LuaState {

    private boolean hookNotified;

    public DebugLuaState() {
        super();
    }

    boolean errorRaisedFromHook;

    /**
     * Runtime errors (nil call, nil field, bad argument...) surface here: the engine runs page
     * scripts and callbacks through {@code pcall}, so a non-zero status is exactly an uncaught
     * Lua error. The message handler (debug.traceback) already left the text on top of the stack;
     * read it without popping so the engine's own error reporting stays intact.
     *
     * <p>Explicit {@code error()}/{@code assert()} are already logged by the ConsoleFunction that
     * raised them, so the propagating copy is skipped to avoid a duplicate entry.</p>
     */
    @Override
    public synchronized int pcall(int nArgs, int nResults, int errFunc) {
        int status = super.pcall(nArgs, nResults, errFunc);
        boolean loggedAlready = errorRaisedFromHook;
        errorRaisedFromHook = false;
        if (status != 0 && !loggedAlready) {
            DebugConsole.logLua(true, readTopError(status));
        }
        return status;
    }

    /** Syntax/compile errors: the engine checks the load status and then reads the message. */
    @Override
    public synchronized int LloadFile(String path) {
        int status = super.LloadFile(path);
        if (status != 0) {
            DebugConsole.logLua(true, readTopError(status));
        }
        return status;
    }

    @Override
    public synchronized int LloadString(String code) {
        int status = super.LloadString(code);
        if (status != 0) {
            DebugConsole.logLua(true, readTopError(status));
        }
        return status;
    }

    @Override
    public synchronized int LloadBuffer(byte[] buffer, String name) {
        int status = super.LloadBuffer(buffer, name);
        if (status != 0) {
            DebugConsole.logLua(true, readTopError(status));
        }
        return status;
    }

    private String readTopError(int status) {
        try {
            if (isString(-1)) {
                return toString(-1);
            }
            return typeName(type(-1)) + ": " + toString(-1);
        } catch (Throwable t) {
            return "Lua error (status " + status + ")";
        }
    }

    @Override
    public synchronized void setGlobal(String name) {
        if ("print".equals(name)) {
            pushJavaFunction(new ConsoleFunction(this, "print"));
            super.setGlobal(name);
            if (!hookNotified) {
                hookNotified = true;
                // openLibs() already installed the native error/assert; wrap them once here so
                // explicit error()/assert() calls also reach the console.
                pushJavaFunction(new ConsoleFunction(this, "error"));
                super.setGlobal("error");
                pushJavaFunction(new ConsoleFunction(this, "assert"));
                super.setGlobal("assert");
                DebugConsole.onLuaHookInstalled();
            }
            return;
        }
        super.setGlobal(name);
    }

    private static String argumentText(LuaState state, int index) {
        String typeName = state.typeName(state.type(index));
        if ("userdata".equals(typeName)) {
            Object javaObject = state.toJavaObject(index);
            return javaObject == null ? "userdata" : String.valueOf(javaObject);
        }
        if ("boolean".equals(typeName)) {
            return state.toBoolean(index) ? "true" : "false";
        }
        if ("nil".equals(typeName) || "none".equals(typeName)) {
            return "nil";
        }
        String text = state.toString(index);
        return text == null ? typeName : text;
    }

    private static boolean isTruthy(LuaState state, int index) {
        int type = state.type(index);
        if (type == LUA_TNIL || type == LUA_TNONE) {
            return false;
        }
        if (type == LUA_TBOOLEAN) {
            return state.toBoolean(index);
        }
        return true;
    }

    private static void markHandled(LuaState state) {
        if (state instanceof DebugLuaState) {
            ((DebugLuaState) state).errorRaisedFromHook = true;
        }
    }

    private static final class ConsoleFunction extends JavaFunction {

        private final String name;

        ConsoleFunction(LuaState state, String name) {
            super(state);
            this.name = name;
        }

        @Override
        public int execute() {
            LuaState state = this.L;
            int top = state.getTop();
            if ("assert".equals(name)) {
                if (top >= 2 && isTruthy(state, 2)) {
                    for (int i = 2; i <= top; i++) {
                        state.pushValue(i);
                    }
                    return Math.max(0, top - 1);
                }
                String message = top >= 3 ? argumentText(state, 3) : "assertion failed!";
                DebugConsole.logLua(true, message);
                markHandled(state);
                state.pushString(message);
                state.error();
                return 1;
            }
            StringBuilder builder = new StringBuilder();
            for (int i = 2; i <= top; i++) {
                if (i > 2) {
                    builder.append('\t');
                }
                builder.append(argumentText(state, i));
            }
            String text = builder.toString();
            if ("error".equals(name)) {
                // Raise the original value so tables/numbers survive pcall, like native error().
                String shown = top >= 2 ? argumentText(state, 2) : "";
                DebugConsole.logLua(true, shown.isEmpty() ? "error" : shown);
                if (top >= 2) {
                    state.pushValue(2);
                } else {
                    state.pushString("");
                }
                markHandled(state);
                state.error();
                return 1;
            }
            DebugConsole.logLua(false, text);
            return 0;
        }
    }
}
