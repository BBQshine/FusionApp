package net.fusionapp.core.ui.indicator;

import android.app.Activity;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Keep;
import androidx.viewpager.widget.ViewPager;
import androidx.viewpager2.widget.ViewPager2;
import java.util.ArrayList;
import java.util.List;
import net.fusionapp.core.R;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.util.UiUtil;
import net.lucode.hackware.magicindicator.MagicIndicator;
import net.lucode.hackware.magicindicator.d.c.e.b;

/* loaded from: classes2.dex */
public class IndicatorController {
    public static final int o = UiUtil.dp2px(48.0f);
    private Activity a;
    private List<ViewConfig.ViewPagerBean.PagesBean> b;
    private int c;
    private int d;

    /* renamed from: e, reason: collision with root package name */
    private ViewPager2 f2181e;

    /* renamed from: f, reason: collision with root package name */
    private ViewPager f2182f;

    /* renamed from: g, reason: collision with root package name */
    private int f2183g;

    /* renamed from: h, reason: collision with root package name */
    private net.lucode.hackware.magicindicator.d.c.a f2184h;

    /* renamed from: i, reason: collision with root package name */
    private List<Integer> f2185i;

    /* renamed from: k, reason: collision with root package name */
    private Loader f2187k;
    public MagicIndicator m;
    private OnClickListener n;

    /* renamed from: j, reason: collision with root package name */
    private int f2186j = 0;
    private int l = -1;

    @Keep
    public interface OnClickListener {
        void onClick(View view, int i2);

        boolean onLongClick(View view, int i2);
    }

    class a extends net.lucode.hackware.magicindicator.d.c.b.a {
        final /* synthetic */ boolean b;

        /* renamed from: net.fusionapp.core.ui.indicator.IndicatorController$a$a, reason: collision with other inner class name */
        class C0125a implements b.InterfaceC0169b {
            final /* synthetic */ ImageView a;

            C0125a(ImageView imageView) {
                this.a = imageView;
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void a(int i2, int i3) {
                this.a.setColorFilter(IndicatorController.this.c);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void b(int i2, int i3, float f2, boolean z) {
                IndicatorController.this.E(this.a, true, f2);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void c(int i2, int i3) {
                this.a.setColorFilter(IndicatorController.this.f2183g);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void d(int i2, int i3, float f2, boolean z) {
                IndicatorController.this.E(this.a, false, f2);
            }
        }

        a(boolean z) {
            this.b = z;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            if (this.b) {
                return IndicatorController.this.t(context);
            }
            return null;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.lucode.hackware.magicindicator.d.c.e.b bVar = new net.lucode.hackware.magicindicator.d.c.e.b(context);
            View inflate = LayoutInflater.from(context).inflate(R.layout.icon_only_navi_item, (ViewGroup) null);
            ImageView imageView = (ImageView) inflate.findViewById(R.id.icon);
            IndicatorController.this.f2187k.loadImage(imageView, ((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndIcon());
            bVar.setContentView(inflate);
            bVar.setOnPagerTitleChangeListener(new C0125a(imageView));
            IndicatorController.this.l(bVar, i2);
            return bVar;
        }
    }

    class b extends net.lucode.hackware.magicindicator.d.c.b.a {
        final /* synthetic */ boolean b;

        class a implements b.InterfaceC0169b {
            final /* synthetic */ TextView a;
            final /* synthetic */ ImageView b;

            a(TextView textView, ImageView imageView) {
                this.a = textView;
                this.b = imageView;
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void a(int i2, int i3) {
                this.a.setTextColor(IndicatorController.this.c);
                this.b.setColorFilter(IndicatorController.this.c);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void b(int i2, int i3, float f2, boolean z) {
                IndicatorController.this.E(this.a, true, f2);
                IndicatorController.this.E(this.b, true, f2);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void c(int i2, int i3) {
                this.a.setTextColor(IndicatorController.this.f2183g);
                this.b.setColorFilter(IndicatorController.this.f2183g);
            }

            @Override // net.lucode.hackware.magicindicator.d.c.e.b.InterfaceC0169b
            public void d(int i2, int i3, float f2, boolean z) {
                IndicatorController.this.E(this.a, false, f2);
                IndicatorController.this.E(this.b, false, f2);
            }
        }

        b(boolean z) {
            this.b = z;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            if (this.b) {
                return IndicatorController.this.t(context);
            }
            return null;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.lucode.hackware.magicindicator.d.c.e.b bVar = new net.lucode.hackware.magicindicator.d.c.e.b(context);
            View inflate = LayoutInflater.from(context).inflate(R.layout.icon_navi_item, (ViewGroup) null);
            TextView textView = (TextView) inflate.findViewById(R.id.title);
            IndicatorController.this.J(textView);
            ImageView imageView = (ImageView) inflate.findViewById(R.id.icon);
            IndicatorController.this.f2187k.loadImage(imageView, ((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndIcon());
            textView.setText(((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndTitle());
            textView.setTextSize(IndicatorController.this.l);
            bVar.setContentView(inflate);
            bVar.setOnPagerTitleChangeListener(new a(textView, imageView));
            IndicatorController.this.l(bVar, i2);
            return bVar;
        }
    }

    class c extends net.lucode.hackware.magicindicator.d.c.b.a {
        c() {
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            if (IndicatorController.this.b == null) {
                return 0;
            }
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            net.lucode.hackware.magicindicator.d.c.c.a aVar = new net.lucode.hackware.magicindicator.d.c.c.a(context);
            aVar.setColors((Integer[]) IndicatorController.this.f2185i.toArray(new Integer[0]));
            return aVar;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.fusionapp.core.ui.indicator.c.a aVar = new net.fusionapp.core.ui.indicator.c.a(context);
            aVar.setText(((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndTitle());
            aVar.setNormalColor(IndicatorController.this.c);
            aVar.setSelectedColor(IndicatorController.this.f2183g);
            aVar.setTextSize(IndicatorController.this.l);
            IndicatorController.this.J(aVar);
            aVar.setBackground(UiUtil.getRippleBorderlessDrawable(context));
            IndicatorController.this.l(aVar, i2);
            return aVar;
        }
    }

    class d extends net.lucode.hackware.magicindicator.d.c.b.a {
        d() {
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            return IndicatorController.this.t(context);
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.lucode.hackware.magicindicator.d.c.e.a aVar = new net.lucode.hackware.magicindicator.d.c.e.a(context);
            aVar.setNormalColor(IndicatorController.this.c);
            aVar.setSelectedColor(IndicatorController.this.f2183g);
            aVar.setBackground(UiUtil.getRippleDrawable(context));
            aVar.setText(((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndTitle());
            aVar.setTextSize(IndicatorController.this.l);
            IndicatorController.this.J(aVar);
            IndicatorController.this.l(aVar, i2);
            return aVar;
        }
    }

    class e extends net.lucode.hackware.magicindicator.d.c.b.a {
        e() {
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            if (IndicatorController.this.b == null) {
                return 0;
            }
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            net.lucode.hackware.magicindicator.d.c.c.c cVar = new net.lucode.hackware.magicindicator.d.c.c.c(context);
            cVar.setFillColor(((Integer) IndicatorController.this.f2185i.get(0)).intValue());
            return cVar;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.lucode.hackware.magicindicator.d.c.e.c cVar = new net.lucode.hackware.magicindicator.d.c.e.c(context);
            cVar.setText(((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndTitle());
            cVar.setNormalColor(IndicatorController.this.c);
            cVar.setSelectedColor(IndicatorController.this.f2183g);
            cVar.setTextSize(IndicatorController.this.l);
            IndicatorController.this.J(cVar);
            int dp2px = UiUtil.dp2px(12.0f);
            cVar.setPadding(dp2px, 0, dp2px, 0);
            IndicatorController.this.l(cVar, i2);
            return cVar;
        }
    }

    class f extends net.lucode.hackware.magicindicator.d.c.b.a {
        f() {
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public int a() {
            if (IndicatorController.this.b == null) {
                return 0;
            }
            return IndicatorController.this.b.size();
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.c b(Context context) {
            net.lucode.hackware.magicindicator.d.c.c.b t = IndicatorController.this.t(context);
            t.setMode(0);
            return t;
        }

        @Override // net.lucode.hackware.magicindicator.d.c.b.a
        public net.lucode.hackware.magicindicator.d.c.b.d c(Context context, int i2) {
            net.fusionapp.core.ui.indicator.c.a aVar = new net.fusionapp.core.ui.indicator.c.a(context);
            aVar.setText(((ViewConfig.ViewPagerBean.PagesBean) IndicatorController.this.b.get(i2)).getIndTitle());
            aVar.setNormalColor(IndicatorController.this.c);
            aVar.setSelectedColor(IndicatorController.this.f2183g);
            aVar.setTextSize(IndicatorController.this.l);
            aVar.setBackground(UiUtil.getRippleBorderlessDrawable(context));
            IndicatorController.this.J(aVar);
            IndicatorController.this.l(aVar, i2);
            return aVar;
        }
    }

    static class g extends ViewPager2.OnPageChangeCallback {
        final /* synthetic */ MagicIndicator a;

        g(MagicIndicator magicIndicator) {
            this.a = magicIndicator;
        }

        @Override // androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
        public void onPageScrollStateChanged(int i2) {
            super.onPageScrollStateChanged(i2);
            this.a.a(i2);
        }

        @Override // androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
        public void onPageScrolled(int i2, float f2, int i3) {
            super.onPageScrolled(i2, f2, i3);
            this.a.b(i2, f2, i3);
        }

        @Override // androidx.viewpager2.widget.ViewPager2.OnPageChangeCallback
        public void onPageSelected(int i2) {
            super.onPageSelected(i2);
            this.a.c(i2);
        }
    }

    static class h implements ViewPager.OnPageChangeListener {
        final /* synthetic */ MagicIndicator d;

        h(MagicIndicator magicIndicator) {
            this.d = magicIndicator;
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrollStateChanged(int i2) {
            this.d.a(i2);
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageScrolled(int i2, float f2, int i3) {
            this.d.b(i2, f2, i3);
        }

        @Override // androidx.viewpager.widget.ViewPager.OnPageChangeListener
        public void onPageSelected(int i2) {
            this.d.c(i2);
        }
    }

    public IndicatorController(Activity activity, ViewPager2 viewPager2, String[] strArr, int i2) {
        this.f2181e = viewPager2;
        y(activity, strArr, null, i2);
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: B, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ boolean C(View view, int i2, View view2) {
        OnClickListener onClickListener = this.n;
        if (onClickListener != null) {
            return onClickListener.onLongClick(view, i2);
        }
        return false;
    }

    private List<ViewConfig.ViewPagerBean.PagesBean> D(String[] strArr) {
        ArrayList arrayList = new ArrayList();
        for (String str : strArr) {
            ViewConfig.ViewPagerBean.PagesBean pagesBean = new ViewConfig.ViewPagerBean.PagesBean();
            pagesBean.setIndTitle(str);
            arrayList.add(pagesBean);
        }
        return arrayList;
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void E(View view, boolean z, float f2) {
        if (z) {
            float f3 = (0.14999998f * f2) + 0.85f;
            view.setScaleX(f3);
            view.setScaleY(f3);
        } else {
            float f4 = ((-0.14999998f) * f2) + 1.0f;
            view.setScaleX(f4);
            view.setScaleY(f4);
        }
    }

    private void F(int i2) {
        ViewPager2 viewPager2 = this.f2181e;
        if (viewPager2 != null) {
            viewPager2.setCurrentItem(i2);
            return;
        }
        ViewPager viewPager = this.f2182f;
        if (viewPager != null) {
            viewPager.setCurrentItem(i2);
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void J(TextView textView) {
        int i2 = this.l;
        if (i2 != -1) {
            textView.setTextSize(2, i2);
        }
    }

    private void M(int i2) {
        for (int i3 = 0; i3 < this.f2184h.getAdapter().a(); i3++) {
            net.lucode.hackware.magicindicator.d.c.b.d j2 = this.f2184h.j(i3);
            if (j2 instanceof net.lucode.hackware.magicindicator.d.c.e.c) {
                ((net.lucode.hackware.magicindicator.d.c.e.c) j2).setSelectedColor(i2);
            }
        }
    }

    /* JADX INFO: Access modifiers changed from: private */
    public void l(final View view, final int i2) {
        View.OnClickListener onClickListener = new View.OnClickListener() { // from class: net.fusionapp.core.ui.indicator.b
            @Override // android.view.View.OnClickListener
            public final void onClick(View view2) {
                IndicatorController.this.A(i2, view2);
            }
        };
        view.setOnLongClickListener(new View.OnLongClickListener() { // from class: net.fusionapp.core.ui.indicator.a
            @Override // android.view.View.OnLongClickListener
            public final boolean onLongClick(View view2) {
                return IndicatorController.this.C(view, i2, view2);
            }
        });
        view.setOnClickListener(onClickListener);
    }

    public static void n(ViewPager viewPager, MagicIndicator magicIndicator) {
        viewPager.addOnPageChangeListener(new h(magicIndicator));
    }

    public static void o(ViewPager2 viewPager2, MagicIndicator magicIndicator) {
        viewPager2.registerOnPageChangeCallback(new g(magicIndicator));
    }

    private void p() {
        this.f2184h.setAdapter(new c());
    }

    private void q() {
        this.f2184h.setAdjustMode(true);
        this.f2184h.setAdapter(new f());
    }

    private void r(boolean z) {
        this.f2184h.setAdjustMode(true);
        this.f2184h.setAdapter(new b(z));
    }

    private void s(boolean z) {
        this.f2184h.setAdjustMode(true);
        this.f2184h.setAdapter(new a(z));
    }

    /* JADX INFO: Access modifiers changed from: private */
    public net.lucode.hackware.magicindicator.d.c.c.b t(Context context) {
        net.lucode.hackware.magicindicator.d.c.c.b bVar = new net.lucode.hackware.magicindicator.d.c.c.b(context);
        bVar.setMode(1);
        bVar.setColors((Integer[]) this.f2185i.toArray(new Integer[0]));
        return bVar;
    }

    private void u() {
        this.f2184h.setAdapter(new d());
    }

    private void v() {
        this.f2184h.setScrollPivotX(0.35f);
        this.f2184h.setAdapter(new e());
    }

    /* JADX INFO: Access modifiers changed from: private */
    /* renamed from: z, reason: merged with bridge method [inline-methods] */
    public /* synthetic */ void A(int i2, View view) {
        OnClickListener onClickListener = this.n;
        if (onClickListener != null) {
            onClickListener.onClick(view, i2);
        } else {
            if (this.f2182f == null && this.f2181e == null) {
                return;
            }
            F(i2);
        }
    }

    public void G(List<Integer> list) {
        this.f2185i = list;
        net.lucode.hackware.magicindicator.d.c.a aVar = this.f2184h;
        if (aVar == null || aVar.getAdapter() == null) {
            return;
        }
        net.lucode.hackware.magicindicator.d.c.b.c pagerIndicator = this.f2184h.getPagerIndicator();
        if (pagerIndicator instanceof net.lucode.hackware.magicindicator.d.c.c.b) {
            ((net.lucode.hackware.magicindicator.d.c.c.b) pagerIndicator).setColors((Integer[]) list.toArray(new Integer[0]));
        } else if (pagerIndicator instanceof net.lucode.hackware.magicindicator.d.c.c.a) {
            ((net.lucode.hackware.magicindicator.d.c.c.a) pagerIndicator).setColors((Integer[]) list.toArray(new Integer[0]));
        } else if (pagerIndicator instanceof net.lucode.hackware.magicindicator.d.c.c.c) {
            ((net.lucode.hackware.magicindicator.d.c.c.c) pagerIndicator).setFillColor(list.get(0).intValue());
        }
    }

    public void H(Loader loader) {
        this.f2187k = loader;
    }

    public void I(int i2) {
        this.l = i2;
    }

    public void K(int i2) {
        this.c = i2;
        net.lucode.hackware.magicindicator.d.c.a aVar = this.f2184h;
        if (aVar == null || aVar.getAdapter() == null) {
            return;
        }
        M(i2);
    }

    public void L(int i2) {
        this.f2183g = i2;
        net.lucode.hackware.magicindicator.d.c.a aVar = this.f2184h;
        if (aVar == null || aVar.getAdapter() == null) {
            return;
        }
        M(i2);
    }

    public void k(String str) {
        ViewConfig.ViewPagerBean.PagesBean pagesBean = new ViewConfig.ViewPagerBean.PagesBean();
        pagesBean.setIndTitle(str);
        this.b.add(pagesBean);
        net.lucode.hackware.magicindicator.d.c.a aVar = this.f2184h;
        if (aVar == null || aVar.getAdapter() == null) {
            return;
        }
        this.f2184h.getAdapter().e();
    }

    public void m(MagicIndicator magicIndicator) {
        this.m = magicIndicator;
        if (this.f2184h == null) {
            this.f2184h = new net.lucode.hackware.magicindicator.d.c.a(this.a);
            switch (this.d) {
                case 0:
                    q();
                    break;
                case 1:
                    u();
                    break;
                case 2:
                    p();
                    ((FrameLayout.LayoutParams) magicIndicator.getLayoutParams()).bottomMargin = UiUtil.dp2px(4.0f);
                    break;
                case 3:
                    v();
                    magicIndicator.setPadding(UiUtil.dp2px(this.a, 16.0f), 0, 0, 0);
                    break;
                case 4:
                    r(false);
                    this.f2186j = UiUtil.dp2px(56.0f);
                    break;
                case 5:
                    s(false);
                    this.f2186j = UiUtil.dp2px(56.0f);
                    break;
                case 6:
                    r(true);
                    this.f2186j = UiUtil.dp2px(56.0f);
                    break;
                case 7:
                    s(true);
                    this.f2186j = UiUtil.dp2px(56.0f);
                    break;
            }
        }
        magicIndicator.setNavigator(this.f2184h);
        magicIndicator.getLayoutParams().height = x();
    }

    @Keep
    public void setOnClickListener(OnClickListener onClickListener) {
        this.n = onClickListener;
    }

    public net.lucode.hackware.magicindicator.d.c.a w() {
        return this.f2184h;
    }

    public int x() {
        int i2 = this.f2186j;
        return i2 == 0 ? o : i2;
    }

    public void y(Activity activity, String[] strArr, List<ViewConfig.ViewPagerBean.PagesBean> list, int i2) {
        if (strArr != null) {
            this.b = D(strArr);
        } else if (list != null) {
            this.b = list;
        }
        this.d = i2;
        this.a = activity;
    }

    public IndicatorController(Activity activity, ViewPager viewPager, String[] strArr, int i2) {
        this.f2182f = viewPager;
        y(activity, strArr, null, i2);
    }

    public IndicatorController(Activity activity, ViewPager viewPager, List<ViewConfig.ViewPagerBean.PagesBean> list, int i2) {
        this.f2182f = viewPager;
        y(activity, null, list, i2);
    }
}
