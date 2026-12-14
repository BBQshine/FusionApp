package com.luajava;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.os.Build;
import com.android.cglib.proxy.EnhancerInterface;
import com.android.cglib.proxy.MethodFilter;
import com.androlua.LuaBitmap;
import com.androlua.LuaEnhancer;
import com.androlua.LuaGcable;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

@SuppressLint({"UseSparseArrays"})
/* loaded from: classes.dex */
public final class LuaJavaAPI {
    private static final HashMap<Class<?>, Method[]> a = new HashMap<>();
    private static final Map<String, Method[]> b = new HashMap();
    private static final HashMap<Class<?>, HashMap<String, ArrayList<Method>>> c = new HashMap<>();
    private static final HashMap<String, Method> d = new HashMap<>();

    /* renamed from: e, reason: collision with root package name */
    private static final HashMap<String, Method> f1278e = new HashMap<>();

    /* renamed from: f, reason: collision with root package name */
    private static final HashMap<String, Method> f1279f = new HashMap<>();

    /* renamed from: g, reason: collision with root package name */
    private static final HashMap<String, Method> f1280g = new HashMap<>();

    /* renamed from: h, reason: collision with root package name */
    private static final HashMap<String, Method> f1281h = new HashMap<>();

    /* renamed from: i, reason: collision with root package name */
    private static final HashMap<Integer, Object> f1282i = new HashMap<>();

    private static class JavaObject {
        private final Object a;

        public JavaObject(Object obj) {
            this.a = obj;
        }

        public Object getObject() {
            return this.a;
        }
    }

    private LuaJavaAPI() {
    }

    private static String a(LuaState luaState, String str, int i2, Class cls) {
        throw new LuaException("bad argument to '" + str + "' (" + cls.getName() + " expected, got " + w(luaState, i2) + " value)");
    }

    public static int asTable(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (existingState.isBoolean(-1) && existingState.toBoolean(-1)) {
                existingState.pop(1);
                return c(existingState, javaObject);
            }
            try {
                existingState.newTable();
                int top = existingState.getTop();
                if (javaObject == null) {
                    return 1;
                }
                if (javaObject.getClass().isArray()) {
                    int length = Array.getLength(javaObject);
                    int i3 = 0;
                    while (i3 <= length - 1) {
                        existingState.pushObjectValue(Array.get(javaObject, i3));
                        i3++;
                        existingState.rawSetI(-2, i3);
                    }
                } else if (javaObject instanceof Collection) {
                    Iterator it2 = ((Collection) javaObject).iterator();
                    int i4 = 1;
                    while (it2.hasNext()) {
                        existingState.pushObjectValue(it2.next());
                        existingState.rawSetI(-2, i4);
                        i4++;
                    }
                } else if (javaObject instanceof Map) {
                    for (Map.Entry entry : ((Map) javaObject).entrySet()) {
                        existingState.pushObjectValue(entry.getKey());
                        existingState.pushObjectValue(entry.getValue());
                        existingState.setTable(-3);
                    }
                }
                existingState.pushValue(top);
                return 1;
            } catch (Exception e2) {
                throw new LuaException("can not astable: " + e2.getMessage());
            }
        }
    }

    private static String b(LuaState luaState, String str, int i2, String str2) {
        throw new LuaException("bad argument #" + i2 + " to '" + str + "' (" + str2 + " expected, got " + w(luaState, i2 + 1) + " value)");
    }

    private static int c(LuaState luaState, Object obj) {
        synchronized (luaState) {
            try {
                try {
                    luaState.newTable();
                    if (obj == null) {
                        return 1;
                    }
                    if (obj.getClass().isArray()) {
                        int length = Array.getLength(obj);
                        int i2 = 0;
                        while (i2 <= length - 1) {
                            c(luaState, Array.get(obj, i2));
                            i2++;
                            luaState.rawSetI(-2, i2);
                        }
                    } else if (obj instanceof Collection) {
                        Iterator it2 = ((Collection) obj).iterator();
                        int i3 = 1;
                        while (it2.hasNext()) {
                            c(luaState, it2.next());
                            luaState.rawSetI(-2, i3);
                            i3++;
                        }
                    } else if (obj instanceof Map) {
                        for (Map.Entry entry : ((Map) obj).entrySet()) {
                            luaState.pushObjectValue(entry.getKey());
                            c(luaState, entry.getValue());
                            luaState.setTable(-3);
                        }
                    } else {
                        luaState.pop(1);
                        luaState.pushObjectValue(obj);
                    }
                    return 1;
                } catch (Exception e2) {
                    throw new LuaException("can not astable: " + e2.getMessage());
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static int callMethod(long j2, int i2, String str) {
        boolean z;
        HashMap<String, Method> hashMap;
        Method method;
        char c2;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            StringBuilder sb = new StringBuilder();
            Method method2 = null;
            int top = existingState.getTop();
            char c3 = 65535;
            if (top == 0) {
                Method method3 = f1281h.get(str);
                if (method3 != null) {
                    try {
                        Object invoke = method3.invoke(javaObject, new Object[0]);
                        if (invoke == null && method3.getReturnType().equals(Void.TYPE)) {
                            return 0;
                        }
                        existingState.pushObjectValue(invoke);
                        return 1;
                    } catch (Exception e2) {
                        sb.append("  at ");
                        sb.append(method3);
                        sb.append("\n  -> ");
                        Throwable cause = e2.getCause();
                        Throwable th = e2;
                        if (cause != null) {
                            th = e2.getCause();
                        }
                        sb.append(th);
                        sb.append("\n");
                        throw new LuaException("Invalid method call.\n" + sb.toString());
                    }
                }
                method2 = method3;
                c3 = 0;
            }
            Object[] objArr = new Object[top];
            if (top == 1) {
                int type = existingState.type(1);
                if (type == 1) {
                    Method method4 = f1280g.get(str);
                    if (method4 != null) {
                        objArr[0] = Boolean.valueOf(existingState.toBoolean(1));
                    }
                    method = method4;
                    c2 = 1;
                } else if (type != 3) {
                    if (type != 4) {
                        char c4 = c3;
                        method = method2;
                        c2 = c4;
                    } else {
                        Method method5 = d.get(str);
                        if (method5 != null) {
                            objArr[0] = existingState.toString(1);
                        }
                        method = method5;
                        c2 = 4;
                    }
                } else if (existingState.isInteger(1)) {
                    Method method6 = f1278e.get(str);
                    if (method6 != null) {
                        objArr[0] = LuaState.convertLuaNumber(Long.valueOf(existingState.toInteger(1)), method6.getParameterTypes()[0]);
                    }
                    method = method6;
                    c2 = '\t';
                } else {
                    Method method7 = f1279f.get(str);
                    if (method7 != null) {
                        objArr[0] = LuaState.convertLuaNumber(Double.valueOf(existingState.toNumber(1)), method7.getParameterTypes()[0]);
                    }
                    method = method7;
                    c2 = 3;
                }
                if (method != null) {
                    try {
                        if (!Modifier.isPublic(method.getModifiers())) {
                            method.setAccessible(true);
                        }
                        Object invoke2 = method.invoke(javaObject, objArr);
                        if (invoke2 == null && method.getReturnType().equals(Void.TYPE)) {
                            return 0;
                        }
                        existingState.pushObjectValue(invoke2);
                        return 1;
                    } catch (Exception e3) {
                        sb.append("  at ");
                        sb.append(method);
                        sb.append("\n  -> ");
                        Throwable cause2 = e3.getCause();
                        Throwable th2 = e3;
                        if (cause2 != null) {
                            th2 = e3.getCause();
                        }
                        sb.append(th2);
                        sb.append("\n");
                        throw new LuaException("Invalid method call.\n" + sb.toString());
                    }
                }
                c3 = c2;
            }
            Method[] methodArr = b.get(str);
            int[] iArr = new int[top];
            int i3 = 0;
            while (i3 < top) {
                int i4 = i3 + 1;
                iArr[i3] = existingState.type(i4);
                i3 = i4;
            }
            for (Method method8 : methodArr) {
                Class<?>[] parameterTypes = method8.getParameterTypes();
                if (parameterTypes.length == top) {
                    int i5 = 0;
                    while (i5 < parameterTypes.length) {
                        try {
                            Class<?>[] clsArr = parameterTypes;
                            int i6 = i5 + 1;
                            objArr[i5] = f(existingState, parameterTypes[i5], iArr[i5], i6);
                            i5 = i6;
                            parameterTypes = clsArr;
                        } catch (Exception unused) {
                            z = false;
                        }
                    }
                    z = true;
                    if (z) {
                        try {
                            if (!Modifier.isPublic(method8.getModifiers())) {
                                try {
                                    method8.setAccessible(true);
                                } catch (Exception e4) {
                                    e = e4;
                                    sb.append("  at ");
                                    sb.append(method8);
                                    sb.append("\n  -> ");
                                    Throwable cause3 = e.getCause();
                                    Throwable th3 = e;
                                    if (cause3 != null) {
                                        th3 = e.getCause();
                                    }
                                    sb.append(th3);
                                    sb.append("\n");
                                }
                            }
                            Object invoke3 = method8.invoke(javaObject, objArr);
                            if (c3 == 0) {
                                hashMap = f1281h;
                            } else if (c3 == 1) {
                                hashMap = f1280g;
                            } else if (c3 == 3) {
                                hashMap = f1279f;
                            } else {
                                if (c3 != 4) {
                                    if (c3 == '\t') {
                                        hashMap = f1278e;
                                    }
                                    if (invoke3 != null && method8.getReturnType().equals(Void.TYPE)) {
                                        return 0;
                                    }
                                    existingState.pushObjectValue(invoke3);
                                    return 1;
                                }
                                hashMap = d;
                            }
                            hashMap.put(str, method8);
                            if (invoke3 != null) {
                            }
                            existingState.pushObjectValue(invoke3);
                            return 1;
                        } catch (Exception e5) {
                            e = e5;
                        }
                    }
                }
            }
            if (sb.length() > 0) {
                throw new LuaException("Invalid method call.\n" + sb.toString());
            }
            for (Method method9 : methodArr) {
                sb.append(method9.toString());
                sb.append("\n");
            }
            throw new LuaException("Invalid method call. Invalid Parameters.\n" + sb.toString());
        }
    }

    public static int checkClass(LuaState luaState, Object obj, String str) {
        synchronized (luaState) {
            if (!(obj instanceof Class)) {
                return 0;
            }
            Class cls = (Class) obj;
            try {
                luaState.pushJavaObject(Class.forName(cls.getName() + "$" + str));
                return 3;
            } catch (Exception unused) {
                for (Class<?> cls2 : cls.getClasses()) {
                    if (cls2.getSimpleName().equals(str)) {
                        luaState.pushJavaObject(cls2);
                        return 3;
                    }
                }
                return 0;
            }
        }
    }

    public static int checkField(LuaState luaState, Object obj, String str) {
        Class<?> cls;
        boolean z;
        synchronized (luaState) {
            if (obj instanceof Class) {
                cls = (Class) obj;
                z = true;
            } else {
                cls = obj.getClass();
                z = false;
            }
            try {
                Field field = cls.getField(str);
                if (field == null) {
                    return 0;
                }
                if (z && !Modifier.isStatic(field.getModifiers())) {
                    return 0;
                }
                try {
                    if (!Modifier.isPublic(field.getModifiers())) {
                        field.setAccessible(true);
                    }
                    luaState.pushObjectValue(field.get(obj));
                    return Modifier.isFinal(field.getModifiers()) ? 5 : 1;
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (NoSuchFieldException unused) {
                return 0;
            }
        }
    }

    public static int checkMethod(LuaState luaState, Object obj, String str) {
        synchronized (luaState) {
            return q(obj, str, luaState.toString(-1)).length == 0 ? 0 : 2;
        }
    }

    public static void clearCaches() {
        b.clear();
        a.clear();
        d.clear();
        f1278e.clear();
        f1279f.clear();
        f1280g.clear();
        f1281h.clear();
    }

    public static int createArray(long j2, String str) {
        int h2;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        synchronized (existingState) {
            h2 = h(existingState, d(str));
        }
        return h2;
    }

    public static int createProxy(long j2, String str) {
        int o;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        synchronized (existingState) {
            o = o(existingState, str);
        }
        return o;
    }

    private static Class d(String str) {
        try {
            return Class.forName(str);
        } catch (Exception unused) {
            str.hashCode();
            switch (str) {
                case "double":
                    return Double.TYPE;
                case "int":
                    return Integer.TYPE;
                case "byte":
                    return Byte.TYPE;
                case "char":
                    return Character.TYPE;
                case "long":
                    return Long.TYPE;
                case "boolean":
                    return Boolean.TYPE;
                case "float":
                    return Float.TYPE;
                case "short":
                    return Short.TYPE;
                default:
                    throw new LuaException("Class not found: " + str);
            }
        }
    }

    private static Object e(LuaState luaState, Class<?> cls, int i2) {
        return f(luaState, cls, luaState.type(i2), i2);
    }

    /* JADX WARN: Code restructure failed: missing block: B:64:0x0081, code lost:
    
        if (r5.isAssignableFrom(com.luajava.LuaObject.class) == false) goto L91;
     */
    /* JADX WARN: Code restructure failed: missing block: B:72:0x009e, code lost:
    
        if (r5.isAssignableFrom(com.luajava.LuaFunction.class) == false) goto L91;
     */
    /* JADX WARN: Code restructure failed: missing block: B:85:0x00df, code lost:
    
        if (r5.isInterface() != false) goto L70;
     */
    /* JADX WARN: Removed duplicated region for block: B:59:0x0143 A[ADDED_TO_REGION] */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    private static java.lang.Object f(com.luajava.LuaState r4, java.lang.Class<?> r5, int r6, int r7) {
        /*
            Method dump skipped, instructions count: 336
            To view this dump add '--comments-level debug' option
        */
        throw new UnsupportedOperationException("Method not decompiled: com.luajava.LuaJavaAPI.f(com.luajava.LuaState, java.lang.Class, int, int):java.lang.Object");
    }

    private static int g(LuaState luaState, Class<?> cls) {
        try {
            EnhancerInterface enhancerInterface = (EnhancerInterface) new LuaEnhancer(cls).create(new MethodFilter() { // from class: com.luajava.LuaJavaAPI.2
                @Override // com.android.cglib.proxy.MethodFilter
                public boolean filter(Method method, String str) {
                    return (method.getModifiers() & 1024) == 0;
                }
            }).newInstance();
            enhancerInterface.setMethodInterceptor_Enhancer(new LuaAbstractMethodInterceptor(luaState.getLuaObject(-1)));
            luaState.pushJavaObject(enhancerInterface);
            return 1;
        } catch (Exception unused) {
            return 0;
        }
    }

    public static int getArrayValue(long j2, int i2, int i3) {
        Object obj;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (javaObject.getClass().isArray()) {
                obj = Array.get(javaObject, i3);
            } else if (javaObject instanceof List) {
                obj = ((List) javaObject).get(i3);
            } else {
                if (!(javaObject instanceof Map)) {
                    throw new LuaException("can not get " + javaObject.getClass().getName() + " value in " + i3);
                }
                obj = ((Map) javaObject).get(Long.valueOf(i3));
            }
            existingState.pushObjectValue(obj);
        }
        return 1;
    }

    public static int getContext(long j2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        synchronized (existingState) {
            existingState.pushJavaObject(existingState.getContext());
        }
        return 1;
    }

    public static Object getJavaObject2(int i2) {
        return f1282i.get(Integer.valueOf(i2));
    }

    public static ArrayList<Method> getMethod(Class<?> cls, String str, boolean z) {
        HashMap<Class<?>, HashMap<String, ArrayList<Method>>> hashMap = c;
        HashMap<String, ArrayList<Method>> hashMap2 = hashMap.get(cls);
        if (hashMap2 == null) {
            hashMap2 = new HashMap<>();
            hashMap.put(cls, hashMap2);
        }
        ArrayList<Method> arrayList = hashMap2.get(str);
        if (arrayList == null) {
            HashMap<Class<?>, Method[]> hashMap3 = a;
            Method[] methodArr = hashMap3.get(cls);
            if (methodArr == null) {
                methodArr = cls.getMethods();
                hashMap3.put(cls, methodArr);
            }
            for (Method method : methodArr) {
                String name = method.getName();
                ArrayList<Method> arrayList2 = hashMap2.get(name);
                if (arrayList2 == null) {
                    arrayList2 = new ArrayList<>();
                    hashMap2.put(name, arrayList2);
                }
                arrayList2.add(method);
            }
            arrayList = hashMap2.get(str);
        }
        if (arrayList == null) {
            arrayList = new ArrayList<>();
        }
        if (!z) {
            return arrayList;
        }
        ArrayList<Method> arrayList3 = new ArrayList<>();
        Iterator<Method> it2 = arrayList.iterator();
        while (it2.hasNext()) {
            Method next = it2.next();
            if (Modifier.isStatic(next.getModifiers())) {
                arrayList3.add(next);
            }
        }
        return arrayList3.isEmpty() ? getMethod(Class.class, str, false) : arrayList3;
    }

    private static int h(LuaState luaState, Class<?> cls) {
        synchronized (luaState) {
            luaState.pushJavaObject(i(luaState, cls, 2));
        }
        return 1;
    }

    private static Object i(LuaState luaState, Class<?> cls, int i2) {
        Object newInstance;
        synchronized (luaState) {
            try {
                try {
                    int objLen = luaState.objLen(i2);
                    newInstance = Array.newInstance(cls, objLen);
                    if (cls == String.class) {
                        for (int i3 = 1; i3 <= objLen; i3++) {
                            luaState.pushNumber(i3);
                            luaState.getTable(i2);
                            Array.set(newInstance, i3 - 1, luaState.toString(-1));
                            luaState.pop(1);
                        }
                    } else if (cls == Double.TYPE) {
                        for (int i4 = 1; i4 <= objLen; i4++) {
                            luaState.pushNumber(i4);
                            luaState.getTable(i2);
                            Array.set(newInstance, i4 - 1, Double.valueOf(luaState.toNumber(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Float.TYPE) {
                        for (int i5 = 1; i5 <= objLen; i5++) {
                            luaState.pushNumber(i5);
                            luaState.getTable(i2);
                            Array.set(newInstance, i5 - 1, Float.valueOf((float) luaState.toNumber(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Long.TYPE) {
                        for (int i6 = 1; i6 <= objLen; i6++) {
                            luaState.pushNumber(i6);
                            luaState.getTable(i2);
                            Array.set(newInstance, i6 - 1, Long.valueOf(luaState.toInteger(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Integer.TYPE) {
                        for (int i7 = 1; i7 <= objLen; i7++) {
                            luaState.pushNumber(i7);
                            luaState.getTable(i2);
                            Array.set(newInstance, i7 - 1, Integer.valueOf((int) luaState.toInteger(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Short.TYPE) {
                        for (int i8 = 1; i8 <= objLen; i8++) {
                            luaState.pushNumber(i8);
                            luaState.getTable(i2);
                            Array.set(newInstance, i8 - 1, Short.valueOf((short) luaState.toInteger(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Character.TYPE) {
                        for (int i9 = 1; i9 <= objLen; i9++) {
                            luaState.pushNumber(i9);
                            luaState.getTable(i2);
                            Array.set(newInstance, i9 - 1, Character.valueOf((char) luaState.toInteger(-1)));
                            luaState.pop(1);
                        }
                    } else if (cls == Byte.TYPE) {
                        for (int i10 = 1; i10 <= objLen; i10++) {
                            luaState.pushNumber(i10);
                            luaState.getTable(i2);
                            Array.set(newInstance, i10 - 1, Byte.valueOf((byte) luaState.toInteger(-1)));
                            luaState.pop(1);
                        }
                    } else {
                        for (int i11 = 1; i11 <= objLen; i11++) {
                            luaState.pushNumber(i11);
                            luaState.getTable(i2);
                            Array.set(newInstance, i11 - 1, e(luaState, cls, luaState.getTop()));
                            luaState.pop(1);
                        }
                    }
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return newInstance;
    }

    private static int j(LuaState luaState, Class<?> cls) {
        synchronized (luaState) {
            luaState.pushJavaObject(k(luaState, cls, 2));
        }
        return 1;
    }

    public static int javaBindClass(long j2, String str) {
        LuaStateFactory.getExistingState(j2).pushJavaObject(d(str));
        return 1;
    }

    public static void javaClose(long j2, int i2) {
        Bitmap bitmap;
        Object javaObject = LuaStateFactory.getExistingState(j2).getJavaObject(i2);
        if (javaObject == null) {
            return;
        }
        try {
            if (javaObject instanceof LuaGcable) {
                ((LuaGcable) javaObject).gc();
                return;
            }
            if (javaObject instanceof Bitmap) {
                LuaBitmap.removeBitmap((Bitmap) javaObject);
                bitmap = (Bitmap) javaObject;
            } else {
                if (!(javaObject instanceof BitmapDrawable)) {
                    if (Build.VERSION.SDK_INT < 19 || !(javaObject instanceof AutoCloseable)) {
                        return;
                    }
                    ((AutoCloseable) javaObject).close();
                    return;
                }
                bitmap = ((BitmapDrawable) javaObject).getBitmap();
            }
            bitmap.recycle();
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    public static int javaCreate(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Class cls = (Class) existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (!cls.isPrimitive() && cls != String.class) {
                if (cls.isArray()) {
                    return h(existingState, cls);
                }
                if (List.class.isAssignableFrom(cls)) {
                    return j(existingState, cls);
                }
                if (Map.class.isAssignableFrom(cls)) {
                    return l(existingState, cls);
                }
                if (cls.isInterface()) {
                    return n(existingState, cls);
                }
                if ((cls.getModifiers() & 1024) != 0) {
                    return g(existingState, cls);
                }
                if (existingState.objLen(-1) == 0) {
                    return h(existingState, cls);
                }
                existingState.getI(-1, 1L);
                Object javaObject = existingState.toJavaObject(-1);
                existingState.pop(1);
                if (cls.isAssignableFrom(javaObject.getClass())) {
                    return h(existingState, cls);
                }
                return r(existingState, cls);
            }
            return h(existingState, cls);
        }
    }

    public static int javaEquals(long j2, int i2, int i3) {
        int i4;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        Object javaObject2 = existingState.getJavaObject(i3);
        synchronized (existingState) {
            i4 = javaObject.equals(javaObject2) ? 1 : 0;
        }
        return i4;
    }

    public static void javaGc(long j2, int i2) {
        LuaStateFactory.getExistingState(j2).removeJavaObject(i2);
    }

    public static Object javaGetObject(long j2, int i2) {
        return LuaStateFactory.getExistingState(j2).getJavaObject(i2);
    }

    public static int javaGetType(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            existingState.pushString(javaObject == null ? "null" : javaObject.getClass().getName());
        }
        return 1;
    }

    public static int javaGetter(LuaState luaState, Object obj, String str) {
        Class<?> cls;
        boolean z;
        Method method;
        synchronized (luaState) {
            if (obj instanceof Map) {
                luaState.pushObjectValue(((Map) obj).get(str));
                return 1;
            }
            if (obj instanceof Class) {
                cls = (Class) obj;
                z = true;
            } else {
                cls = obj.getClass();
                z = false;
            }
            char charAt = str.charAt(0);
            if (Character.isLowerCase(charAt)) {
                str = Character.toUpperCase(charAt) + str.substring(1);
            }
            String str2 = cls.toString() + "@<-" + str;
            Method method2 = z ? null : f1281h.get(str2);
            if (method2 == null) {
                try {
                    try {
                        method = cls.getMethod("get" + str, new Class[0]);
                    } catch (NoSuchMethodException unused) {
                        return 0;
                    }
                } catch (NoSuchMethodException unused2) {
                    method = cls.getMethod("is" + str, new Class[0]);
                }
                method2 = method;
                if (z && !Modifier.isStatic(method2.getModifiers())) {
                    return 0;
                }
                f1281h.put(str2, method2);
            }
            try {
                Object invoke = method2.invoke(obj, new Object[0]);
                if (invoke instanceof CharSequence) {
                    luaState.pushString(invoke.toString());
                } else {
                    luaState.pushObjectValue(invoke);
                }
                return 1;
            } catch (Exception e2) {
                throw new LuaException(e2);
            }
        }
    }

    public static int javaInstanceof(long j2, int i2, int i3) {
        int i4;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        Class cls = (Class) existingState.getJavaObject(i3);
        synchronized (existingState) {
            i4 = cls.isInstance(javaObject) ? 1 : 0;
        }
        return i4;
    }

    public static int javaLoadLib(long j2, String str, String str2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        synchronized (existingState) {
            try {
                try {
                    try {
                        Object invoke = Class.forName(str).getMethod(str2, LuaState.class).invoke(null, existingState);
                        if (invoke == null || !(invoke instanceof Integer)) {
                            return 0;
                        }
                        return ((Integer) invoke).intValue();
                    } catch (Exception e2) {
                        throw new LuaException("Error on calling method. Library could not be loaded. " + e2.getMessage());
                    }
                } catch (ClassNotFoundException e3) {
                    throw new LuaException(e3);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
    }

    public static int javaNew(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Class cls = (Class) existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (cls.isPrimitive()) {
                int top = existingState.getTop();
                for (int i3 = 2; i3 <= top; i3++) {
                    v(existingState, cls, i3);
                }
                return top - 1;
            }
            if ((cls.getModifiers() & 1024) == 0) {
                return r(existingState, cls);
            }
            if (existingState.isTable(2)) {
                return javaOverride(j2, i2);
            }
            b(existingState, "javaOverride", 1, "table");
            throw null;
        }
    }

    public static int javaNewInstance(long j2, String str) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        synchronized (existingState) {
            Class d2 = d(str);
            if (d2.isPrimitive()) {
                return v(existingState, d2, -1);
            }
            return r(existingState, d2);
        }
    }

    public static int javaObjectLength(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            try {
                try {
                    existingState.pushInteger(javaObject instanceof CharSequence ? ((CharSequence) javaObject).length() : javaObject instanceof Collection ? ((Collection) javaObject).size() : javaObject instanceof Map ? ((Map) javaObject).size() : Array.getLength(javaObject));
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return 1;
    }

    public static int javaOverride(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Class cls = (Class) existingState.getJavaObject(i2);
        synchronized (existingState) {
            final LuaTable luaTable = new LuaTable(existingState, 2);
            existingState.remove(2);
            if (r(existingState, new LuaEnhancer((Class<?>) cls).create(new MethodFilter() { // from class: com.luajava.LuaJavaAPI.1
                @Override // com.android.cglib.proxy.MethodFilter
                public boolean filter(Method method, String str) {
                    return LuaTable.this.containsKey(str);
                }
            })) == 0) {
                return 0;
            }
            EnhancerInterface enhancerInterface = (EnhancerInterface) existingState.toJavaObject(-1);
            enhancerInterface.setMethodInterceptor_Enhancer(new LuaMethodInterceptor(luaTable));
            existingState.pushJavaObject(enhancerInterface);
            return 1;
        }
    }

    public static int javaSetter(LuaState luaState, Object obj, String str) {
        synchronized (luaState) {
            boolean z = true;
            if (obj instanceof Map) {
                ((Map) obj).put(str, luaState.toJavaObject(-1));
                return 1;
            }
            if (obj instanceof Class) {
            } else {
                obj.getClass();
                z = false;
            }
            if (str.length() > 2 && str.substring(0, 2).equals("on") && luaState.type(-1) == 6) {
                return s(luaState, obj, str, z);
            }
            int t = t(luaState, obj, str, z);
            if (t != 0) {
                return t;
            }
            return u(luaState, obj, str);
        }
    }

    public static int javaSetter(LuaState luaState, Object obj, String str, Object obj2) {
        luaState.pushObjectValue(obj2);
        int javaSetter = javaSetter(luaState, obj, str);
        luaState.pop(1);
        return javaSetter;
    }

    public static int javaToString(long j2, int i2) {
        String name;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (javaObject == null) {
                name = "null";
            } else {
                String obj = javaObject.toString();
                if (obj != null) {
                    existingState.pushString(obj);
                } else {
                    name = javaObject.getClass().getName();
                }
            }
            existingState.pushString(name);
        }
        return 1;
    }

    private static Object k(LuaState luaState, Class<List<Object>> cls, int i2) {
        List<Object> arrayList;
        synchronized (luaState) {
            int objLen = luaState.objLen(i2);
            try {
                arrayList = cls.equals(List.class) ? new ArrayList<>() : cls.newInstance();
                for (int i3 = 1; i3 <= objLen; i3++) {
                    luaState.pushNumber(i3);
                    luaState.getTable(i2);
                    arrayList.add(luaState.toJavaObject(-1));
                    luaState.pop(1);
                }
            } catch (Exception e2) {
                throw new LuaException(e2);
            }
        }
        return arrayList;
    }

    private static int l(LuaState luaState, Class<?> cls) {
        synchronized (luaState) {
            luaState.pushJavaObject(m(luaState, cls, 2));
        }
        return 1;
    }

    private static Object m(LuaState luaState, Class<Map<Object, Object>> cls, int i2) {
        Map<Object, Object> hashMap;
        synchronized (luaState) {
            try {
                try {
                    hashMap = cls.equals(Map.class) ? new HashMap<>() : cls.newInstance();
                    luaState.pushNil();
                    while (luaState.next(i2) != 0) {
                        hashMap.put(luaState.toJavaObject(-2), luaState.toJavaObject(-1));
                        luaState.pop(1);
                    }
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return hashMap;
    }

    private static int n(LuaState luaState, Class cls) {
        synchronized (luaState) {
            luaState.pushJavaObject(p(luaState, cls, 2));
        }
        return 1;
    }

    public static int newArray(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Class cls = (Class) existingState.getJavaObject(i2);
        synchronized (existingState) {
            try {
                try {
                    int top = existingState.getTop() - 1;
                    int[] iArr = new int[top];
                    for (int i3 = 0; i3 < top; i3++) {
                        iArr[i3] = (int) existingState.toInteger(i3 + 2);
                    }
                    existingState.pushJavaObject(Array.newInstance((Class<?>) cls, iArr));
                } catch (Exception e2) {
                    throw new LuaException("can not create a array: " + e2.getMessage());
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return 1;
    }

    public static int newArray(long j2, int i2, int i3) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Class cls = (Class) existingState.getJavaObject(i2);
        synchronized (existingState) {
            try {
                try {
                    existingState.pushJavaObject(Array.newInstance((Class<?>) cls, i3));
                } catch (Exception e2) {
                    throw new LuaException("can not create a array: " + e2.getMessage());
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return 1;
    }

    private static int o(LuaState luaState, String str) {
        synchronized (luaState) {
            try {
                try {
                    luaState.pushJavaObject(luaState.getLuaObject(2).createProxy(str));
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return 1;
    }

    public static int objectCall(long j2, int i2) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (javaObject instanceof LuaMetaTable) {
                int top = existingState.getTop();
                Object[] objArr = new Object[top - 1];
                for (int i3 = 2; i3 <= top; i3++) {
                    objArr[i3 - 2] = existingState.toJavaObject(i3);
                }
                existingState.pushObjectValue(((LuaMetaTable) javaObject).__call(objArr));
                return 1;
            }
            if (!existingState.isTable(2)) {
                return 0;
            }
            if (javaObject.getClass().isArray() && Array.getLength(javaObject) == 0) {
                return h(existingState, javaObject.getClass());
            }
            existingState.pushNil();
            if (javaObject instanceof List) {
                List list = (List) javaObject;
                while (existingState.next(2) != 0) {
                    list.add(existingState.toJavaObject(-1));
                    existingState.pop(1);
                }
            } else {
                while (existingState.next(2) != 0) {
                    if (existingState.isNumber(-2)) {
                        setArrayValue(existingState, javaObject, (int) existingState.toInteger(-2));
                    } else {
                        javaSetter(existingState, javaObject, existingState.toString(-2));
                    }
                    existingState.pop(1);
                }
            }
            existingState.setTop(1);
            return 1;
        }
    }

    public static int objectIndex(long j2, int i2, String str, int i3) {
        int checkField;
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (i3 == 0) {
                try {
                    if (checkMethod(existingState, javaObject, str) != 0) {
                        return 2;
                    }
                } catch (Throwable th) {
                    throw th;
                }
            }
            if ((i3 == 0 || i3 == 1 || i3 == 5) && (checkField = checkField(existingState, javaObject, str)) != 0) {
                return checkField;
            }
            if ((i3 == 0 || i3 == 4) && javaGetter(existingState, javaObject, str) != 0) {
                return 4;
            }
            if ((i3 == 0 || i3 == 3) && checkClass(existingState, javaObject, str) != 0) {
                return 3;
            }
            if ((i3 != 0 && i3 != 6) || !(javaObject instanceof LuaMetaTable)) {
                return 0;
            }
            existingState.pushObjectValue(((LuaMetaTable) javaObject).__index(str));
            return 6;
        }
    }

    public static int objectNewIndex(long j2, int i2, String str, int i3) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (i3 == 0 || i3 == 1) {
                if (setFieldValue(existingState, javaObject, str) != 0) {
                    return 1;
                }
            }
            if ((i3 == 0 || i3 == 2) && javaSetter(existingState, javaObject, str) != 0) {
                return 2;
            }
            if ((i3 != 0 && i3 != 3) || !(javaObject instanceof LuaMetaTable)) {
                return 0;
            }
            ((LuaMetaTable) javaObject).__newIndex(str, existingState.toJavaObject(-1));
            return 3;
        }
    }

    private static Object p(LuaState luaState, Class cls, int i2) {
        Object createProxy;
        synchronized (luaState) {
            try {
                try {
                    createProxy = luaState.getLuaObject(i2).createProxy(cls);
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (Throwable th) {
                throw th;
            }
        }
        return createProxy;
    }

    public static void pushJavaObject(int i2, Object obj) {
        f1282i.put(Integer.valueOf(i2), obj);
    }

    private static Method[] q(Object obj, String str, String str2) {
        Class<?> cls;
        boolean z;
        if (obj instanceof Class) {
            cls = (Class) obj;
            z = true;
        } else {
            cls = obj.getClass();
            z = false;
        }
        Map<String, Method[]> map = b;
        Method[] methodArr = map.get(str2);
        if (methodArr != null) {
            return methodArr;
        }
        ArrayList<Method> method = getMethod(cls, str, z);
        Method[] methodArr2 = new Method[method.size()];
        method.toArray(methodArr2);
        map.put(str2, methodArr2);
        return methodArr2;
    }

    private static int r(LuaState luaState, Class<?> cls) {
        boolean z;
        synchronized (luaState) {
            int top = luaState.getTop();
            if (top == 1) {
                try {
                    try {
                        luaState.pushJavaObject(cls.newInstance());
                        return 1;
                    } catch (Exception unused) {
                        luaState.pushJavaObject(cls.getConstructor(Context.class).newInstance(luaState.getContext().getContext()));
                        return 1;
                    }
                } catch (Exception unused2) {
                }
            }
            int i2 = top - 1;
            Object[] objArr = new Object[i2];
            Constructor<?>[] constructors = cls.getConstructors();
            StringBuilder sb = new StringBuilder();
            int length = constructors.length;
            for (int i3 = 0; i3 < length; i3++) {
                Constructor<?> constructor = constructors[i3];
                Class<?>[] parameterTypes = constructor.getParameterTypes();
                if (parameterTypes.length == i2) {
                    for (int i4 = 0; i4 < parameterTypes.length; i4++) {
                        try {
                            objArr[i4] = e(luaState, parameterTypes[i4], i4 + 2);
                        } catch (Exception unused3) {
                            z = false;
                        }
                    }
                    z = true;
                    if (z) {
                        try {
                            luaState.pushJavaObject(constructor.newInstance(objArr));
                            return 1;
                        } catch (Exception e2) {
                            sb.append("  at ");
                            sb.append(constructor);
                            sb.append("\n  -> ");
                            Throwable cause = e2.getCause();
                            Throwable th = e2;
                            if (cause != null) {
                                th = e2.getCause();
                            }
                            sb.append(th);
                            sb.append("\n");
                        }
                    } else {
                        continue;
                    }
                }
            }
            if (sb.length() > 0) {
                throw new LuaException("Invalid constructor method call.\n" + sb.toString());
            }
            for (Constructor<?> constructor2 : constructors) {
                sb.append(constructor2.toString());
                sb.append("\n");
            }
            throw new LuaException("Invalid constructor method call. Invalid Parameters.\n" + sb.toString());
        }
    }

    private static int s(LuaState luaState, Object obj, String str, boolean z) {
        synchronized (luaState) {
            Iterator<Method> it2 = getMethod(obj.getClass(), "setOn" + str.substring(2) + "Listener", z).iterator();
            while (it2.hasNext()) {
                Method next = it2.next();
                if (!z || Modifier.isStatic(next.getModifiers())) {
                    Class<?>[] parameterTypes = next.getParameterTypes();
                    if (parameterTypes.length == 1 && parameterTypes[0].isInterface()) {
                        luaState.newTable();
                        luaState.pushValue(-2);
                        luaState.setField(-2, str);
                        try {
                            Object createProxy = luaState.getLuaObject(-1).createProxy(parameterTypes[0]);
                            luaState.pop(1);
                            next.invoke(obj, createProxy);
                            return 1;
                        } catch (Exception e2) {
                            throw new LuaException(e2);
                        }
                    }
                }
            }
            return 0;
        }
    }

    public static int setArrayValue(long j2, int i2, int i3) {
        LuaState existingState = LuaStateFactory.getExistingState(j2);
        Object javaObject = existingState.getJavaObject(i2);
        synchronized (existingState) {
            if (javaObject.getClass().isArray()) {
                Class<?> componentType = javaObject.getClass().getComponentType();
                try {
                    Array.set(javaObject, i3, e(existingState, componentType, 3));
                } catch (LuaException unused) {
                    a(existingState, javaObject.getClass().getName() + " [" + i3 + "]", 3, componentType);
                    throw null;
                }
            } else if (javaObject instanceof List) {
                ((List) javaObject).set(i3, existingState.toJavaObject(3));
            } else {
                if (!(javaObject instanceof Map)) {
                    throw new LuaException("can not set " + javaObject.getClass().getName() + " value: " + existingState.toJavaObject(3) + " in " + i3);
                }
                ((Map) javaObject).put(Long.valueOf(i3), existingState.toJavaObject(3));
            }
        }
        return 0;
    }

    public static int setArrayValue(LuaState luaState, Object obj, int i2) {
        synchronized (luaState) {
            if (obj.getClass().isArray()) {
                Class<?> componentType = obj.getClass().getComponentType();
                try {
                    Array.set(obj, i2, e(luaState, componentType, -1));
                } catch (LuaException unused) {
                    a(luaState, obj.getClass().getName() + " [" + i2 + "]", 3, componentType);
                    throw null;
                }
            } else if (obj instanceof List) {
                ((List) obj).set(i2, luaState.toJavaObject(-1));
            } else {
                if (!(obj instanceof Map)) {
                    throw new LuaException("can not set " + obj.getClass().getName() + " value: " + luaState.toJavaObject(-1) + " in " + i2);
                }
                ((Map) obj).put(Long.valueOf(i2), luaState.toJavaObject(-1));
            }
        }
        return 0;
    }

    public static int setFieldValue(LuaState luaState, Object obj, String str) {
        Class<?> cls;
        boolean z;
        synchronized (luaState) {
            if (obj == null) {
                return 0;
            }
            if (obj instanceof Class) {
                cls = (Class) obj;
                z = true;
            } else {
                cls = obj.getClass();
                z = false;
            }
            try {
                Field field = cls.getField(str);
                if (field == null) {
                    return 0;
                }
                if (z && !Modifier.isStatic(field.getModifiers())) {
                    return 0;
                }
                Class<?> type = field.getType();
                try {
                    if (!Modifier.isPublic(field.getModifiers())) {
                        field.setAccessible(true);
                    }
                    field.set(obj, e(luaState, type, luaState.getTop()));
                    return 1;
                } catch (LuaException unused) {
                    a(luaState, str, -1, type);
                    throw null;
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            } catch (NoSuchFieldException unused2) {
                return 0;
            }
        }
    }

    private static int t(LuaState luaState, Object obj, String str, boolean z) {
        char c2;
        HashMap<String, Method> hashMap;
        String str2 = str;
        synchronized (luaState) {
            char c3 = 0;
            char charAt = str2.charAt(0);
            if (Character.isLowerCase(charAt)) {
                str2 = Character.toUpperCase(charAt) + str2.substring(1);
            }
            String str3 = "set" + str2;
            Method method = null;
            String str4 = obj.getClass().getName() + "@->" + str3;
            Object[] objArr = new Object[1];
            int type = luaState.type(-1);
            if (type == 1) {
                method = f1280g.get(str4);
                if (method != null) {
                    objArr[0] = Boolean.valueOf(luaState.toBoolean(-1));
                }
                c2 = 1;
            } else if (type != 3) {
                if (type != 4) {
                    c2 = 65535;
                } else {
                    method = d.get(str4);
                    if (method != null) {
                        objArr[0] = luaState.toString(-1);
                    }
                    c2 = 4;
                }
            } else if (luaState.isInteger(-1)) {
                method = f1278e.get(str4);
                if (method != null) {
                    objArr[0] = LuaState.convertLuaNumber(Long.valueOf(luaState.toInteger(-1)), method.getParameterTypes()[0]);
                }
                c2 = '\t';
            } else {
                method = f1279f.get(str4);
                if (method != null) {
                    objArr[0] = LuaState.convertLuaNumber(Double.valueOf(luaState.toNumber(-1)), method.getParameterTypes()[0]);
                }
                c2 = 3;
            }
            if (method != null) {
                try {
                    method.invoke(obj, objArr);
                    return 1;
                } catch (Exception e2) {
                    throw new LuaException(e2);
                }
            }
            ArrayList<Method> method2 = getMethod(obj.getClass(), str3, z);
            StringBuilder sb = new StringBuilder();
            Iterator<Method> it2 = method2.iterator();
            while (it2.hasNext()) {
                Method next = it2.next();
                if (!z || Modifier.isStatic(next.getModifiers())) {
                    Class<?>[] parameterTypes = next.getParameterTypes();
                    if (parameterTypes.length == 1) {
                        try {
                            Object e3 = e(luaState, parameterTypes[c3], luaState.getTop());
                            try {
                                if (c2 == 1) {
                                    hashMap = f1280g;
                                } else if (c2 == '\t') {
                                    hashMap = f1278e;
                                } else {
                                    if (c2 != 3) {
                                        if (c2 == 4) {
                                            hashMap = d;
                                        }
                                        next.invoke(obj, e3);
                                        return 1;
                                    }
                                    hashMap = f1279f;
                                }
                                next.invoke(obj, e3);
                                return 1;
                            } catch (Exception e4) {
                                throw new LuaException(e4);
                            }
                            hashMap.put(str4, next);
                        } catch (LuaException unused) {
                            sb.append("-> ");
                            sb.append(parameterTypes[0]);
                            sb.append("\n");
                            c3 = 0;
                        }
                    }
                }
            }
            int top = luaState.getTop();
            if (luaState.type(top) == 5) {
                luaState.getField(1, str3);
                LuaFunction function = luaState.getFunction(-1);
                if (luaState.type(-1) == 6 && function != null) {
                    int rawLen = luaState.rawLen(top);
                    int i2 = 0;
                    while (i2 < rawLen) {
                        i2++;
                        luaState.getI(top, i2);
                    }
                    if (luaState.pcall(rawLen, 0, 0) == 0) {
                        return 1;
                    }
                    throw new LuaException(luaState.toString(-1));
                }
            }
            if (sb.length() <= 0) {
                return 0;
            }
            throw new LuaException("Invalid setter " + str2 + ". Invalid Parameters.\n" + sb.toString() + luaState.toJavaObject(-1).getClass());
        }
    }

    private static int u(LuaState luaState, Object obj, String str) {
        Class<?> cls;
        boolean z;
        String str2;
        Field field;
        String str3;
        synchronized (luaState) {
            if (obj == null) {
                return 0;
            }
            if (obj instanceof Class) {
                cls = (Class) obj;
                z = true;
            } else {
                cls = obj.getClass();
                z = false;
            }
            if (str.startsWith("m")) {
                str2 = null;
                field = null;
            } else {
                char charAt = str.charAt(0);
                if (Character.isLowerCase(charAt)) {
                    str3 = Character.toUpperCase(charAt) + str.substring(1);
                } else {
                    str3 = null;
                }
                str2 = "m" + str3;
                field = null;
            }
            while (cls != null) {
                try {
                    field = cls.getDeclaredField(str);
                } catch (NoSuchFieldException unused) {
                    if (str2 != null) {
                        try {
                            field = cls.getDeclaredField(str2);
                        } catch (NoSuchFieldException unused2) {
                        }
                    }
                }
                if (field != null) {
                    break;
                }
                cls = cls.getSuperclass();
            }
            if (field == null) {
                return 0;
            }
            if (z && !Modifier.isStatic(field.getModifiers())) {
                return 0;
            }
            Class<?> type = field.getType();
            try {
                if (!Modifier.isPublic(field.getModifiers())) {
                    field.setAccessible(true);
                }
                field.set(obj, e(luaState, type, luaState.getTop()));
                return 1;
            } catch (LuaException unused3) {
                a(luaState, str, 3, type);
                throw null;
            } catch (Exception e2) {
                throw new LuaException(e2);
            }
        }
    }

    private static int v(LuaState luaState, Class cls, int i2) {
        Object valueOf;
        char integer;
        if (cls == Character.TYPE && luaState.type(i2) == 4) {
            String luaState2 = luaState.toString(i2);
            if (luaState2.length() != 1) {
                valueOf = luaState2.toCharArray();
                luaState.pushJavaObject(valueOf);
                return 1;
            }
            integer = luaState2.charAt(0);
            valueOf = Character.valueOf(integer);
            luaState.pushJavaObject(valueOf);
            return 1;
        }
        if (!luaState.isNumber(i2)) {
            throw new LuaException(luaState.toString(i2) + " is not number");
        }
        if (cls == Double.TYPE) {
            valueOf = Double.valueOf(luaState.toNumber(i2));
        } else if (cls == Float.TYPE) {
            valueOf = Float.valueOf((float) luaState.toNumber(i2));
        } else if (cls == Long.TYPE) {
            valueOf = Long.valueOf(luaState.toInteger(i2));
        } else if (cls == Integer.TYPE) {
            valueOf = Integer.valueOf((int) luaState.toInteger(i2));
        } else if (cls == Short.TYPE) {
            valueOf = Short.valueOf((short) luaState.toInteger(i2));
        } else if (cls == Character.TYPE) {
            integer = (char) luaState.toInteger(i2);
            valueOf = Character.valueOf(integer);
        } else {
            valueOf = cls == Byte.TYPE ? Byte.valueOf((byte) luaState.toInteger(i2)) : cls == Boolean.TYPE ? Boolean.valueOf(luaState.toBoolean(i2)) : null;
        }
        luaState.pushJavaObject(valueOf);
        return 1;
    }

    private static String w(LuaState luaState, int i2) {
        if (luaState.isObject(i2)) {
            return luaState.getObjectFromUserdata(i2).getClass().getName();
        }
        switch (luaState.type(i2)) {
            case 1:
                return "boolean";
            case 2:
            case 7:
                return "userdata";
            case 3:
                return "number";
            case 4:
                return "string";
            case 5:
                return "table";
            case 6:
                return "function";
            case 8:
                return "thread";
            default:
                return "unkown";
        }
    }
}
