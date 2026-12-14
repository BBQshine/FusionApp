package net.fusionapp.devutil.library;

import androidx.core.app.NotificationCompat;
import com.androlua.LuaApplication;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import net.fusionapp.R;

/* compiled from: MaterialIconsStructure.java */
/* loaded from: classes2.dex */
public class f implements e {
    private static f b;
    private final String[] a = {"action", "alert", "av", "communication", "content", "device", "editor", "file", "hardware", "image", "maps", NotificationCompat.CATEGORY_NAVIGATION, "notification", "places", NotificationCompat.CATEGORY_SOCIAL, "toggle"};

    private f() {
    }

    public static f f() {
        if (b == null) {
            b = new f();
        }
        return b;
    }

    @Override // net.fusionapp.devutil.library.e
    public String a() {
        return "material-icons";
    }

    public ArrayList<File> b() {
        ArrayList<File> arrayList = new ArrayList<>();
        for (String str : d()) {
            arrayList.addAll(Arrays.asList(e(str)));
        }
        return arrayList;
    }

    public String[] c() {
        return LuaApplication.getInstance().getResources().getStringArray(R.array.material_icons_library_dir_names);
    }

    public String[] d() {
        return this.a;
    }

    public File[] e(String str) {
        return new File(h().getAbsolutePath() + File.separatorChar + str).listFiles();
    }

    public String g() {
        return "material-icons.zip";
    }

    public File h() {
        return LuaApplication.getInstance().getExternalFilesDir("material-icons");
    }

    public int i() {
        return 1;
    }
}
