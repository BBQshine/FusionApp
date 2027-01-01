package net.fusionapp;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Environment;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;

import com.androlua.LuaApplication;
import com.androlua.LuaRecyclerAdapter;
import com.androlua.LuaUtil;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.analytics.FirebaseAnalytics;

import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.StorageAccessCompat;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.data.Model;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.project.ModuleImporter;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

/**
 * Main activity, restored from fusionapp-libs.jar.
 *
 * <p>The startup thread, shared storage-grant flow and .fap import behavior are
 * kept. The original Kotlin coroutine state machines for .fap import were
 * replaced by an equivalent background thread plus runOnUiThread. The two
 * storage gates and I()'s requestIfNeeded prefix are the former
 * PatchStorageAccess behavior.</p>
 */
public final class MainActivity extends net.fusionapp.a {

    private ArrayList<Fragment> d = new ArrayList<>();
    public ViewPager e;
    public BottomNavigationView f;
    private Thread g;
    private ProgressBar h;
    public CoordinatorLayout i;
    public net.fusionapp.ui.f.e.b j;
    public FloatingActionButton k;
    private FirebaseAnalytics l;
    private net.fusionapp.g.y.a m;

    private void F() {
        net.fusionapp.c.f.a.g(() -> {
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.F(
                    "activity", net.fusionapp.c.f.b.c(FusionActivity.class));
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.F(
                    "adapter", net.fusionapp.c.f.b.c(LuaRecyclerAdapter.class));
            List<Class<?>> classes = net.fusionapp.g.n.f.a()
                    .d(net.fusionapp.devutil.apireader.i.a());
            ArrayList<String> names = new ArrayList<>();
            for (Class<?> type : classes) {
                try {
                    names.add(type.getSimpleName());
                } catch (Exception ignored) {
                }
            }
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h language =
                    net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.E();
            String[] base = language.g();
            String[] merged = Arrays.copyOf(base, base.length + names.size());
            String[] extra = names.toArray(new String[0]);
            System.arraycopy(extra, 0, merged, base.length, extra.length);
            language.B(merged);
        });
    }

    private void G() {
        View view = findViewById(R.id.view_pager);
        this.e = (ViewPager) view;
        net.fusionapp.ui.adapter.e adapter =
                new net.fusionapp.ui.adapter.e(getSupportFragmentManager(), y());
        this.e.setAdapter(adapter);
        this.e.setOffscreenPageLimit(3);
        this.e.addOnPageChangeListener(new ViewPager.OnPageChangeListener() {
            @Override
            public void onPageScrolled(int position, float offset, int pixels) {
            }

            @Override
            public void onPageSelected(int position) {
                if (position == 0) {
                    B().show();
                } else {
                    B().hide();
                }
            }

            @Override
            public void onPageScrollStateChanged(int state) {
            }
        });
    }

    private void H() {
        Thread thread = new Thread(this::startupBackground);
        this.g = thread;
        thread.start();
    }

    private void startupBackground() {
        runOnUiThread(this::L);
        boolean updateFusion = net.fusionapp.c.e.a.d();
        net.fusionapp.editor.ui.activity.uiselector.a templates =
                net.fusionapp.editor.ui.activity.uiselector.a.a();
        boolean updateTemplates = templates.e();
        boolean updateCore = this.m == net.fusionapp.g.y.a.d
                || this.m == net.fusionapp.g.y.a.f;
        if (updateFusion) {
            try {
                File dir = net.fusionapp.c.e.a.c(LuaApplication.getInstance());
                LuaUtil.rmDir(dir);
                net.fusionapp.core.util.k.a("assets/fusionproject",
                        dir.getAbsolutePath());
                LuaApplication.getInstance().setSharedData(
                        "FUSION_PROJECTS_VERSION_KEY", 7);
            } catch (Exception error) {
                error.printStackTrace();
            }
        }
        if (updateTemplates) {
            runOnUiThread(this::L);
            try {
                File dir = templates.b();
                LuaUtil.rmDir(dir);
                net.fusionapp.g.w.a("templates.zip", dir.getAbsolutePath());
                LuaApplication.getInstance().setSharedData(
                        "template_library_version", 6);
            } catch (Exception error) {
                error.printStackTrace();
            }
        }
        if (updateCore || !net.fusionapp.c.e.a.b(this).exists()) {
            try {
                LuaUtil.assetsToSD(this, "app.apk",
                        net.fusionapp.c.e.a.b(this).getAbsolutePath());
                LuaApplication application = LuaApplication.getInstance();
                net.fusionapp.core.util.k.a("lua", application.getMdDir());
                net.fusionapp.g.w.a("modules.zip",
                        net.fusionapp.core.config.a.b(this).getAbsolutePath());
            } catch (Exception error) {
                error.printStackTrace();
            }
        }
        cleanCodeCache();
        if (updateFusion || updateTemplates || updateCore) {
            try {
                Thread.sleep(800L);
            } catch (InterruptedException error) {
                error.printStackTrace();
            }
        }
        runOnUiThread(this::D);
    }

    private void cleanCodeCache() {
        File codeCache = net.fusionapp.c.e.a.a(this);
        if (!net.fusionapp.c.f.e.c(codeCache)) {
            return;
        }
        net.fusionapp.data.b store = new net.fusionapp.data.b();
        List<Model> models = store.i();
        long now = System.currentTimeMillis();
        boolean strong = net.fusionapp.c.f.a.b(this)
                .getBoolean("strong_cleanup", false);
        ArrayList<File> toDelete = new ArrayList<>();
        boolean changed = false;
        for (Model model : models) {
            File modelFile = net.fusionapp.c.f.e.h(model.getFile());
            if (!modelFile.exists() && strong) {
                toDelete.add(store.e(modelFile));
                continue;
            }
            Iterator<Model.Item> iterator = model.getList().iterator();
            while (iterator.hasNext()) {
                Model.Item item = iterator.next();
                String timestampValue = item.getTimestamp();
                if (timestampValue == null) {
                    continue;
                }
                try {
                    long timestamp = Long.parseLong(timestampValue);
                    String cacheTime = net.fusionapp.c.f.a.b(this)
                            .getString("code_cache_time", "-114514");
                    if (cacheTime == null || "-114514".equals(cacheTime)) {
                        continue;
                    }
                    if (now - timestamp > Long.parseLong(cacheTime)) {
                        iterator.remove();
                        changed = true;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        if (changed) {
            store.l(models);
        }
        net.fusionapp.c.f.e.g(toDelete);
    }

    private void I() {
        if (StorageAccessCompat.requestIfNeeded(this)) {
            return;
        }
        com.yanzhenjie.permission.j.g request = com.yanzhenjie.permission.b.d(this)
                .b().b(com.yanzhenjie.permission.j.f.a);
        request.d(new com.yanzhenjie.permission.a<List<String>>() {
            @Override
            public void a(List<String> denied) {
                new MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle(R.string.tips)
                        .setMessage(R.string.dialog_message_permission_denied_nerver)
                        .setPositiveButton(android.R.string.ok,
                                (dialog, which) -> com.yanzhenjie.permission.b
                                        .d(MainActivity.this).b().a().a(0))
                        .setNegativeButton(android.R.string.cancel, null)
                        .show();
            }
        });
        request.start();
    }

    private void J() {
        K();
        FloatingActionButton button = this.k;
        if (button == null) {
            throw new NullPointerException("mFloatingActionButton");
        }
        button.setSupportImageTintList(ColorStateList.valueOf(
                ContextCompat.getColor(this, R.color.md3_on_primary_container)));
        button.setOnClickListener(view -> {
            Object fragment = this.d.get(C().getCurrentItem());
            if (((net.fusionapp.ui.f.a) fragment).isAdded()) {
                ((net.fusionapp.ui.f.a) this.d.get(C().getCurrentItem())).g(view);
            }
        });
    }

    private void K() {
        BottomNavigationView navigation = this.f;
        if (navigation == null) {
            throw new NullPointerException("bottomNavigationView");
        }
        navigation.post(() -> {
            CoordinatorLayout.LayoutParams params =
                    (CoordinatorLayout.LayoutParams) B().getLayoutParams();
            params.bottomMargin = A().getHeight() + net.fusionapp.c.f.h.c(16);
            B().setLayoutParams(params);
        });
    }

    private void v(net.fusionapp.ui.e.m dialog) {
        dialog.setCancelable(false);
        String message = getString(R.string.message_agreement_confirm);
        message = String.format(message,
                "http://www.fusionapp.net/docs/terms.html",
                "http://www.fusionapp.net/docs/privacy.html");
        dialog.setMessage(net.fusionapp.c.f.a.c(message));
        TextView messageView = dialog.e();
        messageView.setMovementMethod(LinkMovementMethod.getInstance());
        net.fusionapp.c.f.a.h(dialog, R.string.label_refuse, (which, value) -> {
            dialog.hide();
            net.fusionapp.ui.e.m warning =
                    new net.fusionapp.ui.e.m(MainActivity.this);
            warning.H(R.string.title_warm_tips);
            warning.setCancelable(false);
            warning.z(R.string.message_refuse_user_agreement);
            net.fusionapp.c.f.a.h(warning, R.string.label_exit,
                    (warnDialog, warnWhich) -> {
                        warning.dismiss();
                        dialog.dismiss();
                        finish();
                    });
            warning.E(R.string.label_i_see, (warnDialog, warnWhich) -> {
                warning.dismiss();
                dialog.show();
            });
            warning.show();
        });
        dialog.setTitle(R.string.title_warm_tips);
        dialog.j().setTextSize(0,
                getResources().getDimensionPixelSize(R.dimen.font_size_title2));
        RecyclerView recycler = dialog.i();
        net.fusionapp.c.f.i.c(recycler, net.fusionapp.c.f.h.c(8));
        net.fusionapp.c.f.i.c(dialog.j(), net.fusionapp.c.f.h.c(14));
        net.fusionapp.c.f.i.b(dialog.j(), net.fusionapp.c.f.h.c(10));
        net.fusionapp.c.f.i.b(dialog.e(), net.fusionapp.c.f.h.c(16));
    }

    private void w() {
        new Thread(() -> {
            File directory = net.fusionapp.core.util.b.c(this);
            if (directory.exists()) {
                LuaUtil.rmDir(directory);
            }
        }).start();
    }

    private List<Fragment> y() {
        this.d = new ArrayList<>();
        net.fusionapp.ui.f.e.b project = new net.fusionapp.ui.f.e.b();
        this.j = project;
        this.d.add(project);
        this.d.add(new net.fusionapp.ui.f.c.a());
        this.d.add(new net.fusionapp.ui.f.d.a());
        return this.d;
    }

    public final BottomNavigationView A() {
        BottomNavigationView navigation = this.f;
        if (navigation == null) {
            throw new NullPointerException("bottomNavigationView");
        }
        return navigation;
    }

    public final FloatingActionButton B() {
        FloatingActionButton button = this.k;
        if (button == null) {
            throw new NullPointerException("mFloatingActionButton");
        }
        return button;
    }

    public final ViewPager C() {
        ViewPager pager = this.e;
        if (pager == null) {
            throw new NullPointerException("viewPager");
        }
        return pager;
    }

    public final void D() {
        ProgressBar progress = this.h;
        if (progress == null) {
            throw new NullPointerException("progressBar");
        }
        progress.setVisibility(View.GONE);
    }

    public final void E(File file) {
        net.fusionapp.ui.f.e.b project = this.j;
        if (project == null) {
            throw new NullPointerException("mProjectFragment");
        }
        project.B(file);
        this.z(R.string.prompt_import_success, Snackbar.LENGTH_SHORT)
                .setAction(R.string.label_open, view -> {
                    Intent intent = EditorActivity.p.a(this, file.getAbsolutePath());
                    net.fusionapp.c.f.f.a(intent, this);
                })
                .show();
    }

    public final void L() {
        ProgressBar progress = this.h;
        if (progress == null) {
            throw new NullPointerException("progressBar");
        }
        progress.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!isTaskRoot()) {
            Intent intent = getIntent();
            if (intent != null
                    && intent.hasCategory("android.intent.category.LAUNCHER")
                    && "android.intent.action.MAIN".equals(intent.getAction())) {
                finish();
                return;
            }
        }
        com.google.firebase.ktx.a firebase = com.google.firebase.ktx.a.a;
        FirebaseAnalytics analytics =
                com.google.firebase.analytics.ktx.a.a(firebase);
        this.l = analytics;
        if (analytics == null) {
            throw new NullPointerException("firebaseAnalytics");
        }
        analytics.a(true);
        com.google.firebase.crashlytics.ktx.a.a(firebase).c(true);
        this.m = net.fusionapp.g.y.a(this);
        setContentView(R.layout.activity_main);
        setSupportActionBar((Toolbar) findViewById(R.id.toolbar));
        this.i = findViewById(R.id.coordinator);
        this.k = findViewById(R.id.floating_action_button);
        this.f = findViewById(R.id.nav_view);
        this.h = findViewById(R.id.progress_horizontal);
        J();
        G();
        net.fusionapp.g.u.a(this.e, this.f,
                R.id.navigation_project, R.id.navigation_market,
                R.id.navigation_mine);
        H();
        x();
        w();
        F();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        Thread thread = this.g;
        if (thread != null) {
            thread.interrupt();
        }
        this.g = null;
    }

    @SuppressLint({"WrongConstant"})
    public final void x() {
        com.afollestad.rxkprefs.a<Boolean> pref =
                net.fusionapp.g.r.b.a().c("agreement_confirm_key", false);
        if (!StorageAccessCompat.hasStorageAccess(this,
                new String[][]{com.yanzhenjie.permission.j.f.a})) {
            net.fusionapp.c.c module = net.fusionapp.c.c.b(this,
                    (dialog, which) -> {
                        pref.set(Boolean.TRUE);
                        I();
                    });
            module.f();
            if (!pref.get()) {
                v(module.c());
            }
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == R.id.action_import) {
            if (StorageAccessCompat.hasStorageAccess(this,
                    new String[][]{com.yanzhenjie.permission.j.f.a})) {
                File storage = Environment.getExternalStorageDirectory();
                final net.fusionapp.d.b.n importDialog =
                        net.fusionapp.d.b.n.G(storage.getAbsolutePath(),
                                storage.getAbsolutePath());
                importDialog.show(getSupportFragmentManager(), "import");
                importDialog.J(file -> file != null
                        && (file.isDirectory()
                        || (file.isFile() && file.getName().endsWith(".fap"))));
                FloatingActionButton button = this.k;
                if (button == null) {
                    throw new NullPointerException("mFloatingActionButton");
                }
                button.post(() -> importDialog.q().s(
                        new hange.litefileloader.f.g.e() {
                            @Override
                            public void a(RecyclerView.Adapter adapter,
                                          View view,
                                          hange.litefileloader.d fileBean,
                                          int position) {
                                importFap(fileBean, importDialog);
                            }
                        }));
            } else {
                net.fusionapp.g.p.a.a(
                        R.string.message_not_storage_permission, this);
            }
        }
        if (item.getItemId() == R.id.action_import_module) {
            if (StorageAccessCompat.hasStorageAccess(this,
                    new String[][]{com.yanzhenjie.permission.j.f.a})) {
                File storage = Environment.getExternalStorageDirectory();
                final net.fusionapp.d.b.n importDialog =
                        net.fusionapp.d.b.n.G(storage.getAbsolutePath(),
                                storage.getAbsolutePath());
                importDialog.show(getSupportFragmentManager(), "import_module");
                importDialog.J(file -> file != null
                        && (file.isDirectory()
                        || (file.isFile()
                        && ModuleImporter.isModulePackage(file.getName()))));
                FloatingActionButton button = this.k;
                if (button == null) {
                    throw new NullPointerException("mFloatingActionButton");
                }
                button.post(() -> importDialog.q().s(
                        new hange.litefileloader.f.g.e() {
                            @Override
                            public void a(RecyclerView.Adapter adapter, View view,
                                          hange.litefileloader.d fileBean, int position) {
                                importModule(fileBean, importDialog);
                            }
                        }));
            } else {
                net.fusionapp.g.p.a.a(
                        R.string.message_not_storage_permission, this);
            }
        }
        return super.onOptionsItemSelected(item);
    }

    private void importFap(hange.litefileloader.d item,
                           final net.fusionapp.d.b.n dialog) {
        final File tempDir = net.fusionapp.core.util.b.d(this,
                String.valueOf(System.currentTimeMillis()));
        Log.d("fa2", tempDir.toString());
        new Thread(() -> {
            net.fusionapp.project.g projectInfo = null;
            boolean valid = false;
            try {
                LuaUtil.unZip(item.b().getAbsolutePath(),
                        tempDir.getAbsolutePath());
                projectInfo = new net.fusionapp.project.g(tempDir);
                valid = projectInfo.a();
            } catch (Exception error) {
                Log.d("fa2", error.toString());
            }
            if (valid && tempDir.isDirectory() && projectInfo != null) {
                try {
                    File projectRoot = net.fusionapp.project.d.b();
                    AppConfig config = projectInfo.b();
                    File target = net.fusionapp.c.f.e.f(projectRoot,
                            config.getName());
                    org.apache.commons.io.b.c(tempDir, target);
                    runOnUiThread(() -> {
                        E(target);
                        dialog.dismiss();
                    });
                } catch (Exception error) {
                    Log.d("fa2", error.toString());
                    runOnUiThread(() -> net.fusionapp.g.p.a.a(
                            R.string.prompt_the_project_is_not_available, this));
                }
            } else {
                runOnUiThread(() -> net.fusionapp.g.p.a.a(
                        R.string.prompt_the_project_is_not_available, this));
            }
        }).start();
    }

    private void importModule(hange.litefileloader.d item,
                              final net.fusionapp.d.b.n dialog) {
        final File source = item.b();
        if (source == null) {
            Toast.makeText(this, "未选择模块文件", Toast.LENGTH_SHORT).show();
            return;
        }
        final File tempDir = net.fusionapp.core.util.b.d(this,
                "module_" + System.currentTimeMillis());
        new Thread(() -> {
            List<ModuleImporter.Module> modules;
            try {
                modules = ModuleImporter.inspect(this, source, tempDir);
            } catch (Throwable error) {
                Log.d("fa2", error.toString());
                modules = Collections.emptyList();
            }
            final List<ModuleImporter.Module> found = modules;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    ModuleImporter.cleanup(tempDir);
                    return;
                }
                if (found.isEmpty()) {
                    ModuleImporter.cleanup(tempDir);
                    Toast.makeText(this, "未找到有效的模块（需要 config.json）",
                            Toast.LENGTH_LONG).show();
                    return;
                }
                confirmImportModules(found, tempDir, dialog);
            });
        }).start();
    }

    private void confirmImportModules(final List<ModuleImporter.Module> modules,
                                      final File tempDir,
                                      final net.fusionapp.d.b.n dialog) {
        final File modulesDir = net.fusionapp.core.config.a.b(this);
        StringBuilder message = new StringBuilder();
        boolean overwrite = false;
        if (modules.size() == 1) {
            ModuleImporter.Module module = modules.get(0);
            message.append("模块名：").append(module.name).append('\n');
            if (!module.author.isEmpty()) {
                message.append("作者：").append(module.author).append('\n');
            }
            if (!module.version.isEmpty()) {
                message.append("版本：").append(module.version).append('\n');
            }
            if (!module.description.isEmpty()) {
                message.append("说明：").append(module.description).append('\n');
            }
            message.append('\n');
            overwrite = new File(modulesDir, module.name).exists();
        } else {
            message.append("发现 ").append(modules.size()).append(" 个模块：\n");
            for (ModuleImporter.Module module : modules) {
                message.append("· ").append(module.displayName)
                        .append(" (").append(module.name).append(")");
                if (!module.version.isEmpty()) {
                    message.append(" v").append(module.version);
                }
                message.append('\n');
                if (new File(modulesDir, module.name).exists()) {
                    overwrite = true;
                }
            }
            message.append('\n');
        }
        if (overwrite) {
            message.append("已存在同名模块，导入后将覆盖它。\n");
        }
        message.append("是否导入到模块库？");
        String title = modules.size() == 1
                ? modules.get(0).displayName
                : getString(R.string.label_import_module);
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message.toString())
                .setNegativeButton(R.string.cancel,
                        (d, which) -> ModuleImporter.cleanup(tempDir))
                .setPositiveButton("导入",
                        (d, which) -> installModules(modules, tempDir, dialog))
                .setOnCancelListener(d -> ModuleImporter.cleanup(tempDir))
                .show();
    }

    private void installModules(final List<ModuleImporter.Module> modules,
                                final File tempDir,
                                final net.fusionapp.d.b.n dialog) {
        new Thread(() -> {
            ModuleImporter.InstallResult result = ModuleImporter.install(this, modules);
            ModuleImporter.cleanup(tempDir);
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                if (result.imported > 0 && dialog != null) {
                    dialog.dismiss();
                }
                if (result.imported > 0 && result.failed == 0) {
                    Toast.makeText(this, "已导入 " + result.imported + " 个模块",
                            Toast.LENGTH_LONG).show();
                } else if (result.imported > 0) {
                    Toast.makeText(this, "已导入 " + result.imported
                            + " 个模块，" + result.failed + " 个失败",
                            Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(this, "模块导入失败", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    public final Snackbar z(int message, int duration) {
        final int[] height = {0};
        CoordinatorLayout coordinator = this.i;
        if (coordinator == null) {
            throw new NullPointerException("coordinatorLayout");
        }
        Snackbar snackbar = Snackbar.make(coordinator, message, duration);
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                super.onDismissed(transientBottomBar, event);
                if (height[0] != 0) {
                    CoordinatorLayout.LayoutParams params =
                            (CoordinatorLayout.LayoutParams) B().getLayoutParams();
                    params.bottomMargin -= height[0];
                }
            }

            @Override
            public void onShown(Snackbar snackbar) {
                super.onShown(snackbar);
                CoordinatorLayout.LayoutParams params =
                        (CoordinatorLayout.LayoutParams) B().getLayoutParams();
                int margin = params.bottomMargin;
                View view = snackbar.getView();
                params.bottomMargin = margin + view.getHeight();
                height[0] = view.getHeight();
            }
        });
        snackbar.setAnimationMode(1);
        BottomNavigationView navigation = this.f;
        if (navigation == null) {
            throw new NullPointerException("bottomNavigationView");
        }
        snackbar.setAnchorView(navigation);
        return snackbar;
    }
}
