package net.fusionapp.ui.fragment.about.d;

import android.R;
import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextPaint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.chad.library.adapter.base.viewholder.BaseViewHolder;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import kotlin.v.m;
import kotlin.z.c.i;
import net.fusionapp.core.ui.adapter.d;
import net.fusionapp.g.e;
import net.fusionapp.ui.c;

/* compiled from: OpenSourceFragment.kt */
/* loaded from: classes2.dex */
public final class a extends c {

    /* renamed from: e, reason: collision with root package name */
    private final ArrayList<C0157a> f2719e;

    /* compiled from: OpenSourceFragment.kt */
    /* renamed from: net.fusionapp.ui.fragment.about.d.a$a, reason: collision with other inner class name */
    public static final class C0157a {
        private String a;
        private String b;
        private String c;
        private String d;

        public C0157a(String str, String str2, String str3, String str4) {
            i.e(str, "title");
            i.e(str2, "summary");
            i.e(str3, "protocol");
            i.e(str4, "author");
            this.a = str;
            this.b = str2;
            this.c = str3;
            this.d = str4;
            String str5 = "https://github.com/" + this.d + '/' + this.a;
        }

        public final String a() {
            return this.d;
        }

        public final String b() {
            return this.c;
        }

        public final String c() {
            return this.b;
        }

        public final String d() {
            return this.a;
        }
    }

    /* compiled from: OpenSourceFragment.kt */
    public static final class b extends com.chad.library.a.a.b<C0157a, BaseViewHolder> {
        final /* synthetic */ HashMap B;

        /* compiled from: OpenSourceFragment.kt */
        /* renamed from: net.fusionapp.ui.fragment.about.d.a$b$a, reason: collision with other inner class name */
        static final class ViewOnClickListenerC0158a implements View.OnClickListener {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ C0157a f2720e;

            ViewOnClickListenerC0158a(C0157a c0157a) {
                this.f2720e = c0157a;
            }

            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                new MaterialAlertDialogBuilder(a.this.requireContext()).setTitle((CharSequence) "LICENSE").setMessage((CharSequence) this.f2720e.b()).setPositiveButton(R.string.ok, (DialogInterface.OnClickListener) null).show();
            }
        }

        /* compiled from: OpenSourceFragment.kt */
        /* renamed from: net.fusionapp.ui.fragment.about.d.a$b$b, reason: collision with other inner class name */
        static final class ViewOnClickListenerC0159b implements View.OnClickListener {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ C0157a f2721e;

            ViewOnClickListenerC0159b(C0157a c0157a) {
                this.f2721e = c0157a;
            }

            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                FragmentActivity requireActivity = a.this.requireActivity();
                i.d(requireActivity, "requireActivity()");
                e eVar = new e(requireActivity);
                eVar.a(String.valueOf(b.this.B.get(this.f2721e.b())));
                eVar.b();
            }
        }

        /* compiled from: OpenSourceFragment.kt */
        static final class c implements View.OnClickListener {

            /* renamed from: e, reason: collision with root package name */
            final /* synthetic */ C0157a f2722e;

            c(C0157a c0157a) {
                this.f2722e = c0157a;
            }

            @Override // android.view.View.OnClickListener
            public final void onClick(View view) {
                Context requireContext = a.this.requireContext();
                i.d(requireContext, "requireContext()");
                e eVar = new e(requireContext);
                eVar.a("https://github.com/" + this.f2722e.a() + '/' + this.f2722e.d());
                eVar.b();
            }
        }

        /* JADX WARN: 'super' call moved to the top of the method (can break code semantics) */
        b(HashMap hashMap, int i2) {
            super(i2, null, 2, null);
            this.B = hashMap;
        }

        /* JADX INFO: Access modifiers changed from: protected */
        @Override // com.chad.library.a.a.b
        /* renamed from: a0, reason: merged with bridge method [inline-methods] */
        public void m(BaseViewHolder baseViewHolder, C0157a c0157a) {
            i.e(baseViewHolder, "holder");
            i.e(c0157a, "item");
            baseViewHolder.setText(net.fusionapp.R.id.name, c0157a.d());
            baseViewHolder.setText(net.fusionapp.R.id.author, c0157a.a());
            baseViewHolder.setText(net.fusionapp.R.id.summary, c0157a.c());
            TextView textView = (TextView) baseViewHolder.getView(net.fusionapp.R.id.license_tvw);
            TextPaint paint = textView.getPaint();
            i.d(paint, "licenseTvw.paint");
            paint.setFlags(8);
            if (c0157a.b().length() > 20) {
                textView.setText("View license");
                Context requireContext = a.this.requireContext();
                i.d(requireContext, "requireContext()");
                textView.setTextColor(net.fusionapp.c.f.c.a(net.fusionapp.c.f.a.e(net.fusionapp.R.color.colorAccent, requireContext), 0.7f));
                textView.setOnClickListener(new ViewOnClickListenerC0158a(c0157a));
            } else {
                textView.setText(c0157a.b());
                Context requireContext2 = a.this.requireContext();
                i.d(requireContext2, "requireContext()");
                textView.setTextColor(net.fusionapp.c.f.a.e(net.fusionapp.R.color.textColorSecondary, requireContext2));
                textView.setOnClickListener(new ViewOnClickListenerC0159b(c0157a));
            }
            baseViewHolder.getView(net.fusionapp.R.id.open_ivw).setOnClickListener(new c(c0157a));
        }
    }

    public a() {
        ArrayList<C0157a> c;
        c = m.c(new C0157a("AndroLua_pro", "Lua and LuaJava ported to Android", "Androlua 1.0 Copyright (C) 2011 by Michal Kottman\n                Androlua+ 3.0 Copyright (C) 2015-2016 by Nirenr\n\n                Permission is hereby granted, free of charge, to any person obtaining a copy\n                of this software and associated documentation files (the \"Software\"), to deal\n                in the Software without restriction, including without limitation the rights\n                to use, copy, modify, merge, publish, distribute, sublicense, and/or sell\n                copies of the Software, and to permit persons to whom the Software is\n                furnished to do so, subject to the following conditions:\n\n                The above copyright notice and this permission notice shall be included in\n                all copies or substantial portions of the Software.\n\n                THE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR\n                IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,\n                FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE\n                AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER\n                LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,\n                OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN\n                THE SOFTWARE.\n                © 2021 GitHub, Inc.", "nirenr"), new C0157a("OkHttp", "Square’s meticulous HTTP client for the JVM, Android, and GraalVM.", "Apache 2.0", "square"), new C0157a("Glide", "An image loading and caching library for Android focused on smooth scrolling", "License for everything not in third_party and not otherwise marked:\n\nCopyright 2014 Google, Inc. All rights reserved.\n\nRedistribution and use in source and binary forms, with or without modification, are\npermitted provided that the following conditions are met:\n\n   1. Redistributions of source code must retain the above copyright notice, this list of\n         conditions and the following disclaimer.\n\n   2. Redistributions in binary form must reproduce the above copyright notice, this list\n         of conditions and the following disclaimer in the documentation and/or other materials\n         provided with the distribution.\n\nTHIS SOFTWARE IS PROVIDED BY GOOGLE, INC. ``AS IS'' AND ANY EXPRESS OR IMPLIED\nWARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND\nFITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL GOOGLE, INC. OR\nCONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR\nCONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR\nSERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON\nANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING\nNEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF\nADVISED OF THE POSSIBILITY OF SUCH DAMAGE.\n\nThe views and conclusions contained in the software and documentation are those of the\nauthors and should not be interpreted as representing official policies, either expressed\nor implied, of Google, Inc.\n---------------------------------------------------------------------------------------------\nLicense for third_party/disklrucache:\n\nCopyright 2012 Jake Wharton\nCopyright 2011 The Android Open Source Project\n\nLicensed under the Apache License, Version 2.0 (the \"License\");\nyou may not use this file except in compliance with the License.\nYou may obtain a copy of the License at\n\n   http://www.apache.org/licenses/LICENSE-2.0\n\nUnless required by applicable law or agreed to in writing, software\ndistributed under the License is distributed on an \"AS IS\" BASIS,\nWITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.\nSee the License for the specific language governing permissions and\nlimitations under the License.\n---------------------------------------------------------------------------------------------\nLicense for third_party/gif_decoder:\n\nCopyright (c) 2013 Xcellent Creations, Inc.\n\nPermission is hereby granted, free of charge, to any person obtaining\na copy of this software and associated documentation files (the\n\"Software\"), to deal in the Software without restriction, including\nwithout limitation the rights to use, copy, modify, merge, publish,\ndistribute, sublicense, and/or sell copies of the Software, and to\npermit persons to whom the Software is furnished to do so, subject to\nthe following conditions:\n\nThe above copyright notice and this permission notice shall be\nincluded in all copies or substantial portions of the Software.\n\nTHE SOFTWARE IS PROVIDED \"AS IS\", WITHOUT WARRANTY OF ANY KIND,\nEXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF\nMERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND\nNONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE\nLIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION\nOF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION\nWITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.\n---------------------------------------------------------------------------------------------\nLicense for third_party/gif_encoder/AnimatedGifEncoder.java and\nthird_party/gif_encoder/LZWEncoder.java:\n\nNo copyright asserted on the source code of this class. May be used for any\npurpose, however, refer to the Unisys LZW patent for restrictions on use of\nthe associated LZWEncoder class. Please forward any corrections to\nkweiner@fmsware.com.\n\n-----------------------------------------------------------------------------\nLicense for third_party/gif_encoder/NeuQuant.java\n\nCopyright (c) 1994 Anthony Dekker\n\nNEUQUANT Neural-Net quantization algorithm by Anthony Dekker, 1994. See\n\"Kohonen neural networks for optimal colour quantization\" in \"Network:\nComputation in Neural Systems\" Vol. 5 (1994) pp 351-367. for a discussion of\nthe algorithm.\n\nAny party obtaining a copy of these files from the author, directly or\nindirectly, is granted, free of charge, a full and unrestricted irrevocable,\nworld-wide, paid up, royalty-free, nonexclusive right and license to deal in\nthis software and documentation files (the \"Software\"), including without\nlimitation the rights to use, copy, modify, merge, publish, distribute,\nsublicense, and/or sell copies of the Software, and to permit persons who\nreceive copies from any such party to do so, with the only requirement being\nthat this copyright notice remain intact.", "bumptech"), new C0157a("MaterialProgressBar", "Material Design ProgressBar with consistent appearance", "Apache 2.0", "zhanghai"), new C0157a("AndroidSVG", "SVG rendering library for Android", "Apache 2.0", "BigBadaboom"), new C0157a("Matisse", "A well-designed local image and video selector for Android", "Apache 2.0", "zhihu"), new C0157a("rxkprefs", "A small Kotlin library to make shared preferences easy + RxJava and Coroutines support", "Apache 2.0", "afollestad"), new C0157a("PersistentCookieJar", "A persistent CookieJar implementation for OkHttp 3 based on SharedPreferences.", "Apache 2.0", "franmontiel"), new C0157a("Gson", "A Java serialization/deserialization library to convert Java Objects into JSON and back", "Apache 2.0", "Google"), new C0157a("TinyPinyin", "适用于Java和Android的快速、低内存占用的汉字转拼音库。", "Apache 2.0", "promeG"), new C0157a("BaseRecyclerViewAdapterHelper", "BRVAH:Powerful and flexible RecyclerAdapter", "Apache 2.0", "CymChad"), new C0157a("uCrop", "Image Cropping Library for Android", "Apache 2.0", "Yalantis"), new C0157a("Markwon", "Android markdown library (no WebView)", "Apache 2.0", "noties"), new C0157a("Prism4j", "Simplified Java clone of prism-js", "Apache 2.0", "noties"), new C0157a("kotlinx.coroutines", "Library support for Kotlin coroutines", "Apache 2.0", "Kotlin"), new C0157a("AndPermission", "Permissions manager for Android platform.", "Apache 2.0", "yanzhenjie"), new C0157a("commons-io", "Mirror of Apache Commons IO", "Apache 2.0", "Apache"), new C0157a("commons-lang", "Mirror of Apache Commons Lang", "Apache 2.0", "Apache"), new C0157a("AgentWeb", "AgentWeb is a powerful library based on Android WebView.", "Apache 2.0", "Justson"), new C0157a("ImageZoom", "An Android library that makes any view to be zoomable.", "Apache 2.0", "okaybroda"), new C0157a("MagicIndicator", "A powerful, customizable and extensible ViewPager indicator framework. As the best alternative of ViewPagerIndicator, TabLayout and PagerSlidingTabStrip", "Apache 2.0", "hackware1993"), new C0157a("ColorPicker", "🍭color picker for android", "Apache 2.0", "QuadFlask"));
        this.f2719e = c;
    }

    @Override // androidx.fragment.app.Fragment
    public View onCreateView(LayoutInflater layoutInflater, ViewGroup viewGroup, Bundle bundle) {
        i.e(layoutInflater, "inflater");
        return layoutInflater.inflate(net.fusionapp.R.layout.recycler_view, viewGroup, false);
    }

    @Override // net.fusionapp.ui.c, androidx.fragment.app.Fragment
    public void onViewCreated(View view, Bundle bundle) {
        i.e(view, "view");
        super.onViewCreated(view, bundle);
        j(net.fusionapp.R.string.label_open_source_related);
        RecyclerView recyclerView = (RecyclerView) view.findViewById(net.fusionapp.R.id.recycler_view);
        i.d(recyclerView, "recyclerView");
        recyclerView.setLayoutManager(new LinearLayoutManager(getActivity()));
        recyclerView.addItemDecoration(new d(requireActivity(), 1, ContextCompat.getDrawable(requireActivity(), net.fusionapp.R.drawable.ic_base_divder), 0));
        HashMap hashMap = new HashMap();
        hashMap.put("Apache 2.0", "http://www.apache.org/licenses/LICENSE-2.0");
        b bVar = new b(hashMap, net.fusionapp.R.layout.list_item_open_source_project);
        bVar.R(this.f2719e);
        recyclerView.setAdapter(bVar);
    }
}
