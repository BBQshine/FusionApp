package com.luajava;

import java.io.Serializable;
import java.lang.reflect.Array;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.StringTokenizer;

/* loaded from: classes.dex */
public class LuaObject implements Serializable {
    protected int a;
    protected final LuaState b;

    protected LuaObject(LuaObject luaObject, LuaObject luaObject2) {
        if (luaObject.getLuaState() != luaObject2.getLuaState()) {
            throw new LuaException("LuaStates must be the same!");
        }
        synchronized (luaObject.getLuaState()) {
            if (!luaObject.isTable() && !luaObject.isUserdata()) {
                throw new LuaException("Object parent should be a table or userdata .");
            }
            LuaState luaState = luaObject.getLuaState();
            this.b = luaState;
            luaObject.push();
            luaObject2.push();
            luaState.getTable(-2);
            luaState.remove(-2);
            a(-1);
            luaState.pop(1);
        }
    }

    protected LuaObject(LuaObject luaObject, Number number) {
        synchronized (luaObject.getLuaState()) {
            LuaState luaState = luaObject.getLuaState();
            this.b = luaState;
            if (!luaObject.isTable() && !luaObject.isUserdata()) {
                throw new LuaException("Object parent should be a table or userdata .");
            }
            luaObject.push();
            luaState.pushNumber(number.doubleValue());
            luaState.getTable(-2);
            luaState.remove(-2);
            a(-1);
            luaState.pop(1);
        }
    }

    protected LuaObject(LuaObject luaObject, String str) {
        synchronized (luaObject.getLuaState()) {
            LuaState luaState = luaObject.getLuaState();
            this.b = luaState;
            if (!luaObject.isTable() && !luaObject.isUserdata()) {
                throw new LuaException("Object parent should be a table or userdata .");
            }
            luaObject.push();
            luaState.pushString(str);
            luaState.getTable(-2);
            luaState.remove(-2);
            a(-1);
            luaState.pop(1);
        }
    }

    protected LuaObject(LuaState luaState) {
        this.b = luaState;
    }

    protected LuaObject(LuaState luaState, int i2) {
        synchronized (luaState) {
            this.b = luaState;
            a(i2);
        }
    }

    protected LuaObject(LuaState luaState, String str) {
        synchronized (luaState) {
            this.b = luaState;
            luaState.getGlobal(str);
            a(-1);
            luaState.pop(1);
        }
    }

    public LuaObject _call(Object... objArr) {
        return _call_aux(objArr, 1)[0];
    }

    public LuaObject[] _call_aux(Object[] objArr, int i2) {
        int i3;
        LuaObject[] luaObjectArr;
        String str;
        StringBuilder sb;
        String str2;
        synchronized (this.b) {
            if (!isFunction() && !isTable() && !isUserdata()) {
                throw new LuaException("Invalid object. Not a function, table or userdata .");
            }
            int top = this.b.getTop();
            push();
            if (objArr != null) {
                for (Object obj : objArr) {
                    this.b.pushObjectValue(obj);
                }
            } else {
                i3 = 0;
            }
            int pcall = this.b.pcall(i3, i2, 0);
            if (pcall != 0) {
                if (this.b.isString(-1)) {
                    str = this.b.toString(-1);
                    this.b.pop(1);
                } else {
                    str = "";
                }
                if (pcall == 2) {
                    sb = new StringBuilder();
                    sb.append("Runtime error. ");
                    sb.append(str);
                } else if (pcall == 4) {
                    sb = new StringBuilder();
                    sb.append("Memory allocation error. ");
                    sb.append(str);
                } else {
                    if (pcall != 6) {
                        str2 = "Lua Error code " + pcall + ". " + str;
                        throw new LuaException(str2);
                    }
                    sb = new StringBuilder();
                    sb.append("Error while running the error handler function. ");
                    sb.append(str);
                }
                str2 = sb.toString();
                throw new LuaException(str2);
            }
            if (i2 == -1) {
                i2 = this.b.getTop() - top;
            }
            if (this.b.getTop() - top < i2) {
                throw new LuaException("Invalid Number of Results .");
            }
            luaObjectArr = new LuaObject[i2];
            while (i2 > 0) {
                luaObjectArr[i2 - 1] = this.b.getLuaObject(-1);
                this.b.pop(1);
                i2--;
            }
        }
        return luaObjectArr;
    }

    protected void a(int i2) {
        synchronized (this.b) {
            this.b.pushValue(i2);
            this.a = this.b.Lref(LuaState.LUA_REGISTRYINDEX);
        }
    }

    public Object[] asArray() {
        Object[] objArr;
        synchronized (this.b) {
            if (!isTable()) {
                throw new LuaException("Invalid object. Not a table .");
            }
            push();
            int objLen = this.b.objLen(-1);
            Object newInstance = Array.newInstance((Class<?>) Object.class, objLen);
            for (int i2 = 1; i2 <= objLen; i2++) {
                this.b.pushInteger(i2);
                this.b.getTable(-2);
                try {
                    Array.set(newInstance, i2 - 1, this.b.toJavaObject(-1));
                } catch (LuaException unused) {
                }
                this.b.pop(1);
            }
            this.b.pop(1);
            objArr = (Object[]) newInstance;
        }
        return objArr;
    }

    public Map asMap(LuaState luaState, Class<?> cls, int i2) {
        HashMap hashMap;
        synchronized (luaState) {
            if (!isTable()) {
                throw new LuaException("Invalid object. Not a table .");
            }
            hashMap = new HashMap();
            push();
            luaState.pushNil();
            while (luaState.next(i2) != 0) {
                try {
                    hashMap.put(luaState.toJavaObject(-2), luaState.toJavaObject(-1));
                } catch (LuaException unused) {
                }
                luaState.pop(1);
            }
            luaState.pop(1);
        }
        return hashMap;
    }

    public Object call(Object... objArr) {
        return call_aux(objArr, 1)[0];
    }

    public Object[] call_aux(Object[] objArr, int i2) {
        Object[] objArr2;
        String str;
        StringBuilder sb;
        String str2;
        synchronized (this.b) {
            if (!isFunction() && !isTable() && !isUserdata()) {
                throw new LuaException("Invalid object. Not a function, table or userdata .");
            }
            int top = this.b.getTop();
            push();
            this.b.getGlobal("debug");
            this.b.getField(-1, "traceback");
            this.b.remove(-2);
            this.b.insert(-2);
            int i3 = 0;
            if (objArr != null) {
                int length = objArr.length;
                while (i3 < length) {
                    this.b.pushObjectValue(objArr[i3]);
                    i3++;
                }
                i3 = length;
            }
            int pcall = this.b.pcall(i3, i2, (-2) - i3);
            if (pcall != 0) {
                if (this.b.isString(-1)) {
                    str = this.b.toString(-1);
                    this.b.pop(1);
                } else {
                    str = "";
                }
                if (pcall == 2) {
                    sb = new StringBuilder();
                    sb.append("Runtime error. ");
                    sb.append(str);
                } else if (pcall == 4) {
                    sb = new StringBuilder();
                    sb.append("Memory allocation error. ");
                    sb.append(str);
                } else {
                    if (pcall != 6) {
                        str2 = "Lua Error code " + pcall + ". " + str;
                        throw new LuaException(str2);
                    }
                    sb = new StringBuilder();
                    sb.append("Error while running the error handler function. ");
                    sb.append(str);
                }
                str2 = sb.toString();
                throw new LuaException(str2);
            }
            if (i2 == -1) {
                i2 = this.b.getTop() - top;
            }
            if (this.b.getTop() - top < i2) {
                throw new LuaException("Invalid Number of Results .");
            }
            objArr2 = new Object[i2];
            while (i2 > 0) {
                objArr2[i2 - 1] = this.b.toJavaObject(-1);
                this.b.pop(1);
                i2--;
            }
        }
        return objArr2;
    }

    public Object createProxy(Class cls) {
        Object newProxyInstance;
        synchronized (this.b) {
            if (!isTable() && !isFunction()) {
                throw new LuaException("Invalid Object. Must be Table or Function.");
            }
            if (isFunction() && cls.getMethods().length != 1) {
                throw new LuaException("Invalid Object. Must be a interface Method of Function.");
            }
            if (isTable() && getTable().isList()) {
                throw new LuaException("Invalid Object. Must be Table is Not Array.");
            }
            newProxyInstance = Proxy.newProxyInstance(cls.getClassLoader(), new Class[]{cls}, new LuaInvocationHandler(this));
        }
        return newProxyInstance;
    }

    public Object createProxy(String str) {
        Object newProxyInstance;
        synchronized (this.b) {
            if (!isTable()) {
                throw new LuaException("Invalid Object. Must be Table.");
            }
            StringTokenizer stringTokenizer = new StringTokenizer(str, ",");
            Class[] clsArr = new Class[stringTokenizer.countTokens()];
            int i2 = 0;
            while (stringTokenizer.hasMoreTokens()) {
                clsArr[i2] = Class.forName(stringTokenizer.nextToken());
                i2++;
            }
            newProxyInstance = Proxy.newProxyInstance(getClass().getClassLoader(), clsArr, new LuaInvocationHandler(this));
        }
        return newProxyInstance;
    }

    public byte[] dump() {
        byte[] dump;
        synchronized (this.b) {
            if (!isFunction()) {
                throw new LuaException("Invalid object. Not a function .");
            }
            push();
            dump = this.b.dump(-1);
            this.b.pop(1);
        }
        return dump;
    }

    protected void finalize() {
        try {
            synchronized (this.b) {
                if (this.b.getPointer() != 0) {
                    this.b.LunRef(LuaState.LUA_REGISTRYINDEX, this.a);
                }
            }
        } catch (Throwable unused) {
            System.err.println("Unable to release object " + this.a);
        }
    }

    public boolean getBoolean() {
        boolean z;
        synchronized (this.b) {
            push();
            z = this.b.toBoolean(-1);
            this.b.pop(1);
        }
        return z;
    }

    public LuaObject getField(String str) {
        return this.b.getLuaObject(this, str);
    }

    public LuaFunction<?> getFunction() {
        LuaFunction<?> luaFunction;
        synchronized (this.b) {
            push();
            luaFunction = new LuaFunction<>(this.b, -1);
            this.b.pop(1);
        }
        return luaFunction;
    }

    public LuaObject getI(long j2) {
        return this.b.getLuaObject(this, Long.valueOf(j2));
    }

    public long getInteger() {
        long integer;
        synchronized (this.b) {
            push();
            integer = this.b.toInteger(-1);
            this.b.pop(1);
        }
        return integer;
    }

    public LuaState getLuaState() {
        return this.b;
    }

    public double getNumber() {
        double number;
        synchronized (this.b) {
            push();
            number = this.b.toNumber(-1);
            this.b.pop(1);
        }
        return number;
    }

    public Object getObject() {
        Object objectFromUserdata;
        synchronized (this.b) {
            push();
            objectFromUserdata = this.b.getObjectFromUserdata(-1);
            this.b.pop(1);
        }
        return objectFromUserdata;
    }

    public String getString() {
        String luaState;
        synchronized (this.b) {
            push();
            luaState = this.b.toString(-1);
            this.b.pop(1);
        }
        return luaState;
    }

    public LuaTable<?, ?> getTable() {
        LuaTable<?, ?> luaTable;
        synchronized (this.b) {
            push();
            luaTable = new LuaTable<>(this.b, -1);
            this.b.pop(1);
        }
        return luaTable;
    }

    public boolean isBoolean() {
        boolean isBoolean;
        synchronized (this.b) {
            push();
            isBoolean = this.b.isBoolean(-1);
            this.b.pop(1);
        }
        return isBoolean;
    }

    public boolean isFunction() {
        boolean isFunction;
        synchronized (this.b) {
            push();
            isFunction = this.b.isFunction(-1);
            this.b.pop(1);
        }
        return isFunction;
    }

    public boolean isInteger() {
        boolean isInteger;
        synchronized (this.b) {
            push();
            isInteger = this.b.isInteger(-1);
            this.b.pop(1);
        }
        return isInteger;
    }

    public boolean isJavaFunction() {
        boolean isJavaFunction;
        synchronized (this.b) {
            push();
            isJavaFunction = this.b.isJavaFunction(-1);
            this.b.pop(1);
        }
        return isJavaFunction;
    }

    public boolean isJavaObject() {
        boolean isObject;
        synchronized (this.b) {
            push();
            isObject = this.b.isObject(-1);
            this.b.pop(1);
        }
        return isObject;
    }

    public boolean isNil() {
        boolean isNil;
        synchronized (this.b) {
            push();
            isNil = this.b.isNil(-1);
            this.b.pop(1);
        }
        return isNil;
    }

    public boolean isNumber() {
        boolean isNumber;
        synchronized (this.b) {
            push();
            isNumber = this.b.isNumber(-1);
            this.b.pop(1);
        }
        return isNumber;
    }

    public boolean isString() {
        boolean isString;
        synchronized (this.b) {
            push();
            isString = this.b.isString(-1);
            this.b.pop(1);
        }
        return isString;
    }

    public boolean isTable() {
        boolean isTable;
        synchronized (this.b) {
            push();
            isTable = this.b.isTable(-1);
            this.b.pop(1);
        }
        return isTable;
    }

    public boolean isUserdata() {
        boolean isUserdata;
        synchronized (this.b) {
            push();
            isUserdata = this.b.isUserdata(-1);
            this.b.pop(1);
        }
        return isUserdata;
    }

    public void pop() {
        this.b.pop(1);
    }

    public void push() {
        this.b.rawGetI(LuaState.LUA_REGISTRYINDEX, this.a);
    }

    public void setField(String str, Object obj) {
        push();
        try {
            this.b.pushObjectValue(obj);
        } catch (LuaException unused) {
            this.b.pushNil();
        }
        this.b.setField(-2, str);
        this.b.pop(1);
    }

    public void setI(long j2, Object obj) {
        push();
        try {
            this.b.pushObjectValue(obj);
        } catch (LuaException unused) {
            this.b.pushNil();
        }
        this.b.setI(-2, j2);
        this.b.pop(1);
    }

    public String toString() {
        synchronized (this.b) {
            try {
                try {
                    if (isNil()) {
                        return "nil";
                    }
                    if (isBoolean()) {
                        return String.valueOf(getBoolean());
                    }
                    if (isNumber()) {
                        return String.valueOf(getNumber());
                    }
                    if (isString()) {
                        return getString();
                    }
                    if (isFunction()) {
                        return "Lua Function";
                    }
                    if (isJavaObject()) {
                        return getObject().toString();
                    }
                    if (isUserdata()) {
                        return "Userdata";
                    }
                    if (isTable()) {
                        return "Lua Table";
                    }
                    if (isJavaFunction()) {
                        return "Java Function";
                    }
                    return null;
                } catch (LuaException unused) {
                    return null;
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public int type() {
        int type;
        synchronized (this.b) {
            push();
            type = this.b.type(-1);
            this.b.pop(1);
        }
        return type;
    }
}
