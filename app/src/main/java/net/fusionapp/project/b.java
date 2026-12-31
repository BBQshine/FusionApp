package net.fusionapp.project;

import android.content.Context;

import com.androlua.LuaUtil;

import net.fusionapp.core.config.AppConfig;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.permission.PermissionXml;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * New-project creator, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.project.b). PermissionXml.ensureDefault() is called directly, so
 * PatchProjectPermissionBootstrap's creator hook is no longer needed.
 */
public class b {

    private final File a;

    public b(File projectDir) {
        this.a = projectDir;
    }

    private File d(String pageName) {
        return new File(this.a.getAbsolutePath() + File.separatorChar
                + "pages" + File.separatorChar + pageName);
    }

    public void a(String pageName) {
        File pageDir = d(pageName);
        FileUtil.write(new File(pageDir.getAbsolutePath() + File.separatorChar
                + "control.json"), "[]");
    }

    public void b(String pageName, File templateDir) {
        File pageDir = d(pageName);
        if (!pageDir.exists()) {
            pageDir.mkdirs();
        }
        LuaUtil.copyDir(templateDir, pageDir);
        for (String name : new String[]{"theme", "images"}) {
            File source = new File(templateDir.getAbsolutePath() + File.separatorChar + name);
            if (!source.exists()) {
                continue;
            }
            LuaUtil.copyDir(source.getAbsolutePath(),
                    this.e().getAbsolutePath() + File.separatorChar + name);
            LuaUtil.rmDir(new File(pageDir.getAbsolutePath() + File.separatorChar + name));
        }
        a(pageName);
    }

    public boolean c(Context context, String appName, String packageName, File templateDir) {
        if (!this.e().exists()) {
            this.e().mkdirs();
        }
        AppConfig config = new AppConfig();
        List<String> permissions = net.fusionapp.data.a.b(d.a());
        config.setUserPermission(permissions);
        config.setTheme("Default_Light.json");
        config.setPackageName(packageName);
        config.setName(appName);
        config.setVersionCode(1);
        config.setVersionName("1.0.0");
        String json = new com.google.gson.e().s(config, AppConfig.class);
        FileUtil.write(new File(this.a.getAbsolutePath() + File.separatorChar
                + "app.json"), json);
        File themeDir = new File(this.a.getAbsolutePath() + File.separatorChar + "theme");
        themeDir.mkdirs();
        try {
            LuaUtil.assetsToSD(context, "project" + File.separatorChar + "Default_Light.json",
                    themeDir.getAbsolutePath() + File.separatorChar + "Default_Light.json");
        } catch (Throwable error) {
            error.printStackTrace();
        }
        b("main", templateDir);
        a("main");
        PermissionXml.ensureDefault(this.a);
        return true;
    }

    public File e() {
        return this.a;
    }
}
