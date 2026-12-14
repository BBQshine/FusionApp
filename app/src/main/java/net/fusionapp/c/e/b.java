package net.fusionapp.c.e;

import com.androlua.LuaApplication;
import kotlin.z.c.f;
import kotlin.z.c.i;

/* compiled from: StaticApi.kt */
/* loaded from: classes2.dex */
public final class b {
    public static final a a = new a(null);

    /* compiled from: StaticApi.kt */
    public static final class a {
        private a() {
        }

        public final String a(String str) {
            i.e(str, "type");
            return "http://www.fusionapp.net/api/v1/static/about_info.php?type=" + str + "&version=" + net.fusionapp.core.util.i.b(LuaApplication.getInstance());
        }

        public /* synthetic */ a(f fVar) {
            this();
        }
    }
}
