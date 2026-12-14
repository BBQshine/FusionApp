package com.androlua;

import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.Resources;
import com.luajava.LuaException;
import dalvik.system.DexClassLoader;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;

/* loaded from: classes.dex */
public class LuaDexLoader {
    private static HashMap<String, LuaDexClassLoader> dexCache = new HashMap<>();
    private String luaDir;
    private AssetManager mAssetManager;
    private LuaContext mContext;
    private LuaResources mResources;
    private Resources.Theme mTheme;
    private ArrayList<ClassLoader> dexList = new ArrayList<>();
    private HashMap<String, String> libCache = new HashMap<>();
    private String odexDir = LuaApplication.getInstance().getOdexDir();

    public LuaDexLoader(LuaContext luaContext) {
        this.mContext = luaContext;
        this.luaDir = luaContext.getLuaDir();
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

    public LuaDexClassLoader loadApp(String str) {
        try {
            LuaDexClassLoader luaDexClassLoader = dexCache.get(str);
            if (luaDexClassLoader == null) {
                ApplicationInfo applicationInfo = this.mContext.getContext().getPackageManager().getPackageInfo(str, 0).applicationInfo;
                LuaDexClassLoader luaDexClassLoader2 = new LuaDexClassLoader(applicationInfo.publicSourceDir, LuaApplication.getInstance().getOdexDir(), applicationInfo.nativeLibraryDir, this.mContext.getContext().getClassLoader());
                dexCache.put(str, luaDexClassLoader2);
                luaDexClassLoader = luaDexClassLoader2;
            }
            if (!this.dexList.contains(luaDexClassLoader)) {
                this.dexList.add(luaDexClassLoader);
            }
            return luaDexClassLoader;
        } catch (PackageManager.NameNotFoundException e2) {
            e2.printStackTrace();
            return null;
        }
    }

    public DexClassLoader loadDex(String str) {
        String str2;
        LuaDexClassLoader luaDexClassLoader = dexCache.get(str);
        if (luaDexClassLoader == null) {
            luaDexClassLoader = loadApp(str);
        }
        if (luaDexClassLoader == null) {
            if (str.charAt(0) != '/') {
                str2 = this.luaDir + "/" + str;
            } else {
                str2 = str;
            }
            if (!new File(str2).exists()) {
                if (new File(str2 + ".dex").exists()) {
                    str2 = str2 + ".dex";
                } else {
                    if (!new File(str2 + ".jar").exists()) {
                        throw new LuaException(str2 + " not found");
                    }
                    str2 = str2 + ".jar";
                }
            }
            String fileMD5 = LuaUtil.getFileMD5(str2);
            if (fileMD5 == null || !fileMD5.equals("0")) {
                str = fileMD5;
            }
            LuaDexClassLoader luaDexClassLoader2 = dexCache.get(str);
            if (luaDexClassLoader2 == null) {
                luaDexClassLoader2 = new LuaDexClassLoader(str2, this.odexDir, LuaApplication.getInstance().getApplicationInfo().nativeLibraryDir, this.mContext.getContext().getClassLoader());
                dexCache.put(str, luaDexClassLoader2);
            }
            luaDexClassLoader = luaDexClassLoader2;
        }
        if (!this.dexList.contains(luaDexClassLoader)) {
            this.dexList.add(luaDexClassLoader);
            String dexPath = luaDexClassLoader.getDexPath();
            if (dexPath.endsWith(".jar")) {
                loadResources(dexPath);
            }
        }
        return luaDexClassLoader;
    }

    public void loadLib(String str) {
        int indexOf = str.indexOf(".");
        String substring = indexOf > 0 ? str.substring(0, indexOf) : str;
        if (substring.startsWith("lib")) {
            substring = substring.substring(3);
        }
        String str2 = this.mContext.getContext().getDir(substring, 0).getAbsolutePath() + "/lib" + substring + ".so";
        if (!new File(str2).exists()) {
            if (!new File(this.luaDir + "/libs/lib" + substring + ".so").exists()) {
                throw new LuaException("can not find lib " + str);
            }
            LuaUtil.copyFile(this.luaDir + "/libs/lib" + substring + ".so", str2);
        }
        this.libCache.put(substring, str2);
    }

    public void loadLibs() {
        File[] listFiles = new File(this.mContext.getProjectDir() + "/libs").listFiles();
        if (listFiles == null) {
            return;
        }
        for (File file : listFiles) {
            if (!file.isDirectory()) {
                if (file.getAbsolutePath().endsWith(".so")) {
                    loadLib(file.getName());
                } else {
                    loadDex(file.getAbsolutePath());
                }
            }
        }
    }

    public void loadResources(String str) {
        try {
            AssetManager assetManager = (AssetManager) AssetManager.class.newInstance();
            if (((Integer) assetManager.getClass().getMethod("addAssetPath", String.class).invoke(assetManager, str)).intValue() == 0) {
                return;
            }
            this.mAssetManager = assetManager;
            Resources resources = this.mContext.getContext().getResources();
            LuaResources luaResources = new LuaResources(this.mAssetManager, resources.getDisplayMetrics(), resources.getConfiguration());
            this.mResources = luaResources;
            luaResources.setSuperResources(resources);
            Resources.Theme newTheme = this.mResources.newTheme();
            this.mTheme = newTheme;
            newTheme.setTo(this.mContext.getContext().getTheme());
        } catch (Exception e2) {
            e2.printStackTrace();
        }
    }
}
