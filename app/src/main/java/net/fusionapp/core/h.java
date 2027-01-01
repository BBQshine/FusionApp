package net.fusionapp.core;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.text.TextUtils;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.WindowManager;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.os.HandlerCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleEventObserver;
import androidx.lifecycle.LifecycleOwner;

import com.androlua.LuaActivity;
import com.androlua.LuaApplication;
import com.androlua.LuaContext;
import com.androlua.LuaDexLoader;
import com.androlua.LuaGcable;
import com.androlua.LuaPrint;
import com.androlua.LuaThread;
import com.androlua.LuaUtil;
import com.bumptech.glide.Glide;
import com.luajava.JavaFunction;
import com.luajava.LuaException;
import com.luajava.LuaFunction;
import com.luajava.LuaState;
import com.luajava.LuaStateFactory;

import net.fusionapp.debug.DebugConsole;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Map;

/**
 * IDE preview Lua runtime context, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.h and its helper classes).
 *
 * <p>Error Toast now goes through DebugConsole.showEngineError, which is the
 * former PatchEngineToast behavior. Lifecycle cleanup uses
 * LuaStateGcGuard.gcIfPresent/gcGcableIfPresent, which is the former
 * PatchLuaDestroyGuard behavior.</p>
 */
public class h implements LuaContext {

    private Activity d;
    private String e;
    private String f;
    private LuaDexLoader g;
    private int h;
    private int i;
    private LuaState j;
    private String k;
    private String l;
    private String m;
    private String n;
    private boolean o = false;
    private ArrayList<LuaGcable> p = new ArrayList<>();
    private String q;
    private Handler r;
    private String s;
    private LuaFunction t;

    public h(AppCompatActivity activity) {
        this.d = activity;
        this.r = new d();
        this.j();
        this.g();
        activity.getLifecycle().addObserver(new LifecycleEventObserver() {
            @Override
            public void onStateChanged(LifecycleOwner owner, Lifecycle.Event event) {
                l(owner, event);
            }
        });
    }

    private void g() {
        LuaApplication application = (LuaApplication) this.d.getApplication();
        application.getLocalDir();
        this.l = application.getLibDir();
        this.f = application.getLuaCpath();
        this.q = application.getFusionDir();
        this.e = this.q;
        this.n = application.getLuaLpath();
        this.m = application.getLuaExtDir();
    }

    private void h() {
        try {
            this.j = LuaStateFactory.newLuaState();
            this.j.openLibs();
            this.j.pushJavaObject(this.d);
            this.j.setGlobal("activity");
            this.j.getGlobal("activity");
            this.j.setGlobal("this");
            this.j.pushContext(this);
            this.j.getGlobal("luajava");
            this.j.pushString(this.m);
            this.j.setField(-2, "luaextdir");
            this.j.pushString(this.e);
            this.j.setField(-2, "luadir");
            this.j.pushString(this.k);
            this.j.setField(-2, "luapath");
            this.j.pop(1);
            LuaPrint print = new LuaPrint(this, this.j);
            print.register("print");
            this.j.getGlobal("package");
            this.j.pushString(this.n);
            this.j.setField(-2, "path");
            this.j.pushString(this.f);
            this.j.setField(-2, "cpath");
            this.j.pop(1);
            this.t = this.j.getFunction("onError");
        } catch (Exception ignored) {
        }
        new JavaFunction(this.j) {
            @Override
            public int execute() {
                ((LuaThread) this.L.toJavaObject(2)).set(
                        this.L.toString(3), this.L.toJavaObject(4));
                return 0;
            }
        }.register("set");
        new JavaFunction(this.j) {
            @Override
            public int execute() {
                LuaThread thread = (LuaThread) this.L.toJavaObject(2);
                int top = this.L.getTop();
                if (top > 3) {
                    Object[] args = new Object[top - 3];
                    for (int index = 4; index <= top; index++) {
                        args[index - 4] = this.L.toJavaObject(index);
                    }
                    thread.call(this.L.toString(3), args);
                } else if (top == 3) {
                    thread.call(this.L.toString(3));
                }
                return 0;
            }
        }.register("call");
        if (this.o) {
            installIdePreviewGuards();
        }
    }

    /**
     * IDE preview only: wrap shell/file deletion entry points in the Lua state so
     * dynamically built commands cannot wipe the IDE's project data. The wrapper
     * is not installed in a packaged application (where this.o is false).
     */
    private void installIdePreviewGuards() {
        if (!this.o || this.j == null) {
            return;
        }
        if (!IdePreviewGuard.isEnabled(this.d)) {
            return;
        }
        new JavaFunction(this.j) {
            @Override
            public int execute() {
                String command = this.L.toString(2);
                String reason = IdePreviewGuard.blockedCommandReason(
                        h.this.d, command);
                if (reason == null) {
                    this.L.pushNil();
                } else {
                    this.L.pushString(reason);
                }
                return 1;
            }
        }.register("__fa2_ide_command_block_reason");
        new JavaFunction(this.j) {
            @Override
            public int execute() {
                String path = this.L.toString(2);
                String reason = IdePreviewGuard.blockedRemoveReason(
                        h.this.d, path);
                if (reason == null) {
                    this.L.pushNil();
                } else {
                    this.L.pushString(reason);
                }
                return 1;
            }
        }.register("__fa2_ide_path_block_reason");

        String wrapper = ""
                + "local __fa2_os_execute = os.execute\n"
                + "os.execute = function(cmd)\n"
                + "  if cmd ~= nil then\n"
                + "    local reason = __fa2_ide_command_block_reason(tostring(cmd))\n"
                + "    if reason then error(reason, 2) end\n"
                + "  end\n"
                + "  return __fa2_os_execute(cmd)\n"
                + "end\n"
                + "local __fa2_os_remove = os.remove\n"
                + "os.remove = function(path)\n"
                + "  if path ~= nil then\n"
                + "    local reason = __fa2_ide_path_block_reason(tostring(path))\n"
                + "    if reason then error(reason, 2) end\n"
                + "  end\n"
                + "  return __fa2_os_remove(path)\n"
                + "end\n"
                + "local __fa2_os_rename = os.rename\n"
                + "os.rename = function(oldPath, newPath)\n"
                + "  if oldPath ~= nil then\n"
                + "    local reason = __fa2_ide_path_block_reason(tostring(oldPath))\n"
                + "    if reason then error(reason, 2) end\n"
                + "  end\n"
                + "  if newPath ~= nil then\n"
                + "    local reason = __fa2_ide_path_block_reason(tostring(newPath))\n"
                + "    if reason then error(reason, 2) end\n"
                + "  end\n"
                + "  return __fa2_os_rename(oldPath, newPath)\n"
                + "end\n"
                + "if io and io.popen then\n"
                + "  local __fa2_io_popen = io.popen\n"
                + "  io.popen = function(cmd, mode)\n"
                + "    if cmd ~= nil then\n"
                + "      local reason = __fa2_ide_command_block_reason(tostring(cmd))\n"
                + "      if reason then error(reason, 2) end\n"
                + "    end\n"
                + "    return __fa2_io_popen(cmd, mode)\n"
                + "  end\n"
                + "end\n";
        int top = this.j.getTop();
        int status = this.j.LloadString(wrapper);
        if (status == 0) {
            status = this.j.pcall(0, 0, 0);
        }
        if (status != 0) {
            Log.w("IdePreviewGuard", "install: " + this.j.toString(-1));
            this.j.pop(1);
        }
        this.j.setTop(top);
    }

    private void j() {
        WindowManager manager = (WindowManager) this.d.getSystemService("window");
        DisplayMetrics metrics = new DisplayMetrics();
        manager.getDefaultDisplay().getMetrics(metrics);
        this.h = metrics.widthPixels;
        this.i = metrics.heightPixels;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Throwable> void throwUnchecked(Throwable error) throws T {
        throw (T) error;
    }

    private void t(String name, Object value) {
        synchronized (this.j) {
            try {
                this.j.pushObjectValue(value);
                this.j.setGlobal(name);
            } catch (Exception error) {
                if (!(error instanceof LuaException)) {
                    if (error instanceof RuntimeException) {
                        throw (RuntimeException) error;
                    }
                    throw new RuntimeException(error);
                }
                this.sendError("setField", error);
            }
        }
    }

    public void c(String path) {
        this.n = path + "/?.lua;" + path + "/lua/?.lua;" + path
                + "/?/init.lua;" + this.n;
    }

    public void call(String name, Object... args) {
        if (args.length == 0) {
            this.o(2, name);
        } else {
            this.p(3, name, args);
        }
    }

    public Object d(String name, Object... args) {
        try {
            byte[] code = this.r(name);
            LuaState state = this.getLuaState();
            state.setTop(0);
            int status = this.getLuaState().LloadBuffer(code, name);
            if (status == 0) {
                this.getLuaState().getGlobal("debug");
                this.getLuaState().getField(-1, "traceback");
                this.getLuaState().remove(-2);
                this.getLuaState().insert(-2);
                for (Object arg : args) {
                    this.getLuaState().pushObjectValue(arg);
                }
                status = this.getLuaState().pcall(args.length, 1,
                        -2 - args.length);
                if (status == 0) {
                    return this.getLuaState().toJavaObject(-1);
                }
            }
            throw new LuaException(LuaActivity.errorReason(status) + ": "
                    + this.getLuaState().toString(-1));
        } catch (Exception error) {
            this.sendMessage(error.toString());
            return null;
        }
    }

    public Object doFile(String path) {
        return this.doFile(path, new Object[0]);
    }

    public Object doFile(String path, Object... args) {
        try {
            if (TextUtils.isEmpty(path)) {
                throw new LuaException(": " + this.j.toString(-1));
            }
            String resolved = path;
            if (path.charAt(0) != '/') {
                resolved = this.e + "/" + path;
            }
            this.j.setTop(0);
            int status = this.j.LloadFile(resolved);
            if (status == 0) {
                this.j.getGlobal("debug");
                this.j.getField(-1, "traceback");
                this.j.remove(-2);
                this.j.insert(-2);
                for (Object arg : args) {
                    this.j.pushObjectValue(arg);
                }
                status = this.j.pcall(args.length, 1, -2 - args.length);
                if (status == 0) {
                    return this.j.toJavaObject(-1);
                }
            }
            Intent intent = new Intent();
            intent.putExtra("data", this.j.toString(-1));
            this.d.setResult(status, intent);
            throw new LuaException(LuaActivity.errorReason(status) + ": "
                    + this.j.toString(-1));
        } catch (LuaException error) {
            this.sendError("doFile", error);
            if (this.o) {
                net.fusionapp.core.g.c().d(1, error);
            }
            return null;
        }
    }

    public Object e(String code, Object... args) {
        try {
            LuaState state = this.getLuaState();
            state.setTop(0);
            int status = this.getLuaState().LloadString(code);
            if (status == 0) {
                this.getLuaState().getGlobal("debug");
                this.getLuaState().getField(-1, "traceback");
                this.getLuaState().remove(-2);
                this.getLuaState().insert(-2);
                for (Object arg : args) {
                    this.getLuaState().pushObjectValue(arg);
                }
                status = this.getLuaState().pcall(args.length, 1,
                        -2 - args.length);
                if (status == 0) {
                    return this.getLuaState().toJavaObject(-1);
                }
            }
            throw new LuaException(LuaActivity.errorReason(status) + ": "
                    + this.getLuaState().toString(-1));
        } catch (Exception error) {
            if (!(error instanceof LuaException)) {
                if (error instanceof RuntimeException) {
                    throw (RuntimeException) error;
                }
                throw new RuntimeException(error);
            }
            this.sendMessage(error.getMessage());
            return null;
        }
    }

    public Activity f() {
        return this.d;
    }

    public Context getContext() {
        return this.d;
    }

    public String getFusionDir() {
        return this.q;
    }

    public Map getGlobalData() {
        return ((LuaApplication) this.d.getApplication()).getGlobalData();
    }

    public String getLuaCpath() {
        return this.f;
    }

    public LuaDexLoader getLuaDexLoader() {
        return this.g;
    }

    public String getLuaDir() {
        return this.q;
    }

    public String getLuaDir(String dir) {
        return this.getLuaDir() + File.separatorChar + dir;
    }

    public String getLuaExtDir() {
        return this.m;
    }

    public String getLuaExtDir(String dir) {
        File file = new File(this.getLuaExtDir(), dir);
        if (!file.exists() && !file.mkdirs()) {
            return null;
        }
        return file.getAbsolutePath();
    }

    public String getLuaExtPath(String path) {
        return new File(this.getLuaExtDir(), path).getAbsolutePath();
    }

    public String getLuaExtPath(String dir, String path) {
        return new File(this.getLuaExtDir(dir), path).getAbsolutePath();
    }

    public String getLuaLpath() {
        return this.n;
    }

    public String getLuaPath() {
        return this.k;
    }

    public String getLuaPath(String unused) {
        return null;
    }

    public String getLuaPath(String unused, String unused2) {
        return null;
    }

    public LuaState getLuaState() {
        return this.j;
    }

    public String getProjectDir() {
        return this.s;
    }

    public int getScreenHeight() {
        return this.i;
    }

    public int getScreenWidth() {
        return this.h;
    }

    public Object getSharedData(String key) {
        return LuaApplication.getInstance().getSharedData(key);
    }

    public Object getSharedData(String key, Object fallback) {
        return LuaApplication.getInstance().getSharedData(key, fallback);
    }

    public void i() {
        try {
            this.c(this.e);
            this.c(this.q);
            this.h();
            this.g = new LuaDexLoader(this);
            this.g.loadLibs();
        } catch (Exception error) {
            this.sendError("initLuaEnv", error);
        }
    }

    public Object loadLib(String name) {
        int dot = name.indexOf(".");
        String shortName = dot > 0 ? name.substring(0, dot) : name;
        File lib = new File(this.l + "/lib" + shortName + ".so");
        if (!lib.exists()) {
            File bundled = new File(this.e + "/lib" + shortName + ".so");
            if (!bundled.exists()) {
                throwUnchecked(new LuaException("can not find lib " + name));
                return null;
            }
            LuaUtil.copyFile(bundled.toString(), lib.toString());
        }
        return this.j.getLuaObject("require").call(name);
    }

    public void l(LifecycleOwner owner, Lifecycle.Event event) {
        this.k(owner, event);
    }

    static boolean a(h context) {
        return context.o;
    }

    static void b(h context, String name, Object value) {
        context.t(name, value);
    }

    private boolean destroyCleanupScheduled;
    private boolean destroyCleanupDone;

    private void k(LifecycleOwner owner, Lifecycle.Event event) {
        if (event != Lifecycle.Event.ON_DESTROY) {
            return;
        }
        if (!this.o) {
            destroyLuaRuntime();
            return;
        }
        // IDE preview: Lua GC calls LuaJavaAPI.javaClose(), which recycles
        // Bitmap / BitmapDrawable userdata. If a page handed one of those
        // bitmaps to Glide, releasing the Glide request during Activity
        // destroy then computes the size of an already recycled bitmap and
        // crashes "Cannot obtain size for recycled Bitmap". Wait until the
        // Activity's fragments and Glide requests are destroyed, then drop
        // Glide's memory cache while bitmaps are still alive before Lua GC
        // reclaims them.
        if (this.destroyCleanupScheduled || this.destroyCleanupDone) {
            return;
        }
        this.destroyCleanupScheduled = true;
        Runnable cleanup = new Runnable() {
            @Override
            public void run() {
                destroyCleanupScheduled = false;
                if (destroyCleanupDone) {
                    return;
                }
                destroyCleanupDone = true;
                clearGlideBeforeLuaCleanup();
                destroyLuaRuntime();
            }
        };
        if (this.r != null) {
            this.r.post(cleanup);
        } else {
            cleanup.run();
        }
    }

    private void clearGlideBeforeLuaCleanup() {
        try {
            Context appContext = this.d != null
                    ? this.d.getApplicationContext() : null;
            if (appContext != null) {
                Glide.get(appContext).clearMemory();
            }
        } catch (Throwable error) {
            Log.w("IdePreviewGuard", "skip Glide cleanup during destroy", error);
        }
    }

    private void destroyLuaRuntime() {
        for (LuaGcable gcable : this.p) {
            if (!gcable.isGc()) {
                LuaStateGcGuard.gcGcableIfPresent(gcable);
            }
        }
        System.gc();
        LuaStateGcGuard.gcIfPresent(this.j, 2, 1);
    }

    private void m(String where, Exception error) {
        Toast.makeText(this.d, where + ":" + error.getMessage(),
                Toast.LENGTH_SHORT).show();
    }

    public void n(String where, Exception error) {
        DebugConsole.showEngineError(this.d, where, error);
    }

    public void o(int what, String message) {
        Message msg = new Message();
        Bundle data = new Bundle();
        data.putString("data", message);
        msg.setData(data);
        msg.what = what;
        this.r.sendMessage(msg);
    }

    public void p(int what, String message, Object[] args) {
        Message msg = new Message();
        Bundle data = new Bundle();
        data.putString("data", message);
        data.putSerializable("args", args);
        msg.setData(data);
        msg.what = what;
        this.r.sendMessage(msg);
    }

    public byte[] r(String name) throws IOException {
        InputStream input = this.f().getAssets().open(name);
        return this.q(input);
    }

    private static byte[] q(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(4096);
        byte[] buffer = new byte[4096];
        int count;
        while ((count = input.read(buffer)) != -1) {
            output.write(buffer, 0, count);
        }
        byte[] data = output.toByteArray();
        output.close();
        return data;
    }

    public void regGc(LuaGcable gcable) {
        this.p.add(gcable);
    }

    public Object runFunction(String name, Object... args) {
        LuaState state = this.j;
        if (state == null) {
            return null;
        }
        synchronized (state) {
            try {
                this.j.setTop(0);
                this.j.pushGlobalTable();
                this.j.pushString(name);
                this.j.rawGet(-2);
                if (!this.j.isFunction(-1)) {
                    return null;
                }
                this.j.getGlobal("debug");
                this.j.getField(-1, "traceback");
                this.j.remove(-2);
                this.j.insert(-2);
                for (Object arg : args) {
                    this.j.pushObjectValue(arg);
                }
                int status = this.j.pcall(args.length, 1, -2 - args.length);
                if (status == 0) {
                    return this.j.toJavaObject(-1);
                }
                throw new LuaException(LuaActivity.errorReason(status)
                        + ": " + this.j.toString(-1));
            } catch (Exception error) {
                if (!(error instanceof LuaException)) {
                    if (error instanceof RuntimeException) {
                        throw (RuntimeException) error;
                    }
                    throw new RuntimeException(error);
                }
                this.sendError("runFunction", error);
                return null;
            }
        }
    }

    public void s(boolean debug) {
        this.o = debug;
    }

    public void sendError(String where, Exception error) {
        Log.d("fa2", "from:" + where + ",msg:" + error);
        Runnable report = () -> this.n(where, error);
        if (Looper.myLooper() == Looper.getMainLooper()) {
            report.run();
        } else {
            this.f().runOnUiThread(report);
        }
        LuaFunction onError = this.t;
        if (onError == null) {
            return;
        }
        try {
            onError.call(new Object[]{where, error});
        } catch (Exception ignored) {
        }
    }

    public void sendMessage(String message) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            HandlerCompat.createAsync(Looper.getMainLooper())
                    .post(() -> this.sendMessage(message));
            return;
        }
        Toast.makeText(this.d, message, Toast.LENGTH_SHORT).show();
    }

    public void set(String name, Object value) {
    }

    public void setLuaExtDir(String dir) {
        if (Environment.getExternalStorageState().equals("mounted")) {
            this.m = new File(Environment.getExternalStorageDirectory()
                    .getAbsolutePath(), dir).getAbsolutePath();
        } else {
            for (File storage : new File("/storage").listFiles()) {
                String[] children = storage.list();
                if (children != null && children.length > 5) {
                    this.m = new File(storage, dir).getAbsolutePath();
                }
            }
            if (this.m == null) {
                this.m = this.d.getDir(dir, 0).getAbsolutePath();
            }
        }
        File directory = new File(this.m);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }

    public boolean setSharedData(String key, Object value) {
        return LuaApplication.getInstance().setSharedData(key, value);
    }

    public void u(String fusionDir) {
        this.q = fusionDir;
    }

    public void v(String projectDir) {
        this.s = projectDir;
    }

    public class d extends Handler {
        public d() {
        }

        @Override
        public void handleMessage(Message message) {
            super.handleMessage(message);
            int what = message.what;
            if (what == 0) {
                String text = message.getData().getString("data");
                if (h.this.o) {
                    Toast.makeText(h.this.getContext(), text,
                            Toast.LENGTH_SHORT).show();
                }
            } else if (what == 1) {
                Bundle data = message.getData();
                h.this.t(data.getString("data"),
                        ((Object[]) data.getSerializable("args"))[0]);
            } else if (what == 2) {
                h.this.runFunction(message.getData().getString("data"),
                        new Object[0]);
            } else if (what == 3) {
                String name = message.getData().getString("data");
                Serializable args = message.getData().getSerializable("args");
                h.this.runFunction(name, (Object[]) args);
            }
        }
    }
}
