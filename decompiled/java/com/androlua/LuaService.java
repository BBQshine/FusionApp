package com.androlua;

import android.annotation.SuppressLint;
import android.app.Notification;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.AssetManager;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.util.Log;
import android.widget.Toast;
import androidx.core.app.NotificationCompat;
import com.androlua.LuaBroadcastReceiver;
import com.androlua.Ticker;
import com.luajava.JavaFunction;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaStateFactory;
import dalvik.system.DexClassLoader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/* loaded from: classes.dex */
public class LuaService extends Service implements LuaContext, LuaBroadcastReceiver.OnReceiveListener {
    private static LuaService _this;
    private LuaState L;
    private MainHandler handler;
    private long lastShow;
    private String libDir;
    private String localDir;
    public String luaCpath;
    public String luaDir;
    private String luaExtDir;
    private String luaLpath;
    private String luaMdDir;
    private String luaPath;
    private LuaDexLoader mLuaDexLoader;
    private BroadcastReceiver mReceiver;
    private LuaResources mResources;
    private String odexDir;
    private Toast toast;
    LuaBinder mBinder = new LuaBinder();
    private ArrayList<LuaGcable> gclist = new ArrayList<>();
    private StringBuilder output = new StringBuilder();
    private StringBuilder toastbuilder = new StringBuilder();

    public class LuaBinder extends Binder {
        public LuaBinder() {
        }

        public LuaService getService() {
            return LuaService.this;
        }
    }

    public class MainHandler extends Handler {
        public MainHandler() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
            super.handleMessage(message);
            int i2 = message.what;
            if (i2 == 0) {
                LuaService.this.showToast(message.getData().getString("data"));
                return;
            }
            if (i2 == 1) {
                Bundle data = message.getData();
                LuaService.this.setField(data.getString("data"), ((Object[]) data.getSerializable("args"))[0]);
            } else if (i2 == 2) {
                LuaService.this.runFunction(message.getData().getString("data"), new Object[0]);
            } else {
                if (i2 != 3) {
                    return;
                }
                LuaService.this.runFunction(message.getData().getString("data"), (Object[]) message.getData().getSerializable("args"));
            }
        }
    }

    private void copyFile(String str, String str2) {
        try {
            if (!new File(str).exists()) {
                return;
            }
            FileInputStream fileInputStream = new FileInputStream(str);
            FileOutputStream fileOutputStream = new FileOutputStream(str2);
            byte[] bArr = new byte[4096];
            int i2 = 0;
            while (true) {
                int read = fileInputStream.read(bArr);
                if (read == -1) {
                    fileInputStream.close();
                    return;
                } else {
                    i2 += read;
                    System.out.println(i2);
                    fileOutputStream.write(bArr, 0, read);
                }
            }
        } catch (Exception e2) {
            System.out.println("复制文件操作出错");
            e2.printStackTrace();
        }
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

    public static LuaService getService() {
        return _this;
    }

    private void initLua() {
        LuaState newLuaState = LuaStateFactory.newLuaState();
        this.L = newLuaState;
        newLuaState.openLibs();
        this.L.pushJavaObject(this);
        this.L.setGlobal(NotificationCompat.CATEGORY_SERVICE);
        this.L.getGlobal(NotificationCompat.CATEGORY_SERVICE);
        this.L.setGlobal("this");
        this.L.pushContext(this);
        this.L.getGlobal("luajava");
        this.L.pushString(this.luaExtDir);
        this.L.setField(-2, "luaextdir");
        this.L.pushString(this.luaDir);
        this.L.setField(-2, "luadir");
        this.L.pushString(this.luaPath);
        this.L.setField(-2, "luapath");
        this.L.pop(1);
        new LuaAssetLoader(this, this.L);
        this.L.getGlobal("package");
        this.L.pushString(this.luaLpath);
        this.L.setField(-2, "path");
        this.L.pushString(this.luaCpath);
        this.L.setField(-2, "cpath");
        this.L.pop(1);
        new JavaFunction(this.L) { // from class: com.androlua.LuaService.2
            @Override // com.luajava.JavaFunction
            public int execute() {
                if (((JavaFunction) this).L.getTop() < 2) {
                    LuaService.this.sendMessage("");
                    return 0;
                }
                for (int i2 = 2; i2 <= ((JavaFunction) this).L.getTop(); i2++) {
                    String str = null;
                    String typeName = ((JavaFunction) this).L.typeName(((JavaFunction) this).L.type(i2));
                    typeName.hashCode();
                    if (typeName.equals("userdata")) {
                        Object javaObject = ((JavaFunction) this).L.toJavaObject(i2);
                        if (javaObject != null) {
                            str = javaObject.toString();
                        }
                    } else {
                        str = !typeName.equals("boolean") ? ((JavaFunction) this).L.toString(i2) : ((JavaFunction) this).L.toBoolean(i2) ? "true" : "false";
                    }
                    if (str != null) {
                        typeName = str;
                    }
                    LuaService.this.output.append("\t");
                    LuaService.this.output.append(typeName);
                    LuaService.this.output.append("\t");
                }
                LuaService luaService = LuaService.this;
                luaService.sendMessage(luaService.output.toString().substring(1, LuaService.this.output.length() - 1));
                LuaService.this.output.setLength(0);
                return 0;
            }
        }.register("print");
        new JavaFunction(this.L) { // from class: com.androlua.LuaService.3
            @Override // com.luajava.JavaFunction
            public int execute() {
                ((LuaThread) ((JavaFunction) this).L.toJavaObject(2)).set(((JavaFunction) this).L.toString(3), ((JavaFunction) this).L.toJavaObject(4));
                return 0;
            }
        }.register("set");
        new JavaFunction(this.L) { // from class: com.androlua.LuaService.4
            @Override // com.luajava.JavaFunction
            public int execute() {
                LuaThread luaThread = (LuaThread) ((JavaFunction) this).L.toJavaObject(2);
                int top = ((JavaFunction) this).L.getTop();
                if (top <= 3) {
                    if (top != 3) {
                        return 0;
                    }
                    luaThread.call(((JavaFunction) this).L.toString(3));
                    return 0;
                }
                Object[] objArr = new Object[top - 3];
                for (int i2 = 4; i2 <= top; i2++) {
                    objArr[i2 - 4] = ((JavaFunction) this).L.toJavaObject(i2);
                }
                luaThread.call(((JavaFunction) this).L.toString(3), objArr);
                return 0;
            }
        }.register(NotificationCompat.CATEGORY_CALL);
    }

    private static byte[] readAll(InputStream inputStream) {
        ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream(4096);
        byte[] bArr = new byte[4096];
        while (true) {
            int read = inputStream.read(bArr);
            if (-1 == read) {
                byte[] byteArray = byteArrayOutputStream.toByteArray();
                byteArrayOutputStream.close();
                return byteArray;
            }
            byteArrayOutputStream.write(bArr, 0, read);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void setField(String str, Object obj) {
        try {
            this.L.pushObjectValue(obj);
            this.L.setGlobal(str);
        } catch (LuaException e2) {
            sendMessage(e2.getMessage());
        }
    }

    public void call(String str) {
        push(2, str);
    }

    public Object doAsset(String str, Object... objArr) {
        try {
            byte[] readAsset = readAsset(str);
            this.L.setTop(0);
            int LloadBuffer = this.L.LloadBuffer(readAsset, str);
            if (LloadBuffer == 0) {
                this.L.getGlobal("debug");
                this.L.getField(-1, "traceback");
                this.L.remove(-2);
                this.L.insert(-2);
                int length = objArr != null ? objArr.length : 0;
                for (int i2 = 0; i2 < length; i2++) {
                    this.L.pushObjectValue(objArr[i2]);
                }
                LloadBuffer = this.L.pcall(length, 0, (-2) - length);
                if (LloadBuffer == 0) {
                    return this.L.toJavaObject(-1);
                }
            }
            throw new LuaException(errorReason(LloadBuffer) + ": " + this.L.toString(-1));
        } catch (Exception e2) {
            sendMessage(e2.getMessage());
            return null;
        }
    }

    @Override // com.androlua.LuaContext
    public Object doFile(String str) {
        return doFile(str, new Object[0]);
    }

    public Object doString(String str, Object... objArr) {
        try {
            this.L.setTop(0);
            int LloadString = this.L.LloadString(str);
            if (LloadString == 0) {
                this.L.getGlobal("debug");
                this.L.getField(-1, "traceback");
                this.L.remove(-2);
                this.L.insert(-2);
                int length = objArr != null ? objArr.length : 0;
                for (int i2 = 0; i2 < length; i2++) {
                    this.L.pushObjectValue(objArr[i2]);
                }
                LloadString = this.L.pcall(length, 1, (-2) - length);
                if (LloadString == 0) {
                    return this.L.toJavaObject(-1);
                }
            }
            throw new LuaException(errorReason(LloadString) + ": " + this.L.toString(-1));
        } catch (LuaException e2) {
            sendMessage(e2.getMessage());
            return null;
        }
    }

    public Object get(String str) {
        this.L.getGlobal(str);
        return this.L.toJavaObject(-1);
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public AssetManager getAssets() {
        LuaDexLoader luaDexLoader = this.mLuaDexLoader;
        return (luaDexLoader == null || luaDexLoader.getAssets() == null) ? super.getAssets() : this.mLuaDexLoader.getAssets();
    }

    public LuaBinder getBinder() {
        return this.mBinder;
    }

    @Override // com.androlua.LuaContext
    public Context getContext() {
        return this;
    }

    @Override // com.androlua.LuaContext
    public String getFusionDir() {
        return null;
    }

    @Override // com.androlua.LuaContext
    public Map getGlobalData() {
        return LuaApplication.getInstance().getGlobalData();
    }

    public HashMap<String, String> getLibrarys() {
        return this.mLuaDexLoader.getLibrarys();
    }

    @Override // com.androlua.LuaContext
    public String getLuaCpath() {
        return this.luaCpath;
    }

    @Override // com.androlua.LuaContext
    public LuaDexLoader getLuaDexLoader() {
        return this.mLuaDexLoader;
    }

    @Override // com.androlua.LuaContext
    public String getLuaDir(String str) {
        File file = new File(this.luaDir + "/" + str);
        if (file.exists() || file.mkdirs()) {
            return file.getAbsolutePath();
        }
        return null;
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtDir(String str) {
        File file = new File(this.luaExtDir + "/" + str);
        if (file.exists() || file.mkdirs()) {
            return file.getAbsolutePath();
        }
        return null;
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtPath(String str) {
        return new File(getLuaExtDir(), str).getAbsolutePath();
    }

    @Override // com.androlua.LuaContext
    public String getLuaLpath() {
        return this.luaLpath;
    }

    @Override // com.androlua.LuaContext
    public String getLuaPath() {
        return this.luaPath;
    }

    public LuaResources getLuaResources() {
        Resources resources = super.getResources();
        LuaDexLoader luaDexLoader = this.mLuaDexLoader;
        if (luaDexLoader != null && luaDexLoader.getResources() != null) {
            resources = this.mLuaDexLoader.getResources();
        }
        LuaResources luaResources = new LuaResources(getAssets(), resources.getDisplayMetrics(), resources.getConfiguration());
        this.mResources = luaResources;
        luaResources.setSuperResources(resources);
        return this.mResources;
    }

    @Override // com.androlua.LuaContext
    public LuaState getLuaState() {
        return this.L;
    }

    @Override // com.androlua.LuaContext
    public String getProjectDir() {
        return null;
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public Resources getResources() {
        LuaDexLoader luaDexLoader = this.mLuaDexLoader;
        if (luaDexLoader != null && luaDexLoader.getResources() != null) {
            return this.mLuaDexLoader.getResources();
        }
        LuaResources luaResources = this.mResources;
        return luaResources != null ? luaResources : super.getResources();
    }

    @Override // com.androlua.LuaContext
    public int getScreenHeight() {
        return getResources().getDisplayMetrics().heightPixels;
    }

    @Override // com.androlua.LuaContext
    public int getScreenWidth() {
        return getResources().getDisplayMetrics().widthPixels;
    }

    @Override // com.androlua.LuaContext
    public Object getSharedData(String str) {
        return LuaApplication.getInstance().getSharedData(str);
    }

    public Resources getSuperResources() {
        return super.getResources();
    }

    public DexClassLoader loadDex(String str) {
        return this.mLuaDexLoader.loadDex(str);
    }

    @Override // com.androlua.LuaContext
    public Object loadLib(String str) {
        int indexOf = str.indexOf(".");
        String substring = indexOf > 0 ? str.substring(0, indexOf) : str;
        if (!new File(this.libDir + "/lib" + substring + ".so").exists()) {
            if (!new File(this.luaDir + "/lib" + substring + ".so").exists()) {
                throw new LuaException("can not find lib " + str);
            }
            copyFile(this.luaDir + "/lib" + substring + ".so", this.libDir + "/lib" + substring + ".so");
        }
        return this.L.getLuaObject("require").call(str);
    }

    public void loadResources(String str) {
        this.mLuaDexLoader.loadResources(str);
    }

    public LuaAsyncTask newTask(LuaObject luaObject) {
        return newTask(luaObject, null, null);
    }

    public LuaThread newThread(LuaObject luaObject) {
        return newThread(luaObject, null);
    }

    public LuaTimer newTimer(LuaObject luaObject) {
        return newTimer(luaObject, null);
    }

    @Override // android.app.Service
    public IBinder onBind(Intent intent) {
        startForeground(1, new Notification());
        return new LuaBinder();
    }

    @Override // android.app.Service
    public void onCreate() {
        super.onCreate();
        _this = this;
        LuaApplication luaApplication = (LuaApplication) getApplication();
        this.localDir = luaApplication.getLocalDir();
        this.odexDir = luaApplication.getOdexDir();
        this.libDir = luaApplication.getLibDir();
        this.luaMdDir = luaApplication.getMdDir();
        this.luaCpath = luaApplication.getLuaCpath();
        this.luaDir = this.localDir;
        this.luaLpath = luaApplication.getLuaLpath();
        this.luaExtDir = luaApplication.getLuaExtDir();
        this.handler = new MainHandler();
    }

    @Override // android.app.Service
    public void onDestroy() {
        runFunction("onDestroy", new Object[0]);
        BroadcastReceiver broadcastReceiver = this.mReceiver;
        if (broadcastReceiver != null) {
            unregisterReceiver(broadcastReceiver);
        }
        super.onDestroy();
    }

    @Override // com.androlua.LuaBroadcastReceiver.OnReceiveListener
    public void onReceive(Context context, Intent intent) {
        runFunction("onReceive", context, intent);
    }

    @Override // android.app.Service
    public int onStartCommand(Intent intent, int i2, int i3) {
        _this = this;
        if (this.L == null) {
            startForeground(1, new Notification());
            this.luaPath = intent.getStringExtra("luaPath");
            this.luaDir = intent.getStringExtra("luaDir");
            this.luaLpath = this.luaDir + "/?.lua;" + this.luaDir + "/lua/?.lua;" + this.luaDir + "/?/init.lua;" + this.luaLpath;
            Uri data = intent.getData();
            try {
                initLua();
                LuaDexLoader luaDexLoader = new LuaDexLoader(this);
                this.mLuaDexLoader = luaDexLoader;
                luaDexLoader.loadLibs();
                if (data != null) {
                    doFile(data.getPath());
                } else {
                    doFile("service.lua");
                }
            } catch (Exception e2) {
                sendMessage(e2.getMessage());
            }
        }
        runFunction("onStartCommand", intent, Integer.valueOf(i2), Integer.valueOf(i3));
        runFunction("onStart", (Object[]) intent.getSerializableExtra("arg"));
        return super.onStartCommand(intent, i2, i3);
    }

    @Override // android.app.Service
    public boolean onUnbind(Intent intent) {
        return super.onUnbind(intent);
    }

    public void push(int i2, String str) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString("data", str);
        message.setData(bundle);
        message.what = i2;
        this.handler.sendMessage(message);
    }

    public byte[] readAsset(String str) {
        InputStream open = getAssets().open(str);
        byte[] readAll = readAll(open);
        open.close();
        return readAll;
    }

    @Override // com.androlua.LuaContext
    public void regGc(LuaGcable luaGcable) {
        this.gclist.add(luaGcable);
    }

    public Intent registerReceiver(LuaBroadcastReceiver luaBroadcastReceiver, IntentFilter intentFilter) {
        return super.registerReceiver((BroadcastReceiver) luaBroadcastReceiver, intentFilter);
    }

    @Override // com.androlua.LuaContext
    public Object runFunction(String str, Object... objArr) {
        LuaState luaState = this.L;
        if (luaState == null) {
            return null;
        }
        try {
            luaState.setTop(0);
            this.L.getGlobal(str);
            if (!this.L.isFunction(-1)) {
                return null;
            }
            this.L.getGlobal("debug");
            this.L.getField(-1, "traceback");
            this.L.remove(-2);
            this.L.insert(-2);
            int length = objArr != null ? objArr.length : 0;
            for (int i2 = 0; i2 < length; i2++) {
                this.L.pushObjectValue(objArr[i2]);
            }
            int pcall = this.L.pcall(length, 1, (-2) - length);
            if (pcall == 0) {
                return this.L.toJavaObject(-1);
            }
            throw new LuaException(errorReason(pcall) + ": " + this.L.toString(-1));
        } catch (LuaException e2) {
            sendMessage(str + " " + e2.getMessage());
            return null;
        }
    }

    @Override // com.androlua.LuaContext
    public void sendError(String str, Exception exc) {
        runFunction("onError", str, exc);
    }

    @Override // com.androlua.LuaContext
    public void sendMessage(String str) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString("data", str);
        message.setData(bundle);
        message.what = 0;
        this.handler.sendMessage(message);
        Log.i("lua", str);
    }

    @Override // com.androlua.LuaContext
    public void set(String str, Object obj) {
        push(1, str, new Object[]{obj});
    }

    public void setBinder(LuaBinder luaBinder) {
        this.mBinder = luaBinder;
    }

    @Override // com.androlua.LuaContext
    public void setLuaExtDir(String str) {
        if (Environment.getExternalStorageState().equals("mounted")) {
            this.luaExtDir = new File(Environment.getExternalStorageDirectory().getAbsolutePath(), str).getAbsolutePath();
        } else {
            for (File file : new File("/storage").listFiles()) {
                String[] list = file.list();
                if (list != null && list.length > 5) {
                    this.luaExtDir = new File(file, str).getAbsolutePath();
                }
            }
            if (this.luaExtDir == null) {
                this.luaExtDir = getDir(str, 0).getAbsolutePath();
            }
        }
        File file2 = new File(this.luaExtDir);
        if (file2.exists()) {
            return;
        }
        file2.mkdirs();
    }

    @Override // com.androlua.LuaContext
    public boolean setSharedData(String str, Object obj) {
        return LuaApplication.getInstance().setSharedData(str, obj);
    }

    @SuppressLint({"ShowToast"})
    public void showToast(String str) {
        try {
            long currentTimeMillis = System.currentTimeMillis();
            if (this.toast != null && currentTimeMillis - this.lastShow <= 1000) {
                this.toastbuilder.append("\n");
                this.toastbuilder.append(str);
                this.toast.setText(this.toastbuilder.toString());
                this.toast.setDuration(1);
                this.lastShow = currentTimeMillis;
                this.toast.show();
            }
            this.toastbuilder.setLength(0);
            this.toast = Toast.makeText(this, str, 1);
            this.toastbuilder.append(str);
            this.lastShow = currentTimeMillis;
            this.toast.show();
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }

    public LuaAsyncTask task(long j2, LuaObject luaObject) {
        return task(j2, (Object[]) null, (LuaObject) null);
    }

    public LuaThread thread(LuaObject luaObject) {
        LuaThread newThread = newThread(luaObject, null);
        newThread.start();
        return newThread;
    }

    public Ticker ticker(final LuaObject luaObject, long j2) {
        Ticker ticker = new Ticker();
        ticker.setOnTickListener(new Ticker.OnTickListener() { // from class: com.androlua.LuaService.1
            @Override // com.androlua.Ticker.OnTickListener
            public void onTick() {
                try {
                    luaObject.call(new Object[0]);
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaService.this.sendError("onTick", e2);
                }
            }
        });
        ticker.setPeriod(j2);
        ticker.start();
        return ticker;
    }

    public LuaTimer timer(LuaObject luaObject, long j2) {
        return timer(luaObject, 0L, j2, null);
    }

    @Override // com.androlua.LuaContext
    public void call(String str, Object[] objArr) {
        if (objArr.length == 0) {
            push(2, str);
        } else {
            push(3, str, objArr);
        }
    }

    @Override // com.androlua.LuaContext
    public Object doFile(String str, Object[] objArr) {
        try {
            if (str.charAt(0) != '/') {
                str = this.luaDir + "/" + str;
            }
            this.L.setTop(0);
            int LloadFile = this.L.LloadFile(str);
            if (LloadFile == 0) {
                this.L.getGlobal("debug");
                this.L.getField(-1, "traceback");
                this.L.remove(-2);
                this.L.insert(-2);
                int length = objArr != null ? objArr.length : 0;
                for (int i2 = 0; i2 < length; i2++) {
                    this.L.pushObjectValue(objArr[i2]);
                }
                LloadFile = this.L.pcall(length, 1, (-2) - length);
                if (LloadFile == 0) {
                    return this.L.toJavaObject(-1);
                }
            }
            throw new LuaException(errorReason(LloadFile) + ": " + this.L.toString(-1));
        } catch (LuaException e2) {
            sendMessage(e2.getMessage());
            return null;
        }
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtPath(String str, String str2) {
        return new File(getLuaExtDir(str), str2).getAbsolutePath();
    }

    @Override // com.androlua.LuaContext
    public String getLuaPath(String str) {
        return new File(getLuaDir(), str).getAbsolutePath();
    }

    @Override // com.androlua.LuaContext
    public Object getSharedData(String str, Object obj) {
        return LuaApplication.getInstance().getSharedData(str, obj);
    }

    public LuaAsyncTask newTask(LuaObject luaObject, LuaObject luaObject2) {
        return newTask(luaObject, null, luaObject2);
    }

    public LuaThread newThread(LuaObject luaObject, Object[] objArr) {
        return new LuaThread((LuaContext) this, luaObject, true, objArr);
    }

    public LuaTimer newTimer(LuaObject luaObject, Object[] objArr) {
        return new LuaTimer(this, luaObject, objArr);
    }

    public Intent registerReceiver(LuaBroadcastReceiver.OnReceiveListener onReceiveListener, IntentFilter intentFilter) {
        return super.registerReceiver((BroadcastReceiver) new LuaBroadcastReceiver(onReceiveListener), intentFilter);
    }

    public LuaAsyncTask task(long j2, Object[] objArr, LuaObject luaObject) {
        LuaAsyncTask luaAsyncTask = new LuaAsyncTask(this, j2, luaObject);
        luaAsyncTask.execute(objArr);
        return luaAsyncTask;
    }

    public LuaTimer timer(LuaObject luaObject, long j2, Object[] objArr) {
        return timer(luaObject, 0L, j2, objArr);
    }

    @Override // com.androlua.LuaContext
    public String getLuaPath(String str, String str2) {
        return new File(getLuaDir(str), str2).getAbsolutePath();
    }

    public LuaAsyncTask newTask(LuaObject luaObject, LuaObject luaObject2, LuaObject luaObject3) {
        return new LuaAsyncTask(this, luaObject, luaObject2, luaObject3);
    }

    public LuaThread thread(LuaObject luaObject, Object[] objArr) {
        LuaThread luaThread = new LuaThread((LuaContext) this, luaObject, true, objArr);
        luaThread.start();
        return luaThread;
    }

    public LuaTimer timer(LuaObject luaObject, long j2, long j3) {
        return timer(luaObject, j2, j3, null);
    }

    public Intent registerReceiver(IntentFilter intentFilter) {
        BroadcastReceiver broadcastReceiver = this.mReceiver;
        if (broadcastReceiver != null) {
            unregisterReceiver(broadcastReceiver);
        }
        LuaBroadcastReceiver luaBroadcastReceiver = new LuaBroadcastReceiver(this);
        this.mReceiver = luaBroadcastReceiver;
        return super.registerReceiver((BroadcastReceiver) luaBroadcastReceiver, intentFilter);
    }

    public LuaAsyncTask task(LuaObject luaObject) {
        return task(luaObject, null, null, null);
    }

    public LuaTimer timer(LuaObject luaObject, long j2, long j3, Object[] objArr) {
        LuaTimer luaTimer = new LuaTimer(this, luaObject, objArr);
        luaTimer.start(j2, j3);
        return luaTimer;
    }

    @Override // com.androlua.LuaContext
    public String getLuaDir() {
        return this.luaDir;
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtDir() {
        return this.luaExtDir;
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr) {
        return task(luaObject, objArr, null, null);
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr, LuaObject luaObject2) {
        return task(luaObject, null, null, luaObject2);
    }

    /* JADX WARN: Multi-variable type inference failed */
    public void push(int i2, String str, Object[] objArr) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString("data", str);
        bundle.putSerializable("args", objArr);
        message.setData(bundle);
        message.what = i2;
        this.handler.sendMessage(message);
    }

    public LuaAsyncTask task(LuaObject luaObject, LuaObject luaObject2, LuaObject luaObject3) {
        return task(luaObject, null, luaObject2, luaObject3);
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr, LuaObject luaObject2, LuaObject luaObject3) {
        LuaAsyncTask luaAsyncTask = new LuaAsyncTask(this, luaObject, luaObject2, luaObject3);
        luaAsyncTask.execute(objArr);
        return luaAsyncTask;
    }
}
