package com.luajava;

import android.util.Log;

import com.androlua.LuaContext;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;

/**
 * Lua-backed Java proxy handler, restored from fusionapp-libs.jar (formerly
 * com.luajava.LuaInvocationHandler). LuaCallbackFallback.fallback(returnType, args)
 * is called directly in the exception path, replacing PatchLuaCallbackFallback.
 */
public class LuaInvocationHandler implements InvocationHandler {

    private static final ArrayList<LuaObject> c = new ArrayList<>();
    private final LuaContext a;
    private final LuaObject b;

    public LuaInvocationHandler(LuaObject luaObject) {
        this.b = luaObject;
        c.add(luaObject);
        this.a = luaObject.getLuaState().getContext();
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) {
        StringBuilder log = new StringBuilder();
        log.append("invoke: ").append(this.b).append(";").append(method).append(";")
                .append(Arrays.toString(args));
        Log.i("LuaInvocationHandler", log.toString());
        LuaState luaState = this.b.b;
        synchronized (luaState) {
            String name = method.getName();
            LuaObject function = this.b.isFunction() ? this.b : this.b.getField(name);
            Class<?> returnType = method.getReturnType();
            if (function.isNil()) {
                if (returnType == Boolean.TYPE) {
                    return Boolean.FALSE;
                }
                if (!returnType.equals(Boolean.class)) {
                    if (returnType.isPrimitive()) {
                        return 0;
                    }
                    if (Number.class.isAssignableFrom(returnType)) {
                        return 0;
                    }
                    return null;
                }
                return Boolean.FALSE;
            }
            Object result = null;
            try {
                if (!returnType.equals(Void.class) && !returnType.equals(Void.TYPE)) {
                    result = function.call(args);
                    if (result instanceof Double) {
                        result = LuaState.convertLuaNumber((Double) result, returnType);
                    }
                } else {
                    function.call(args);
                }
            } catch (Exception error) {
                this.a.sendError(name, error);
                result = LuaCallbackFallback.fallback(returnType, args);
            }
            if (result != null) {
                return result;
            }
            if (returnType == Boolean.TYPE) {
                return Boolean.FALSE;
            }
            if (!returnType.equals(Boolean.class)) {
                if (returnType.isPrimitive()) {
                    return 0;
                }
                if (Number.class.isAssignableFrom(returnType)) {
                    return 0;
                }
                return result;
            }
            return Boolean.FALSE;
        }
    }

}
