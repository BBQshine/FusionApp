package net.fusionapp.g;

import com.androlua.LuaApplication;
import com.androlua.LuaUtil;

/* compiled from: UnAssetsUtil.java */
/* loaded from: classes2.dex */
public class w {
    public static void a(String str, String str2) {
        String str3 = LuaApplication.getInstance().getContext().getExternalCacheDir() + "/" + System.currentTimeMillis() + ".zip";
        LuaUtil.assetsToSD(LuaApplication.getInstance(), str, str3);
        LuaUtil.unZip(str3, str2);
    }
}
