package net.fusionapp.core;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;

import java.io.File;
import java.lang.reflect.Method;

/**
 * Lightweight launcher/alias entry point for a project Lua page.
 *
 * The IDE cannot compile project-specific Java classes, so a project can add
 * several launcher entries using activity-alias -> PageEntryActivity. The alias
 * carries its page in metadata:
 *
 * <activity-alias
 *     android:name=".SecondActivity"
 *     android:targetActivity="net.fusionapp.core.PageEntryActivity"
 *     android:exported="true">
 *   <meta-data android:name="net.fusionapp.page_name" android:value="second" />
 *   <intent-filter>...</intent-filter>
 * </activity-alias>
 *
 * This activity resolves the alias metadata, fills the normal FusionActivity
 * extras (project_key / page_name_key) and forwards without animation.
 * It never reads or interprets the Lua page itself.
 */
public class PageEntryActivity extends Activity {

    public static final String META_PAGE_NAME = "net.fusionapp.page_name";
    private static final String EXTRA_PROJECT = "project_key";
    private static final String EXTRA_PAGE = "page_name_key";
    private static final String FUSION_ACTIVITY = "net.fusionapp.core.FusionActivity";
    private static final String PAGE_FILE = "main.lua";
    private static final String TAG = "FusionPageEntry";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Intent source = getIntent();
        if (source == null) {
            finish();
            return;
        }

        String page = source.getStringExtra(EXTRA_PAGE);
        if (TextUtils.isEmpty(page)) {
            page = readMappedPage(source);
        }
        if (TextUtils.isEmpty(page)) {
            // No mapping available; fail closed instead of accidentally loading main.
            finish();
            return;
        }

        String project = source.getStringExtra(EXTRA_PROJECT);
        if (TextUtils.isEmpty(project)) {
            project = getDir("fusion", 0).getAbsolutePath();
        }
        if (!new File(project, "pages/" + page + "/" + PAGE_FILE).isFile()) {
            // Starting a launcher alias directly after a fresh install bypasses
            // WelcomeActivity. Run its bundled asset bootstrap before forwarding.
            bootstrapFromApk();
        }

        Intent target = new Intent();
        Bundle extras = source.getExtras();
        if (extras != null) {
            target.putExtras(extras);
        }
        target.setClassName(getPackageName(), FUSION_ACTIVITY);
        target.putExtra(EXTRA_PROJECT, project);
        target.putExtra(EXTRA_PAGE, page);
        target.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(target);
        overridePendingTransition(0, 0);
        finish();
    }

    private String readMappedPage(Intent source) {
        Bundle meta = null;
        ComponentName launched = source.getComponent();
        if (launched != null) {
            meta = activityMeta(launched);
        }
        if (meta == null) {
            ComponentName actual = getComponentName();
            if (actual != null) {
                meta = activityMeta(actual);
            }
        }
        if (meta == null) {
            return null;
        }
        String page = meta.getString(META_PAGE_NAME);
        if (TextUtils.isEmpty(page)) {
            page = meta.getString("page_name");
        }
        return page == null ? null : page.trim();
    }

    private Bundle activityMeta(ComponentName component) {
        try {
            ActivityInfo info = getPackageManager().getActivityInfo(component,
                    PackageManager.MATCH_ALL | PackageManager.GET_META_DATA);
            return info == null ? null : info.metaData;
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * WelcomeActivity normally copies the packaged assets and built-in Lua
     * libraries. Call the same engine bootstrap synchronously when the selected
     * page is not present yet (best effort: a missing/typo page stays empty).
     */
    private void bootstrapFromApk() {
        try {
            Class<?> appClass = Class.forName("com.androlua.LuaApplication");
            Object app = appClass.getMethod("getInstance").invoke(null);
            String fusionDir = (String) appClass.getMethod("getFusionDir").invoke(app);
            String mdDir = (String) appClass.getMethod("getMdDir").invoke(app);
            Class<?> boot = Class.forName("a.a.a.b.a");
            Method copy = boot.getMethod("J", String.class, String.class);
            copy.invoke(null, "assets", fusionDir);
            copy.invoke(null, "lua", mdDir);
        } catch (Throwable error) {
            Log.w(TAG, "active-assets bootstrap failed", error);
            // Forward anyway: if another process already extracted the page,
            // or extraction fails transiently, FusionActivity's normal error
            // handling/logging remains in charge.
        }
    }
}
