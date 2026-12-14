package net.fusionapp.core.loader;

import java.util.HashMap;
import net.fusionapp.core.R;

/* compiled from: ResourceProvider.java */
/* loaded from: classes2.dex */
public class a {
    private static a b;
    private HashMap<String, Integer> a;

    private a() {
        if (this.a == null) {
            d();
        }
    }

    public static a c() {
        if (b == null) {
            b = new a();
        }
        return b;
    }

    private void d() {
        HashMap<String, Integer> hashMap = new HashMap<>();
        this.a = hashMap;
        hashMap.put("arrow_left", Integer.valueOf(R.drawable.ic_arrow_left_24dp));
        this.a.put("delete", Integer.valueOf(R.drawable.ic_delete_24dp));
        this.a.put("more_vert", Integer.valueOf(R.drawable.ic_more_vert_white_24dp));
        this.a.put("search", Integer.valueOf(R.drawable.ic_search_white_24dp));
        this.a.put("menu", Integer.valueOf(R.drawable.ic_menu_24dp));
    }

    public boolean a(String str) {
        return this.a.containsKey(str);
    }

    public int b(String str) {
        return this.a.get(str).intValue();
    }
}
