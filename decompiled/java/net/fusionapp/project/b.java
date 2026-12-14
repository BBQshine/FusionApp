package net.fusionapp.project;

import android.content.Context;
import com.androlua.LuaUtil;
import java.io.File;
import java.io.IOException;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.util.FileUtil;

/* compiled from: Creator.java */
/* loaded from: classes2.dex */
public class b {
    private File a;

    public b(File file) {
        this.a = file;
    }

    private File d(String str) {
        return new File(this.a.getAbsolutePath() + File.separatorChar + Loader.PAGES + File.separatorChar + str);
    }

    public void a(String str) {
        FileUtil.write(new File(d(str).getAbsolutePath() + File.separatorChar + Loader.WEB_CONTROL), "[]");
    }

    public void b(String str, File file) {
        File d = d(str);
        if (!d.exists()) {
            d.mkdirs();
        }
        LuaUtil.copyDir(file, d);
        String[] strArr = {Loader.THEME_DIR, Loader.IMAGES_DIR};
        for (int i2 = 0; i2 < 2; i2++) {
            String str2 = strArr[i2];
            File file2 = new File(file.getAbsolutePath() + File.separatorChar + str2);
            if (file2.exists()) {
                LuaUtil.copyDir(file2.getAbsolutePath(), e().getAbsolutePath() + File.separatorChar + str2);
                LuaUtil.rmDir(new File(d.getAbsolutePath() + File.separatorChar + str2));
            }
        }
        a(str);
    }

    public boolean c(Context context, String str, String str2, File file) {
        if (!e().exists()) {
            e().mkdirs();
        }
        AppConfig appConfig = new AppConfig();
        appConfig.setUserPermission(net.fusionapp.data.a.b(d.a()));
        appConfig.setTheme("Default_Light.json");
        appConfig.setPackageName(str2);
        appConfig.setName(str);
        appConfig.setVersionCode(1);
        appConfig.setVersionName("1.0.0");
        FileUtil.write(new File(this.a.getAbsolutePath() + File.separatorChar + Loader.CONFIG_APP), new com.google.gson.e().s(appConfig, AppConfig.class));
        File file2 = new File(this.a.getAbsolutePath() + File.separatorChar + Loader.THEME_DIR);
        file2.mkdirs();
        try {
            LuaUtil.assetsToSD(context, "project" + File.separatorChar + "Default_Light.json", file2.getAbsolutePath() + File.separatorChar + "Default_Light.json");
        } catch (IOException e2) {
            e2.printStackTrace();
        }
        b(Loader.LAUNCH_PAGE, file);
        a(Loader.LAUNCH_PAGE);
        return true;
    }

    public File e() {
        return this.a;
    }
}
