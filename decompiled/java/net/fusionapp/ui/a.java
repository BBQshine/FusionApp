package net.fusionapp.ui;

import androidx.fragment.app.Fragment;
import kotlin.z.c.f;
import net.fusionapp.editor.ui.fragment.t;

/* compiled from: FragmentProvider.kt */
/* loaded from: classes2.dex */
public final class a {
    public static final C0149a a = new C0149a(null);

    /* compiled from: FragmentProvider.kt */
    /* renamed from: net.fusionapp.ui.a$a, reason: collision with other inner class name */
    public static final class C0149a {
        private C0149a() {
        }

        public final Fragment a(int i2) {
            switch (i2) {
                case 1:
                    return new net.fusionapp.f.a();
                case 2:
                    return net.fusionapp.ui.fragment.about.a.f2704j.a();
                case 3:
                    return d.f2675f.a();
                case 4:
                    return new net.fusionapp.ui.f.f.a();
                case 5:
                    return new net.fusionapp.ui.fragment.manual.d();
                case 6:
                    return new net.fusionapp.ui.fragment.about.d.a();
                case 7:
                    return new t();
                case 8:
                    return new net.fusionapp.editor.ui.fragment.v.b();
                case 9:
                    return net.fusionapp.devutil.apireader.a.f2377h.a();
                default:
                    return null;
            }
        }

        public /* synthetic */ C0149a(f fVar) {
            this();
        }
    }
}
