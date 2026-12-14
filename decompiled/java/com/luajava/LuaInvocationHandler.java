package com.luajava;

import com.androlua.LuaContext;
import java.lang.reflect.InvocationHandler;
import java.util.ArrayList;

/* loaded from: classes.dex */
public class LuaInvocationHandler implements InvocationHandler {
    private static ArrayList c = new ArrayList();
    private final LuaContext a;
    private final LuaObject b;

    public LuaInvocationHandler(LuaObject luaObject) {
        this.b = luaObject;
        c.add(luaObject);
        this.a = luaObject.getLuaState().getContext();
    }

    /* JADX WARN: Removed duplicated region for block: B:41:0x00ad A[Catch: all -> 0x00d6, TryCatch #0 {, blocks: (B:4:0x0033, B:6:0x003f, B:7:0x0048, B:9:0x0054, B:11:0x005c, B:14:0x0063, B:16:0x0069, B:19:0x0072, B:22:0x0074, B:23:0x0078, B:25:0x007a, B:26:0x007c, B:29:0x007e, B:31:0x0086, B:34:0x008f, B:36:0x0095, B:38:0x0099, B:41:0x00ad, B:43:0x00b5, B:46:0x00bc, B:48:0x00c2, B:50:0x00ca, B:51:0x00ce, B:53:0x00d0, B:54:0x00d2, B:56:0x00d4, B:59:0x00a1, B:61:0x00a6, B:62:0x0042), top: B:3:0x0033, inners: #1 }] */
    @Override // java.lang.reflect.InvocationHandler
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public java.lang.Object invoke(java.lang.Object r7, java.lang.reflect.Method r8, java.lang.Object[] r9) {
        /*
            r6 = this;
            java.lang.Class<java.lang.Boolean> r7 = java.lang.Boolean.class
            java.lang.String r0 = "LuaInvocationHandler"
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "invoke: "
            r1.append(r2)
            com.luajava.LuaObject r2 = r6.b
            r1.append(r2)
            java.lang.String r2 = ";"
            r1.append(r2)
            r1.append(r8)
            java.lang.String r2 = ";"
            r1.append(r2)
            java.lang.String r2 = java.util.Arrays.toString(r9)
            r1.append(r2)
            java.lang.String r1 = r1.toString()
            android.util.Log.i(r0, r1)
            com.luajava.LuaObject r0 = r6.b
            com.luajava.LuaState r0 = r0.b
            monitor-enter(r0)
            java.lang.String r1 = r8.getName()     // Catch: java.lang.Throwable -> Ld6
            com.luajava.LuaObject r2 = r6.b     // Catch: java.lang.Throwable -> Ld6
            boolean r2 = r2.isFunction()     // Catch: java.lang.Throwable -> Ld6
            if (r2 == 0) goto L42
            com.luajava.LuaObject r2 = r6.b     // Catch: java.lang.Throwable -> Ld6
            goto L48
        L42:
            com.luajava.LuaObject r2 = r6.b     // Catch: java.lang.Throwable -> Ld6
            com.luajava.LuaObject r2 = r2.getField(r1)     // Catch: java.lang.Throwable -> Ld6
        L48:
            java.lang.Class r8 = r8.getReturnType()     // Catch: java.lang.Throwable -> Ld6
            boolean r3 = r2.isNil()     // Catch: java.lang.Throwable -> Ld6
            r4 = 0
            r5 = 0
            if (r3 == 0) goto L7e
            java.lang.Class r9 = java.lang.Boolean.TYPE     // Catch: java.lang.Throwable -> Ld6
            boolean r9 = r8.equals(r9)     // Catch: java.lang.Throwable -> Ld6
            if (r9 != 0) goto L7a
            boolean r7 = r8.equals(r7)     // Catch: java.lang.Throwable -> Ld6
            if (r7 == 0) goto L63
            goto L7a
        L63:
            boolean r7 = r8.isPrimitive()     // Catch: java.lang.Throwable -> Ld6
            if (r7 != 0) goto L74
            java.lang.Class<java.lang.Number> r7 = java.lang.Number.class
            boolean r7 = r7.isAssignableFrom(r8)     // Catch: java.lang.Throwable -> Ld6
            if (r7 == 0) goto L72
            goto L74
        L72:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r5
        L74:
            java.lang.Integer r7 = java.lang.Integer.valueOf(r4)     // Catch: java.lang.Throwable -> Ld6
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r7
        L7a:
            java.lang.Boolean r7 = java.lang.Boolean.FALSE     // Catch: java.lang.Throwable -> Ld6
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r7
        L7e:
            java.lang.Class<java.lang.Void> r3 = java.lang.Void.class
            boolean r3 = r8.equals(r3)     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            if (r3 != 0) goto La1
            java.lang.Class r3 = java.lang.Void.TYPE     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            boolean r3 = r8.equals(r3)     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            if (r3 == 0) goto L8f
            goto La1
        L8f:
            java.lang.Object r5 = r2.call(r9)     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            if (r5 == 0) goto Lab
            boolean r9 = r5 instanceof java.lang.Double     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            if (r9 == 0) goto Lab
            r9 = r5
            java.lang.Double r9 = (java.lang.Double) r9     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            java.lang.Number r5 = com.luajava.LuaState.convertLuaNumber(r9, r8)     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            goto Lab
        La1:
            r2.call(r9)     // Catch: java.lang.Exception -> La5 java.lang.Throwable -> Ld6
            goto Lab
        La5:
            r9 = move-exception
            com.androlua.LuaContext r2 = r6.a     // Catch: java.lang.Throwable -> Ld6
            r2.sendError(r1, r9)     // Catch: java.lang.Throwable -> Ld6
        Lab:
            if (r5 != 0) goto Ld4
            java.lang.Class r9 = java.lang.Boolean.TYPE     // Catch: java.lang.Throwable -> Ld6
            boolean r9 = r8.equals(r9)     // Catch: java.lang.Throwable -> Ld6
            if (r9 != 0) goto Ld0
            boolean r7 = r8.equals(r7)     // Catch: java.lang.Throwable -> Ld6
            if (r7 == 0) goto Lbc
            goto Ld0
        Lbc:
            boolean r7 = r8.isPrimitive()     // Catch: java.lang.Throwable -> Ld6
            if (r7 != 0) goto Lca
            java.lang.Class<java.lang.Number> r7 = java.lang.Number.class
            boolean r7 = r7.isAssignableFrom(r8)     // Catch: java.lang.Throwable -> Ld6
            if (r7 == 0) goto Ld4
        Lca:
            java.lang.Integer r7 = java.lang.Integer.valueOf(r4)     // Catch: java.lang.Throwable -> Ld6
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r7
        Ld0:
            java.lang.Boolean r7 = java.lang.Boolean.FALSE     // Catch: java.lang.Throwable -> Ld6
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r7
        Ld4:
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            return r5
        Ld6:
            r7 = move-exception
            monitor-exit(r0)     // Catch: java.lang.Throwable -> Ld6
            throw r7
        */
        throw new UnsupportedOperationException("Method not decompiled: com.luajava.LuaInvocationHandler.invoke(java.lang.Object, java.lang.reflect.Method, java.lang.Object[]):java.lang.Object");
    }
}
