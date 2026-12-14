package net.fusionapp.e.b.b;

import android.content.Context;
import android.util.Log;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import kotlin.z.c.i;
import net.fusionapp.editor.bean.ModuleConfigBean;
import net.fusionapp.editor.ui.fragment.v.a;

/* compiled from: ModuleHelper.kt */
/* loaded from: classes2.dex */
public final class g {
    public static final LinkedHashMap<String, List<ModuleConfigBean.ExampleListBean>> a(Context context, List<String> list) {
        List<ModuleConfigBean.ExampleListBean> list2;
        List<ModuleConfigBean.ExampleListBean> list3;
        i.e(context, "context");
        i.e(list, "list");
        LinkedHashMap<String, List<ModuleConfigBean.ExampleListBean>> linkedHashMap = new LinkedHashMap<>();
        Log.d("fa2", "mlist:" + list.size());
        for (String str : list) {
            a.C0138a c0138a = net.fusionapp.editor.ui.fragment.v.a.f2472h;
            File b = net.fusionapp.core.config.a.b(context);
            i.d(b, "AppProjectConfig.getIDEModuleDir(context)");
            net.fusionapp.editor.ui.fragment.v.a a = c0138a.a(net.fusionapp.c.f.e.f(b, str));
            Log.d("fa2", "config:" + a.a());
            StringBuilder sb = new StringBuilder();
            sb.append("exampleList:");
            ModuleConfigBean a2 = a.a();
            sb.append((a2 == null || (list3 = a2.exampleList) == null) ? null : Integer.valueOf(list3.size()));
            Log.d("fa2", sb.toString());
            ModuleConfigBean a3 = a.a();
            if (a3 != null && (list2 = a3.exampleList) != null) {
                Log.d("fa2", "exampleList:" + list2.size());
                if (list2.size() > 0) {
                    ModuleConfigBean a4 = a.a();
                    linkedHashMap.put(String.valueOf(a4 != null ? a4.displayName : null), list2);
                }
            }
        }
        return linkedHashMap;
    }
}
