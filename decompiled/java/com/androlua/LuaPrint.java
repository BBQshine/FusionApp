package com.androlua;

import com.luajava.JavaFunction;
import com.luajava.LuaState;

/* loaded from: classes.dex */
public class LuaPrint extends JavaFunction {
    private LuaState L;
    private LuaContext mLuaContext;
    private StringBuilder output;

    public LuaPrint(LuaContext luaContext, LuaState luaState) {
        super(luaState);
        this.output = new StringBuilder();
        this.L = luaState;
        this.mLuaContext = luaContext;
    }

    @Override // com.luajava.JavaFunction
    public int execute() {
        if (this.L.getTop() < 2) {
            this.mLuaContext.sendMessage("");
            return 0;
        }
        for (int i2 = 2; i2 <= this.L.getTop(); i2++) {
            String str = null;
            String typeName = this.L.typeName(this.L.type(i2));
            if (typeName.equals("userdata")) {
                Object javaObject = this.L.toJavaObject(i2);
                if (javaObject != null) {
                    str = javaObject.toString();
                }
            } else {
                str = typeName.equals("boolean") ? this.L.toBoolean(i2) ? "true" : "false" : this.L.toString(i2);
            }
            if (str != null) {
                typeName = str;
            }
            this.output.append("\t");
            this.output.append(typeName);
            this.output.append("\t");
        }
        this.mLuaContext.sendMessage(this.output.toString().substring(1, this.output.length() - 1));
        this.output.setLength(0);
        return 0;
    }
}
