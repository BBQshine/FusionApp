package net.fusionapp.editor.ui.fragment.v;

import java.io.File;
import kotlin.io.d;
import kotlin.z.c.f;
import kotlin.z.c.i;
import net.fusionapp.c.f.e;
import net.fusionapp.editor.bean.ModuleConfigBean;

/* compiled from: Module.kt */
/* loaded from: classes2.dex */
public final class a {

    /* renamed from: h, reason: collision with root package name */
    public static final C0138a f2472h = new C0138a(null);
    private File a;
    private File b;
    private ModuleConfigBean c;
    private boolean d;

    /* renamed from: e, reason: collision with root package name */
    private File f2473e;

    /* renamed from: f, reason: collision with root package name */
    private String f2474f = "";

    /* renamed from: g, reason: collision with root package name */
    private boolean f2475g;

    /* compiled from: Module.kt */
    /* renamed from: net.fusionapp.editor.ui.fragment.v.a$a, reason: collision with other inner class name */
    public static final class C0138a {
        private C0138a() {
        }

        public final a a(File file) {
            String b;
            String str;
            i.e(file, "file");
            a aVar = new a();
            aVar.k(e.f(file, "config.json"));
            aVar.m(file);
            aVar.h(e.f(file, "_autoload.lua"));
            aVar.o(e.f(file, "README.md"));
            File e2 = aVar.e();
            aVar.l(e2 != null ? e2.exists() : false);
            File b2 = aVar.b();
            if (b2 != null) {
                try {
                    b = d.b(b2, null, 1, null);
                    aVar.j((ModuleConfigBean) net.fusionapp.c.f.d.e(b, ModuleConfigBean.class));
                    ModuleConfigBean a = aVar.a();
                    if ((a != null ? a.name : null) != null) {
                        aVar.i(true);
                        ModuleConfigBean a2 = aVar.a();
                        if (a2 == null || (str = a2.name) == null) {
                            str = "";
                        }
                        aVar.n(str);
                    }
                } catch (Exception unused) {
                }
            }
            return aVar;
        }

        public /* synthetic */ C0138a(f fVar) {
            this();
        }
    }

    public final ModuleConfigBean a() {
        return this.c;
    }

    public final File b() {
        return this.a;
    }

    public final boolean c() {
        return this.f2475g;
    }

    public final String d() {
        return this.f2474f;
    }

    public final File e() {
        return this.f2473e;
    }

    public final boolean f() {
        File file = this.b;
        if (file != null) {
            return file.isFile() && file.exists();
        }
        return false;
    }

    public final boolean g() {
        return this.d;
    }

    public final void h(File file) {
        this.b = file;
    }

    public final void i(boolean z) {
        this.d = z;
    }

    public final void j(ModuleConfigBean moduleConfigBean) {
        this.c = moduleConfigBean;
    }

    public final void k(File file) {
        this.a = file;
    }

    public final void l(boolean z) {
        this.f2475g = z;
    }

    public final void m(File file) {
    }

    public final void n(String str) {
        i.e(str, "<set-?>");
        this.f2474f = str;
    }

    public final void o(File file) {
        this.f2473e = file;
    }
}
