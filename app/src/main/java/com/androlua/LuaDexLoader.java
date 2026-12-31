package com.androlua;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;

import com.luajava.LuaException;
import dalvik.system.DexClassLoader;

import net.fusionapp.core.DexReadOnlyCompat;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;

/**
 * AndroLua project DEX/lib loader, restored from fusionapp-libs.jar (formerly
 * com.androlua.LuaDexLoader). DexReadOnlyCompat.prepare(...) is called directly,
 * retiring PatchDexReadOnlyJar.
 */
public class LuaDexLoader {

    private static final HashMap<String, LuaDexClassLoader> dexCache = new HashMap<>();
    private final ArrayList<ClassLoader> dexList = new ArrayList<>();
    private final HashMap<String, String> libCache = new HashMap<>();
    private final String luaDir;
    private AssetManager mAssetManager;
    private final LuaContext mContext;
    private LuaResources mResources;
    private Resources.Theme mTheme;
    private final String odexDir;

    public LuaDexLoader(LuaContext context) {
        this.mContext = context;
        this.luaDir = context.getLuaDir();
        this.odexDir = LuaApplication.getInstance().getOdexDir();
    }

    public AssetManager getAssets() {
        return this.mAssetManager;
    }

    public ArrayList<ClassLoader> getClassLoaders() {
        return this.dexList;
    }

    public HashMap<String, String> getLibrarys() {
        return this.libCache;
    }

    public Resources getResources() {
        return this.mResources;
    }

    public Resources.Theme getTheme() {
        return this.mTheme;
    }

    public LuaDexClassLoader loadApp(String packageName) {
        try {
            LuaDexClassLoader loader = dexCache.get(packageName);
            if (loader == null) {
                ApplicationInfo info = this.mContext.getContext().getPackageManager()
                        .getPackageInfo(packageName, 0).applicationInfo;
                loader = new LuaDexClassLoader(info.publicSourceDir,
                        LuaApplication.getInstance().getOdexDir(), info.nativeLibraryDir,
                        this.mContext.getContext().getClassLoader());
                dexCache.put(packageName, loader);
            }
            if (!this.dexList.contains(loader)) {
                this.dexList.add(loader);
            }
            return loader;
        } catch (PackageManager.NameNotFoundException error) {
            error.printStackTrace();
            return null;
        }
    }

    public DexClassLoader loadDex(String name) throws LuaException {
        LuaDexClassLoader cached = dexCache.get(name);
        if (cached == null) {
            cached = loadApp(name);
        }
        if (cached == null) {
            String path;
            if (name.charAt(0) != '/') {
                path = this.luaDir + "/" + name;
            } else {
                path = name;
            }
            if (!new File(path).exists()) {
                if (new File(path + ".dex").exists()) {
                    path = path + ".dex";
                } else if (new File(path + ".jar").exists()) {
                    path = path + ".jar";
                } else {
                    throw new LuaException(path + " not found");
                }
            }
            String md5 = LuaUtil.getFileMD5(path);
            String key = md5;
            if (md5 != null && md5.equals("0")) {
                key = name;
            }
            LuaDexClassLoader loader = dexCache.get(key);
            if (loader == null) {
                path = DexReadOnlyCompat.prepare(this.mContext.getContext(), path);
                loader = new LuaDexClassLoader(path, this.odexDir,
                        LuaApplication.getInstance().getApplicationInfo().nativeLibraryDir,
                        this.mContext.getContext().getClassLoader());
                dexCache.put(key, loader);
            }
            cached = loader;
        }
        if (!this.dexList.contains(cached)) {
            this.dexList.add(cached);
            String dexPath = cached.getDexPath();
            if (dexPath.endsWith(".jar")) {
                loadResources(dexPath);
            }
        }
        return cached;
    }

    public void loadLib(String name) throws LuaException {
        int dot = name.indexOf(".");
        String base = dot > 0 ? name.substring(0, dot) : name;
        String key = base;
        if (base.startsWith("lib")) {
            key = base.substring(3);
        }
        String target = this.mContext.getContext().getDir(key, 0).getAbsolutePath()
                + "/lib" + key + ".so";
        if (!new File(target).exists()) {
            String source = this.luaDir + "/libs/lib" + key + ".so";
            if (new File(source).exists()) {
                LuaUtil.copyFile(source, target);
            } else {
                throw new LuaException("can not find lib " + name);
            }
        }
        this.libCache.put(key, target);
    }

    public void loadLibs() throws LuaException {
        File[] files = new File(this.mContext.getProjectDir() + "/libs").listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                continue;
            }
            if (file.getAbsolutePath().endsWith(".so")) {
                loadLib(file.getName());
            } else {
                loadDex(file.getAbsolutePath());
            }
        }
    }

    public void loadResources(String path) {
        try {
            AssetManager assets = (AssetManager) AssetManager.class.newInstance();
            if ((Integer) assets.getClass()
                    .getMethod("addAssetPath", String.class)
                    .invoke(assets, path) == 0) {
                return;
            }
            this.mAssetManager = assets;
            Resources base = this.mContext.getContext().getResources();
            this.mResources = new LuaResources(this.mAssetManager,
                    base.getDisplayMetrics(), base.getConfiguration());
            this.mResources.setSuperResources(base);
            this.mTheme = this.mResources.newTheme();
            this.mTheme.setTo(this.mContext.getContext().getTheme());
        } catch (Exception error) {
            error.printStackTrace();
        }
    }
}
