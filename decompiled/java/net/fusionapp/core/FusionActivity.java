package net.fusionapp.core;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import com.androlua.LuaContext;
import com.androlua.LuaDexLoader;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaTable;
import java.io.File;
import java.io.FileFilter;
import java.io.Serializable;
import java.util.List;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.loader.StorageLoader;
import net.fusionapp.core.ui.FusionUiCoreManger;
import net.fusionapp.core.ui.UiManager;
import net.fusionapp.core.util.UiUtil;

/* loaded from: classes2.dex */
public class FusionActivity extends AppCompatActivity implements FusionApp {
    private UiManager d;

    /* renamed from: e, reason: collision with root package name */
    private h f2103e;

    /* renamed from: f, reason: collision with root package name */
    private Loader f2104f;

    /* renamed from: g, reason: collision with root package name */
    private LuaObject f2105g;

    /* renamed from: h, reason: collision with root package name */
    private LuaObject f2106h;

    /* renamed from: i, reason: collision with root package name */
    private LuaObject f2107i;

    /* renamed from: j, reason: collision with root package name */
    private LuaObject f2108j;

    /* renamed from: k, reason: collision with root package name */
    private LuaObject f2109k;
    private File l;
    private Object[] m;

    @Keep
    public static Intent getIntent(Context context, String str, String str2) {
        Intent intent = new Intent();
        intent.setClass(context, FusionActivity.class);
        intent.putExtra("project_key", str);
        intent.putExtra("page_name_key", str2);
        return intent;
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Keep
    public static Intent getLuaIntent(Context context, File file, Object... objArr) {
        Intent intent = new Intent();
        intent.setClass(context, FusionActivity.class);
        intent.putExtra("file_lua_key", file.getAbsolutePath());
        if (objArr != 0) {
            intent.putExtra("args", (Serializable) objArr);
        }
        return intent;
    }

    private void q() {
        LuaState luaState;
        h hVar = this.f2103e;
        if (hVar == null || (luaState = hVar.getLuaState()) == null) {
            return;
        }
        LuaObject luaObject = luaState.getLuaObject("onKeyShortcut");
        this.f2109k = luaObject;
        if (luaObject.isNil()) {
            this.f2109k = null;
        }
        LuaObject luaObject2 = luaState.getLuaObject("onKeyDown");
        this.f2105g = luaObject2;
        if (luaObject2.isNil()) {
            this.f2105g = null;
        }
        LuaObject luaObject3 = luaState.getLuaObject("onKeyUp");
        this.f2106h = luaObject3;
        if (luaObject3.isNil()) {
            this.f2106h = null;
        }
        LuaObject luaObject4 = luaState.getLuaObject("onKeyLongPress");
        this.f2107i = luaObject4;
        if (luaObject4.isNil()) {
            this.f2107i = null;
        }
        LuaObject luaObject5 = luaState.getLuaObject("onTouchEvent");
        this.f2108j = luaObject5;
        if (luaObject5.isNil()) {
            this.f2108j = null;
        }
    }

    private File r() {
        return isDevMode() ? net.fusionapp.core.config.a.b(this) : net.fusionapp.core.config.a.a();
    }

    private void s() {
        Intent intent = getIntent();
        if (intent == null) {
            return;
        }
        this.f2104f = new StorageLoader((FusionApp) this, intent.getStringExtra("project_key"), intent.getStringExtra("page_name_key"));
    }

    private boolean t(LuaObject luaObject, int i2, KeyEvent keyEvent) {
        if (luaObject != null) {
            try {
                Object call = luaObject.call(Integer.valueOf(i2), keyEvent);
                if (call == null || call.getClass() != Boolean.class) {
                    return false;
                }
                return ((Boolean) call).booleanValue();
            } catch (LuaException e2) {
                this.f2103e.sendError("key event:", e2);
            }
        }
        return false;
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: v, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ boolean w(File file) {
        return file.isDirectory() && getLoader().getAppConfig().getModules().contains(file.getName());
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void x() {
        if (getLoader() == null) {
            return;
        }
        String str = getLoader().getFusionDir() + File.separatorChar + Loader.LAUNCH_PAGE + ".lua";
        Object[] objArr = this.m;
        if (objArr != null) {
            this.f2103e.doFile(str, objArr);
        } else {
            this.f2103e.doFile(str);
        }
        q();
    }

    @Keep
    @Deprecated
    public void doString(String str, Object... objArr) {
        this.f2103e.e(str, objArr);
    }

    @Override // net.fusionapp.core.FusionApp
    public AppCompatActivity getActivity() {
        return this;
    }

    @Keep
    public LuaTable<Integer, String> getAutoLoadModuleNameList() {
        File r;
        File[] listFiles;
        LuaTable<Integer, String> luaTable = new LuaTable<>(getLuaSupport().getLuaState());
        if (getLoader() != null && (r = r()) != null && (listFiles = r.listFiles(new FileFilter() { // from class: net.fusionapp.core.b
            @Override // java.io.FileFilter
            public final boolean accept(File file) {
                return FusionActivity.this.w(file);
            }
        })) != null && listFiles.length > 0) {
            for (File file : listFiles) {
                if (file != null) {
                    File file2 = new File(file.getAbsolutePath() + File.separatorChar + "_autoload.lua");
                    if (file2.exists()) {
                        luaTable.put(Integer.valueOf(luaTable.size() + 1), file2.getParentFile().getName() + "/_autoload");
                    }
                }
            }
        }
        return luaTable;
    }

    @Keep
    public Bundle getBundle() {
        return getIntent().getExtras();
    }

    @Keep
    @Deprecated
    public int getHeight() {
        return UiUtil.getScreenHeight(this);
    }

    @Override // net.fusionapp.core.FusionApp
    @Keep
    public Loader getLoader() {
        return this.f2104f;
    }

    @Keep
    public LuaDexLoader getLuaDexLoader() {
        return getLuaSupport().getLuaDexLoader();
    }

    @Keep
    @Deprecated
    public String getLuaDir() {
        return getLuaSupport().getLuaDir();
    }

    @Override // net.fusionapp.core.FusionApp
    public LuaContext getLuaSupport() {
        return this.f2103e;
    }

    @Keep
    @Deprecated
    public Object getSharedData(String str) {
        return this.f2103e.getSharedData(str);
    }

    @Override // net.fusionapp.core.FusionApp
    public UiManager getUiManager() {
        return this.d;
    }

    @Override // net.fusionapp.core.FusionApp
    public ViewConfig getViewConfig() {
        return this.d.getViewConfig();
    }

    @Keep
    @Deprecated
    public int getWidth() {
        return UiUtil.getScreenWidth(this);
    }

    @Override // net.fusionapp.core.FusionApp
    @Keep
    public boolean isDevMode() {
        return getPackageName().equals("net.fusionapp");
    }

    @Keep
    @Deprecated
    public void loadDex(String str) {
        try {
            this.f2103e.getLuaDexLoader().loadDex(str);
        } catch (LuaException e2) {
            e2.printStackTrace();
            this.f2103e.sendError("loadDex", e2);
        }
    }

    @Keep
    @Deprecated
    public Object loadLib(String str) {
        try {
            return getLuaSupport().loadLib(str);
        } catch (LuaException e2) {
            getLuaSupport().sendError("loadLib:", e2);
            e2.printStackTrace();
            return null;
        }
    }

    @Keep
    @Deprecated
    public void newActivity(String str) {
        newActivity(str, new Object[0]);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onActivityResult(int i2, int i3, @Nullable Intent intent) {
        super.onActivityResult(i2, i3, intent);
        this.f2103e.runFunction("onActivityResult", Integer.valueOf(i2), Integer.valueOf(i3), intent);
    }

    public void onClearSearchEditTextClick(View view) {
        EditText editText = (EditText) findViewById(R.id.search_edit);
        if (editText != null) {
            editText.setText("");
        }
    }

    @Override // android.view.View.OnClickListener
    public void onClick(View view) {
        if (view instanceof FloatingActionButton) {
            getLuaSupport().runFunction("onFloatingActionButtonClick", new Object[0]);
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    public void onCreate(@Nullable Bundle bundle) {
        super.onCreate(bundle);
        h hVar = new h(this);
        this.f2103e = hVar;
        hVar.c(r().getAbsolutePath());
        this.f2103e.s(isDevMode());
        String stringExtra = getIntent().getStringExtra("file_lua_key");
        if (getIntent().hasExtra("args")) {
            this.m = (Object[]) getIntent().getSerializableExtra("args");
        }
        if (!TextUtils.isEmpty(stringExtra)) {
            File parentFile = new File(stringExtra).getParentFile();
            this.l = parentFile;
            this.f2103e.c(parentFile.getAbsolutePath());
            this.f2103e.i();
            Object[] objArr = this.m;
            if (objArr != null) {
                this.f2103e.doFile(stringExtra, objArr);
            } else {
                this.f2103e.doFile(stringExtra);
            }
            q();
            return;
        }
        try {
            s();
            this.l = new File(this.f2104f.getFusionDir());
            this.f2103e.u(getLoader().getFusionDir());
            this.f2103e.v(getLoader().getProjectDir().getAbsolutePath());
            Loader loader = this.f2104f;
            if (loader != null && loader.isConfigAvailable()) {
                try {
                    FusionUiCoreManger G = FusionUiCoreManger.G(this);
                    G.t(this.f2104f);
                    G.D();
                    this.d = G;
                } catch (FusionUiCoreManger.ParserException e2) {
                    Toast.makeText(this, e2.toString(), 0).show();
                    e2.printStackTrace();
                }
            }
            this.f2103e.i();
            UiManager uiManager = this.d;
            if (uiManager == null || !uiManager.isNeedPost()) {
                x();
            } else {
                this.d.getRootView().post(new Runnable() { // from class: net.fusionapp.core.a
                    @Override // java.lang.Runnable
                    public final void run() {
                        FusionActivity.this.x();
                    }
                });
            }
        } catch (Exception e3) {
            e3.printStackTrace();
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        try {
            if (getUiManager() != null) {
                if (getUiManager().getViewPager() != null && getUiManager().getViewPager().getAdapter() != null && (getUiManager().getViewPager().getAdapter() instanceof net.fusionapp.core.ui.adapter.c)) {
                    getUiManager().getViewPager().setOffscreenPageLimit(1);
                    ((net.fusionapp.core.ui.adapter.c) getUiManager().getViewPager().getAdapter()).a();
                    getUiManager().getViewPager().setAdapter(null);
                }
                getUiManager().removeAllViews();
            }
        } catch (Exception e2) {
            Log.d(getClass().getSimpleName(), e2.toString());
        }
        super.onDestroy();
        this.f2103e.runFunction("onDestroy", new Object[0]);
    }

    @Override // net.fusionapp.core.FusionApp, net.fusionapp.core.ui.adapter.e
    public void onDrawerItemClick(List<List<ViewConfig.DrawerBean.ListBean>> list, int i2, int i3) {
        getLuaSupport().runFunction("onDrawerListItemClick", list, getUiManager().getDrawerRecyclerView(), Integer.valueOf(i2), Integer.valueOf(i3));
    }

    @Override // net.fusionapp.core.FusionApp, net.fusionapp.core.ui.l, android.widget.TextView.OnEditorActionListener
    public boolean onEditorAction(TextView textView, int i2, KeyEvent keyEvent) {
        if (i2 != 3) {
            return false;
        }
        Object runFunction = getLuaSupport().runFunction("onSearchEvent", textView.getText().toString());
        if (runFunction != null && runFunction.getClass() == Boolean.class && ((Boolean) runFunction).booleanValue()) {
            return true;
        }
        this.d.closeSearchBar();
        return true;
    }

    @Override // net.fusionapp.core.FusionApp, net.fusionapp.core.ui.l
    public void onHomeButtonClick(View view) {
        this.f2103e.runFunction("onHomeButtonClick", view);
        if (this.d.getViewConfig().getDrawer().isEnabled()) {
            this.d.toggleDrawer();
        } else {
            finish();
        }
    }

    @Override // androidx.appcompat.app.AppCompatActivity, android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyDown(int i2, KeyEvent keyEvent) {
        if ((i2 == 4) && getUiManager() != null) {
            if (getUiManager().isUnfoldSearchBar()) {
                getUiManager().closeSearchBar();
                return true;
            }
            if (getUiManager().getCurrentFragment() != null && getUiManager().getCurrentFragment().onFragmentKeyDown(i2, keyEvent)) {
                return true;
            }
            if (getUiManager().getViewPager() != null && getUiManager().getViewPager().getCurrentItem() != 0) {
                getUiManager().getViewPager().setCurrentItem(0);
                return true;
            }
        }
        if (t(this.f2105g, i2, keyEvent)) {
            return true;
        }
        return super.onKeyDown(i2, keyEvent);
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyLongPress(int i2, KeyEvent keyEvent) {
        if (t(this.f2107i, i2, keyEvent)) {
            return true;
        }
        return super.onKeyLongPress(i2, keyEvent);
    }

    @Override // android.app.Activity
    public boolean onKeyShortcut(int i2, KeyEvent keyEvent) {
        if (t(this.f2109k, i2, keyEvent)) {
            return true;
        }
        return super.onKeyShortcut(i2, keyEvent);
    }

    @Override // android.app.Activity, android.view.KeyEvent.Callback
    public boolean onKeyUp(int i2, KeyEvent keyEvent) {
        if (t(this.f2106h, i2, keyEvent)) {
            return true;
        }
        return super.onKeyUp(i2, keyEvent);
    }

    @Override // net.fusionapp.core.FusionApp, net.fusionapp.core.ui.l
    public void onMenuItemClick(String str) {
        getLuaSupport().runFunction("onMenuItemClick", str);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onPause() {
        super.onPause();
        this.f2103e.runFunction("onPause", new Object[0]);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity, androidx.core.app.ActivityCompat.OnRequestPermissionsResultCallback
    public void onRequestPermissionsResult(int i2, @NonNull String[] strArr, @NonNull int[] iArr) {
        super.onRequestPermissionsResult(i2, strArr, iArr);
        this.f2103e.runFunction("onRequestPermissionsResult", Integer.valueOf(i2), strArr, iArr);
    }

    @Override // android.app.Activity
    protected void onRestart() {
        super.onRestart();
        this.f2103e.runFunction("onRestart", new Object[0]);
    }

    @Override // androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onResume() {
        super.onResume();
        this.f2103e.runFunction("onResume", new Object[0]);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onStart() {
        super.onStart();
        this.f2103e.runFunction("onStart", new Object[0]);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onStop() {
        super.onStop();
        this.f2103e.runFunction("onStop", new Object[0]);
    }

    @Override // android.app.Activity
    public boolean onTouchEvent(MotionEvent motionEvent) {
        LuaObject luaObject = this.f2108j;
        if (luaObject != null) {
            try {
                Object call = luaObject.call(motionEvent);
                if (call != null && call.getClass() == Boolean.class) {
                    if (((Boolean) call).booleanValue()) {
                        return true;
                    }
                }
            } catch (LuaException e2) {
                this.f2103e.sendError("onTouchEvent", e2);
            }
        }
        return super.onTouchEvent(motionEvent);
    }

    @Keep
    @Deprecated
    public Object setSharedData(String str, Object obj) {
        return Boolean.valueOf(this.f2103e.setSharedData(str, obj));
    }

    @Override // android.app.Activity
    public boolean shouldShowRequestPermissionRationale(@NonNull String str) {
        getLuaSupport().runFunction("shouldShowRequestPermissionRationale", str);
        return super.shouldShowRequestPermissionRationale(str);
    }

    @Keep
    public void startActivityForResult(String str, int i2, Bundle bundle) {
        Intent intent = getIntent(this, getLoader().getProjectDir().getAbsolutePath(), str);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        startActivityForResult(intent, i2);
    }

    @Keep
    public void startFusionActivity(String str) {
        startFusionActivity(str, null);
    }

    @Keep
    @Deprecated
    public String getLuaDir(String str) {
        return getLuaSupport().getLuaDir(str);
    }

    @Keep
    @Deprecated
    public Object getSharedData(String str, Object obj) {
        Object sharedData = this.f2103e.getSharedData(str);
        return sharedData == null ? obj : sharedData;
    }

    /* JADX WARN: Multi-variable type inference failed */
    @Keep
    @Deprecated
    public void newActivity(String str, Object... objArr) {
        if (!str.endsWith(".lua")) {
            Intent intent = getIntent(this, getLoader().getProjectDir().getAbsolutePath(), str);
            if (objArr != 0) {
                intent.putExtra("args", (Serializable) objArr);
            }
            startActivity(intent);
            return;
        }
        startActivity(getLuaIntent(this, new File(this.l.getAbsolutePath() + File.separatorChar + str), objArr));
    }

    @Keep
    public void startFusionActivity(String str, Bundle bundle) {
        Intent intent = getIntent(this, getLoader().getProjectDir().getAbsolutePath(), str);
        if (bundle != null) {
            intent.putExtras(bundle);
        }
        startActivity(intent);
    }

    @Keep
    public void startActivityForResult(String str, int i2) {
        startActivityForResult(str, i2, (Bundle) null);
    }
}
