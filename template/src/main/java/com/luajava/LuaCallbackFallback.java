package com.luajava;

/**
 * Fallback used when a Lua-implemented Java interface method throws.
 *
 * <p>Some Android callbacks (notably {@code View.OnApplyWindowInsetsListener}) must return a
 * non-null object. If Lua code errors inside such a callback, returning null makes the framework
 * throw a NullPointerException (for example {@code WindowInsets.isConsumed()} on null). For the
 * insets callbacks, use the insets argument that was passed in when the Lua callback fails.</p>
 */
public final class LuaCallbackFallback {

    private LuaCallbackFallback() {
    }

    public static Object fallback(Class<?> returnType, Object args) {
        if (returnType == null || !(args instanceof Object[])) {
            return null;
        }
        String name = returnType.getName();
        if (!"android.view.WindowInsets".equals(name)
                && !"androidx.core.view.WindowInsetsCompat".equals(name)) {
            return null;
        }
        Object[] values = (Object[]) args;
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value != null && returnType.isInstance(value)) {
                return value;
            }
        }
        return null;
    }
}
