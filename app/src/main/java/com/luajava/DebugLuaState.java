package com.luajava;

import net.fusionapp.debug.DebugConsole;

/**
 * Lua state that installs the preview debug console hooks when the engine registers its
 * globals.
 *
 * <p>Only created by the IDE build (see {@link LuaStateFactory}); the packaged app uses the
 * untouched engine dex, so it never hooks anything.</p>
 *
 * <p>Only {@code print} is replaced by a Java function. {@code error}/{@code assert} are
 * wrapped by small Lua closures that log through a Java function and then call the original
 * native error function, so raising an error never long-jumps across a JNI frame (doing that
 * from Java was what made importing a missing class crash the preview).</p>
 */
public class DebugLuaState extends LuaState {

    private boolean hookNotified;

    /**
     * Lua side wrapper installed once after the standard libraries exist. It keeps the exact
     * native semantics (values and levels are forwarded) and only adds logging.
     */
    private static final String HOOK_LUA =
            "local oerror, oassert = error, assert\n" +
            "local log = __fa2_log_error\n" +
            "error = function(msg, level)\n" +
            "  if type(msg) == 'string' then log(msg) else log('error: ' .. tostring(msg)) end\n" +
            "  return oerror(msg, level)\n" +
            "end\n" +
            "assert = function(...)\n" +
            "  local n = select('#', ...)\n" +
            "  local ok = n > 0 and (...)\n" +
            "  if ok then return ... end\n" +
            "  local e = select(2, ...)\n" +
            "  if e == nil then e = 'assertion failed!' end\n" +
            "  if type(e) == 'string' then log(e) else log('assert: ' .. tostring(e)) end\n" +
            "  return oerror(e, 0)\n" +
            "end\n";

    public DebugLuaState() {
        super();
    }

    @Override
    public synchronized void close() {
        if (getPointer() != 0L) {
            super.close();
        }
    }

    /**
     * Runtime errors (nil call, nil field, bad argument...) surface here: the engine runs page
     * scripts and callbacks through {@code pcall}, so a non-zero status is exactly an uncaught
     * Lua error. The message handler (debug.traceback) already left the text on top of the stack;
     * read it without popping so the engine's own error reporting stays intact.
     */
    @Override
    public synchronized int pcall(int nArgs, int nResults, int errFunc) {
        int status = super.pcall(nArgs, nResults, errFunc);
        if (status != 0) {
            try {
                DebugConsole.logLua(true, readTopError(status));
            } catch (Throwable ignored) {
            }
        }
        return status;
    }

    /** Syntax/compile errors: the engine checks the load status and then reads the message. */
    @Override
    public synchronized int LloadFile(String path) {
        int status = super.LloadFile(path);
        if (status != 0) {
            try {
                DebugConsole.logLua(true, readTopError(status));
            } catch (Throwable ignored) {
            }
        }
        return status;
    }

    @Override
    public synchronized int LloadString(String code) {
        int status = super.LloadString(code);
        if (status != 0) {
            try {
                DebugConsole.logLua(true, readTopError(status));
            } catch (Throwable ignored) {
            }
        }
        return status;
    }

    @Override
    public synchronized int LloadBuffer(byte[] buffer, String name) {
        int status = super.LloadBuffer(buffer, name);
        if (status != 0) {
            try {
                DebugConsole.logLua(true, readTopError(status));
            } catch (Throwable ignored) {
            }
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
                int top = getTop();
                pushJavaFunction(new LogErrorFunction(this));
                super.setGlobal("__fa2_log_error");
                if (super.LloadString(HOOK_LUA) == 0) {
                    super.pcall(0, 0, 0);
                }
                setTop(top);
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

    /** Replacement for the global {@code print}; must never throw into the Lua VM. */
    private static final class ConsoleFunction extends JavaFunction {

        private final String name;

        ConsoleFunction(LuaState state, String name) {
            super(state);
            this.name = name;
        }

        @Override
        public int execute() {
            try {
                LuaState state = this.L;
                int top = state.getTop();
                StringBuilder builder = new StringBuilder();
                for (int i = 2; i <= top; i++) {
                    if (i > 2) {
                        builder.append('\t');
                    }
                    builder.append(argumentText(state, i));
                }
                String text = builder.toString();
                DebugConsole.logLua(false, text);
                DebugConsole.showPrintToast(text);
            } catch (Throwable ignored) {
            }
            return 0;
        }
    }

    /** Lua {@code error}/{@code assert} wrappers call this before raising the real error. */
    private static final class LogErrorFunction extends JavaFunction {

        LogErrorFunction(LuaState state) {
            super(state);
        }

        @Override
        public int execute() {
            try {
                LuaState state = this.L;
                if (state.getTop() >= 2) {
                    DebugConsole.logLua(true, argumentText(state, 2));
                }
            } catch (Throwable ignored) {
            }
            return 0;
        }
    }
}
