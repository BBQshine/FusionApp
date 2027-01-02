package net.fusionapp.project;

import android.content.Context;
import android.os.Looper;
import android.util.Log;

import androidx.core.os.HandlerCompat;

import com.androlua.LuaUtil;

import net.fusionapp.core.config.AppConfig;
import net.fusionapp.core.h;
import net.fusionapp.permission.ProjectManifestPackager;

import java.io.File;
import java.io.FileFilter;
import java.util.ArrayList;

/**
 * Project packager, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.project.c and its inner callback/filter classes). The behaviour
 * previously injected by the packaging ASM patches is included here directly:
 *
 * <ul>
 *   <li>ProjectSigningConfig.removeFromPackagedAssets (signing assets excluded)</li>
 *   <li>DexMigration.migrate + repartition (DEX migration hook)</li>
 *   <li>ProjectPageGuard.injectPages + config Base64 (guard/config hooks)</li>
 *   <li>ProjectManifestPackager.compileForPackaging (manifest preset)</li>
 *   <li>ProjectModuleMetadata.removePackagingFiles (module cleanup)</li>
 *   <li>LuaToSo.pack (Lua to SO hook)</li>
 *   <li>ProjectApkSigner.i (V1+V2/V3 signing)</li>
 *   <li>assets/icon.png removal (BuilderAssetsIcon)</li>
 *   <li>encryption_lua flag read from the per-project ProjectBuildConfig snapshot</li>
 * </ul>
 *
 * <p>The old "优化打包" branch is unreachable: since PatchPackagingModuleCleanup
 * it was forced off (field d is always false), so that dead branch and its file
 * filters are not carried over.</p>
 */
public final class c {

    private a a;
    private final String b;
    private boolean c;
    private boolean d;
    private Context e;
    private g f;
    private File g;
    private File h;
    private h i;

    private static final FileFilter LUA_FILTER = new FileFilter() {
        @Override
        public boolean accept(File file) {
            return file.isDirectory()
                    || (file.isFile() && file.getName().endsWith(".lua"));
        }
    };

    public c(Context context, g info, File coreApkFile, File outputApkFile, h luaSupport) {
        kotlin.z.c.i.e(context, "context");
        kotlin.z.c.i.e(info, "info");
        kotlin.z.c.i.e(coreApkFile, "coreApkFile");
        kotlin.z.c.i.e(outputApkFile, "outputApkFile");
        kotlin.z.c.i.e(luaSupport, "luaSupport");
        this.e = context;
        this.f = info;
        this.g = coreApkFile;
        this.h = outputApkFile;
        this.i = luaSupport;
        this.b = "Error:%d";
        this.c = ProjectBuildConfig.isActive(ProjectBuildConfig.KEY_ENCRYPT_LUA);
        this.d = false;
    }

    private File e() {
        File dir = net.fusionapp.core.util.b.d(this.e, "build_temp");
        kotlin.z.c.i.d(dir, "AppFile.getTemporaryFilesDir(context, BUILD_DIR)");
        return dir;
    }

    private void f(File file) {
        ProjectManifestPackager.compileForPackaging(this.f, file);
    }

    private void h() {
        if (!this.g.exists()) {
            a callback = this.a;
            if (callback != null) {
                String error = String.format(this.b, 10001);
                kotlin.z.c.i.d(error, "java.lang.String.format(this, *args)");
                callback.a(error);
            }
            return;
        }
        if (this.h.exists()) {
            this.h.delete();
        }
        this.i("Extracting resources..");
        File buildTemp = this.e();
        LuaUtil.unZip(this.g.getAbsolutePath(), buildTemp.getAbsolutePath());
        this.i("Building manifest..");
        File manifestTemplate = net.fusionapp.c.f.e.h(
                this.e().getAbsolutePath() + File.separatorChar + "AndroidManifest.xml");
        this.f(manifestTemplate);
        File assets = net.fusionapp.c.f.e.h(
                buildTemp.getAbsolutePath() + File.separatorChar + "assets");
        org.apache.commons.io.b.c(this.f.j(), assets);
        // The current engine template still looks up fixed overrides without an
        // extension. Mirror canonical private_app/*.svg files to those legacy
        // asset names only inside the generated APK; the IDE project keeps its
        // single .svg files.
        net.fusionapp.core.loader.FixedImageNames.addLegacyAliasesForPackaging(
                new File(assets, "images/private_app"));
        ProjectSigningConfig.removeFromPackagedAssets(assets);
        new File(assets, "AndroidManifest.xml").delete();
        DexMigration.migrate(this.e, assets);
        ProjectPageGuard.injectPages(this.e, assets, this.f.b());
        new File(assets, "permission.xml").delete();
        File luaDir = net.fusionapp.c.f.e.f(buildTemp, "lua");
        if (this.f.b() != null && this.f.b().getModules() != null) {
            for (String module : this.f.b().getModules()) {
                if (module == null || module.isEmpty()) {
                    continue;
                }
                File ideModuleDir = net.fusionapp.core.config.a.b(this.e);
                File packagedModule = net.fusionapp.c.f.e.f(luaDir, module);
                try {
                    org.apache.commons.io.b.c(
                            net.fusionapp.c.f.e.f(ideModuleDir, module), packagedModule);
                    ProjectModuleMetadata.removePackagingFiles(packagedModule);
                } catch (Exception error) {
                    Log.d("fa2", error.toString());
                }
            }
        }
        if (this.c) {
            this.i("Compiling lua..");
            ArrayList<File> luaFiles = net.fusionapp.c.f.e.a(buildTemp, LUA_FILTER);
            // Already encrypted Lua chunks (e.g. pre-encrypted page main.lua) are
            // left byte-for-byte untouched instead of being compiled / dumped again.
            int alreadyEncrypted = 0;
            ArrayList<File> encryptTargets = new ArrayList<>();
            for (File luaFile : luaFiles) {
                if (ProjectPageGuard.isEncryptedLuaFile(luaFile)) {
                    alreadyEncrypted++;
                    continue;
                }
                encryptTargets.add(luaFile);
            }
            if (alreadyEncrypted > 0) {
                Log.i("fa2", "encryption_lua skipped " + alreadyEncrypted
                        + " already encrypted Lua file(s)");
                this.i("跳过已加密 Lua 文件 " + alreadyEncrypted + " 个");
            }
            luaFiles = encryptTargets;
            try {
                this.i.e("require \"import\"\nimport \"console\"\nimport \"java.io.File\"\nimport \"android.os.Environment\"\n\nlocal List_aly={}\n\nlocal file_lua=luajava.astable(...)\nlocal build_file=Environment.getExternalStorageDirectory().toString()..\"/\"\nlocal file_aly=build_file..\"Android/data/net.fusionapp/cache/temporary/build_temp/\"\n\nfunction FileList(file)\n  if(File(file).isDirectory())then\n    return luajava.astable(File(tostring(file)).listFiles())\n   else\n    print(\"\u6587\u4ef6\u5939\u4e0d\u5b58\u5728:\"..file)\n    return {};\n  end\nend\n\nfunction Encrypt_List(file,name)\n  for index,luafile in pairs(FileList(file)) do\n    if(luafile.isDirectory())then\n      Encrypt_List(tostring(luafile),name)\n     elseif(luafile.isFile())then\n      if(luafile.name:find(tostring(name)))then\n        if(callback==nil)then\n          table.insert(List_aly,luafile)\n        end\n      end\n    end\n  end\nend\n\n--encrypt_lua\nfor i,f in ipairs(file_lua) do\n  if(f.isFile)then\n    local path,err=console.build(f.absolutePath)\n    if(path)then\n      f.delete()\n      File(path).renameTo(File(f.absolutePath))\n     elseif err~=nil then\n      print(err)\n    end\n  end\nend\n\n--encrypt_aly\nEncrypt_List(file_aly,\"%.aly\")\ntask(500,function()\n  for i,v in ipairs(List_aly) do\n    if(v.isFile)then\n      local path2,err2=console.build(v.absolutePath)\n      if(path2)then\n        v.delete()\n        File(path2).renameTo(File(tostring(path2:gsub(path2:match\"^%.?.+%.(%w+)$\",\"lua\"))))\n       elseif err2~=nil then\n        print(err2)\n      end\n    end\n  end\nend)\n\n", luaFiles);
            } catch (Exception error) {
                a callback = this.a;
                if (callback != null) {
                    callback.a(error.toString());
                }
            }
        }
        LuaToSo.pack(this.e, buildTemp, this.f.b());
        File icon = this.f.d();
        if (icon.exists()) {
            File targetIcon = net.fusionapp.c.f.e.h(
                    buildTemp.getAbsolutePath() + "/res/drawable/icon.png");
            targetIcon.delete();
            org.apache.commons.io.b.g(icon, targetIcon);
            new File(buildTemp, "assets/icon.png").delete();
        }
        File tempApk = net.fusionapp.core.util.b.b(this.e, "temp.apk");
        this.i("Building APK..");
        LuaUtil.zip(buildTemp.getAbsolutePath(), tempApk.getParent(), tempApk.getName());
        this.i("Debug signing for APK..");
        ProjectApkSigner.i(tempApk.getAbsolutePath(), this.h.getAbsolutePath(), this.f.j());
        LuaUtil.rmDir(buildTemp);
        tempApk.delete();
        HandlerCompat.createAsync(Looper.getMainLooper()).post(() -> {
            a callback = c();
            if (callback != null) {
                callback.b(d());
            }
        });
    }

    private void i(final String message) {
        HandlerCompat.createAsync(Looper.getMainLooper()).post(() -> {
            a callback = c();
            if (callback != null) {
                callback.c(message);
            }
        });
    }

    public final void b() {
        new Thread(this::h).start();
    }

    public final a c() {
        return this.a;
    }

    public final File d() {
        return this.h;
    }

    public final void g(a callback) {
        this.a = callback;
    }

    public interface a {
        void a(String message);

        void b(File file);

        void c(String message);
    }
}
