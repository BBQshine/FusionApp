package net.fusionapp.project;

import com.google.gson.e;

import net.fusionapp.core.config.AppConfig;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.permission.PermissionXml;

import java.io.File;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Project model, restored from fusionapp-libs.jar (formerly net.fusionapp.project.g).
 * PermissionXml.ensure() is called directly in the constructor, so
 * PatchProjectPermissionBootstrap's load hook is no longer needed.
 */
public class g implements Serializable {

    private AppConfig mAppConfig;
    private File mAppJsonFile;
    private File mIconFile;
    private File mImagesDir;
    private File mLaunchPageDir;
    private File mPages;
    private File mPagesDir;
    private File mProjectDir;
    private File mThemeDir;

    public g(File projectDir) {
        PermissionXml.ensure(projectDir);
        this.mAppJsonFile = new File(projectDir.getAbsolutePath() + File.separatorChar
                + "app.json");
        this.mPagesDir = new File(projectDir.getAbsolutePath() + File.separatorChar
                + "pages");
        this.mLaunchPageDir = new File(this.mPagesDir.getAbsolutePath() + File.separatorChar
                + "main");
        this.mProjectDir = projectDir;
        this.mIconFile = new File(projectDir.getAbsolutePath() + File.separatorChar
                + d.b);
        this.mImagesDir = new File(projectDir.getAbsolutePath() + File.separatorChar
                + "images");
        this.mThemeDir = new File(projectDir.getAbsolutePath() + File.separatorChar
                + "theme");
        if (this.mAppConfig != null) {
            return;
        }
        try {
            this.mAppConfig = new e().i(FileUtil.read(c()), AppConfig.class);
        } catch (Exception ignored) {
        }
    }

    public boolean a() {
        return this.mPagesDir.exists() && this.mAppJsonFile.exists()
                && this.mLaunchPageDir.exists() && this.mAppConfig != null;
    }

    public AppConfig b() {
        return this.mAppConfig;
    }

    public File c() {
        return this.mAppJsonFile;
    }

    public File d() {
        return this.mIconFile;
    }

    public File e(String name) {
        return new File(this.mImagesDir.getAbsolutePath() + File.separatorChar + name);
    }

    public List<File> f() {
        ArrayList<File> list = new ArrayList<>();
        File[] files = g().listFiles(a.a);
        if (files != null && files.length > 0) {
            list.addAll(Arrays.asList(files));
        }
        return list;
    }

    public File g() {
        return this.mPagesDir;
    }

    public File h() {
        return e("private_app");
    }

    public File i(String name) {
        return new File(h().getAbsolutePath() + File.separatorChar + name);
    }

    public File j() {
        return this.mProjectDir;
    }

    public File k() {
        return this.mThemeDir;
    }
}
