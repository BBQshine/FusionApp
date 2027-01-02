package net.fusionapp.editor.ui.activity;

import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.KeyEvent;
import android.view.Menu;
import android.view.MenuItem;
import android.view.ViewGroup;
import android.widget.ProgressBar;

import androidx.annotation.Keep;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.widget.Toolbar;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;

import com.androlua.LuaDexLoader;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.navigation.NavigationView;

import net.fusionapp.R;
import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.h;
import net.fusionapp.editor.bean.FileBean;
import net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor;
import net.fusionapp.editor.ui.fragment.s;
import net.fusionapp.editor.ui.fragment.v.c;
import net.fusionapp.editor.ui.fragment.w.k;
import net.fusionapp.editor.ui.fragment.x.j0;
import net.fusionapp.g.v;
import net.fusionapp.project.ProjectPageInfo;
import net.lucode.hackware.magicindicator.MagicIndicator;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Editor shell, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.editor.ui.activity.EditorActivity and its inner classes).
 *
 * <p>The former ASM hooks are direct calls here: EditorTabs keeps the top-level
 * tabs alive, EditorPageState scopes the editor model to the selected project
 * page, ProjectBuildUi opens the per-project build/config sheet, and
 * EditorTabIndicator owns the tab strip.</p>
 *
 * <p>The project manifest tab is the default-package class {@code d}. Java
 * source in a named package cannot reference the default package, so that one
 * legacy type is reached reflectively; the class name and companion field are
 * part of the current jar contract (PatchManifestPermissionEntry and
 * PatchAppConfigManifestSync still operate on it).</p>
 */
public final class EditorActivity extends net.fusionapp.a
        implements net.fusionapp.e.a.a, NavigationView.OnNavigationItemSelectedListener {

    public static final a p = new a();

    private DrawerLayout d;
    private ActionBarDrawerToggle e;
    private Toolbar f;
    private MagicIndicator g;
    private net.fusionapp.project.g h;
    private String i = "main";
    private ProgressBar j;
    private NavigationView k;
    private h l;
    private net.fusionapp.e.c.a m;
    private net.fusionapp.e.b.b.f n;
    private File o;
    /** Running expand/collapse animation of the top tab strip, if any. */
    private ValueAnimator indicatorAnimator;

    private void B(int menuItemId) {
        NavigationView navigationView = this.k;
        MenuItem item = null;
        if (navigationView != null && navigationView.getMenu() != null) {
            item = navigationView.getMenu().findItem(menuItemId);
        }
        if (item != null) {
            item.setChecked(!item.isChecked());
        }
    }

    private void D(boolean expanded) {
        if (this.g == null) {
            return;
        }
        ViewGroup.LayoutParams rawParams = this.g.getLayoutParams();
        int indicatorHeight = getResources().getDimensionPixelOffset(R.dimen.indicator_height);
        int targetHeight = expanded ? indicatorHeight : 0;
        boolean animating = this.indicatorAnimator != null
                && this.indicatorAnimator.isRunning();
        if (!animating && rawParams != null && rawParams.height == targetHeight) {
            return;
        }
        d(expanded);
    }

    private void u(Fragment fragment) {
        EditorTabs.show(this, fragment);
    }

    private void v() {
        ProjectBuildUi.open(this, this.h);
    }

    private void w(String[] tabs) {
        EditorTabIndicator.onTabs(this, tabs);
    }

    public void A() {
        net.fusionapp.project.g projectInfo = Objects.requireNonNull(this.h);
        File projectDir = Objects.requireNonNull(projectInfo.j());
        net.fusionapp.project.e.a(this, projectDir.getAbsolutePath());
    }

    public void C(ProjectPageInfo projectPageInfo) {
        Objects.requireNonNull(projectPageInfo, "projectPageInfo");
        j0 viewEditorFragment = j0.B(projectPageInfo);
        Objects.requireNonNull(viewEditorFragment, "viewEditorFragment");
        u(viewEditorFragment);
        String pageName = Objects.requireNonNull(projectPageInfo.getPageName(),
                "projectPageInfo.pageName");
        EditorPageState.onPageChanged(this.m, this.i, pageName);
        this.i = pageName;
    }

    @SuppressLint({"ObjectAnimatorBinding"})
    public void d(boolean expanded) {
        Log.d("fa2", "exec anim");
        ViewGroup.LayoutParams rawParams = this.g != null ? this.g.getLayoutParams() : null;
        Objects.requireNonNull(rawParams,
                "null cannot be cast to non-null type "
                        + "com.google.android.material.appbar.AppBarLayout.LayoutParams");
        final AppBarLayout.LayoutParams layoutParams = (AppBarLayout.LayoutParams) rawParams;
        int indicatorHeight = getResources().getDimensionPixelOffset(R.dimen.indicator_height);
        int targetHeight = expanded ? indicatorHeight : 0;
        // Cancel a previous animation instead of running two ValueAnimators on
        // the same LayoutParams: switching tabs while the manifest collapse is
        // still in flight used to let the old collapse win and leave the strip
        // at height 0. Start from the current height so the transition is smooth.
        if (this.indicatorAnimator != null) {
            this.indicatorAnimator.cancel();
            this.indicatorAnimator = null;
        }
        int startHeight = layoutParams.height;
        if (startHeight == targetHeight) {
            layoutParams.height = targetHeight;
            MagicIndicator indicator = this.g;
            if (indicator != null) {
                indicator.setLayoutParams(layoutParams);
            }
            return;
        }
        ValueAnimator animator = ValueAnimator.ofInt(startHeight, targetHeight);
        animator.addUpdateListener(valueAnimator -> {
            layoutParams.height = (Integer) valueAnimator.getAnimatedValue();
            MagicIndicator indicator = this.g;
            if (indicator != null) {
                indicator.setLayoutParams(layoutParams);
            }
        });
        animator.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(android.animation.Animator animation) {
                if (EditorActivity.this.indicatorAnimator == animator) {
                    EditorActivity.this.indicatorAnimator = null;
                    layoutParams.height = targetHeight;
                    MagicIndicator indicator = EditorActivity.this.g;
                    if (indicator != null) {
                        indicator.setLayoutParams(layoutParams);
                    }
                }
            }
        });
        AnimatorSet animation = new AnimatorSet();
        animation.playTogether(animator);
        animation.setDuration(600L);
        this.indicatorAnimator = animator;
        animation.start();
    }

    public ProgressBar f() {
        return Objects.requireNonNull(this.j);
    }

    @Keep
    public final LuaDexLoader getLuaDexLoader() {
        return getLuaSupport().getLuaDexLoader();
    }

    public h getLuaSupport() {
        if (this.l == null) {
            h support = new h(this);
            support.i();
            this.l = support;
        }
        return Objects.requireNonNull(this.l);
    }

    public void i(String path) {
        Objects.requireNonNull(path, "path");
        net.fusionapp.project.g projectInfo = this.h;
        if (projectInfo == null) {
            return;
        }
        List<File> pages = Objects.requireNonNull(projectInfo.f(), "pages");
        File target = net.fusionapp.c.f.e.h(path);
        String name = Objects.requireNonNull(target, "file") .getName();
        if (name.endsWith(".lua") && !"main.lua".equals(name)) {
            startActivity(FusionActivity.getLuaIntent(this, target,
                    projectInfo.j().getAbsolutePath()));
            return;
        }

        boolean openedPage = false;
        for (File dir : pages) {
            if (openedPage) {
                continue;
            }
            Objects.requireNonNull(dir, "dir");
            String absolutePath = Objects.requireNonNull(dir.getAbsolutePath(), "dir.absolutePath");
            if (!path.startsWith(absolutePath)) {
                continue;
            }
            File projectDir = Objects.requireNonNull(projectInfo.j(), "it.projectDir");
            net.fusionapp.project.e.b(this, projectDir.getAbsolutePath(), dir.getName());
            openedPage = true;
        }
        if (!openedPage) {
            startActivity(FusionActivity.getLuaIntent(this, target,
                    projectInfo.j().getAbsolutePath()));
        }
    }

    public void j(boolean expanded) {
        D(expanded);
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        Objects.requireNonNull(newConfig, "newConfig");
        super.onConfigurationChanged(newConfig);
        Objects.requireNonNull(this.e).onConfigurationChanged(newConfig);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editor);

        String projectDir = getIntent().getStringExtra("project_dir_key");
        this.n = new net.fusionapp.e.b.b.f(this);
        if (projectDir == null) {
            throw new NullPointerException("projectDir");
        }
        this.n.c(projectDir);
        this.h = new net.fusionapp.project.g(new File(projectDir));

        Toolbar toolbar = findViewById(R.id.toolbar);
        this.f = toolbar;
        setSupportActionBar(toolbar);
        this.d = findViewById(R.id.drawer_layout);
        y();
        this.g = findViewById(R.id.indicator);

        this.m = new ViewModelProvider(this).get(net.fusionapp.e.c.a.class);
        MutableLiveData<String[]> indicatorData = this.m.b();
        if (indicatorData != null) {
            indicatorData.observe(this, this::w);
        }
        this.m.g(this.h);

        ProjectPageInfo pageInfo = new ProjectPageInfo(this.h.j(), this.i);
        if (savedInstanceState == null) {
            C(pageInfo);
        }

        this.k = findViewById(R.id.navigation_view);
        if (this.k != null) {
            this.k.setNavigationItemSelectedListener(this);
        }
        this.j = findViewById(R.id.progress_horizontal);
        B(R.id.nav_view);

        List<FileBean> files = this.n.a();
        if (files != null) {
            for (FileBean fileBean : files) {
                if (fileBean == null || fileBean.file == null) {
                    continue;
                }
                File file = net.fusionapp.c.f.e.h(fileBean.file);
                if (file == null || file.exists()) {
                    continue;
                }
                // The original bytecode called toMutableList().remove(bean) and
                // discarded the copied list. Keep that exact behavior instead of
                // silently mutating the live list during this source conversion.
                new ArrayList<FileBean>(files).remove(fileBean);
            }
            if (this.m != null) {
                MutableLiveData<List<FileBean>> filesData = this.m.a();
                if (filesData != null) {
                    filesData.setValue(files);
                }
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        Objects.requireNonNull(menu, "menu");
        return super.onCreateOptionsMenu(menu);
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        EditorTabs.trimMemory(this, level);
    }

    @Override
    protected void onDestroy() {
        ProjectBuildUi.onHostDestroyed(this);
        Fragment current = x();
        if (current != null) {
            try {
                FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
                transaction.remove(current).commit();
            } catch (Exception ignored) {
                // The original swallowed a failed tab removal during teardown.
            }
        }
        super.onDestroy();

        List<FileBean> files = currentFiles();
        Log.d("fa2", String.valueOf(files));
        if (files != null) {
            Log.d("fa2", "push");
            this.n.b(files);
        }
        EditorTabs.clear(this);
    }

    private List<FileBean> currentFiles() {
        if (this.m == null) {
            return null;
        }
        MutableLiveData<List<FileBean>> filesData = this.m.a();
        return filesData != null ? filesData.getValue() : null;
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        Objects.requireNonNull(event, "event");
        s current = Objects.requireNonNull(x());
        return current.i(keyCode, event) || super.onKeyDown(keyCode, event);
    }

    @Override
    public boolean onNavigationItemSelected(MenuItem item) {
        Objects.requireNonNull(item, "item");
        if (item.isChecked()) {
            return true;
        }

        Fragment current = x();
        if (current instanceof j0) {
            ProjectPageInfo pageInfo = Objects.requireNonNull(((j0) current).s());
            this.o = pageInfo.getMainLuaFile();
        } else if (current instanceof LuaEditorFragmentEditor) {
            ((LuaEditorFragmentEditor) current).F().c1();
        }

        int itemId = item.getItemId();
        if (itemId == R.id.nav_bin) {
            v();
            return false;
        }
        if (itemId == R.id.nav_view) {
            net.fusionapp.project.g projectInfo = Objects.requireNonNull(this.h);
            C(new ProjectPageInfo(projectInfo.j(), this.i));
        } else if (itemId == R.id.nav_code) {
            String selectedPath = null;
            if (this.m != null) {
                MutableLiveData<String> currentFile = this.m.d();
                if (currentFile != null) {
                    selectedPath = currentFile.getValue();
                }
            }
            if (selectedPath == null) {
                File lastFile = this.o;
                if (lastFile != null) {
                    selectedPath = lastFile.getAbsolutePath();
                }
            }
            final String path = selectedPath;
            final LuaEditorFragmentEditor editor = new LuaEditorFragmentEditor();
            u(editor);
            if (this.f != null) {
                this.f.post(() -> {
                    File file = path != null ? net.fusionapp.c.f.e.h(path) : null;
                    editor.q0(file);
                });
            }
        } else if (itemId == R.id.nav_manifest) {
            if (isManifestFragment(current)) {
                return false;
            }
            Fragment manifest = newManifestFragment();
            net.fusionapp.project.g projectInfo = Objects.requireNonNull(this.h);
            applyManifestFile(manifest, "w", projectInfo.c());
            applyManifestFile(manifest, "x", projectInfo.k());
            u(manifest);
        } else if (itemId == R.id.nav_theme) {
            net.fusionapp.project.g projectInfo = Objects.requireNonNull(this.h);
            String themeDir = Objects.requireNonNull(projectInfo.k(), "projectInfo!!.themeDir")
                    .getAbsolutePath();
            String theme = Objects.requireNonNull(projectInfo.b(),
                    "projectInfo!!.appConfig").getTheme();
            this.u(net.fusionapp.editor.ui.fragment.w.k.X(themeDir, theme));
        } else if (itemId == R.id.nav_module && this.h != null) {
            String projectDir = this.h.j().toString();
            this.u(c.g.a(projectDir));
        }

        v.a(this);
        Objects.requireNonNull(this.d).close();
        return true;
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 从签名密钥页返回时重新打开打包配置，刷新签名摘要。
        ProjectBuildUi.onHostResume(this);
    }

    @Override
    protected void onPostCreate(Bundle savedInstanceState) {
        super.onPostCreate(savedInstanceState);
        Objects.requireNonNull(this.e).syncState();
    }

    public final s x() {
        return EditorTabs.current(this);
    }

    /**
     * The theme page's "切换主题" switches the file being edited. Also make it
     * the project's active theme so preview and packaging use it immediately.
     */
    @Keep
    public void applyThemeFromEditor(String themeName) {
        if (this.h == null || themeName == null || themeName.isEmpty()) {
            return;
        }
        try {
            net.fusionapp.core.config.AppConfig config = this.h.b();
            if (config != null) {
                config.setTheme(themeName);
            }
            java.io.File appJson = this.h.c();
            if (appJson != null && appJson.isFile()) {
                try {
                    org.json.JSONObject json = new org.json.JSONObject(
                            net.fusionapp.core.util.FileUtil.read(appJson));
                    json.put("theme", themeName);
                    net.fusionapp.core.util.FileUtil.write(appJson, json.toString());
                } catch (Throwable parseError) {
                    if (config != null) {
                        String json = new com.google.gson.e().r(config);
                        if (json != null) {
                            net.fusionapp.core.util.FileUtil.write(appJson, json);
                        }
                    }
                }
            }
            net.fusionapp.ui.f.e.ProjectListRefresh.refreshHome();
        } catch (Throwable error) {
            Log.w("ThemeActivation", "apply theme failed: " + themeName, error);
        }
    }

    public final void y() {
        this.e = new ActionBarDrawerToggle(this, this.d, this.f,
                R.string.app_name, R.string.app_name);
        Objects.requireNonNull(this.d).addDrawerListener(Objects.requireNonNull(this.e));
    }

    public final boolean z() {
        ViewGroup.LayoutParams layoutParams = this.g != null ?
                this.g.getLayoutParams() : null;
        return layoutParams != null && layoutParams.height == 0;
    }

    private static boolean isManifestFragment(Fragment fragment) {
        return fragment != null && "d".equals(fragment.getClass().getName());
    }

    private static Fragment newManifestFragment() {
        try {
            Class<?> manifestClass = Class.forName("d");
            Object companion = manifestClass.getField("r").get(null);
            return (Fragment) companion.getClass().getMethod("a").invoke(companion);
        } catch (Exception error) {
            throw new IllegalStateException("Unable to create manifest fragment d", error);
        }
    }

    private static void applyManifestFile(Fragment fragment, String method, File file) {
        try {
            fragment.getClass().getMethod(method, File.class).invoke(fragment, file);
        } catch (Exception error) {
            throw new IllegalStateException("Unable to update manifest fragment d", error);
        }
    }

    public static final class a {
        private a() {
        }

        public final Intent a(Context context, String projectDir) {
            Intent intent = new Intent();
            intent.setClass(Objects.requireNonNull(context), EditorActivity.class);
            intent.putExtra("project_dir_key", projectDir);
            return intent;
        }
    }
}
