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
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.luajava.LuaException;
import com.luajava.LuaObject;
import com.luajava.LuaState;
import com.luajava.LuaTable;

import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.loader.StorageLoader;
import net.fusionapp.core.ui.FusionUiCoreManger;
import net.fusionapp.core.ui.UiManager;
import net.fusionapp.core.ui.adapter.c;
import net.fusionapp.core.util.UiUtil;

import java.io.File;
import java.io.Serializable;
import java.util.List;

/**
 * IDE preview engine activity, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.FusionActivity). onCreate deliberately calls
 * super.onCreate(null): the preview builds its UI dynamically and the old
 * saved FragmentStore state caused "No instantiated fragment" on recreation.
 * That is the former PatchIdeFusionActivityState behavior.
 *
 * <p>The public synthetic-style entry points u/v/w are kept because the
 * separate top-level helpers net.fusionapp.core.a (Runnable) and
 * net.fusionapp.core.b (FileFilter) still call them.</p>
 */
public class FusionActivity extends AppCompatActivity implements FusionApp {

    private UiManager d;
    private h e;
    private Loader f;
    private LuaObject g;
    private LuaObject h;
    private LuaObject i;
    private LuaObject j;
    private LuaObject k;
    private File l;
    private Object[] m;

    @Keep
    public static Intent getIntent(Context context, String projectKey, String pageName) {
        Intent intent = new Intent();
        intent.setClass(context, FusionActivity.class);
        intent.putExtra("project_key", projectKey);
        intent.putExtra("page_name_key", pageName);
        return intent;
    }

    @Keep
    public static Intent getLuaIntent(Context context, File file, Object... args) {
        Intent intent = new Intent();
        intent.setClass(context, FusionActivity.class);
        intent.putExtra("file_lua_key", file.getAbsolutePath());
        if (args != null) {
            intent.putExtra("args", (Serializable) args);
        }
        return intent;
    }

    /**
     * Single-file preview that still belongs to an open project. Carries the
     * project directory so the Lua runtime loads the project's {@code libs}
     * DEX/jar/so just like a project page preview does.
     */
    public static Intent getLuaIntent(Context context, File file, String projectDir, Object... args) {
        Intent intent = getLuaIntent(context, file, args);
        if (projectDir != null && !projectDir.isEmpty()) {
            intent.putExtra("project_dir_key", projectDir);
        }
        return intent;
    }

    private void q() {
        h support = this.e;
        if (support == null) {
            return;
        }
        LuaState state = support.getLuaState();
        if (state == null) {
            return;
        }
        this.k = state.getLuaObject("onKeyShortcut");
        if (this.k.isNil()) {
            this.k = null;
        }
        this.g = state.getLuaObject("onKeyDown");
        if (this.g.isNil()) {
            this.g = null;
        }
        this.h = state.getLuaObject("onKeyUp");
        if (this.h.isNil()) {
            this.h = null;
        }
        this.i = state.getLuaObject("onKeyLongPress");
        if (this.i.isNil()) {
            this.i = null;
        }
        this.j = state.getLuaObject("onTouchEvent");
        if (this.j.isNil()) {
            this.j = null;
        }
    }

    private File r() {
        if (isDevMode()) {
            return net.fusionapp.core.config.a.b(this);
        }
        return net.fusionapp.core.config.a.a();
    }

    private void s() {
        Intent intent = getIntent();
        if (intent == null) {
            return;
        }
        String pageName = intent.getStringExtra("page_name_key");
        this.f = new StorageLoader((Context) this,
                intent.getStringExtra("project_key"), pageName);
    }

    private boolean t(LuaObject function, int keyCode, KeyEvent event) {
        if (function == null) {
            return false;
        }
        try {
            Object result = function.call(keyCode, event);
            return result != null
                    && result.getClass() == Boolean.class
                    && (Boolean) result;
        } catch (Exception error) {
            if (!(error instanceof LuaException)) {
                if (error instanceof RuntimeException) {
                    throw (RuntimeException) error;
                }
                throw new RuntimeException(error);
            }
            this.e.sendError("key event:", error);
            return false;
        }
    }

    public static void u(FusionActivity activity) {
        activity.x();
    }

    private boolean v(File file) {
        return file.isDirectory()
                && getLoader().getAppConfig().getModules().contains(file.getName());
    }

    private void x() {
        if (getLoader() == null) {
            return;
        }
        String mainFile = getLoader().getFusionDir() + File.separatorChar
                + "main" + ".lua";
        Object[] args = this.m;
        if (args != null) {
            this.e.doFile(mainFile, args);
        } else {
            this.e.doFile(mainFile);
        }
        q();
    }

    @Deprecated
    @Keep
    public void doString(String code, Object... args) {
        this.e.e(code, args);
    }

    @Override
    public AppCompatActivity getActivity() {
        return this;
    }

    @Keep
    public LuaTable<Integer, String> getAutoLoadModuleNameList() {
        LuaTable<Integer, String> names = new LuaTable<>(getLuaSupport().getLuaState());
        File directory = r();
        File[] files = null;
        if (getLoader() != null && directory != null) {
            files = directory.listFiles(file -> v(file));
        }
        if (files != null && files.length > 0) {
            for (File file : files) {
                if (file == null) {
                    continue;
                }
                File autoLoad = new File(file.getAbsolutePath() + File.separatorChar
                        + "_autoload" + ".lua");
                if (!autoLoad.exists()) {
                    continue;
                }
                int index = names.size();
                names.put(index + 1,
                        autoLoad.getParentFile().getName() + "/" + "_autoload");
            }
        }
        return names;
    }

    @Keep
    public Bundle getBundle() {
        return getIntent().getExtras();
    }

    @Deprecated
    @Keep
    public int getHeight() {
        return UiUtil.getScreenHeight(this);
    }

    @Keep
    @Override
    public Loader getLoader() {
        return this.f;
    }

    @Keep
    public LuaDexLoader getLuaDexLoader() {
        return getLuaSupport().getLuaDexLoader();
    }

    @Deprecated
    @Keep
    public String getLuaDir() {
        return getLuaSupport().getLuaDir();
    }

    @Deprecated
    @Keep
    public String getLuaDir(String name) {
        return getLuaSupport().getLuaDir(name);
    }

    @Override
    public LuaContext getLuaSupport() {
        return this.e;
    }

    @Deprecated
    @Keep
    public Object getSharedData(String key) {
        return this.e.getSharedData(key);
    }

    @Deprecated
    @Keep
    public Object getSharedData(String key, Object fallback) {
        Object value = this.e.getSharedData(key);
        return value != null ? value : fallback;
    }

    @Override
    public UiManager getUiManager() {
        return this.d;
    }

    @Override
    public ViewConfig getViewConfig() {
        return this.d.getViewConfig();
    }

    @Deprecated
    @Keep
    public int getWidth() {
        return UiUtil.getScreenWidth(this);
    }

    @Keep
    @Override
    public boolean isDevMode() {
        return getPackageName().equals("net.fusionapp");
    }

    @Deprecated
    @Keep
    public void loadDex(String path) {
        try {
            this.e.getLuaDexLoader().loadDex(path);
        } catch (LuaException error) {
            error.printStackTrace();
            this.e.sendError("loadDex", error);
        }
    }

    @Deprecated
    @Keep
    public Object loadLib(String name) {
        try {
            return getLuaSupport().loadLib(name);
        } catch (Exception error) {
            if (!(error instanceof LuaException)) {
                if (error instanceof RuntimeException) {
                    throw (RuntimeException) error;
                }
                throw new RuntimeException(error);
            }
            getLuaSupport().sendError("loadLib:", error);
            error.printStackTrace();
            return null;
        }
    }

    @Deprecated
    @Keep
    public void newActivity(String page) {
        newActivity(page, new Object[0]);
    }

    @Deprecated
    @Keep
    public void newActivity(String page, Object... args) {
        if (page.endsWith(".lua")) {
            String path = this.l.getAbsolutePath() + File.separatorChar + page;
            Intent luaIntent = FusionActivity.getLuaIntent(this, new File(path), args);
            Loader currentLoader = getLoader();
            if (currentLoader != null && currentLoader.getProjectDir() != null) {
                luaIntent.putExtra("project_dir_key",
                        currentLoader.getProjectDir().getAbsolutePath());
            }
            startActivity(luaIntent);
            return;
        }
        Intent intent = FusionActivity.getIntent(this,
                getLoader().getProjectDir().getAbsolutePath(), page);
        if (args != null) {
            intent.putExtra("args", (Serializable) args);
        }
        startActivity(intent);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        this.e.runFunction("onActivityResult", requestCode, resultCode, data);
    }

    public void onClearSearchEditTextClick(View clicked) {
        EditText editText = (EditText) findViewById(R.id.search_edit);
        if (editText != null) {
            editText.setText("");
        }
    }

    public void onClick(View view) {
        if (view instanceof FloatingActionButton) {
            getLuaSupport().runFunction("onFloatingActionButtonClick", new Object[0]);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        // Deliberate: the preview engine recreates its dynamic fragment UI from
        // the Intent. Restoring FragmentStore here caused No instantiated fragment.
        super.onCreate(null);
        this.e = new h(this);
        if (isDevMode()) {
            String blocked = IdePreviewGuard.checkIntent(this, getIntent());
            if (blocked != null) {
                showIdePreviewBlocked(blocked);
                return;
            }
        }
        this.e.c(r().getAbsolutePath());
        this.e.s(isDevMode());
        String luaFile = getIntent().getStringExtra("file_lua_key");
        if (getIntent().hasExtra("args")) {
            this.m = (Object[]) getIntent().getSerializableExtra("args");
        }
        if (!TextUtils.isEmpty(luaFile)) {
            this.l = new File(luaFile).getParentFile();
            this.e.c(this.l.getAbsolutePath());
            String projectDir = getIntent().getStringExtra("project_dir_key");
            if (!TextUtils.isEmpty(projectDir)) {
                this.e.v(projectDir);
            }
            this.e.i();
            Object[] args = this.m;
            if (args != null) {
                this.e.doFile(luaFile, args);
            } else {
                this.e.doFile(luaFile);
            }
            q();
            return;
        }
        try {
            s();
            this.l = new File(this.f.getFusionDir());
            this.e.u(getLoader().getFusionDir());
            this.e.v(getLoader().getProjectDir().getAbsolutePath());
            Loader loader = this.f;
            if (loader != null && loader.isConfigAvailable()) {
                try {
                    FusionUiCoreManger manager = FusionUiCoreManger.G(this);
                    manager.t(this.f);
                    manager.D();
                    this.d = manager;
                } catch (Exception error) {
                    if (!(error instanceof FusionUiCoreManger.ParserException)) {
                        throw error;
                    }
                    Toast.makeText(this, error.toString(), Toast.LENGTH_SHORT).show();
                    error.printStackTrace();
                }
            }
            this.e.i();
            UiManager manager = this.d;
            if (manager != null && manager.isNeedPost()) {
                View root = manager.getRootView();
                root.post(this::x);
                return;
            }
            x();
        } catch (Exception error) {
            error.printStackTrace();
        }
    }

    private void showIdePreviewBlocked(String message) {
        Log.w("IdePreviewGuard", message);
        new MaterialAlertDialogBuilder(this)
                .setTitle(IdePreviewGuard.TITLE)
                .setMessage(message)
                .setCancelable(true)
                .setPositiveButton("知道了", (dialog, which) -> finish())
                .setOnCancelListener(dialog -> finish())
                .show();
    }

    @Override
    protected void onDestroy() {
        try {
            if (getUiManager() != null) {
                if (getUiManager().getViewPager() != null
                        && getUiManager().getViewPager().getAdapter() != null
                        && getUiManager().getViewPager().getAdapter() instanceof c) {
                    getUiManager().getViewPager().setOffscreenPageLimit(1);
                    ((c) getUiManager().getViewPager().getAdapter()).a();
                    getUiManager().getViewPager().setAdapter(null);
                }
                getUiManager().removeAllViews();
            }
        } catch (Exception error) {
            Log.d(getClass().getSimpleName(), error.toString());
        }
        super.onDestroy();
        this.e.runFunction("onDestroy", new Object[0]);
    }

    public void onDrawerItemClick(List<List<ViewConfig.DrawerBean.ListBean>> items,
                                  int group, int child) {
        getLuaSupport().runFunction("onDrawerListItemClick",
                items, getUiManager().getDrawerRecyclerView(), group, child);
    }

    public boolean onEditorAction(TextView textView, int actionId, KeyEvent event) {
        if (actionId == 3) {
            String text = textView.getText().toString();
            Object result = getLuaSupport().runFunction("onSearchEvent", text);
            if (result != null
                    && result.getClass() == Boolean.class
                    && (Boolean) result) {
                return true;
            }
            this.d.closeSearchBar();
            return true;
        }
        return false;
    }

    public void onHomeButtonClick(View view) {
        this.e.runFunction("onHomeButtonClick", view);
        if (this.d.getViewConfig().getDrawer().isEnabled()) {
            this.d.toggleDrawer();
        } else {
            finish();
        }
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == 4 && getUiManager() != null) {
            if (getUiManager().isUnfoldSearchBar()) {
                getUiManager().closeSearchBar();
                return true;
            }
            if (getUiManager().getCurrentFragment() != null
                    && getUiManager().getCurrentFragment().onFragmentKeyDown(keyCode, event)) {
                return true;
            }
            if (getUiManager().getViewPager() != null
                    && getUiManager().getViewPager().getCurrentItem() != 0) {
                getUiManager().getViewPager().setCurrentItem(0);
                return true;
            }
        }
        if (t(this.g, keyCode, event)) {
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }

    public boolean onKeyLongPress(int keyCode, KeyEvent event) {
        if (t(this.i, keyCode, event)) {
            return true;
        }
        return super.onKeyLongPress(keyCode, event);
    }

    @Override
    public boolean onKeyShortcut(int keyCode, KeyEvent event) {
        if (t(this.k, keyCode, event)) {
            return true;
        }
        return super.onKeyShortcut(keyCode, event);
    }

    @Override
    public boolean onKeyUp(int keyCode, KeyEvent event) {
        if (t(this.h, keyCode, event)) {
            return true;
        }
        return super.onKeyUp(keyCode, event);
    }

    public void onMenuItemClick(String title) {
        getLuaSupport().runFunction("onMenuItemClick", new Object[]{title});
    }

    @Override
    protected void onPause() {
        super.onPause();
        this.e.runFunction("onPause", new Object[0]);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        this.e.runFunction("onRequestPermissionsResult", requestCode, permissions, grantResults);
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        this.e.runFunction("onRestart", new Object[0]);
    }

    @Override
    protected void onResume() {
        super.onResume();
        this.e.runFunction("onResume", new Object[0]);
    }

    @Override
    protected void onStart() {
        super.onStart();
        this.e.runFunction("onStart", new Object[0]);
    }

    @Override
    protected void onStop() {
        super.onStop();
        this.e.runFunction("onStop", new Object[0]);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        LuaObject function = this.j;
        if (function != null) {
            try {
                Object result = function.call(event);
                if (result != null
                        && result.getClass() == Boolean.class
                        && (Boolean) result) {
                    return true;
                }
            } catch (Exception error) {
                if (!(error instanceof LuaException)) {
                    if (error instanceof RuntimeException) {
                        throw (RuntimeException) error;
                    }
                    throw new RuntimeException(error);
                }
                this.e.sendError("onTouchEvent", error);
            }
        }
        return super.onTouchEvent(event);
    }

    @Deprecated
    @Keep
    public Object setSharedData(String key, Object value) {
        return this.e.setSharedData(key, value);
    }

    @Override
    public boolean shouldShowRequestPermissionRationale(@NonNull String permission) {
        getLuaSupport().runFunction("shouldShowRequestPermissionRationale",
                new Object[]{permission});
        return super.shouldShowRequestPermissionRationale(permission);
    }

    @Keep
    public void startActivityForResult(String page, int requestCode) {
        startActivityForResult(page, requestCode, null);
    }

    @Keep
    public void startActivityForResult(String page, int requestCode, Bundle options) {
        Intent intent = FusionActivity.getIntent(this,
                getLoader().getProjectDir().getAbsolutePath(), page);
        if (options != null) {
            intent.putExtras(options);
        }
        startActivityForResult(intent, requestCode);
    }

    @Keep
    public void startFusionActivity(String page) {
        startFusionActivity(page, null);
    }

    @Keep
    public void startFusionActivity(String page, Bundle options) {
        Intent intent = FusionActivity.getIntent(this,
                getLoader().getProjectDir().getAbsolutePath(), page);
        if (options != null) {
            intent.putExtras(options);
        }
        startActivity(intent);
    }

    public boolean w(File file) {
        return v(file);
    }
}
