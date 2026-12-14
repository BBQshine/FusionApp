package net.fusionapp;

import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.os.Environment;
import android.text.method.LinkMovementMethod;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.widget.Toolbar;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;
import com.afollestad.rxkprefs.e;
import com.androlua.LuaRecyclerAdapter;
import com.androlua.LuaUtil;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.analytics.FirebaseAnalytics;
import java.io.File;
import java.io.FileFilter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import kotlin.e0.p;
import kotlin.o;
import kotlin.t;
import kotlinx.coroutines.a0;
import kotlinx.coroutines.l0;
import kotlinx.coroutines.v;
import net.fusionapp.core.FusionActivity;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.g.n;
import net.fusionapp.g.r;
import net.fusionapp.g.u;
import net.fusionapp.g.y;

/* compiled from: MainActivity.kt */
/* loaded from: classes2.dex */
public final class MainActivity extends net.fusionapp.a {
    private ArrayList<net.fusionapp.ui.f.a> d = new ArrayList<>();

    /* renamed from: e, reason: collision with root package name */
    public ViewPager f2071e;

    /* renamed from: f, reason: collision with root package name */
    public BottomNavigationView f2072f;

    /* renamed from: g, reason: collision with root package name */
    private Thread f2073g;

    /* renamed from: h, reason: collision with root package name */
    private ProgressBar f2074h;

    /* renamed from: i, reason: collision with root package name */
    public CoordinatorLayout f2075i;

    /* renamed from: j, reason: collision with root package name */
    public net.fusionapp.ui.f.e.b f2076j;

    /* renamed from: k, reason: collision with root package name */
    public FloatingActionButton f2077k;
    private FirebaseAnalytics l;
    private y.a m;

    /* compiled from: MainActivity.kt */
    static final class a implements DialogInterface.OnClickListener {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ net.fusionapp.ui.e.m f2078e;

        /* compiled from: MainActivity.kt */
        /* renamed from: net.fusionapp.MainActivity$a$a, reason: collision with other inner class name */
        static final class DialogInterfaceOnClickListenerC0113a implements DialogInterface.OnClickListener {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ net.fusionapp.ui.e.m f2079e;

            DialogInterfaceOnClickListenerC0113a(net.fusionapp.ui.e.m mVar) {
                this.f2079e = mVar;
            }

            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                this.f2079e.dismiss();
                a.this.f2078e.dismiss();
                MainActivity mainActivity = MainActivity.this;
                mainActivity.q();
                mainActivity.finish();
            }
        }

        /* compiled from: MainActivity.kt */
        static final class b implements DialogInterface.OnClickListener {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ net.fusionapp.ui.e.m f2080e;

            b(net.fusionapp.ui.e.m mVar) {
                this.f2080e = mVar;
            }

            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                this.f2080e.dismiss();
                a.this.f2078e.show();
            }
        }

        a(net.fusionapp.ui.e.m mVar) {
            this.f2078e = mVar;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public final void onClick(DialogInterface dialogInterface, int i2) {
            this.f2078e.hide();
            MainActivity mainActivity = MainActivity.this;
            mainActivity.q();
            net.fusionapp.ui.e.m mVar = new net.fusionapp.ui.e.m(mainActivity);
            mVar.H(R.string.title_warm_tips);
            mVar.setCancelable(false);
            mVar.z(R.string.message_refuse_user_agreement);
            net.fusionapp.c.f.a.h(mVar, R.string.label_exit, new DialogInterfaceOnClickListenerC0113a(mVar));
            mVar.E(R.string.label_i_see, new b(mVar));
            mVar.show();
        }
    }

    /* compiled from: MainActivity.kt */
    public static final class b extends Thread {
        b() {
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            super.run();
            MainActivity mainActivity = MainActivity.this;
            mainActivity.q();
            File c = net.fusionapp.core.util.b.c(mainActivity);
            if (c.exists()) {
                LuaUtil.rmDir(c);
            }
        }
    }

    /* compiled from: MainActivity.kt */
    static final class c implements DialogInterface.OnClickListener {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ com.afollestad.rxkprefs.a f2081e;

        c(com.afollestad.rxkprefs.a aVar) {
            this.f2081e = aVar;
        }

        @Override // android.content.DialogInterface.OnClickListener
        public final void onClick(DialogInterface dialogInterface, int i2) {
            this.f2081e.set(Boolean.TRUE);
            MainActivity.this.I();
        }
    }

    /* compiled from: MainActivity.kt */
    public static final class d extends Snackbar.Callback {
        final /* synthetic */ kotlin.z.c.l b;

        d(kotlin.z.c.l lVar) {
            this.b = lVar;
        }

        /* JADX WARN: Can't rename method to resolve collision */
        @Override // com.google.android.material.snackbar.Snackbar.Callback, com.google.android.material.snackbar.BaseTransientBottomBar.BaseCallback
        public void onDismissed(Snackbar snackbar, int i2) {
            super.onDismissed(snackbar, i2);
            if (this.b.element != 0) {
                ViewGroup.LayoutParams layoutParams = MainActivity.this.B().getLayoutParams();
                Objects.requireNonNull(layoutParams, "null cannot be cast to non-null type androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams");
                ((ViewGroup.MarginLayoutParams) ((CoordinatorLayout.LayoutParams) layoutParams)).bottomMargin -= this.b.element;
            }
        }

        /* JADX WARN: Can't rename method to resolve collision */
        @Override // com.google.android.material.snackbar.Snackbar.Callback, com.google.android.material.snackbar.BaseTransientBottomBar.BaseCallback
        public void onShown(Snackbar snackbar) {
            super.onShown(snackbar);
            ViewGroup.LayoutParams layoutParams = MainActivity.this.B().getLayoutParams();
            Objects.requireNonNull(layoutParams, "null cannot be cast to non-null type androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams");
            CoordinatorLayout.LayoutParams layoutParams2 = (CoordinatorLayout.LayoutParams) layoutParams;
            int i2 = ((ViewGroup.MarginLayoutParams) layoutParams2).bottomMargin;
            kotlin.z.c.i.c(snackbar);
            View view = snackbar.getView();
            kotlin.z.c.i.d(view, "sb!!.view");
            ((ViewGroup.MarginLayoutParams) layoutParams2).bottomMargin = i2 + view.getHeight();
            kotlin.z.c.l lVar = this.b;
            View view2 = snackbar.getView();
            kotlin.z.c.i.d(view2, "sb.view");
            lVar.element = view2.getHeight();
        }
    }

    /* compiled from: MainActivity.kt */
    static final class e implements View.OnClickListener {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ File f2082e;

        e(File file) {
            this.f2082e = file;
        }

        @Override // android.view.View.OnClickListener
        public final void onClick(View view) {
            EditorActivity.a aVar = EditorActivity.p;
            MainActivity mainActivity = MainActivity.this;
            mainActivity.q();
            Intent a = aVar.a(mainActivity, this.f2082e.getAbsolutePath());
            MainActivity mainActivity2 = MainActivity.this;
            mainActivity2.q();
            net.fusionapp.c.f.f.a(a, mainActivity2);
        }
    }

    /* compiled from: MainActivity.kt */
    static final class f implements Runnable {
        public static final f d = new f();

        f() {
        }

        @Override // java.lang.Runnable
        public final void run() {
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.F("activity", net.fusionapp.c.f.b.c(FusionActivity.class));
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.F("adapter", net.fusionapp.c.f.b.c(LuaRecyclerAdapter.class));
            List<Class<?>> d2 = n.f2636f.a().d(net.fusionapp.devutil.apireader.i.a());
            ArrayList arrayList = new ArrayList();
            Iterator<Class<?>> it2 = d2.iterator();
            while (it2.hasNext()) {
                try {
                    arrayList.add(it2.next().getSimpleName());
                } catch (Exception unused) {
                }
            }
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h E = net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.E();
            kotlin.z.c.i.d(E, "LanguageLua.getInstance()");
            String[] g2 = E.g();
            kotlin.z.c.i.d(g2, "LanguageLua.getInstance().names");
            String[] strArr = (String[]) kotlin.v.d.j(g2, arrayList);
            net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.h E2 = net.fusionapp.ui.view.luaeditor.myopicmobile.textwarrior.common.i.E();
            kotlin.z.c.i.d(E2, "LanguageLua.getInstance()");
            E2.B(strArr);
        }
    }

    /* compiled from: MainActivity.kt */
    public static final class g implements ViewPager.OnPageChangeListener {
        g() {
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrollStateChanged(int i2) {
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrolled(int i2, float f2, int i3) {
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageSelected(int i2) {
            if (i2 == 0) {
                MainActivity.this.B().show();
            } else {
                MainActivity.this.B().hide();
            }
        }
    }

    /* compiled from: MainActivity.kt */
    static final class h implements FileFilter {
        public static final h a = new h();

        h() {
        }

        @Override // java.io.FileFilter
        public final boolean accept(File file) {
            if (file == null) {
                return false;
            }
            if (!file.isDirectory()) {
                if (!file.isFile()) {
                    return false;
                }
                String name = file.getName();
                kotlin.z.c.i.d(name, "pathname.name");
                if (!p.k(name, ".fap", false, 2, null)) {
                    return false;
                }
            }
            return true;
        }
    }

    /* compiled from: MainActivity.kt */
    static final class i implements Runnable {

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ net.fusionapp.d.b.n f2083e;

        /* compiled from: MainActivity.kt */
        static final class a implements hange.litefileloader.f.g.e {

            /* compiled from: MainActivity.kt */
            /* renamed from: net.fusionapp.MainActivity$i$a$a, reason: collision with other inner class name */
            static final class C0114a extends kotlin.z.c.j implements kotlin.z.b.l<a0, t> {
                final /* synthetic */ hange.litefileloader.d $itemFileBean;

                /* compiled from: MainActivity.kt */
                @kotlin.x.j.a.f(c = "net.fusionapp.MainActivity$onOptionsItemSelected$2$1$1$1", f = "MainActivity.kt", l = {437}, m = "invokeSuspend")
                /* renamed from: net.fusionapp.MainActivity$i$a$a$a, reason: collision with other inner class name */
                static final class C0115a extends kotlin.x.j.a.k implements kotlin.z.b.p<a0, kotlin.x.d<? super t>, Object> {
                    final /* synthetic */ File $tempDir;
                    Object L$0;
                    Object L$1;
                    int label;
                    private a0 p$;

                    /* compiled from: MainActivity.kt */
                    @kotlin.x.j.a.f(c = "net.fusionapp.MainActivity$onOptionsItemSelected$2$1$1$1$state$1", f = "MainActivity.kt", l = {}, m = "invokeSuspend")
                    /* renamed from: net.fusionapp.MainActivity$i$a$a$a$a, reason: collision with other inner class name */
                    static final class C0116a extends kotlin.x.j.a.k implements kotlin.z.b.p<a0, kotlin.x.d<? super Boolean>, Object> {
                        final /* synthetic */ kotlin.z.c.n $projectInfo;
                        int label;
                        private a0 p$;

                        /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
                        C0116a(kotlin.z.c.n nVar, kotlin.x.d dVar) {
                            super(2, dVar);
                            this.$projectInfo = nVar;
                        }

                        @Override // kotlin.x.j.a.a
                        public final kotlin.x.d<t> create(Object obj, kotlin.x.d<?> dVar) {
                            kotlin.z.c.i.e(dVar, "completion");
                            C0116a c0116a = C0115a.this.new C0116a(this.$projectInfo, dVar);
                            c0116a.p$ = (a0) obj;
                            return c0116a;
                        }

                        @Override // kotlin.z.b.p
                        public final Object invoke(a0 a0Var, kotlin.x.d<? super Boolean> dVar) {
                            return ((C0116a) create(a0Var, dVar)).invokeSuspend(t.a);
                        }

                        /* JADX WARN: Multi-variable type inference failed */
                        /* JADX WARN: Type inference failed for: r0v8, types: [T, net.fusionapp.project.g] */
                        @Override // kotlin.x.j.a.a
                        public final Object invokeSuspend(Object obj) {
                            kotlin.x.i.d.c();
                            if (this.label != 0) {
                                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                            }
                            o.b(obj);
                            try {
                                hange.litefileloader.d dVar = C0114a.this.$itemFileBean;
                                kotlin.z.c.i.d(dVar, "itemFileBean");
                                File b = dVar.b();
                                kotlin.z.c.i.d(b, "itemFileBean.file");
                                String absolutePath = b.getAbsolutePath();
                                File file = C0115a.this.$tempDir;
                                kotlin.z.c.i.d(file, "tempDir");
                                LuaUtil.unZip(absolutePath, file.getAbsolutePath());
                                this.$projectInfo.element = new net.fusionapp.project.g(C0115a.this.$tempDir);
                                net.fusionapp.project.g gVar = (net.fusionapp.project.g) this.$projectInfo.element;
                                if (gVar != null) {
                                    return kotlin.x.j.a.b.a(gVar.a());
                                }
                                return null;
                            } catch (Exception e2) {
                                Log.d("fa2", e2.toString());
                                return kotlin.x.j.a.b.a(false);
                            }
                        }
                    }

                    /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
                    C0115a(File file, kotlin.x.d dVar) {
                        super(2, dVar);
                        this.$tempDir = file;
                    }

                    @Override // kotlin.x.j.a.a
                    public final kotlin.x.d<t> create(Object obj, kotlin.x.d<?> dVar) {
                        kotlin.z.c.i.e(dVar, "completion");
                        C0115a c0115a = C0114a.this.new C0115a(this.$tempDir, dVar);
                        c0115a.p$ = (a0) obj;
                        return c0115a;
                    }

                    @Override // kotlin.z.b.p
                    public final Object invoke(a0 a0Var, kotlin.x.d<? super t> dVar) {
                        return ((C0115a) create(a0Var, dVar)).invokeSuspend(t.a);
                    }

                    /* JADX WARN: Multi-variable type inference failed */
                    @Override // kotlin.x.j.a.a
                    public final Object invokeSuspend(Object obj) {
                        Object c;
                        kotlin.z.c.n nVar;
                        c = kotlin.x.i.d.c();
                        int i2 = this.label;
                        if (i2 == 0) {
                            o.b(obj);
                            a0 a0Var = this.p$;
                            kotlin.z.c.n nVar2 = new kotlin.z.c.n();
                            nVar2.element = null;
                            v b = l0.b();
                            C0116a c0116a = new C0116a(nVar2, null);
                            this.L$0 = a0Var;
                            this.L$1 = nVar2;
                            this.label = 1;
                            obj = kotlinx.coroutines.c.c(b, c0116a, this);
                            if (obj == c) {
                                return c;
                            }
                            nVar = nVar2;
                        } else {
                            if (i2 != 1) {
                                throw new IllegalStateException("call to 'resume' before 'invoke' with coroutine");
                            }
                            nVar = (kotlin.z.c.n) this.L$1;
                            o.b(obj);
                        }
                        if (kotlin.z.c.i.a((Boolean) obj, kotlin.x.j.a.b.a(true))) {
                            File file = this.$tempDir;
                            kotlin.z.c.i.d(file, "tempDir");
                            if (file.isDirectory() && ((net.fusionapp.project.g) nVar.element) != null) {
                                File b2 = net.fusionapp.project.d.b();
                                kotlin.z.c.i.d(b2, "ProjectConfig.getProjectDir()");
                                net.fusionapp.project.g gVar = (net.fusionapp.project.g) nVar.element;
                                AppConfig b3 = gVar != null ? gVar.b() : null;
                                kotlin.z.c.i.c(b3);
                                String name = b3.getName();
                                kotlin.z.c.i.d(name, "projectInfo?.appConfig!!.name");
                                File f2 = net.fusionapp.c.f.e.f(b2, name);
                                org.apache.commons.io.b.c(this.$tempDir, f2);
                                MainActivity.this.E(f2);
                                i.this.f2083e.dismiss();
                                return t.a;
                            }
                        }
                        net.fusionapp.g.p pVar = net.fusionapp.g.p.a;
                        MainActivity mainActivity = MainActivity.this;
                        mainActivity.q();
                        pVar.a(R.string.prompt_the_project_is_not_available, mainActivity);
                        return t.a;
                    }
                }

                /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
                C0114a(hange.litefileloader.d dVar) {
                    super(1);
                    this.$itemFileBean = dVar;
                }

                public final void a(a0 a0Var) {
                    kotlin.z.c.i.e(a0Var, "$receiver");
                    MainActivity mainActivity = MainActivity.this;
                    mainActivity.q();
                    File d = net.fusionapp.core.util.b.d(mainActivity, String.valueOf(System.currentTimeMillis()));
                    Log.d("fa2", d.toString());
                    kotlinx.coroutines.d.b(a0Var, null, null, new C0115a(d, null), 3, null);
                }

                @Override // kotlin.z.b.l
                public /* bridge */ /* synthetic */ t invoke(a0 a0Var) {
                    a(a0Var);
                    return t.a;
                }
            }

            a() {
            }

            @Override // hange.litefileloader.f.g.e
            public final void a(RecyclerView.Adapter<RecyclerView.ViewHolder> adapter, View view, hange.litefileloader.d dVar, int i2) {
                net.fusionapp.c.f.g.a(MainActivity.this.B(), l0.b(), new C0114a(dVar));
            }
        }

        i(net.fusionapp.d.b.n nVar) {
            this.f2083e = nVar;
        }

        @Override // java.lang.Runnable
        public final void run() {
            net.fusionapp.d.b.n nVar = this.f2083e;
            kotlin.z.c.i.d(nVar, "importSourceDialog");
            nVar.q().s(new a());
        }
    }

    /* compiled from: MainActivity.kt */
    public static final class j extends Thread {

        /* compiled from: MainActivity.kt */
        static final class a implements Runnable {
            a() {
            }

            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.L();
            }
        }

        /* compiled from: MainActivity.kt */
        static final class b implements Runnable {
            b() {
            }

            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.L();
            }
        }

        /* compiled from: MainActivity.kt */
        static final class c implements Runnable {
            c() {
            }

            @Override // java.lang.Runnable
            public final void run() {
                MainActivity.this.D();
            }
        }

        j() {
        }

        /* JADX WARN: Code restructure failed: missing block: B:16:0x00b0, code lost:
        
            if (net.fusionapp.c.e.a.b(r0).exists() == false) goto L77;
         */
        @Override // java.lang.Thread, java.lang.Runnable
        /*
            Code decompiled incorrectly, please refer to instructions dump.
            To view partially-correct add '--show-bad-code' argument
        */
        public void run() {
            /*
                Method dump skipped, instructions count: 482
                To view this dump add '--comments-level debug' option
            */
            throw new UnsupportedOperationException("Method not decompiled: net.fusionapp.MainActivity.j.run():void");
        }
    }

    /* compiled from: MainActivity.kt */
    static final class k<T> implements com.yanzhenjie.permission.a<List<String>> {

        /* compiled from: MainActivity.kt */
        static final class a implements DialogInterface.OnClickListener {
            a() {
            }

            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i2) {
                com.yanzhenjie.permission.b.d(MainActivity.this).b().a().a(0);
            }
        }

        k() {
        }

        @Override // com.yanzhenjie.permission.a
        /* renamed from: b, reason: merged with bridge method [inline-methods] */
        public final void a(List<String> list) {
            MainActivity mainActivity = MainActivity.this;
            mainActivity.q();
            new MaterialAlertDialogBuilder(mainActivity).setTitle(R.string.tips).setMessage(R.string.dialog_message_permission_denied_nerver).setPositiveButton(android.R.string.ok, (DialogInterface.OnClickListener) new a()).setNegativeButton(android.R.string.cancel, (DialogInterface.OnClickListener) null).show();
        }
    }

    /* compiled from: MainActivity.kt */
    static final class l implements View.OnClickListener {
        l() {
        }

        @Override // android.view.View.OnClickListener
        public final void onClick(View view) {
            Object obj = MainActivity.this.d.get(MainActivity.this.C().getCurrentItem());
            kotlin.z.c.i.d(obj, "mFragments[viewPager.currentItem]");
            if (((net.fusionapp.ui.f.a) obj).isAdded()) {
                ((net.fusionapp.ui.f.a) MainActivity.this.d.get(MainActivity.this.C().getCurrentItem())).g(view);
            }
        }
    }

    /* compiled from: MainActivity.kt */
    static final class m implements Runnable {
        m() {
        }

        @Override // java.lang.Runnable
        public final void run() {
            ViewGroup.LayoutParams layoutParams = MainActivity.this.B().getLayoutParams();
            Objects.requireNonNull(layoutParams, "null cannot be cast to non-null type androidx.coordinatorlayout.widget.CoordinatorLayout.LayoutParams");
            CoordinatorLayout.LayoutParams layoutParams2 = (CoordinatorLayout.LayoutParams) layoutParams;
            ((ViewGroup.MarginLayoutParams) layoutParams2).bottomMargin = MainActivity.this.A().getHeight() + net.fusionapp.c.f.h.c(16);
            MainActivity.this.B().setLayoutParams(layoutParams2);
        }
    }

    private final void F() {
        net.fusionapp.c.f.a.g(f.d);
    }

    private final void G() {
        View findViewById = findViewById(R.id.view_pager);
        kotlin.z.c.i.d(findViewById, "findViewById(R.id.view_pager)");
        this.f2071e = (ViewPager) findViewById;
        net.fusionapp.ui.adapter.e eVar = new net.fusionapp.ui.adapter.e(getSupportFragmentManager(), y());
        ViewPager viewPager = this.f2071e;
        if (viewPager == null) {
            kotlin.z.c.i.t("viewPager");
            throw null;
        }
        viewPager.setAdapter(eVar);
        ViewPager viewPager2 = this.f2071e;
        if (viewPager2 == null) {
            kotlin.z.c.i.t("viewPager");
            throw null;
        }
        viewPager2.setOffscreenPageLimit(3);
        ViewPager viewPager3 = this.f2071e;
        if (viewPager3 != null) {
            viewPager3.addOnPageChangeListener(new g());
        } else {
            kotlin.z.c.i.t("viewPager");
            throw null;
        }
    }

    private final void H() {
        j jVar = new j();
        this.f2073g = jVar;
        if (jVar != null) {
            jVar.start();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public final void I() {
        com.yanzhenjie.permission.j.g b2 = com.yanzhenjie.permission.b.d(this).b().b(com.yanzhenjie.permission.j.f.a);
        b2.d(new k());
        b2.start();
    }

    private final void J() {
        K();
        FloatingActionButton floatingActionButton = this.f2077k;
        if (floatingActionButton == null) {
            kotlin.z.c.i.t("mFloatingActionButton");
            throw null;
        }
        floatingActionButton.setSupportImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, android.R.color.white)));
        FloatingActionButton floatingActionButton2 = this.f2077k;
        if (floatingActionButton2 != null) {
            floatingActionButton2.setOnClickListener(new l());
        } else {
            kotlin.z.c.i.t("mFloatingActionButton");
            throw null;
        }
    }

    private final void K() {
        BottomNavigationView bottomNavigationView = this.f2072f;
        if (bottomNavigationView != null) {
            bottomNavigationView.post(new m());
        } else {
            kotlin.z.c.i.t("bottomNavigationView");
            throw null;
        }
    }

    private final void v(net.fusionapp.ui.e.m mVar) {
        mVar.setCancelable(false);
        q();
        String string = getString(R.string.message_agreement_confirm);
        kotlin.z.c.i.d(string, "activity.getString(R.str…essage_agreement_confirm)");
        String format = String.format(string, Arrays.copyOf(new Object[]{"http://www.fusionapp.net/docs/terms.html", "http://www.fusionapp.net/docs/privacy.html"}, 2));
        kotlin.z.c.i.d(format, "java.lang.String.format(this, *args)");
        mVar.setMessage(net.fusionapp.c.f.a.c(format));
        TextView e2 = mVar.e();
        kotlin.z.c.i.d(e2, "dialog.messageView");
        e2.setMovementMethod(LinkMovementMethod.getInstance());
        net.fusionapp.c.f.a.h(mVar, R.string.label_refuse, new a(mVar));
        mVar.setTitle(R.string.title_warm_tips);
        mVar.j().setTextSize(0, getResources().getDimensionPixelSize(R.dimen.font_size_title2));
        RecyclerView i2 = mVar.i();
        kotlin.z.c.i.d(i2, "dialog.recyclerView");
        net.fusionapp.c.f.i.c(i2, net.fusionapp.c.f.h.c(8));
        TextView j2 = mVar.j();
        kotlin.z.c.i.d(j2, "dialog.titleTextView");
        net.fusionapp.c.f.i.c(j2, net.fusionapp.c.f.h.c(14));
        TextView j3 = mVar.j();
        kotlin.z.c.i.d(j3, "dialog.titleTextView");
        net.fusionapp.c.f.i.b(j3, net.fusionapp.c.f.h.c(10));
        TextView e3 = mVar.e();
        kotlin.z.c.i.d(e3, "dialog.messageView");
        net.fusionapp.c.f.i.b(e3, net.fusionapp.c.f.h.c(16));
    }

    private final void w() {
        new b().start();
    }

    private final List<Fragment> y() {
        this.d = new ArrayList<>();
        net.fusionapp.ui.f.e.b bVar = new net.fusionapp.ui.f.e.b();
        this.f2076j = bVar;
        ArrayList<net.fusionapp.ui.f.a> arrayList = this.d;
        if (bVar == null) {
            kotlin.z.c.i.t("mProjectFragment");
            throw null;
        }
        arrayList.add(bVar);
        this.d.add(new net.fusionapp.ui.f.c.a());
        this.d.add(new net.fusionapp.ui.f.d.a());
        return this.d;
    }

    public final BottomNavigationView A() {
        BottomNavigationView bottomNavigationView = this.f2072f;
        if (bottomNavigationView != null) {
            return bottomNavigationView;
        }
        kotlin.z.c.i.t("bottomNavigationView");
        throw null;
    }

    public final FloatingActionButton B() {
        FloatingActionButton floatingActionButton = this.f2077k;
        if (floatingActionButton != null) {
            return floatingActionButton;
        }
        kotlin.z.c.i.t("mFloatingActionButton");
        throw null;
    }

    public final ViewPager C() {
        ViewPager viewPager = this.f2071e;
        if (viewPager != null) {
            return viewPager;
        }
        kotlin.z.c.i.t("viewPager");
        throw null;
    }

    public final void D() {
        ProgressBar progressBar = this.f2074h;
        kotlin.z.c.i.c(progressBar);
        progressBar.setVisibility(8);
    }

    public final void E(File file) {
        kotlin.z.c.i.e(file, "dir");
        net.fusionapp.ui.f.e.b bVar = this.f2076j;
        if (bVar == null) {
            kotlin.z.c.i.t("mProjectFragment");
            throw null;
        }
        bVar.B(file);
        z(R.string.prompt_import_success, 0).setAction(R.string.label_open, new e(file)).show();
    }

    public final void L() {
        ProgressBar progressBar = this.f2074h;
        kotlin.z.c.i.c(progressBar);
        progressBar.setVisibility(0);
    }

    @Override // net.fusionapp.a, androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, androidx.activity.ComponentActivity, androidx.core.app.ComponentActivity, android.app.Activity
    protected void onCreate(Bundle bundle) {
        Intent intent;
        super.onCreate(bundle);
        if (!isTaskRoot() && (intent = getIntent()) != null) {
            String action = intent.getAction();
            if (intent.hasCategory("android.intent.category.LAUNCHER") && kotlin.z.c.i.a("android.intent.action.MAIN", action)) {
                finish();
                return;
            }
        }
        com.google.firebase.ktx.a aVar = com.google.firebase.ktx.a.a;
        FirebaseAnalytics a2 = com.google.firebase.analytics.ktx.a.a(aVar);
        this.l = a2;
        if (a2 == null) {
            kotlin.z.c.i.t("firebaseAnalytics");
            throw null;
        }
        a2.a(true);
        com.google.firebase.crashlytics.ktx.a.a(aVar).c(true);
        this.m = y.a(this);
        setContentView(R.layout.activity_main);
        setSupportActionBar((Toolbar) findViewById(R.id.toolbar));
        View findViewById = findViewById(R.id.coordinator);
        kotlin.z.c.i.d(findViewById, "findViewById(R.id.coordinator)");
        this.f2075i = (CoordinatorLayout) findViewById;
        View findViewById2 = findViewById(R.id.floating_action_button);
        kotlin.z.c.i.d(findViewById2, "findViewById(R.id.floating_action_button)");
        this.f2077k = (FloatingActionButton) findViewById2;
        View findViewById3 = findViewById(R.id.nav_view);
        kotlin.z.c.i.d(findViewById3, "findViewById(R.id.nav_view)");
        this.f2072f = (BottomNavigationView) findViewById3;
        this.f2074h = (ProgressBar) findViewById(R.id.progress_horizontal);
        J();
        G();
        ViewPager viewPager = this.f2071e;
        if (viewPager == null) {
            kotlin.z.c.i.t("viewPager");
            throw null;
        }
        BottomNavigationView bottomNavigationView = this.f2072f;
        if (bottomNavigationView == null) {
            kotlin.z.c.i.t("bottomNavigationView");
            throw null;
        }
        u.a(viewPager, bottomNavigationView, R.id.navigation_project, R.id.navigation_market, R.id.navigation_mine);
        H();
        x();
        w();
        F();
    }

    @Override // android.app.Activity
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main, menu);
        return super.onCreateOptionsMenu(menu);
    }

    @Override // androidx.appcompat.app.AppCompatActivity, androidx.fragment.app.FragmentActivity, android.app.Activity
    protected void onDestroy() {
        super.onDestroy();
        Thread thread = this.f2073g;
        if (thread != null) {
            thread.interrupt();
        }
        this.f2073g = null;
    }

    @Override // android.app.Activity
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        kotlin.z.c.i.e(menuItem, "item");
        if (menuItem.getItemId() == R.id.action_import) {
            if (com.yanzhenjie.permission.b.c(this, com.yanzhenjie.permission.j.f.a)) {
                File externalStorageDirectory = Environment.getExternalStorageDirectory();
                kotlin.z.c.i.d(externalStorageDirectory, "Environment.getExternalStorageDirectory()");
                String absolutePath = externalStorageDirectory.getAbsolutePath();
                File externalStorageDirectory2 = Environment.getExternalStorageDirectory();
                kotlin.z.c.i.d(externalStorageDirectory2, "Environment.getExternalStorageDirectory()");
                net.fusionapp.d.b.n G = net.fusionapp.d.b.n.G(absolutePath, externalStorageDirectory2.getAbsolutePath());
                G.show(getSupportFragmentManager(), "import");
                G.J(h.a);
                FloatingActionButton floatingActionButton = this.f2077k;
                if (floatingActionButton == null) {
                    kotlin.z.c.i.t("mFloatingActionButton");
                    throw null;
                }
                floatingActionButton.post(new i(G));
            } else {
                net.fusionapp.g.p.a.a(R.string.message_not_storage_permission, this);
            }
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @SuppressLint({"WrongConstant"})
    public final void x() {
        com.afollestad.rxkprefs.a a2 = e.a.a(r.b.a(), "agreement_confirm_key", false, 2, null);
        q();
        if (com.yanzhenjie.permission.b.c(this, com.yanzhenjie.permission.j.f.a)) {
            return;
        }
        net.fusionapp.c.c b2 = net.fusionapp.c.c.b(this, new c(a2));
        b2.f();
        if (((Boolean) a2.get()).booleanValue()) {
            return;
        }
        kotlin.z.c.i.d(b2, "module");
        net.fusionapp.ui.e.m c2 = b2.c();
        kotlin.z.c.i.d(c2, "module.dialog");
        v(c2);
    }

    public final Snackbar z(int i2, int i3) {
        kotlin.z.c.l lVar = new kotlin.z.c.l();
        lVar.element = 0;
        CoordinatorLayout coordinatorLayout = this.f2075i;
        if (coordinatorLayout == null) {
            kotlin.z.c.i.t("coordinatorLayout");
            throw null;
        }
        Snackbar make = Snackbar.make(coordinatorLayout, i2, i3);
        kotlin.z.c.i.d(make, "Snackbar.make(coordinato…ayout, message, duration)");
        make.addCallback(new d(lVar));
        make.setAnimationMode(1);
        BottomNavigationView bottomNavigationView = this.f2072f;
        if (bottomNavigationView != null) {
            make.setAnchorView(bottomNavigationView);
            return make;
        }
        kotlin.z.c.i.t("bottomNavigationView");
        throw null;
    }
}
