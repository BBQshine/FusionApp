package com.androlua;

import com.androlua.util.TimerX;
import com.luajava.LuaObject;

/* loaded from: classes.dex */
public class LuaTimer extends TimerX implements LuaGcable {
    private boolean mGc;
    private LuaTimerTask task;

    public LuaTimer(LuaContext luaContext, String str) {
        this(luaContext, str, (Object[]) null);
    }

    @Override // com.androlua.LuaGcable
    public void gc() {
        stop();
        this.mGc = true;
    }

    public boolean getEnabled() {
        return this.task.isEnabled();
    }

    public long getPeriod() {
        return this.task.getPeriod();
    }

    public boolean isEnabled() {
        return this.task.isEnabled();
    }

    @Override // com.androlua.LuaGcable
    public boolean isGc() {
        return this.mGc;
    }

    public void setEnabled(boolean z) {
        this.task.setEnabled(z);
    }

    public void setPeriod(long j2) {
        this.task.setPeriod(j2);
    }

    public void start(long j2, long j3) {
        schedule(this.task, j2, j3);
    }

    public void stop() {
        this.task.cancel();
    }

    public LuaTimer(LuaContext luaContext, String str, Object[] objArr) {
        super("LuaTimer");
        luaContext.regGc(this);
        this.task = new LuaTimerTask(luaContext, str, objArr);
    }

    public void start(long j2) {
        schedule(this.task, j2);
    }

    public LuaTimer(LuaContext luaContext, LuaObject luaObject) {
        this(luaContext, luaObject, (Object[]) null);
    }

    public LuaTimer(LuaContext luaContext, LuaObject luaObject, Object[] objArr) {
        super("LuaTimer");
        luaContext.regGc(this);
        this.task = new LuaTimerTask(luaContext, luaObject, objArr);
    }
}
