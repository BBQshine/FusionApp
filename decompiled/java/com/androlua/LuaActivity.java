package com.androlua;

import android.R;
import android.annotation.SuppressLint;
import android.app.ActivityManager;
import android.app.Fragment;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.FileProvider;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.content.res.AssetManager;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.StrictMode;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.ContextMenu;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.MimeTypeMap;
import android.widget.ArrayListAdapter;
import android.widget.LinearLayout;
import android.widget.ListAdapter;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.NotificationCompat;
import androidx.core.view.ViewCompat;
import com.androlua.LuaBroadcastReceiver;
import com.androlua.LuaService;
import com.androlua.Ticker;
import com.luajava.JavaFunction;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaStateFactory;
import dalvik.system.DexClassLoader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import net.fusionapp.core.loader.Loader;

/* loaded from: classes.dex */
public class LuaActivity extends AppCompatActivity implements LuaBroadcastReceiver.OnReceiveListener, LuaContext {
    private static final String ARG = "arg";
    private static final String DATA = "data";
    private static final String NAME = "name";
    private static String sKey;
    private LuaState L;
    private ArrayListAdapter<String> adapter;
    private String fusionDir;
    private Handler handler;
    private boolean isSetViewed;
    private boolean isUpdata;
    private long lastShow;
    private LinearLayout layout;
    private String libDir;
    private ListView list;
    private String localDir;
    private String luaCpath;
    private String luaDir;
    private String luaExtDir;
    private String luaLpath;
    private String luaMdDir;
    private String luaPath;
    private int mHeight;
    private LuaDexLoader mLuaDexLoader;
    private LuaObject mOnKeyDown;
    private LuaObject mOnKeyLongPress;
    private LuaObject mOnKeyShortcut;
    private LuaObject mOnKeyUp;
    private LuaObject mOnTouchEvent;
    private LuaBroadcastReceiver mReceiver;
    private LuaResources mResources;
    private Resources.Theme mTheme;
    private int mWidth;
    private String odexDir;
    private Menu optionsMenu;
    private TextView status;
    private Toast toast;
    private static ArrayList<String> prjCache = new ArrayList<>();
    private static final HashMap<String, LuaActivity> sLuaActivityMap = new HashMap<>();
    private StringBuilder toastbuilder = new StringBuilder();
    private Boolean isCreate = Boolean.FALSE;
    private boolean mDebug = true;
    private ArrayList<LuaGcable> gclist = new ArrayList<>();
    private String pageName = "pages/main";

    public class MainHandler extends Handler {
        public MainHandler() {
        }

        @Override // android.os.Handler
        public void handleMessage(Message message) {
            super.handleMessage(message);
            int i2 = message.what;
            if (i2 == 0) {
                String string = message.getData().getString(LuaActivity.DATA);
                if (LuaActivity.this.mDebug) {
                    LuaActivity.this.showToast(string);
                }
                LuaActivity.this.status.append(string + "\n");
                LuaActivity.this.adapter.add(string);
                return;
            }
            if (i2 == 1) {
                Bundle data = message.getData();
                LuaActivity.this.setField(data.getString(LuaActivity.DATA), ((Object[]) data.getSerializable("args"))[0]);
            } else if (i2 == 2) {
                LuaActivity.this.runFunction(message.getData().getString(LuaActivity.DATA), new Object[0]);
            } else {
                if (i2 != 3) {
                    return;
                }
                LuaActivity.this.runFunction(message.getData().getString(LuaActivity.DATA), (Object[]) message.getData().getSerializable("args"));
            }
        }
    }

    public static String errorReason(int i2) {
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

    public static LuaActivity getActivity(String str) {
        return sLuaActivityMap.get(str);
    }

    private String getType(File file) {
        int lastIndexOf = file.getName().lastIndexOf(46);
        if (lastIndexOf < 0) {
            return "application/octet-stream";
        }
        String mimeTypeFromExtension = MimeTypeMap.getSingleton().getMimeTypeFromExtension(file.getName().substring(lastIndexOf + 1));
        return mimeTypeFromExtension != null ? mimeTypeFromExtension : "application/octet-stream";
    }

    private void initENV() {
        if (new File(this.luaDir + "/init.lua").exists()) {
            try {
                int LloadFile = this.L.LloadFile(this.luaDir + "/init.lua");
                if (LloadFile == 0) {
                    this.L.newTable();
                    LuaObject luaObject = this.L.getLuaObject(-1);
                    this.L.setUpValue(-2, 1);
                    int pcall = this.L.pcall(0, 0, 0);
                    if (pcall == 0) {
                        if (sKey == null) {
                            LuaObject field = luaObject.getField("app_key");
                            if (field.isString()) {
                                sKey = field.toString();
                            }
                            luaObject.getField("app_channel");
                        }
                        LuaObject field2 = luaObject.getField("appname");
                        if (field2.isString()) {
                            setTitle(field2.getString());
                        }
                        LuaObject field3 = luaObject.getField("app_name");
                        if (field3.isString()) {
                            setTitle(field3.getString());
                        }
                        LuaObject field4 = luaObject.getField("debugmode");
                        if (field4.isBoolean()) {
                            this.mDebug = field4.getBoolean();
                        }
                        LuaObject field5 = luaObject.getField("debug_mode");
                        if (field5.isBoolean()) {
                            this.mDebug = field5.getBoolean();
                        }
                        LuaObject field6 = luaObject.getField(Loader.THEME_DIR);
                        if (field6.isNumber()) {
                            setTheme((int) field6.getInteger());
                            return;
                        } else {
                            if (field6.isString()) {
                                setTheme(R.style.class.getField(field6.getString()).getInt(null));
                                return;
                            }
                            return;
                        }
                    }
                    LloadFile = pcall;
                }
                throw new LuaException(errorReason(LloadFile) + ": " + this.L.toString(-1));
            } catch (Exception e2) {
                sendMessage(e2.getMessage());
            }
        }
    }

    private void initLua() {
        LuaState newLuaState = LuaStateFactory.newLuaState();
        this.L = newLuaState;
        newLuaState.openLibs();
        this.L.pushJavaObject(this);
        this.L.setGlobal("activity");
        this.L.getGlobal("activity");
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
        initENV();
        new LuaPrint(this, this.L).register("print");
        this.L.getGlobal("package");
        this.L.pushString(this.luaLpath);
        this.L.setField(-2, "path");
        this.L.pushString(this.luaCpath);
        this.L.setField(-2, "cpath");
        this.L.pop(1);
        new JavaFunction(this.L) { // from class: com.androlua.LuaActivity.4
            @Override // com.luajava.JavaFunction
            public int execute() {
                ((LuaThread) ((JavaFunction) this).L.toJavaObject(2)).set(((JavaFunction) this).L.toString(3), ((JavaFunction) this).L.toJavaObject(4));
                return 0;
            }
        }.register("set");
        new JavaFunction(this.L) { // from class: com.androlua.LuaActivity.5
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
        synchronized (this.L) {
            try {
                this.L.pushObjectValue(obj);
                this.L.setGlobal(str);
            } catch (LuaException e2) {
                sendError("runFunction", e2);
            }
        }
    }

    public void assetsToSD(String str, String str2) {
        FileOutputStream fileOutputStream = new FileOutputStream(str2);
        InputStream open = getAssets().open(str);
        byte[] bArr = new byte[4096];
        for (int read = open.read(bArr); read > 0; read = open.read(bArr)) {
            fileOutputStream.write(bArr, 0, read);
        }
        fileOutputStream.flush();
        open.close();
        fileOutputStream.close();
    }

    public boolean bindService(int i2) {
        return bindService(new ServiceConnection() { // from class: com.androlua.LuaActivity.2
            @Override // android.content.ServiceConnection
            public void onServiceConnected(ComponentName componentName, IBinder iBinder) {
                LuaActivity.this.runFunction("onServiceConnected", componentName, ((LuaService.LuaBinder) iBinder).getService());
            }

            @Override // android.content.ServiceConnection
            public void onServiceDisconnected(ComponentName componentName) {
                LuaActivity.this.runFunction("onServiceDisconnected", componentName);
            }
        }, i2);
    }

    public void call(String str) {
        push(2, str);
    }

    public Object doAsset(String str, Object... objArr) {
        int pcall;
        int i2 = 0;
        try {
            byte[] readAsset = readAsset(str);
            this.L.setTop(0);
            int LloadBuffer = this.L.LloadBuffer(readAsset, str);
            if (LloadBuffer == 0) {
                try {
                    this.L.getGlobal("debug");
                    this.L.getField(-1, "traceback");
                    this.L.remove(-2);
                    this.L.insert(-2);
                    int length = objArr.length;
                    for (Object obj : objArr) {
                        this.L.pushObjectValue(obj);
                    }
                    pcall = this.L.pcall(length, 0, (-2) - length);
                    if (pcall == 0) {
                        return this.L.toJavaObject(-1);
                    }
                } catch (Exception e2) {
                    e = e2;
                    i2 = LloadBuffer;
                    setTitle(errorReason(i2));
                    setContentView(this.layout);
                    sendMessage(e.getMessage());
                    return null;
                }
            } else {
                pcall = LloadBuffer;
            }
            throw new LuaException(errorReason(pcall) + ": " + this.L.toString(-1));
        } catch (Exception e3) {
            e = e3;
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
                int length = objArr.length;
                for (Object obj : objArr) {
                    this.L.pushObjectValue(obj);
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

    public void finish(boolean z) {
        if (!z) {
            super.finish();
            return;
        }
        if (Build.VERSION.SDK_INT < 21) {
            super.finish();
            return;
        }
        Intent intent = getIntent();
        if (intent == null || (intent.getFlags() & 524288) == 0) {
            super.finish();
        } else {
            finishAndRemoveTask();
        }
    }

    public Object get(String str) {
        Object javaObject;
        synchronized (this.L) {
            this.L.getGlobal(str);
            javaObject = this.L.toJavaObject(-1);
        }
        return javaObject;
    }

    public Object getArg(int i2) {
        Object[] objArr = (Object[]) getIntent().getSerializableExtra(ARG);
        if (objArr == null || objArr.length >= i2) {
            return null;
        }
        return objArr[i2];
    }

    @Override // android.view.ContextThemeWrapper, android.content.ContextWrapper, android.content.Context
    public AssetManager getAssets() {
        LuaDexLoader luaDexLoader = this.mLuaDexLoader;
        return (luaDexLoader == null || luaDexLoader.getAssets() == null) ? super.getAssets() : this.mLuaDexLoader.getAssets();
    }

    @Override // com.androlua.LuaContext
    public Context getContext() {
        return this;
    }

    public View getDecorView() {
        return getWindow().getDecorView();
    }

    @Override // com.androlua.LuaContext
    public String getFusionDir() {
        return this.fusionDir;
    }

    @Override // com.androlua.LuaContext
    public Map getGlobalData() {
        return ((LuaApplication) getApplication()).getGlobalData();
    }

    public HashMap<String, String> getLibrarys() {
        return this.mLuaDexLoader.getLibrarys();
    }

    public String getLocalDir() {
        return this.localDir;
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
    public String getLuaDir() {
        return this.luaDir;
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtDir() {
        return this.luaExtDir;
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
        Uri data = getIntent().getData();
        if (data == null) {
            return null;
        }
        String path = data.getPath();
        if (!new File(path).exists() && new File(getLuaPath(path)).exists()) {
            path = getLuaPath(path);
        }
        this.luaPath = path;
        File file = new File(path);
        this.luaDir = new File(this.luaPath).getParent();
        if (!file.getName().equals(LuaBaseActivity.MAIN_LUA) || !new File(this.luaDir, "init.lua").exists()) {
            String str = this.luaDir;
            while (true) {
                if (str == null) {
                    break;
                }
                if (prjCache.contains(str)) {
                    this.luaDir = str;
                    break;
                }
                if (new File(str, LuaBaseActivity.MAIN_LUA).exists() && new File(str, "init.lua").exists()) {
                    this.luaDir = str;
                    if (!prjCache.contains(str)) {
                        prjCache.add(this.luaDir);
                    }
                } else {
                    str = new File(str).getParent();
                }
            }
        } else if (!prjCache.contains(this.luaDir)) {
            prjCache.add(this.luaDir);
        }
        return path;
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

    public Menu getOptionsMenu() {
        return this.optionsMenu;
    }

    public String getPathFromUri(Uri uri) {
        Cursor query;
        int columnIndexOrThrow;
        if (uri != null) {
            String[] strArr = {"_data"};
            String scheme = uri.getScheme();
            scheme.hashCode();
            if (scheme.equals("file")) {
                return uri.getPath();
            }
            if (scheme.equals("content") && (query = getContentResolver().query(uri, strArr, null, null, null)) != null && (columnIndexOrThrow = query.getColumnIndexOrThrow(getPackageName())) >= 0) {
                String string = query.getString(columnIndexOrThrow);
                query.moveToFirst();
                query.close();
                return string;
            }
        }
        return null;
    }

    @Override // com.androlua.LuaContext
    public String getProjectDir() {
        return getLuaDir();
    }

    public String getQuery(String str) {
        Uri data = getIntent().getData();
        if (data == null) {
            return null;
        }
        return data.getQueryParameter(str);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.view.ContextThemeWrapper, android.content.ContextWrapper, android.content.Context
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
        return this.mHeight;
    }

    @Override // com.androlua.LuaContext
    public int getScreenWidth() {
        return this.mWidth;
    }

    @Override // com.androlua.LuaContext
    public Object getSharedData(String str) {
        return LuaApplication.getInstance().getSharedData(str);
    }

    public Resources getSuperResources() {
        return super.getResources();
    }

    public Uri getUriForFile(File file) {
        return FileProvider.getUriForFile(this, getPackageName(), file);
    }

    public Uri getUriForPath(String str) {
        return FileProvider.getUriForFile(this, getPackageName(), new File(str));
    }

    public void initMain() {
        prjCache.add(getLocalDir());
    }

    public void installApk(String str) {
        Intent intent = new Intent("android.intent.action.VIEW");
        File file = new File(str);
        intent.setFlags(1);
        intent.setDataAndType(getUriForFile(file), getType(file));
        intent.addFlags(268435456);
        startActivity(intent);
    }

    public DexClassLoader loadApp(String str) {
        return this.mLuaDexLoader.loadApp(str);
    }

    public Bitmap loadBitmap(String str) {
        return LuaBitmap.getBitmap(this, str);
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
            LuaUtil.copyFile(this.luaDir + "/lib" + substring + ".so", this.libDir + "/lib" + substring + ".so");
        }
        return this.L.getLuaObject("require").call(str);
    }

    public void loadResources(String str) {
        this.mLuaDexLoader.loadResources(str);
    }

    public void newActivity(String str, boolean z) {
        newActivity(1, str, (Object[]) null, z);
    }

    public LuaAsyncTask newTask(LuaObject luaObject) {
        return newTask(luaObject, null, null);
    }

    public LuaThread newThread(LuaObject luaObject) {
        return newThread(luaObject, new Object[0]);
    }

    public LuaTimer newTimer(LuaObject luaObject) {
        return newTimer(luaObject, new Object[0]);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onActivityResult(int i2, int i3, Intent intent) {
        String stringExtra;
        if (intent != null && (stringExtra = intent.getStringExtra(NAME)) != null) {
            Object[] objArr = (Object[]) intent.getSerializableExtra(DATA);
            if (objArr == null) {
                runFunction("onResult", stringExtra);
            } else {
                Object[] objArr2 = new Object[objArr.length + 1];
                objArr2[0] = stringExtra;
                int i4 = 0;
                while (i4 < objArr.length) {
                    int i5 = i4 + 1;
                    objArr2[i5] = objArr[i4];
                    i4 = i5;
                }
                Object runFunction = runFunction("onResult", objArr2);
                if (runFunction != null && runFunction.getClass() == Boolean.class && ((Boolean) runFunction).booleanValue()) {
                    return;
                }
            }
        }
        runFunction("onActivityResult", Integer.valueOf(i2), Integer.valueOf(i3), intent);
        super.onActivityResult(i2, i3, intent);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity, android.content.ComponentCallbacks
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        WindowManager windowManager = (WindowManager) getSystemService("window");
        DisplayMetrics displayMetrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        this.mWidth = displayMetrics.widthPixels;
        this.mHeight = displayMetrics.heightPixels;
        runFunction("onConfigurationChanged", configuration);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity, android.view.Window.Callback
    public void onContentChanged() {
        super.onContentChanged();
        this.isSetViewed = true;
    }

    @Override // android.app.Activity
    public boolean onContextItemSelected(MenuItem menuItem) {
        runFunction("onContextItemSelected", menuItem);
        return super.onContextItemSelected(menuItem);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(Bundle bundle) {
        setTheme(R.style.Theme.Holo.Light.NoActionBar);
        StrictMode.setThreadPolicy(new StrictMode.ThreadPolicy.Builder().permitAll().build());
        super.onCreate(null);
        WindowManager windowManager = (WindowManager) getSystemService("window");
        DisplayMetrics displayMetrics = new DisplayMetrics();
        windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        this.mWidth = displayMetrics.widthPixels;
        this.mHeight = displayMetrics.heightPixels;
        this.layout = new LinearLayout(this);
        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);
        TextView textView = new TextView(this);
        this.status = textView;
        textView.setTextColor(ViewCompat.MEASURED_STATE_MASK);
        scrollView.addView(this.status, new ViewGroup.LayoutParams(-1, -2));
        this.status.setText("");
        this.status.setTextIsSelectable(true);
        ListView listView = new ListView(this);
        this.list = listView;
        listView.setFastScrollEnabled(true);
        ArrayListAdapter<String> arrayListAdapter = new ArrayListAdapter<String>(this, R.layout.simple_list_item_1) { // from class: com.androlua.LuaActivity.1
            @Override // android.widget.ArrayListAdapter, android.widget.Adapter
            public View getView(int i2, View view, ViewGroup viewGroup) {
                TextView textView2 = (TextView) super.getView(i2, view, viewGroup);
                if (view == null) {
                    textView2.setTextIsSelectable(true);
                }
                return textView2;
            }
        };
        this.adapter = arrayListAdapter;
        this.list.setAdapter((ListAdapter) arrayListAdapter);
        this.layout.addView(this.list, new ViewGroup.LayoutParams(-1, -2));
        LuaApplication luaApplication = (LuaApplication) getApplication();
        if (luaApplication.getClass() != LuaApplication.class) {
            while (luaApplication.getClass() != LuaApplication.class) {
            }
        }
        this.localDir = luaApplication.getLocalDir();
        this.odexDir = luaApplication.getOdexDir();
        this.libDir = luaApplication.getLibDir();
        this.luaMdDir = luaApplication.getMdDir();
        this.luaCpath = luaApplication.getLuaCpath();
        this.luaDir = this.localDir;
        this.luaLpath = luaApplication.getLuaLpath();
        this.luaExtDir = luaApplication.getLuaExtDir();
        this.fusionDir = luaApplication.getFusionDir();
        this.handler = new MainHandler();
        try {
            this.status.setText("");
            this.adapter.clear();
            Object[] objArr = (Object[]) getIntent().getSerializableExtra(ARG);
            if (objArr == null) {
                objArr = new Object[0];
            }
            this.luaPath = getLuaPath();
            String name = new File(this.luaPath).getName();
            this.pageName = name;
            int lastIndexOf = name.lastIndexOf(".");
            if (lastIndexOf > 0) {
                this.pageName = this.pageName.substring(0, lastIndexOf);
            }
            this.luaLpath = this.luaDir + "/?.lua;" + this.luaDir + "/lua/?.lua;" + this.luaDir + "/?/init.lua;" + this.luaLpath;
            initLua();
            LuaDexLoader luaDexLoader = new LuaDexLoader(this);
            this.mLuaDexLoader = luaDexLoader;
            luaDexLoader.loadLibs();
            sLuaActivityMap.put(this.pageName, this);
            this.isCreate = Boolean.TRUE;
            if (!this.pageName.equals(Loader.LAUNCH_PAGE)) {
                runFunction(Loader.LAUNCH_PAGE, objArr);
            }
            runFunction(this.pageName, objArr);
            runFunction("onCreate", bundle);
            if (!this.isSetViewed) {
                TypedArray obtainStyledAttributes = getTheme().obtainStyledAttributes(new int[]{R.attr.colorBackground, R.attr.textColorPrimary, R.attr.textColorHighlightInverse});
                int color = obtainStyledAttributes.getColor(0, 16711935);
                int color2 = obtainStyledAttributes.getColor(1, 16711935);
                obtainStyledAttributes.recycle();
                this.status.setTextColor(color2);
                this.layout.setBackgroundColor(color);
                setContentView(this.layout);
            }
            LuaObject luaObject = this.L.getLuaObject("onKeyShortcut");
            this.mOnKeyShortcut = luaObject;
            if (luaObject.isNil()) {
                this.mOnKeyShortcut = null;
            }
            LuaObject luaObject2 = this.L.getLuaObject("onKeyDown");
            this.mOnKeyDown = luaObject2;
            if (luaObject2.isNil()) {
                this.mOnKeyDown = null;
            }
            LuaObject luaObject3 = this.L.getLuaObject("onKeyUp");
            this.mOnKeyUp = luaObject3;
            if (luaObject3.isNil()) {
                this.mOnKeyUp = null;
            }
            LuaObject luaObject4 = this.L.getLuaObject("onKeyLongPress");
            this.mOnKeyLongPress = luaObject4;
            if (luaObject4.isNil()) {
                this.mOnKeyLongPress = null;
            }
            LuaObject luaObject5 = this.L.getLuaObject("onTouchEvent");
            this.mOnTouchEvent = luaObject5;
            if (luaObject5.isNil()) {
                this.mOnTouchEvent = null;
            }
            LuaObject luaObject6 = this.L.getLuaObject("onAccessibilityEvent");
            if (luaObject6.isFunction()) {
                LuaAccessibilityService.onAccessibilityEvent = luaObject6.getFunction();
            }
            try {
                throw new RuntimeException("");
            } catch (Exception e2) {
                ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                e2.printStackTrace(new PrintStream(byteArrayOutputStream));
                String[] split = byteArrayOutputStream.toString().split("\n");
                for (int i2 = 1; i2 < split.length; i2++) {
                    String str = split[i2];
                    if (!str.contains("com.androlua") && !str.contains("com.nirenr.talkman") && !str.contains("android.app") && !str.contains("android.os") && !str.contains("java.lang") && !str.contains("com.android")) {
                        runFunction("onHook", new Object[0]);
                        return;
                    }
                }
            }
        } catch (Exception e3) {
            sendMessage(e3.getMessage());
            setContentView(this.layout);
        }
    }

    @Override // android.app.Activity, android.view.View.OnCreateContextMenuListener
    public void onCreateContextMenu(ContextMenu contextMenu, View view, ContextMenu.ContextMenuInfo contextMenuInfo) {
        runFunction("onCreateContextMenu", contextMenu, view, contextMenuInfo);
        super.onCreateContextMenu(contextMenu, view, contextMenuInfo);
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        this.optionsMenu = menu;
        runFunction("onCreateOptionsMenu", menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        LuaBroadcastReceiver luaBroadcastReceiver = this.mReceiver;
        if (luaBroadcastReceiver != null) {
            unregisterReceiver(luaBroadcastReceiver);
        }
        Iterator<LuaGcable> it2 = this.gclist.iterator();
        while (it2.hasNext()) {
            it2.next().gc();
        }
        sLuaActivityMap.remove(this.pageName);
        runFunction("onDestroy", new Object[0]);
        super.onDestroy();
        System.gc();
        this.L.gc(2, 1);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i2, KeyEvent keyEvent) {
        LuaObject luaObject = this.mOnKeyDown;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(Integer.valueOf(i2), keyEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                sendError("onKeyDown", e2);
            }
        }
        return super.onKeyDown(i2, keyEvent);
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyLongPress(int i2, KeyEvent keyEvent) {
        LuaObject luaObject = this.mOnKeyLongPress;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(Integer.valueOf(i2), keyEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                sendError("onKeyLongPress", e2);
            }
        }
        return super.onKeyLongPress(i2, keyEvent);
    }

    @Override // android.app.Activity
    public boolean onKeyShortcut(int i2, KeyEvent keyEvent) {
        LuaObject luaObject = this.mOnKeyShortcut;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(Integer.valueOf(i2), keyEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                sendError("onKeyShortcut", e2);
            }
        }
        return super.onKeyShortcut(i2, keyEvent);
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyUp(int i2, KeyEvent keyEvent) {
        LuaObject luaObject = this.mOnKeyUp;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(Integer.valueOf(i2), keyEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                sendError("onKeyUp", e2);
            }
        }
        return super.onKeyUp(i2, keyEvent);
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        Object runFunction = !menuItem.hasSubMenu() ? runFunction("onOptionsItemSelected", menuItem) : null;
        if (runFunction != null && runFunction.getClass() == Boolean.class && ((Boolean) runFunction).booleanValue()) {
            return true;
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        runFunction("onPause", new Object[0]);
    }

    @Override // com.androlua.LuaBroadcastReceiver.OnReceiveListener
    public void onReceive(Context context, Intent intent) {
        runFunction("onReceive", context, intent);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        runFunction("onResume", new Object[0]);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onStart() {
        super.onStart();
        runFunction("onStart", new Object[0]);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onStop() {
        super.onStop();
        runFunction("onStop", new Object[0]);
    }

    @Override // android.app.Activity
    public boolean onTouchEvent(MotionEvent motionEvent) {
        LuaObject luaObject = this.mOnTouchEvent;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(motionEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                sendError("onTouchEvent", e2);
            }
        }
        return super.onTouchEvent(motionEvent);
    }

    public void push(int i2, String str) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString(DATA, str);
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

    /* JADX WARN: Multi-variable type inference failed */
    public void result(Object[] objArr) {
        Intent intent = new Intent();
        intent.putExtra(NAME, getIntent().getStringExtra(NAME));
        intent.putExtra(DATA, (Serializable) objArr);
        setResult(0, intent);
        finish();
    }

    @Override // com.androlua.LuaContext
    public Object runFunction(String str, Object... objArr) {
        LuaState luaState = this.L;
        if (luaState == null) {
            return null;
        }
        synchronized (luaState) {
            try {
                this.L.setTop(0);
                this.L.pushGlobalTable();
                this.L.pushString(str);
                this.L.rawGet(-2);
                if (this.L.isFunction(-1)) {
                    this.L.getGlobal("debug");
                    this.L.getField(-1, "traceback");
                    this.L.remove(-2);
                    this.L.insert(-2);
                    int length = objArr.length;
                    for (Object obj : objArr) {
                        this.L.pushObjectValue(obj);
                    }
                    int pcall = this.L.pcall(length, 1, (-2) - length);
                    if (pcall == 0) {
                        return this.L.toJavaObject(-1);
                    }
                    throw new LuaException(errorReason(pcall) + ": " + this.L.toString(-1));
                }
            } catch (LuaException e2) {
                sendError("runFunction", e2);
            }
            return null;
        }
    }

    @Override // com.androlua.LuaContext
    public void sendError(String str, Exception exc) {
    }

    @Override // com.androlua.LuaContext
    public void sendMessage(String str) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString(DATA, str);
        message.setData(bundle);
        message.what = 0;
        this.handler.sendMessage(message);
        Log.i("lua", str);
    }

    @Override // com.androlua.LuaContext
    public void set(String str, Object obj) {
        push(1, str, new Object[]{obj});
    }

    public void setContentView(String str) {
        setContentView(str, (LuaObject) null);
    }

    public void setDebug(boolean z) {
        this.mDebug = z;
    }

    public void setFragment(Fragment fragment) {
        this.isSetViewed = true;
        getFragmentManager().beginTransaction().replace(R.id.content, fragment).commit();
    }

    public void setLuaDir(String str) {
        this.luaDir = str;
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

    @Override // android.app.Activity
    public void setTitle(CharSequence charSequence) {
        ActivityManager.TaskDescription taskDescription;
        super.setTitle(charSequence);
        if (Build.VERSION.SDK_INT >= 21) {
            try {
                taskDescription = new ActivityManager.TaskDescription(charSequence.toString(), loadBitmap(getLuaPath("icon.png")));
            } catch (IOException e2) {
                e2.printStackTrace();
                taskDescription = new ActivityManager.TaskDescription(charSequence.toString());
            }
            setTaskDescription(taskDescription);
        }
    }

    public void shareFile(String str) {
        Intent intent = new Intent("android.intent.action.SEND");
        File file = new File(str);
        intent.setType(getType(file));
        intent.setFlags(1);
        intent.putExtra("android.intent.extra.STREAM", getUriForFile(file));
        startActivity(Intent.createChooser(intent, file.getName()));
    }

    @SuppressLint({"ShowToast"})
    public void showToast(String str) {
        long currentTimeMillis = System.currentTimeMillis();
        if (this.toast == null || currentTimeMillis - this.lastShow > 1000) {
            this.toastbuilder.setLength(0);
            this.toast = Toast.makeText(this, str, 1);
            this.toastbuilder.append(str);
            this.toast.show();
        } else {
            this.toastbuilder.append("\n");
            this.toastbuilder.append(str);
            this.toast.setText(this.toastbuilder.toString());
            this.toast.setDuration(1);
        }
        this.lastShow = currentTimeMillis;
    }

    public ComponentName startService() {
        return startService(null, null);
    }

    public boolean stopService() {
        return stopService(new Intent(this, (Class<?>) LuaService.class));
    }

    public LuaAsyncTask task(long j2, LuaObject luaObject) {
        return task(j2, (Object[]) null, (LuaObject) null);
    }

    public long test(String str, int i2) {
        long currentTimeMillis = System.currentTimeMillis();
        for (int i3 = 0; i3 < i2; i3++) {
            this.L.LdoString(str);
        }
        return System.currentTimeMillis() - currentTimeMillis;
    }

    public LuaThread thread(LuaObject luaObject) {
        LuaThread newThread = newThread(luaObject, new Object[0]);
        newThread.start();
        return newThread;
    }

    public Ticker ticker(final LuaObject luaObject, long j2) {
        Ticker ticker = new Ticker();
        ticker.setOnTickListener(new Ticker.OnTickListener() { // from class: com.androlua.LuaActivity.3
            @Override // com.androlua.Ticker.OnTickListener
            public void onTick() {
                try {
                    luaObject.call(new Object[0]);
                } catch (LuaException e2) {
                    e2.printStackTrace();
                    LuaActivity.this.sendError("ticker", e2);
                }
            }
        });
        ticker.start();
        ticker.setPeriod(j2);
        return ticker;
    }

    public LuaTimer timer(LuaObject luaObject, long j2) {
        return timer(luaObject, 0L, j2, new Object[0]);
    }

    public void unZipAssets(String str, String str2) {
        File file = new File(str2);
        if (!file.exists()) {
            file.mkdirs();
        }
        try {
            ZipInputStream zipInputStream = new ZipInputStream(getAssets().open(str));
            byte[] bArr = new byte[4096];
            for (ZipEntry nextEntry = zipInputStream.getNextEntry(); nextEntry != null; nextEntry = zipInputStream.getNextEntry()) {
                if (nextEntry.isDirectory()) {
                    new File(str2 + File.separator + nextEntry.getName()).mkdir();
                } else {
                    File file2 = new File(str2 + File.separator + nextEntry.getName());
                    file2.createNewFile();
                    FileOutputStream fileOutputStream = new FileOutputStream(file2);
                    while (true) {
                        int read = zipInputStream.read(bArr);
                        if (read <= 0) {
                            break;
                        } else {
                            fileOutputStream.write(bArr, 0, read);
                        }
                    }
                    fileOutputStream.close();
                }
            }
            zipInputStream.close();
        } catch (IOException unused) {
        }
    }

    @Override // android.content.ContextWrapper, android.content.Context
    public void unregisterReceiver(BroadcastReceiver broadcastReceiver) {
        try {
            super.unregisterReceiver(broadcastReceiver);
        } catch (Exception e2) {
            Log.i("lua", "unregisterReceiver: " + broadcastReceiver);
            e2.printStackTrace();
        }
    }

    @Override // com.androlua.LuaContext
    public void call(String str, Object... objArr) {
        if (objArr.length == 0) {
            push(2, str);
        } else {
            push(3, str, objArr);
        }
    }

    @Override // com.androlua.LuaContext
    public Object doFile(String str, Object[] objArr) {
        int i2;
        int i3;
        int indexOf;
        try {
            if (str.charAt(0) != '/') {
                str = this.luaDir + "/" + str;
            }
            this.L.setTop(0);
            int LloadFile = this.L.LloadFile(str);
            if (LloadFile == 0) {
                try {
                    this.L.getGlobal("debug");
                    this.L.getField(-1, "traceback");
                    this.L.remove(-2);
                    this.L.insert(-2);
                    int length = objArr.length;
                    for (Object obj : objArr) {
                        this.L.pushObjectValue(obj);
                    }
                    LloadFile = this.L.pcall(length, 1, (-2) - length);
                    if (LloadFile == 0) {
                        return this.L.toJavaObject(-1);
                    }
                } catch (LuaException e2) {
                    i2 = LloadFile;
                    e = e2;
                    setTitle(errorReason(i2));
                    setContentView(this.layout);
                    sendMessage(e.getMessage());
                    String message = e.getMessage();
                    int indexOf2 = message.indexOf("android.permission.");
                    if (indexOf2 > 0 && (indexOf = message.indexOf(".", (i3 = indexOf2 + 19))) > i3) {
                        String substring = message.substring(i3, indexOf);
                        this.L.getGlobal("require");
                        this.L.pushString("permission");
                        this.L.pcall(1, 0, 0);
                        this.L.getGlobal("permission_info");
                        this.L.getField(-1, substring);
                        if (this.L.isString(-1)) {
                            substring = substring + " (" + this.L.toString(-1) + ")";
                        }
                        sendMessage("权限错误: " + substring);
                    }
                    return null;
                }
            }
            Intent intent = new Intent();
            intent.putExtra(DATA, this.L.toString(-1));
            setResult(LloadFile, intent);
            throw new LuaException(errorReason(LloadFile) + ": " + this.L.toString(-1));
        } catch (LuaException e3) {
            e = e3;
            i2 = 0;
        }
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
        File file = new File(getLuaExtDir(), str);
        if (file.exists() || file.mkdirs()) {
            return file.getAbsolutePath();
        }
        return null;
    }

    @Override // com.androlua.LuaContext
    public String getLuaExtPath(String str, String str2) {
        return new File(getLuaExtDir(str), str2).getAbsolutePath();
    }

    @Override // com.androlua.LuaContext
    public Object getSharedData(String str, Object obj) {
        return LuaApplication.getInstance().getSharedData(str, obj);
    }

    public void newActivity(String str, Object[] objArr, boolean z) {
        newActivity(1, str, objArr, z);
    }

    public LuaAsyncTask newTask(LuaObject luaObject, LuaObject luaObject2) {
        return newTask(luaObject, null, luaObject2);
    }

    public LuaThread newThread(LuaObject luaObject, Object... objArr) {
        return new LuaThread((LuaContext) this, luaObject, true, objArr);
    }

    public LuaTimer newTimer(LuaObject luaObject, Object... objArr) {
        return new LuaTimer(this, luaObject, objArr);
    }

    public Intent registerReceiver(LuaBroadcastReceiver.OnReceiveListener onReceiveListener, IntentFilter intentFilter) {
        return super.registerReceiver((BroadcastReceiver) new LuaBroadcastReceiver(onReceiveListener), intentFilter);
    }

    public void setContentView(String str, LuaObject luaObject) {
        super.setContentView((View) this.L.getLuaObject("loadlayout").call(str, luaObject));
    }

    public ComponentName startService(Object[] objArr) {
        return startService(null, objArr);
    }

    public LuaAsyncTask task(long j2, Object[] objArr, LuaObject luaObject) {
        LuaAsyncTask luaAsyncTask = new LuaAsyncTask(this, j2, luaObject);
        luaAsyncTask.execute(objArr);
        return luaAsyncTask;
    }

    public LuaTimer timer(LuaObject luaObject, long j2, Object... objArr) {
        return timer(luaObject, 0L, j2, objArr);
    }

    public boolean bindService(ServiceConnection serviceConnection, int i2) {
        Intent intent = new Intent(this, (Class<?>) LuaService.class);
        intent.putExtra("luaDir", this.luaDir);
        intent.putExtra("luaPath", this.luaPath);
        return super.bindService(intent, serviceConnection, i2);
    }

    public void newActivity(int i2, String str, boolean z) {
        newActivity(i2, str, (Object[]) null, z);
    }

    public LuaAsyncTask newTask(LuaObject luaObject, LuaObject luaObject2, LuaObject luaObject3) {
        return new LuaAsyncTask(this, luaObject, luaObject2, luaObject3);
    }

    public ComponentName startService(String str) {
        return startService(str, null);
    }

    public LuaThread thread(LuaObject luaObject, Object... objArr) {
        LuaThread luaThread = new LuaThread((LuaContext) this, luaObject, true, objArr);
        luaThread.start();
        return luaThread;
    }

    public LuaTimer timer(LuaObject luaObject, long j2, long j3) {
        return timer(luaObject, j2, j3, new Object[0]);
    }

    public void newActivity(String str) {
        newActivity(1, str, new Object[0]);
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

    /* JADX WARN: Multi-variable type inference failed */
    public ComponentName startService(String str, Object[] objArr) {
        Intent intent = new Intent(this, (Class<?>) LuaService.class);
        intent.putExtra("luaDir", this.luaDir);
        intent.putExtra("luaPath", this.luaPath);
        if (str != null) {
            if (str.charAt(0) != '/') {
                intent.setData(Uri.parse("file://" + this.luaDir + "/" + str + ".lua"));
            } else {
                intent.setData(Uri.parse("file://" + str));
            }
        }
        if (objArr != 0) {
            intent.putExtra(ARG, (Serializable) objArr);
        }
        return super.startService(intent);
    }

    public LuaAsyncTask task(LuaObject luaObject) {
        return task(luaObject, null, null, null);
    }

    public LuaTimer timer(LuaObject luaObject, long j2, long j3, Object... objArr) {
        LuaTimer luaTimer = new LuaTimer(this, luaObject, objArr);
        luaTimer.start(j2, j3);
        return luaTimer;
    }

    public void newActivity(String str, Object... objArr) {
        newActivity(1, str, objArr);
    }

    public void setContentView(LuaObject luaObject) {
        setContentView(luaObject, (LuaObject) null);
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr) {
        return task(luaObject, objArr, null, null);
    }

    public void newActivity(int i2, String str) {
        newActivity(i2, str, new Object[0]);
    }

    public void setContentView(LuaObject luaObject, LuaObject luaObject2) {
        View view;
        LuaObject luaObject3 = this.L.getLuaObject("loadlayout");
        if (luaObject.isString()) {
            view = (View) luaObject3.call(luaObject.getString(), luaObject2);
        } else if (luaObject.isTable()) {
            view = (View) luaObject3.call(luaObject, luaObject2);
        } else {
            throw new LuaException("layout may be table or string.");
        }
        super.setContentView(view);
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr, LuaObject luaObject2) {
        return task(luaObject, null, null, luaObject2);
    }

    public void newActivity(int i2, String str, Object... objArr) {
        newActivity(i2, str, objArr, false);
    }

    /* JADX WARN: Multi-variable type inference failed */
    public void push(int i2, String str, Object[] objArr) {
        Message message = new Message();
        Bundle bundle = new Bundle();
        bundle.putString(DATA, str);
        bundle.putSerializable("args", objArr);
        message.setData(bundle);
        message.what = i2;
        this.handler.sendMessage(message);
    }

    public LuaAsyncTask task(LuaObject luaObject, LuaObject luaObject2, LuaObject luaObject3) {
        return task(luaObject, null, luaObject2, luaObject3);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0099  */
    /* JADX WARN: Removed duplicated region for block: B:27:0x00d4  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void newActivity(int r6, java.lang.String r7, java.lang.Object[] r8, boolean r9) {
        /*
            r5 = this;
            android.content.Intent r0 = new android.content.Intent
            java.lang.Class<com.androlua.LuaActivity> r1 = com.androlua.LuaActivity.class
            r0.<init>(r5, r1)
            if (r9 == 0) goto L10
            android.content.Intent r0 = new android.content.Intent
            java.lang.Class<com.androlua.LuaActivityX> r1 = com.androlua.LuaActivityX.class
            r0.<init>(r5, r1)
        L10:
            java.lang.String r1 = "name"
            r0.putExtra(r1, r7)
            r1 = 0
            char r1 = r7.charAt(r1)
            r2 = 47
            if (r1 == r2) goto L34
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = r5.luaDir
            r1.append(r2)
            java.lang.String r2 = "/"
            r1.append(r2)
            r1.append(r7)
            java.lang.String r7 = r1.toString()
        L34:
            java.io.File r1 = new java.io.File
            r1.<init>(r7)
            boolean r2 = r1.isDirectory()
            if (r2 == 0) goto L6b
            java.io.File r2 = new java.io.File
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            r3.append(r7)
            java.lang.String r4 = "/main.lua"
            r3.append(r4)
            java.lang.String r3 = r3.toString()
            r2.<init>(r3)
            boolean r2 = r2.exists()
            if (r2 == 0) goto L6b
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            r1.append(r7)
            r1.append(r4)
            java.lang.String r7 = r1.toString()
            goto L8e
        L6b:
            boolean r2 = r1.isDirectory()
            if (r2 != 0) goto L77
            boolean r1 = r1.exists()
            if (r1 != 0) goto L8e
        L77:
            java.lang.String r1 = ".lua"
            boolean r2 = r7.endsWith(r1)
            if (r2 != 0) goto L8e
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            r2.append(r7)
            r2.append(r1)
            java.lang.String r7 = r2.toString()
        L8e:
            java.io.File r1 = new java.io.File
            r1.<init>(r7)
            boolean r1 = r1.exists()
            if (r1 == 0) goto Ld4
            if (r9 == 0) goto Lab
            int r1 = android.os.Build.VERSION.SDK_INT
            r2 = 21
            if (r1 < r2) goto Lab
            r1 = 524288(0x80000, float:7.34684E-40)
            r0.addFlags(r1)
            r1 = 134217728(0x8000000, float:3.85186E-34)
            r0.addFlags(r1)
        Lab:
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "file://"
            r1.append(r2)
            r1.append(r7)
            java.lang.String r7 = r1.toString()
            android.net.Uri r7 = android.net.Uri.parse(r7)
            r0.setData(r7)
            if (r8 == 0) goto Lca
            java.lang.String r7 = "arg"
            r0.putExtra(r7, r8)
        Lca:
            if (r9 == 0) goto Ld0
            r5.startActivity(r0)
            goto Ld3
        Ld0:
            r5.startActivityForResult(r0, r6)
        Ld3:
            return
        Ld4:
            java.io.FileNotFoundException r6 = new java.io.FileNotFoundException
            r6.<init>(r7)
            throw r6
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaActivity.newActivity(int, java.lang.String, java.lang.Object[], boolean):void");
    }

    public LuaAsyncTask task(LuaObject luaObject, Object[] objArr, LuaObject luaObject2, LuaObject luaObject3) {
        LuaAsyncTask luaAsyncTask = new LuaAsyncTask(this, luaObject, luaObject2, luaObject3);
        luaAsyncTask.execute(objArr);
        return luaAsyncTask;
    }

    @Override // com.androlua.LuaContext
    public String getLuaPath(String str) {
        return new File(getLuaDir(), str).getAbsolutePath();
    }

    @Override // com.androlua.LuaContext
    public String getLuaPath(String str, String str2) {
        return new File(getLuaDir(str), str2).getAbsolutePath();
    }

    public void newActivity(String str, int i2, int i3, boolean z) {
        newActivity(1, str, i2, i3, null, z);
    }

    public void newActivity(String str, int i2, int i3, Object[] objArr, boolean z) {
        newActivity(1, str, i2, i3, objArr, z);
    }

    public void newActivity(int i2, String str, int i3, int i4, boolean z) {
        newActivity(i2, str, i3, i4, null, z);
    }

    public void newActivity(String str, int i2, int i3) {
        newActivity(1, str, i2, i3, new Object[0]);
    }

    public void newActivity(String str, int i2, int i3, Object... objArr) {
        newActivity(1, str, i2, i3, objArr);
    }

    public void newActivity(int i2, String str, int i3, int i4) {
        newActivity(i2, str, i3, i4, new Object[0]);
    }

    public void newActivity(int i2, String str, int i3, int i4, Object... objArr) {
        newActivity(i2, str, i3, i4, objArr, false);
    }

    /* JADX WARN: Multi-variable type inference failed */
    /* JADX WARN: Removed duplicated region for block: B:14:0x0099  */
    /* JADX WARN: Removed duplicated region for block: B:27:0x00d7  */
    /*
        Code decompiled incorrectly, please refer to instructions dump.
        To view partially-correct add '--show-bad-code' argument
    */
    public void newActivity(int r6, java.lang.String r7, int r8, int r9, java.lang.Object[] r10, boolean r11) {
        /*
            r5 = this;
            android.content.Intent r0 = new android.content.Intent
            java.lang.Class<com.androlua.LuaActivity> r1 = com.androlua.LuaActivity.class
            r0.<init>(r5, r1)
            if (r11 == 0) goto L10
            android.content.Intent r0 = new android.content.Intent
            java.lang.Class<com.androlua.LuaActivityX> r1 = com.androlua.LuaActivityX.class
            r0.<init>(r5, r1)
        L10:
            java.lang.String r1 = "name"
            r0.putExtra(r1, r7)
            r1 = 0
            char r1 = r7.charAt(r1)
            r2 = 47
            if (r1 == r2) goto L34
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = r5.luaDir
            r1.append(r2)
            java.lang.String r2 = "/"
            r1.append(r2)
            r1.append(r7)
            java.lang.String r7 = r1.toString()
        L34:
            java.io.File r1 = new java.io.File
            r1.<init>(r7)
            boolean r2 = r1.isDirectory()
            if (r2 == 0) goto L6b
            java.io.File r2 = new java.io.File
            java.lang.StringBuilder r3 = new java.lang.StringBuilder
            r3.<init>()
            r3.append(r7)
            java.lang.String r4 = "/main.lua"
            r3.append(r4)
            java.lang.String r3 = r3.toString()
            r2.<init>(r3)
            boolean r2 = r2.exists()
            if (r2 == 0) goto L6b
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            r1.append(r7)
            r1.append(r4)
            java.lang.String r7 = r1.toString()
            goto L8e
        L6b:
            boolean r2 = r1.isDirectory()
            if (r2 != 0) goto L77
            boolean r1 = r1.exists()
            if (r1 != 0) goto L8e
        L77:
            java.lang.String r1 = ".lua"
            boolean r2 = r7.endsWith(r1)
            if (r2 != 0) goto L8e
            java.lang.StringBuilder r2 = new java.lang.StringBuilder
            r2.<init>()
            r2.append(r7)
            r2.append(r1)
            java.lang.String r7 = r2.toString()
        L8e:
            java.io.File r1 = new java.io.File
            r1.<init>(r7)
            boolean r1 = r1.exists()
            if (r1 == 0) goto Ld7
            java.lang.StringBuilder r1 = new java.lang.StringBuilder
            r1.<init>()
            java.lang.String r2 = "file://"
            r1.append(r2)
            r1.append(r7)
            java.lang.String r7 = r1.toString()
            android.net.Uri r7 = android.net.Uri.parse(r7)
            r0.setData(r7)
            if (r11 == 0) goto Lc3
            int r7 = android.os.Build.VERSION.SDK_INT
            r1 = 21
            if (r7 < r1) goto Lc3
            r7 = 524288(0x80000, float:7.34684E-40)
            r0.addFlags(r7)
            r7 = 134217728(0x8000000, float:3.85186E-34)
            r0.addFlags(r7)
        Lc3:
            if (r10 == 0) goto Lca
            java.lang.String r7 = "arg"
            r0.putExtra(r7, r10)
        Lca:
            if (r11 == 0) goto Ld0
            r5.startActivity(r0)
            goto Ld3
        Ld0:
            r5.startActivityForResult(r0, r6)
        Ld3:
            r5.overridePendingTransition(r8, r9)
            return
        Ld7:
            java.io.FileNotFoundException r6 = new java.io.FileNotFoundException
            r6.<init>(r7)
            throw r6
        */
        throw new UnsupportedOperationException("Method not decompiled: com.androlua.LuaActivity.newActivity(int, java.lang.String, int, int, java.lang.Object[], boolean):void");
    }
}
