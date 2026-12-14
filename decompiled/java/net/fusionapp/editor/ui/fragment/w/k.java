package net.fusionapp.editor.ui.fragment.w;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.DialogInterface;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.os.HandlerCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.ViewPager;
import com.androlua.LuaUtil;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import net.fusionapp.R;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.editor.ui.fragment.s;
import net.fusionapp.editor.ui.fragment.w.k;
import net.fusionapp.g.p;
import net.fusionapp.g.q;
import net.fusionapp.g.z;
import net.fusionapp.ui.adapter.viewholder.GeneralCheckViewHolder;
import net.fusionapp.ui.e.m;
import net.fusionapp.ui.e.p;
import net.fusionapp.ui.e.r;
import net.fusionapp.ui.view.c.c;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/* compiled from: ThemeEditorFragmentEditor.java */
/* loaded from: classes2.dex */
public class k extends s {
    private static HashMap<String, String> v;
    private File d;

    /* renamed from: e, reason: collision with root package name */
    private String f2536e;

    /* renamed from: f, reason: collision with root package name */
    private File f2537f;

    /* renamed from: h, reason: collision with root package name */
    private JSONObject f2539h;

    /* renamed from: i, reason: collision with root package name */
    private String[] f2540i;

    /* renamed from: k, reason: collision with root package name */
    private JSONObject[] f2542k;
    private net.fusionapp.e.b.a.d n;
    private net.fusionapp.e.b.a.h o;
    private RecyclerView p;
    private RecyclerView q;
    private List<l> r;
    private l s;

    /* renamed from: g, reason: collision with root package name */
    private List<List<net.fusionapp.editor.bean.c>> f2538g = new ArrayList();

    /* renamed from: j, reason: collision with root package name */
    private String[] f2541j = {"nightMode", "statusBarDark"};
    private String[] l = {"colors", "toolbarStyle", "drawerStyle", "indicatorStyle"};
    private List<net.fusionapp.editor.bean.a> m = new ArrayList();
    private com.chad.library.a.a.f.d t = new com.chad.library.a.a.f.d() { // from class: net.fusionapp.editor.ui.fragment.w.h
        @Override // com.chad.library.a.a.f.d
        public final void h(com.chad.library.a.a.b bVar, View view, int i2) {
            k.this.L(bVar, view, i2);
        }
    };
    private net.fusionapp.e.b.a.e u = new net.fusionapp.e.b.a.e() { // from class: net.fusionapp.editor.ui.fragment.w.e
        @Override // net.fusionapp.e.b.a.e
        public final void a(net.fusionapp.e.b.a.g gVar, View view, int i2, int i3) {
            k.this.N(gVar, view, i2, i3);
        }
    };

    /* compiled from: ThemeEditorFragmentEditor.java */
    class a extends net.fusionapp.ui.e.s {
        a(k kVar, Activity activity) {
            super(activity);
        }

        @Override // net.fusionapp.ui.e.s
        public void L(GeneralCheckViewHolder generalCheckViewHolder, String str) {
            super.L(generalCheckViewHolder, str.replace(net.fusionapp.e.b.b.d.b, ""));
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class b extends Thread {
        Handler d;

        b() {
        }

        /* JADX INFO: Access modifiers changed from: private */
        /* renamed from: b, reason: merged with bridge method [inline-methods] */
        public /* synthetic */ void c(Exception exc) {
            p.d(k.this.requireActivity(), exc.toString());
        }

        public Thread d(Handler handler) {
            this.d = handler;
            return this;
        }

        @Override // java.lang.Thread, java.lang.Runnable
        public void run() {
            try {
                k.this.A();
                Handler handler = this.d;
                final k kVar = k.this;
                handler.post(new Runnable() { // from class: net.fusionapp.editor.ui.fragment.w.a
                    @Override // java.lang.Runnable
                    public final void run() {
                        k.this.C();
                    }
                });
                super.run();
            } catch (Exception e2) {
                e2.printStackTrace();
                this.d.post(new Runnable() { // from class: net.fusionapp.editor.ui.fragment.w.b
                    @Override // java.lang.Runnable
                    public final void run() {
                        k.b.this.c(e2);
                    }
                });
            }
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class c implements com.chad.library.a.a.f.d {
        final /* synthetic */ JSONArray d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ List f2544e;

        /* compiled from: ThemeEditorFragmentEditor.java */
        class a implements net.fusionapp.ui.view.c.g.a {
            final /* synthetic */ ImageView a;
            final /* synthetic */ int b;

            a(ImageView imageView, int i2) {
                this.a = imageView;
                this.b = i2;
            }

            @Override // net.fusionapp.ui.view.c.g.a
            public void a(net.fusionapp.ui.view.c.g.b bVar, int i2, Integer[] numArr) {
                String F = k.this.F(bVar, i2);
                this.a.setImageDrawable(new ColorDrawable(Color.parseColor(F)));
                ((net.fusionapp.editor.bean.c) c.this.f2544e.get(this.b)).d(F);
            }
        }

        c(JSONArray jSONArray, List list) {
            this.d = jSONArray;
            this.f2544e = list;
        }

        @Override // com.chad.library.a.a.f.d
        public void h(@NonNull com.chad.library.a.a.b<?, ?> bVar, @NonNull View view, int i2) {
            try {
                k.this.c0(this.d.getString(i2), new a((ImageView) view.findViewById(R.id.value), i2));
            } catch (JSONException e2) {
                e2.printStackTrace();
            }
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class d implements View.OnClickListener {
        final /* synthetic */ List d;

        /* renamed from: e, reason: collision with root package name */
        final /* synthetic */ net.fusionapp.e.b.a.g f2546e;

        /* compiled from: ThemeEditorFragmentEditor.java */
        class a implements net.fusionapp.ui.view.c.g.a {
            a() {
            }

            @Override // net.fusionapp.ui.view.c.g.a
            public void a(net.fusionapp.ui.view.c.g.b bVar, int i2, Integer[] numArr) {
                d.this.d.add(k.this.W(k.this.F(bVar, i2)));
                d.this.f2546e.notifyDataSetChanged();
            }
        }

        d(List list, net.fusionapp.e.b.a.g gVar) {
            this.d = list;
            this.f2546e = gVar;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            k.this.c0(net.fusionapp.g.i.b(-1), new a());
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class e implements com.chad.library.a.a.f.e {
        public List<net.fusionapp.editor.bean.c> a;
        final /* synthetic */ net.fusionapp.e.b.a.g b;

        e(k kVar, net.fusionapp.e.b.a.g gVar) {
            this.b = gVar;
        }

        @Override // com.chad.library.a.a.f.e
        public void a(RecyclerView.ViewHolder viewHolder, int i2) {
            this.a = this.b.u();
        }

        @Override // com.chad.library.a.a.f.e
        public void b(RecyclerView.ViewHolder viewHolder, int i2, RecyclerView.ViewHolder viewHolder2, int i3) {
        }

        @Override // com.chad.library.a.a.f.e
        public void c(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        public com.chad.library.a.a.f.e d(List<net.fusionapp.editor.bean.c> list) {
            this.a = list;
            return this;
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class f implements com.chad.library.a.a.f.g {
        public List<net.fusionapp.editor.bean.c> a;
        final /* synthetic */ net.fusionapp.e.b.a.g b;

        f(k kVar, net.fusionapp.e.b.a.g gVar) {
            this.b = gVar;
        }

        @Override // com.chad.library.a.a.f.g
        public void a(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        @Override // com.chad.library.a.a.f.g
        public void b(Canvas canvas, RecyclerView.ViewHolder viewHolder, float f2, float f3, boolean z) {
        }

        @Override // com.chad.library.a.a.f.g
        public void c(RecyclerView.ViewHolder viewHolder, int i2) {
        }

        @Override // com.chad.library.a.a.f.g
        public void d(RecyclerView.ViewHolder viewHolder, int i2) {
            this.a = this.b.u();
        }

        public com.chad.library.a.a.f.g e(List<net.fusionapp.editor.bean.c> list) {
            this.a = list;
            return this;
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class g extends net.fusionapp.e.b.a.h {
        g(List list) {
            super(list);
        }

        @Override // net.fusionapp.e.b.a.h
        public HashMap<String, String> c0() {
            return k.v;
        }

        @Override // net.fusionapp.e.b.a.h
        public l d0(String str) {
            return k.this.G(str);
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class h extends C0146k {
        h(JSONObject jSONObject, String[] strArr) {
            super(jSONObject, strArr);
        }

        @Override // net.fusionapp.editor.ui.fragment.w.k.C0146k
        public List<net.fusionapp.editor.bean.c> b(JSONObject jSONObject) {
            k.this.f2542k[this.c.size()] = jSONObject;
            return super.b(jSONObject);
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class i extends net.fusionapp.ui.e.s {
        i(k kVar, Activity activity) {
            super(activity);
        }

        @Override // net.fusionapp.ui.e.s
        public void L(GeneralCheckViewHolder generalCheckViewHolder, String str) {
            super.L(generalCheckViewHolder, str.replace(net.fusionapp.e.b.b.d.b, ""));
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    class j implements View.OnClickListener {
        final /* synthetic */ net.fusionapp.ui.e.s d;

        j(net.fusionapp.ui.e.s sVar) {
            this.d = sVar;
        }

        @Override // android.view.View.OnClickListener
        public void onClick(View view) {
            List d0 = this.d.N().d0();
            if (d0.indexOf(k.this.f2536e) != -1) {
                this.d.N().d0().remove(k.this.f2536e);
                this.d.N().notifyItemRangeChanged(this.d.N().u().indexOf(k.this.f2536e), 1);
                p.c(k.this.requireActivity(), R.string.message_warn_launch_theme_delete);
                return;
            }
            for (int i2 = 0; i2 < d0.size(); i2++) {
                new File(k.this.f2537f.getAbsolutePath() + File.separatorChar + ((String) d0.get(i2))).delete();
            }
            p.c(k.this.requireActivity(), R.string.delete_success);
            this.d.dismiss();
            k.this.D();
        }
    }

    /* compiled from: ThemeEditorFragmentEditor.java */
    /* renamed from: net.fusionapp.editor.ui.fragment.w.k$k, reason: collision with other inner class name */
    public static class C0146k {
        JSONObject a;
        String[] b;
        List<List<net.fusionapp.editor.bean.c>> c = new ArrayList();

        public C0146k(JSONObject jSONObject, String[] strArr) {
            this.a = jSONObject;
            this.b = strArr;
        }

        public List<List<net.fusionapp.editor.bean.c>> a() {
            for (String str : this.b) {
                this.c.add(b(this.a.getJSONObject(str)));
            }
            return this.c;
        }

        public List<net.fusionapp.editor.bean.c> b(JSONObject jSONObject) {
            Iterator<String> keys = jSONObject.keys();
            ArrayList arrayList = new ArrayList();
            while (keys.hasNext()) {
                String next = keys.next();
                arrayList.add(c(next, jSONObject.get(next)));
            }
            return arrayList;
        }

        public net.fusionapp.editor.bean.c c(String str, Object obj) {
            String valueOf = String.valueOf(obj);
            net.fusionapp.editor.bean.c cVar = new net.fusionapp.editor.bean.c(d(obj));
            cVar.c(str);
            cVar.d(valueOf);
            return cVar;
        }

        public int d(Object obj) {
            int i2 = obj instanceof Boolean ? 1 : 3;
            if (obj instanceof Integer) {
                return 2;
            }
            if (obj instanceof JSONArray) {
                return 4;
            }
            return i2;
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void A() {
        JSONObject jSONObject = new JSONObject(FileUtil.read(this.d));
        this.f2539h = jSONObject;
        this.f2538g = new h(jSONObject, this.l).a();
        net.fusionapp.editor.bean.a aVar = new net.fusionapp.editor.bean.a(7);
        aVar.n(R.string.dark_theme);
        aVar.j(requireActivity().getString(R.string.description_theme_dark_theme));
        aVar.l(R.drawable.ic_nights_stay_24);
        aVar.i(this.f2539h.getBoolean(this.f2541j[0]));
        this.m.add(aVar);
        net.fusionapp.editor.bean.a aVar2 = new net.fusionapp.editor.bean.a(5);
        aVar2.n(R.string.item_dark_night_statusbar);
        aVar2.l(R.drawable.ic_short_text_24);
        aVar2.i(this.f2539h.getBoolean(this.f2541j[1]));
        this.m.add(aVar2);
    }

    private void B(String str) {
        try {
            StringBuilder sb = new StringBuilder();
            sb.append(this.f2537f.getAbsolutePath());
            sb.append(File.separatorChar);
            if (str == null) {
                str = "Default_Light.json";
            }
            sb.append(str);
            b0(new File(sb.toString()));
            LuaUtil.assetsToSD(requireActivity(), "project" + File.separatorChar + "Default_Light.json", this.d.toString());
            Z();
            p.c(requireActivity(), R.string.message_create_success);
        } catch (IOException e2) {
            e2.printStackTrace();
            p.c(requireActivity(), R.string.message_create_failed);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void C() {
        z();
        g gVar = new g(this.f2538g);
        this.o = gVar;
        gVar.g0(this.f2540i);
        this.p.setAdapter(this.o);
        this.o.h0(this.u);
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void D() {
        this.f2537f.listFiles(net.fusionapp.e.b.b.e.b());
        if (this.d.exists()) {
            return;
        }
        File file = new File(this.f2537f.getAbsolutePath() + File.separatorChar + this.f2536e);
        if (file.exists()) {
            g0(file);
        } else {
            B(null);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: H, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void I(List list, JSONObject jSONObject, String str, net.fusionapp.e.b.a.b bVar, DialogInterface dialogInterface, int i2) {
        JSONArray jSONArray = new JSONArray();
        Iterator it2 = list.iterator();
        while (it2.hasNext()) {
            jSONArray.put(((net.fusionapp.editor.bean.c) it2.next()).b());
        }
        try {
            jSONObject.put(str, jSONArray);
            bVar.e(jSONArray);
        } catch (JSONException e2) {
            e2.printStackTrace();
            p.d(requireActivity(), String.valueOf(e2));
        }
    }

    static /* synthetic */ void J(JSONObject jSONObject, String str, net.fusionapp.editor.bean.c cVar, TextView textView, r rVar, int i2) {
        try {
            jSONObject.put(str, i2);
            cVar.d(String.valueOf(i2));
            textView.setText(String.valueOf(i2));
        } catch (JSONException e2) {
            e2.printStackTrace();
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: K, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void L(com.chad.library.a.a.b bVar, View view, int i2) {
        String str = this.f2541j[i2];
        net.fusionapp.editor.bean.a aVar = this.m.get(i2);
        try {
            boolean z = this.f2539h.getBoolean(str);
            this.f2539h.put(str, !z);
            aVar.i(z ? false : true);
            this.n.notifyItemRangeChanged(i2, 1);
        } catch (JSONException e2) {
            e2.printStackTrace();
            p.d(requireActivity(), e2.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: M, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void N(net.fusionapp.e.b.a.g gVar, View view, int i2, int i3) {
        final net.fusionapp.editor.bean.c cVar = this.f2538g.get(i3).get(i2);
        int itemType = cVar.getItemType();
        try {
            final JSONObject jSONObject = this.f2542k[i3];
            String b2 = cVar.b();
            final String str = (String) net.fusionapp.data.a.f(jSONObject.names().getString(i2), cVar.a());
            if (itemType == 3) {
                final ImageView imageView = (ImageView) view.findViewById(R.id.value);
                c0(b2, new net.fusionapp.ui.view.c.g.a() { // from class: net.fusionapp.editor.ui.fragment.w.i
                    @Override // net.fusionapp.ui.view.c.g.a
                    public final void a(net.fusionapp.ui.view.c.g.b bVar, int i4, Integer[] numArr) {
                        k.this.P(jSONObject, str, cVar, imageView, bVar, i4, numArr);
                    }
                });
            } else if (itemType == 4) {
                v(jSONObject, str, (net.fusionapp.e.b.a.b) ((RecyclerView) view.findViewById(R.id.recycler_view)).getAdapter());
            } else {
                boolean z = true;
                if (itemType == 1) {
                    CompoundButton compoundButton = (CompoundButton) view.findViewById(R.id.list_switch);
                    boolean parseBoolean = Boolean.parseBoolean(b2);
                    compoundButton.setChecked(!parseBoolean);
                    cVar.d(String.valueOf(!parseBoolean));
                    if (parseBoolean) {
                        z = false;
                    }
                    jSONObject.put(str, z);
                } else if (itemType == 2) {
                    w(jSONObject, cVar, str, (TextView) view.findViewById(R.id.value));
                }
            }
        } catch (JSONException e2) {
            e2.printStackTrace();
            p.d(requireActivity(), e2.toString());
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: O, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void P(JSONObject jSONObject, String str, net.fusionapp.editor.bean.c cVar, ImageView imageView, net.fusionapp.ui.view.c.g.b bVar, int i2, Integer[] numArr) {
        String F = F(bVar, i2);
        try {
            jSONObject.put(str, F);
        } catch (JSONException e2) {
            e2.printStackTrace();
        }
        cVar.d(F);
        imageView.setImageDrawable(new ColorDrawable(i2));
    }

    static /* synthetic */ void Q(net.fusionapp.ui.view.c.g.b bVar, View view) {
        EditText c2 = bVar.c();
        c2.setVisibility(c2.isShown() ? 8 : 0);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: R, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void S(Dialog dialog, String str) {
        a0();
        B(str + net.fusionapp.e.b.b.d.b);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: T, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void U(net.fusionapp.ui.e.s sVar, String[] strArr, com.chad.library.a.a.b bVar, View view, int i2) {
        a0();
        sVar.dismiss();
        h0(strArr[i2]);
    }

    private void V() {
        b bVar = new b();
        bVar.d(HandlerCompat.createAsync(Looper.getMainLooper()));
        bVar.start();
    }

    /* JADX INFO: Access modifiers changed from: private */
    public net.fusionapp.editor.bean.c W(String str) {
        net.fusionapp.editor.bean.c cVar = new net.fusionapp.editor.bean.c(3);
        cVar.d(str.toUpperCase());
        cVar.c(str);
        return cVar;
    }

    public static k X(String str, String str2) {
        k kVar = new k();
        Bundle bundle = new Bundle();
        bundle.putString("param_dir", str);
        bundle.putString("param_name", str2);
        kVar.setArguments(bundle);
        return kVar;
    }

    private l Y(String str, int i2, int i3, int i4, String str2) {
        l lVar = new l();
        lVar.d = i2;
        lVar.b = i3;
        lVar.a = i4;
        lVar.f2549e = str2;
        lVar.c = new String[]{str};
        return lVar;
    }

    private void Z() {
        x();
        V();
    }

    private void a0() {
        JSONObject jSONObject = this.f2539h;
        if (jSONObject != null) {
            FileUtil.write(this.d, jSONObject.toString());
        }
    }

    private void b0(File file) {
        this.d = file;
        ActionBar supportActionBar = ((EditorActivity) requireActivity()).getSupportActionBar();
        Objects.requireNonNull(supportActionBar);
        supportActionBar.setSubtitle(this.d.getName().replace(net.fusionapp.e.b.b.d.b, ""));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public net.fusionapp.ui.view.c.g.b c0(String str, net.fusionapp.ui.view.c.g.a aVar) {
        final net.fusionapp.ui.view.c.g.b p = net.fusionapp.ui.view.c.g.b.p(requireActivity());
        p.m(R.string.choose_color);
        p.g(Color.parseColor(str));
        p.o(c.EnumC0161c.FLOWER);
        p.n(true);
        p.i(ContextCompat.getColor(requireActivity(), R.color.textColorSecondary));
        p.l(android.R.string.ok, aVar);
        p.k(R.string.custom, null);
        p.j(android.R.string.cancel, null);
        AlertDialog b2 = p.b();
        b2.create();
        b2.getButton(-3).setOnClickListener(new View.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.w.c
            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                k.Q(net.fusionapp.ui.view.c.g.b.this, view);
            }
        });
        p.c().setText(str);
        p.c().setVisibility(8);
        b2.show();
        return p;
    }

    private void d0() {
        net.fusionapp.ui.e.p pVar = new net.fusionapp.ui.e.p(requireActivity());
        pVar.H(R.string.create_new_theme);
        pVar.Q(requireActivity().getString(R.string.hint_input_theme_name));
        pVar.R(R.string.create, new p.a() { // from class: net.fusionapp.editor.ui.fragment.w.g
            @Override // net.fusionapp.ui.e.p.a
            public final void a(Dialog dialog, String str) {
                k.this.S(dialog, str);
            }
        });
        pVar.K().setKeyListener(z.a());
        pVar.show();
    }

    private void e0() {
        String[] list = this.f2537f.list(net.fusionapp.e.b.b.e.b());
        i iVar = new i(this, requireActivity());
        iVar.H(R.string.theme_remove);
        iVar.V(-1);
        iVar.Q(net.fusionapp.data.a.b(list));
        iVar.E(R.string.remove, null);
        iVar.show();
        iVar.h().setOnClickListener(new j(iVar));
    }

    private void f0() {
        final String[] list = this.f2537f.list(net.fusionapp.e.b.b.e.b());
        final a aVar = new a(this, requireActivity());
        aVar.H(R.string.theme_edit_switch);
        aVar.V(1);
        aVar.S(net.fusionapp.data.a.b(list), E().getName());
        aVar.U(new com.chad.library.a.a.f.d() { // from class: net.fusionapp.editor.ui.fragment.w.d
            @Override // com.chad.library.a.a.f.d
            public final void h(com.chad.library.a.a.b bVar, View view, int i2) {
                k.this.U(aVar, list, bVar, view, i2);
            }
        });
        aVar.show();
    }

    private void g0(File file) {
        b0(file);
        Z();
    }

    private void h0(String str) {
        g0(new File(this.f2537f.getAbsolutePath() + File.separatorChar + str));
    }

    private void v(final JSONObject jSONObject, final String str, final net.fusionapp.e.b.a.b bVar) {
        final ArrayList arrayList = new ArrayList();
        JSONArray jSONArray = jSONObject.getJSONArray(str);
        for (int i2 = 0; i2 < jSONArray.length(); i2++) {
            arrayList.add(W(jSONArray.getString(i2)));
        }
        m mVar = new m(requireActivity());
        mVar.H(R.string.title_color_set);
        net.fusionapp.e.b.a.g gVar = new net.fusionapp.e.b.a.g(arrayList);
        mVar.u(gVar);
        gVar.V(new c(jSONArray, arrayList));
        mVar.B(R.string.add, null);
        mVar.f().setOnClickListener(new d(arrayList, gVar));
        mVar.E(R.string.complete, new DialogInterface.OnClickListener() { // from class: net.fusionapp.editor.ui.fragment.w.f
            @Override // android.content.DialogInterface.OnClickListener
            public final void onClick(DialogInterface dialogInterface, int i3) {
                k.this.I(arrayList, jSONObject, str, bVar, dialogInterface, i3);
            }
        });
        mVar.show();
        e eVar = new e(this, gVar);
        eVar.d(arrayList);
        RecyclerView i3 = mVar.i();
        f fVar = new f(this, gVar);
        fVar.e(arrayList);
        q.a(i3, eVar, fVar);
    }

    private void w(final JSONObject jSONObject, final net.fusionapp.editor.bean.c cVar, final String str, final TextView textView) {
        r rVar = new r(requireActivity());
        rVar.S(android.R.string.ok, new r.b() { // from class: net.fusionapp.editor.ui.fragment.w.j
            @Override // net.fusionapp.ui.e.r.b
            public final void a(r rVar2, int i2) {
                k.J(jSONObject, str, cVar, textView, rVar2, i2);
            }
        });
        l G = G(str);
        rVar.Q(G.a);
        rVar.P(G.b);
        rVar.R(G.d);
        rVar.T(Integer.parseInt(cVar.b()));
        rVar.show();
    }

    private void x() {
        net.fusionapp.e.b.a.d dVar = this.n;
        if (dVar != null) {
            dVar.u().clear();
        }
        if (this.n != null) {
            this.o.u().clear();
        }
        this.o = null;
        this.n = null;
        this.f2539h = null;
        this.f2538g = new ArrayList();
        this.m = new ArrayList();
        System.gc();
    }

    private void y() {
        if (v == null) {
            v = new HashMap<>();
            String[] stringArray = requireActivity().getResources().getStringArray(R.array.project_theme_keys);
            String[] stringArray2 = requireActivity().getResources().getStringArray(R.array.project_theme_names);
            for (int i2 = 0; i2 < stringArray.length; i2++) {
                v.put(stringArray[i2], stringArray2[i2]);
            }
        }
    }

    private void z() {
        net.fusionapp.e.b.a.d dVar = new net.fusionapp.e.b.a.d(this.m);
        this.n = dVar;
        this.q.setAdapter(dVar);
        this.n.V(this.t);
    }

    public File E() {
        return this.d;
    }

    public String F(net.fusionapp.ui.view.c.g.b bVar, int i2) {
        String b2 = net.fusionapp.g.i.b(i2);
        EditText c2 = bVar.c();
        return (c2.isShown() && net.fusionapp.g.i.a(c2.getText().toString())) ? c2.getText().toString() : b2;
    }

    public l G(String str) {
        for (l lVar : this.r) {
            if (net.fusionapp.data.a.a(str, lVar.c)) {
                return lVar;
            }
        }
        return this.s;
    }

    @Override // net.fusionapp.editor.ui.fragment.s
    public ViewPager getViewPager() {
        return null;
    }

    @Override // net.fusionapp.editor.ui.fragment.s
    public boolean i(int i2, KeyEvent keyEvent) {
        return false;
    }

    @Override // androidx.fragment.app.Fragment
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        setHasOptionsMenu(true);
        if (getArguments() != null) {
            String string = getArguments().getString("param_dir");
            String string2 = getArguments().getString("param_name");
            if (string != null) {
                File file = new File(string);
                if (file.isDirectory()) {
                    this.f2537f = file;
                    this.f2536e = string2;
                    b0(new File(string + File.separatorChar + string2));
                }
            }
        }
        ((EditorActivity) requireActivity()).j(false);
        this.f2542k = new JSONObject[this.l.length];
        ArrayList arrayList = new ArrayList();
        this.r = arrayList;
        arrayList.add(Y("width", R.string.number_of_screen_width, 100, 25, "%d%%"));
        this.r.add(Y("avatarCornerSize", R.string.number_percentage_of_avatar_size, 50, 0, "%d%%"));
        this.r.add(Y("avatarSize", R.string.number_text, 80, 48, "%ddp"));
        l Y = Y(null, R.string.number_text, 16, 8, "%dsp");
        Y.c = new String[]{"headerSecondaryTextSize", "toolbarSubtitleSize"};
        this.r.add(Y);
        this.s = Y(null, R.string.number_text, 25, 10, "%dsp");
        y();
    }

    @Override // androidx.fragment.app.Fragment
    @SuppressLint({"ResourceType"})
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
        menuInflater.inflate(R.menu.theme_editor_menu, menu);
        super.onCreateOptionsMenu(menu, menuInflater);
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        return layoutInflater.inflate(R.layout.fragment_theme_editor, viewGroup, false);
    }

    @Override // androidx.fragment.app.Fragment
    public void onDestroy() {
        super.onDestroy();
        a0();
    }

    @Override // androidx.fragment.app.Fragment
    public boolean onOptionsItemSelected(@NonNull MenuItem menuItem) {
        switch (menuItem.getItemId()) {
            case R.id.action_new /* 2131296336 */:
                d0();
                break;
            case R.id.action_remove /* 2131296341 */:
                e0();
                break;
            case R.id.action_run /* 2131296343 */:
                ((EditorActivity) requireActivity()).A();
                break;
            case R.id.action_theme_switch /* 2131296346 */:
                f0();
                break;
        }
        return super.onOptionsItemSelected(menuItem);
    }

    @Override // androidx.fragment.app.Fragment, net.fusionapp.core.ui.fragment.IFusionPage
    public void onPause() {
        super.onPause();
        a0();
    }

    @Override // androidx.fragment.app.Fragment
    public void onViewCreated(@NonNull View view, @Nullable Bundle bundle) {
        super.onViewCreated(view, bundle);
        if (!this.d.exists()) {
            net.fusionapp.g.p.c(requireActivity(), R.string.not_found_file);
            return;
        }
        this.f2540i = requireActivity().getResources().getStringArray(R.array.theme_config_item_names);
        this.p = (RecyclerView) requireView().findViewById(R.id.recycler_view);
        this.q = (RecyclerView) requireView().findViewById(R.id.base_recycler_view);
        this.p.setLayoutManager(new LinearLayoutManager(requireActivity()));
        this.q.setLayoutManager(new LinearLayoutManager(requireActivity()));
        V();
    }
}
