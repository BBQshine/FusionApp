package com.androlua;

import androidx.core.app.NotificationCompat;
import com.androlua.util.AsyncTaskX;
import com.luajava.JavaFunction;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaStateFactory;
import net.fusionapp.core.FusionApp;

/* loaded from: classes.dex */
public class LuaAsyncTask extends AsyncTaskX implements LuaGcable {
    private LuaState L;
    private Object[] loadeds;
    private byte[] mBuffer;
    private LuaObject mCallback;
    private long mDelay;
    private boolean mGc;
    private LuaContext mLuaContext;
    private LuaObject mUpdate;

    static {
        AsyncTaskX.setDefaultExecutor(AsyncTaskX.THREAD_POOL_EXECUTOR);
    }

    public LuaAsyncTask(LuaContext luaContext, long j2, LuaObject luaObject) {
        this.mDelay = 0L;
        luaContext.regGc(this);
        this.mLuaContext = luaContext;
        this.mDelay = j2;
        this.mCallback = luaObject;
    }

    private String errorReason(int i2) {
        switch (i2) {
            case 1:
                return "Yield error";
            case 2:
                return "Runtime error";
            case 3:
                return "Syntax error";
            case 4:
                return "Out of memory";
            case 5:
                return "GC error";
            case 6:
                return "error error";
            default:
                return "Unknown error " + i2;
        }
    }

    @Override // com.androlua.util.AsyncTaskX
    protected Object doInBackground(Object[] objArr) {
        long j2 = this.mDelay;
        if (j2 != 0) {
            try {
                Thread.sleep(j2);
            } catch (InterruptedException unused) {
            }
            return objArr;
        }
        LuaState newLuaState = LuaStateFactory.newLuaState();
        this.L = newLuaState;
        newLuaState.openLibs();
        this.L.pushJavaObject(this.mLuaContext.getContext());
        LuaContext luaContext = this.mLuaContext;
        if ((luaContext instanceof LuaActivity) || (luaContext.getContext() instanceof FusionApp)) {
            this.L.setGlobal("activity");
        } else if (this.mLuaContext instanceof LuaService) {
            this.L.setGlobal(NotificationCompat.CATEGORY_SERVICE);
        }
        this.L.pushJavaObject(this);
        this.L.setGlobal("this");
        this.L.pushContext(this.mLuaContext);
        this.L.getGlobal("luajava");
        this.L.pushString(this.mLuaContext.getLuaDir());
        this.L.setField(-2, "luadir");
        this.L.pop(1);
        try {
            new LuaPrint(this.mLuaContext, this.L).register("print");
            new JavaFunction(this.L) { // from class: com.androlua.LuaAsyncTask.1
                @Override // com.luajava.JavaFunction
                public int execute() {
                    LuaAsyncTask.this.update(((JavaFunction) this).L.toJavaObject(2));
                    return 0;
                }
            }.register("update");
            this.L.getGlobal("package");
            this.L.pushString(this.mLuaContext.getLuaLpath());
            this.L.setField(-2, "path");
            this.L.pushString(this.mLuaContext.getLuaCpath());
            this.L.setField(-2, "cpath");
            this.L.pop(1);
        } catch (LuaException e2) {
            this.mLuaContext.sendError("AsyncTask", e2);
        }
        if (this.loadeds != null) {
            try {
                this.L.getLuaObject("require").call("import");
                LuaObject luaObject = this.L.getLuaObject("import");
                for (Object obj : this.loadeds) {
                    luaObject.call(obj.toString());
                }
            } catch (LuaException unused2) {
            }
        }
        try {
            this.L.setTop(0);
            int LloadBuffer = this.L.LloadBuffer(this.mBuffer, "LuaAsyncTask");
            if (LloadBuffer == 0) {
                this.L.getGlobal("debug");
                this.L.getField(-1, "traceback");
                this.L.remove(-2);
                this.L.insert(-2);
                int length = objArr.length;
                for (Object obj2 : objArr) {
                    this.L.pushObjectValue(obj2);
                }
                LloadBuffer = this.L.pcall(length, -1, (-2) - length);
                if (LloadBuffer == 0) {
                    int top = this.L.getTop() - 1;
                    Object[] objArr2 = new Object[top];
                    for (int i2 = 0; i2 < top; i2++) {
                        objArr2[i2] = this.L.toJavaObject(i2 + 2);
                    }
                    return objArr2;
                }
            }
            throw new LuaException(errorReason(LloadBuffer) + ": " + this.L.toString(-1));
        } catch (Exception e3) {
            this.mLuaContext.sendError("doInBackground", e3);
            return null;
        }
    }

    public void execute() {
        super.execute(new Object[0]);
    }

    @Override // com.androlua.LuaGcable
    public void gc() {
        if (getStatus() == AsyncTaskX.Status.RUNNING) {
            cancel(true);
        }
        this.mGc = true;
    }

    @Override // com.androlua.LuaGcable
    public boolean isGc() {
        return this.mGc;
    }

    @Override // com.androlua.util.AsyncTaskX
    protected void onPostExecute(Object obj) {
        if (isCancelled()) {
            return;
        }
        try {
            LuaObject luaObject = this.mCallback;
            if (luaObject != null) {
                luaObject.call((Object[]) obj);
            }
        } catch (LuaException e2) {
            this.mLuaContext.sendError("onPostExecute", e2);
        }
        LuaState luaState = this.L;
        if (luaState != null) {
            luaState.gc(2, 1);
        }
        System.gc();
    }

    @Override // com.androlua.util.AsyncTaskX
    protected void onProgressUpdate(Object[] objArr) {
        try {
            LuaObject luaObject = this.mUpdate;
            if (luaObject != null) {
                luaObject.call(objArr);
            }
        } catch (LuaException e2) {
            this.mLuaContext.sendError("onProgressUpdate", e2);
        }
        super.onProgressUpdate(objArr);
    }

    public void update(Object obj) {
        publishProgress(obj);
    }

    public void update(String str) {
        publishProgress(str);
    }

    public void update(int i2) {
        publishProgress(Integer.valueOf(i2));
    }

    public LuaAsyncTask(LuaContext luaContext, String str, LuaObject luaObject) {
        this.mDelay = 0L;
        luaContext.regGc(this);
        this.mLuaContext = luaContext;
        this.mBuffer = str.getBytes();
        this.mCallback = luaObject;
    }

    public LuaAsyncTask(LuaContext luaContext, LuaObject luaObject, LuaObject luaObject2) {
        this.mDelay = 0L;
        luaContext.regGc(this);
        this.mLuaContext = luaContext;
        this.mBuffer = luaObject.dump();
        this.mCallback = luaObject2;
        LuaObject field = luaObject.getLuaState().getLuaObject("luajava").getField("imported");
        if (field.isNil()) {
            return;
        }
        this.loadeds = field.asArray();
    }

    public LuaAsyncTask(LuaContext luaContext, LuaObject luaObject, LuaObject luaObject2, LuaObject luaObject3) {
        this.mDelay = 0L;
        luaContext.regGc(this);
        this.mLuaContext = luaContext;
        this.mBuffer = luaObject.dump();
        this.mUpdate = luaObject2;
        this.mCallback = luaObject3;
    }
}
