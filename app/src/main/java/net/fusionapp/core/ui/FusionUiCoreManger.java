package net.fusionapp.core.ui;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.annotation.Keep;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.AppCompatImageView;
import androidx.appcompat.widget.AppCompatTextView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import com.androlua.LuaApplication;
import com.bumptech.glide.Glide;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.imageview.ShapeableImageView;

import net.fusionapp.core.FusionApp;
import net.fusionapp.core.R;
import net.fusionapp.core.config.ThemeConfig;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.config.WebControlBean;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.ui.adapter.DrawerListAdapter;
import net.fusionapp.core.ui.adapter.c;
import net.fusionapp.core.ui.adapter.d;
import net.fusionapp.core.ui.adapter.e;
import net.fusionapp.core.ui.behavior.BottomNavigationViewBehavior;
import net.fusionapp.core.ui.fragment.IFusionPage;
import net.fusionapp.core.ui.fragment.l;
import net.fusionapp.core.ui.indicator.IndicatorController;
import net.fusionapp.core.ui.view.ExtendViewPager;
import net.fusionapp.core.util.FileUtil;
import net.fusionapp.core.util.UiUtil;
import net.lucode.hackware.magicindicator.MagicIndicator;

import java.io.File;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * IDE preview UI manager, restored from fusionapp-libs.jar (formerly
 * net.fusionapp.core.ui.FusionUiCoreManger and ParserException).
 *
 * <p>getFragment() keeps the former PatchFusionUiCoreManager behavior: a null
 * pager, a foreign PagerAdapter, a negative/out-of-range index, or a non
 * IFusionPage item all return null instead of throwing.</p>
 */
public class FusionUiCoreManger implements UiManager {

    private AppCompatActivity a;
    private ViewGroup b;
    private ViewConfig c;
    private ThemeConfig d;
    private ThemeConfig.ColorsBean e;
    private Loader f;
    private DrawerLayout g;
    private ViewShader h;
    private ExtendViewPager i;
    private FusionApp j;
    private AppBarLayout k;
    private FusionToolbar l;
    private RecyclerView m;
    private c n;
    private CoordinatorLayout o;
    private MagicIndicator p;
    private net.fusionapp.core.ui.m q;
    private IndicatorController r;
    private ConstraintLayout s;
    private AppCompatImageView t;
    private ShapeableImageView u;
    private AppCompatTextView v;
    private AppCompatTextView w;
    private FloatingActionButton x;
    private int y;

    public FusionUiCoreManger(FusionApp fusionApp) {
        this.a = fusionApp.getActivity();
        this.j = fusionApp;
    }

    private void A(Loader loader, FusionApp fusionApp, FusionToolbar toolbar,
                   ViewConfig viewConfig, ThemeConfig themeConfig, int style) {
        ViewConfig.ToolbarBean toolbarBean = viewConfig.getToolbar();
        toolbar.setLoader(loader);
        toolbar.setOnToolbarWidgetClickListener((net.fusionapp.core.ui.l) fusionApp);
        toolbar.setHomeButtonEnabled(toolbarBean.isHomeButtonEnabled());
        toolbar.setSearchEnable(viewConfig.getToolbar().isSearchEnabled());
        toolbar.setDrawerEnable(viewConfig.getDrawer().isEnabled());
        toolbar.setToolbarSubtitleColor(Color.parseColor(
                themeConfig.getColors().getTextColorSecondary()));
        toolbar.setToolbarTextColor(Color.parseColor(
                themeConfig.getColors().getTextColorPrimary()));
        toolbar.setSearchBarTextColor(Color.parseColor(
                themeConfig.getToolbarStyle().getSearchBarTextColor()));
        toolbar.setSearchBarBackgroundColor(Color.parseColor(
                themeConfig.getToolbarStyle().getSearchBarBackgroundColor()));
        int resolvedStyle = style;
        if (style == -1) {
            resolvedStyle = toolbarBean.getStyle();
        }
        toolbar.setStyle(resolvedStyle);
        toolbar.setMenus(toolbarBean.getMenus());
        toolbar.setTitleText(toolbarBean.getTitle());
        toolbar.setSubtitleText(toolbarBean.getSubTitle());
        if (toolbar.getTitleView() != null && toolbar.getSubtitleView() != null) {
            toolbar.getTitleView().getPaint().setFakeBoldText(
                    themeConfig.getToolbarStyle().isToolbarTitleBold());
            toolbar.getTitleView().setTextSize(2,
                    themeConfig.getToolbarStyle().getToolbarTitleSize());
            toolbar.getSubtitleView().setTextSize(2,
                    themeConfig.getToolbarStyle().getToolbarSubtitleSize());
        }
    }

    private void B(LinearLayout root) {
        if (getViewConfig().getDrawer().isWallpaperEnabled()) {
            File file = d("drawer_wallpaper");
            if (file == null) {
                return;
            }
            this.t = new AppCompatImageView(this.a);
            this.t.setScaleType(ImageView.ScaleType.FIT_XY);
            this.t.setAdjustViewBounds(false);
            ConstraintLayout container = e(root);
            ConstraintLayout.LayoutParams params =
                    new ConstraintLayout.LayoutParams(0, 0);
            params.topToTop = 0;
            params.bottomToBottom = 0;
            params.leftToLeft = 0;
            params.rightToRight = 0;
            container.addView(this.t, params);
            Glide.with(this.a).load(file).into(this.t);
        }
    }

    private void C(LinearLayout root) {
        if (getViewConfig().getDrawer().isAvatarEnabled()) {
            File file = d("drawer_avatar");
            if (file == null) {
                return;
            }
            this.u = new ShapeableImageView(this.a);
            ConstraintLayout container = e(root);
            ConstraintLayout.LayoutParams params =
                    new ConstraintLayout.LayoutParams(-2, -2);
            params.topToTop = 0;
            params.leftToLeft = 0;
            int padding = this.a.getResources()
                    .getDimensionPixelSize(R.dimen.view_normal_padding);
            params.leftMargin = padding;
            params.topMargin = padding + UiUtil.getStatusBarHeight(this.a);
            int avatarSize = UiUtil.dp2px(
                    this.d.getDrawerStyle().getAvatarSize());
            params.width = avatarSize;
            params.height = avatarSize;
            int corner = Double.valueOf(net.fusionapp.core.util.h.a(avatarSize,
                    this.d.getDrawerStyle().getAvatarCornerSize())).intValue();
            this.u.setShapeAppearanceModel(this.u.getShapeAppearanceModel()
                    .toBuilder().setAllCorners(0, corner).build());
            container.addView(this.u, params);
            Glide.with(this.a).load(file).into(this.u);
        }
    }

    private void F() {
        SharedPreferences preferences = LuaApplication.getSharedPreferences(this.a);
        int theme = preferences.getInt("nightmode", -1);
        if (this.d.isNightMode()) {
            if (theme != 2) {
                preferences.edit().putInt("nightmode", 2).apply();
            }
            this.a.setTheme(R.style.NightAppTheme);
        } else {
            if (theme != 1) {
                preferences.edit().putInt("nightmode", 1).apply();
            }
            this.a.setTheme(R.style.AppTheme);
        }
        // setTheme() does not re-apply the window's system-bar colors that were
        // resolved from the manifest theme (AppTheme), so a Night project kept
        // the light navigation bar strip. Follow the project's windowBackground
        // explicitly.
        M3ThemeColors.applyNavigationBar(this.a,
                Color.parseColor(this.e.getWindowBackground()));
    }

    public static FusionUiCoreManger G(FusionApp fusionApp) {
        return new FusionUiCoreManger(fusionApp);
    }

    private void a(ViewGroup group, View child) {
        double width = group.getLayoutParams().width;
        group.addView(child, 0, new LinearLayout.LayoutParams(-1,
                Integer.parseInt(new DecimalFormat("0").format(width * 0.6))));
    }

    private void b(ThemeConfig themeConfig) {
        if (themeConfig.getDrawerStyle() == null) {
            themeConfig.setDrawerStyle(new ThemeConfig.DrawerStyleBean());
        }
    }

    private DrawerListAdapter c() {
        List list = this.c.getDrawer().getList();
        return new DrawerListAdapter(this.a, list, this.f,
                this.d.getDrawerStyle(), this.h);
    }

    private File d(String name) {
        File file = this.f.getAppImagesDir(name);
        if (file.exists()) {
            return file;
        }
        return null;
    }

    private ConstraintLayout e(ViewGroup group) {
        if (this.s == null && group != null) {
            this.s = new ConstraintLayout(this.a);
            a(group, this.s);
        }
        return this.s;
    }

    private c h(List<ViewConfig.ViewPagerBean.PagesBean> pages) {
        ArrayList<String> urls = new ArrayList<>();
        int darkMode = getViewConfig().getWebView().getDarkMode();
        boolean dark = true;
        if (darkMode == 1) {
            dark = this.d.isNightMode();
        } else if (darkMode != 2) {
            dark = false;
        }
        l controller = new l();
        controller.d(dark);
        File controlFile = new File(this.f.getFusionDir() + File.separatorChar
                + "control.json");
        if (controlFile.exists()) {
            controller.f(Arrays.asList(new com.google.gson.e().i(
                    FileUtil.read(controlFile), WebControlBean[].class)));
        }
        controller.e(Color.parseColor(this.e.getColorAccent()));
        for (ViewConfig.ViewPagerBean.PagesBean page : pages) {
            String url = page.getUrl();
            if (url.contains("{fusiondir}")) {
                url = url.replace("{fusiondir}", this.f.getFusionDir());
            }
            urls.add(url);
        }
        if (getViewConfig().getWebView().isColorMode()) {
            k();
        }
        this.n = new c(this.j, urls, controller, this.i, this.c.getWebView());
        return this.n;
    }

    private int i() {
        if (this.c.getToolbar().isAutoHide()) {
            return this.c.getDrawer().isEnabled()
                    ? R.layout.fusion_coordinator_drawer_layout
                    : R.layout.fusion_coordinator_layout;
        }
        return this.c.getDrawer().isEnabled()
                ? R.layout.fusion_linear_drawer_layout
                : R.layout.fusion_linear_layout;
    }

    private void k() {
        this.q = new net.fusionapp.core.ui.m(this.a, new View[0]);
        if (this.getViewConfig().getViewPager().getIndGravity() == 1) {
            this.q.d(this.p);
        }
        if (this.k != null) {
            this.q.d(this.k);
        }
        this.q.i(this::n);
    }

    private boolean l() {
        return this.c.getDrawer().isEnabled();
    }

    private void m(int from, int to) {
        IndicatorController controller = this.r;
        if (controller != null) {
            controller.K(to);
            ArrayList<Integer> positions = new ArrayList<>();
            positions.add(to);
            controller.G(positions);
            controller.L(to);
        }
    }

    static void o(View view) {
    }

    private void p() {
        E(this.k);
    }

    private void r(String configText) throws ParserException {
        try {
            this.c = new com.google.gson.e().i(configText, ViewConfig.class);
        } catch (Exception error) {
            throw new ParserException("parse config failed :" + error.toString() + "");
        }
    }

    private void s(String themeText) throws ParserException {
        try {
            ThemeConfig config = new com.google.gson.e().i(themeText, ThemeConfig.class);
            this.d = config;
            b(config);
            this.e = this.d.getColors();
            // Apply the project's five-color theme JSON contract to the Material 3
            // role attributes before AppTheme/NightAppTheme resolves any views.
            M3ThemeColors.applyToActivity(this.a,
                    this.e.getColorAccent(),
                    this.e.getTextColorPrimary(),
                    this.e.getTextColorSecondary(),
                    this.e.getWindowBackground(),
                    this.d.isNightMode());
            UiUtil.setLightStatusBar(this.d.isStatusBarDark(),
                    this.a.getWindow().getDecorView());
            F();
            this.h = new ViewShader(y(this.e.getColorPrimary()),
                    y(this.e.getColorAccent()));
        } catch (Exception error) {
            throw new ParserException("parse theme failed: " + error.toString() + "");
        }
    }

    private void v() {
        this.x = LayoutInflater.from(this.a)
                .inflate(R.layout.floating_button, this.o, true)
                .findViewById(R.id.floating_action_button);
        String icon = this.f.getImagesDir(this.getViewConfig().getFab().getSrc());
        Glide.with(this.a).load(icon).into(this.x);
        this.h.tintFloatingActionButton(this.x);
        if (this.getViewConfig().getViewPager().getIndGravity() == 1) {
            CoordinatorLayout.LayoutParams params =
                    (CoordinatorLayout.LayoutParams) this.x.getLayoutParams();
            params.bottomMargin += this.y;
        }
        this.x.setOnClickListener(this.j);
    }

    private int y(String color) {
        return Color.parseColor(color);
    }

    private List<Integer> z(List<String> colors) {
        return net.fusionapp.core.util.d.c(colors);
    }

    public FusionUiCoreManger D() {
        this.a.setContentView(i());
        this.b = this.a.findViewById(R.id.root_layout);
        this.k = this.a.findViewById(R.id.appbar);
        this.i = this.b.findViewById(R.id.fusion_viewpager);
        this.l = this.b.findViewById(R.id.fusion_toolbar);
        this.o = this.b.findViewById(R.id.coordinator_content);
        if (l()) {
            if (this.c.getToolbar().isEnabled()) {
                this.k.setPadding(0, UiUtil.getStatusBarHeight(this.a), 0, 0);
            }
        } else {
            this.a.getWindow().setStatusBarColor(y(this.e.getColorPrimary()));
        }
        if (this.c.getToolbar().isEnabled()) {
            w(this.l);
        } else if (this.c.getViewPager().getPages().size() <= 1
                || this.c.getViewPager().getIndGravity() == 1) {
            this.k.post(this::p);
        }
        if (this.c.getDrawer().isEnabled()) {
            this.g = this.b.findViewById(R.id.drawer_layout);
            u();
        }
        x(this.l, this.i);
        if (getViewConfig().getFab().isEnabled()) {
            v();
        }
        return this;
    }

    public void E(View view) {
        ((ViewGroup) view.getParent()).removeView(view);
    }

    public void closeSearchBar() {
        this.l.a();
    }

    public AppCompatTextView f() {
        return this.v;
    }

    public AppCompatTextView g() {
        return this.w;
    }

    public AppBarLayout getAppBarLayout() {
        return this.k;
    }

    public ThemeConfig.ColorsBean getColors() {
        return this.e;
    }

    public CoordinatorLayout getCoordinatorLayout() {
        return this.o;
    }

    @Keep
    public IFusionPage getCurrentFragment() {
        if (this.c.getViewPager().getPages().size() == 0) {
            return null;
        }
        return getFragment(this.i.getCurrentItem());
    }

    public IFusionPage getCurrentPage() {
        return getCurrentFragment();
    }

    public ImageView getDrawerHeaderAvatarImageView() {
        return this.u;
    }

    @Override
    public android.widget.TextView getDrawerHeaderMainTextView() {
        return this.v;
    }

    @Override
    public android.widget.TextView getDrawerHeaderSecondaryTextView() {
        return this.w;
    }

    public DrawerLayout getDrawerLayout() {
        return this.g;
    }

    public RecyclerView getDrawerRecyclerView() {
        return this.m;
    }

    public ImageView getDrawerWallpaper() {
        return this.t;
    }

    public FloatingActionButton getFloatingActionButton() {
        return this.x;
    }

    @Keep
    public IFusionPage getFragment(int index) {
        if (this.i == null) {
            return null;
        }
        PagerAdapter adapter = this.i.getAdapter();
        if (!(adapter instanceof c)) {
            return null;
        }
        c engineAdapter = (c) adapter;
        if (index < 0 || engineAdapter.getCount() <= index) {
            return null;
        }
        Fragment fragment = engineAdapter.getItem(index);
        if (!(fragment instanceof IFusionPage)) {
            return null;
        }
        return (IFusionPage) fragment;
    }

    @Keep
    public IndicatorController getIndicatorController() {
        return this.r;
    }

    public MagicIndicator getIndicatorView() {
        return this.p;
    }

    public IFusionPage getPage(int index) {
        return getFragment(index);
    }

    @Override
    public PagerAdapter getPagerAdapter() {
        return this.n;
    }

    public View getRootView() {
        return this.b;
    }

    @Keep
    public EditText getSearchEditText() {
        return this.l.getSearchEditText();
    }

    public ThemeConfig getThemeConfig() {
        return this.d;
    }

    public FusionToolbar getToolbar() {
        return this.l;
    }

    public net.fusionapp.core.ui.m getUiColorChanger() {
        return this.q;
    }

    public ViewConfig getViewConfig() {
        return this.c;
    }

    public ViewPager getViewPager() {
        return this.i;
    }

    public ViewShader getViewShader() {
        return this.h;
    }

    public boolean isNeedPost() {
        return getViewConfig() != null
                && getViewConfig().getViewPager() != null
                && getViewConfig().getViewPager().getPages() != null
                && !getViewConfig().getViewPager().getPages().isEmpty();
    }

    public boolean isUnfoldSearchBar() {
        if (!this.c.getToolbar().isSearchEnabled() && this.l == null) {
            return false;
        }
        if (this.l.getStyle() == 0) {
            return this.l.d();
        }
        return false;
    }

    public c j() {
        return this.n;
    }

    public void n(int from, int to) {
        m(from, to);
    }

    public void q() {
        p();
    }

    public void removeAllViews() {
        c adapter = this.n;
        if (adapter != null) {
            adapter.a();
            this.n = null;
        }
        if (this.i != null) {
            this.i.removeAllViews();
            this.i.setAdapter(null);
        }
        View content = this.a.findViewById(android.R.id.content);
        if (content instanceof ViewGroup) {
            ((ViewGroup) content).removeAllViews();
        }
    }

    public FusionUiCoreManger t(Loader loader) throws ParserException {
        this.f = loader;
        s(loader.getThemeString());
        r(loader.getConfigString());
        if (this.c.getDrawer().isEnabled()) {
            this.a.getWindow().addFlags(0x4000000);
        }
        return this;
    }

    public void toggleDrawer() {
        if (this.g.isDrawerOpen(0x800003)) {
            this.g.closeDrawer(0x800003);
        } else {
            this.g.openDrawer(0x800003);
        }
    }

    public void u() {
        LinearLayout drawer = this.b.findViewById(R.id.drawer_linear);
        drawer.setOnClickListener(net.fusionapp.core.ui.i.d);
        ViewConfig.DrawerBean drawerConfig = this.c.getDrawer();
        ThemeConfig.DrawerStyleBean drawerStyle = this.d.getDrawerStyle();
        drawer.setBackgroundColor(y(this.e.getWindowBackground()));
        this.m = drawer.findViewById(R.id.drawer_recycler);
        this.m.setLayoutManager(new LinearLayoutManager(this.a));
        ViewGroup.LayoutParams drawerParams = drawer.getLayoutParams();
        drawerParams.width = Double.valueOf(net.fusionapp.core.util.h.a(
                UiUtil.getScreenWidth(this.a), drawerStyle.getWidth())).intValue();
        drawer.setLayoutParams(drawerParams);
        int dividerColor = Color.parseColor(drawerStyle.getDividerColor());
        Drawable divider = ContextCompat.getDrawable(this.a, R.drawable.ic_divder);
        if (divider != null) {
            divider.setTint(dividerColor);
            this.m.addItemDecoration(new d(this.a, 1, divider, 0));
        }
        DrawerListAdapter adapter = c();
        this.m.setAdapter(adapter);
        adapter.setOnDrawerItemClickListener((e) this.j);
        B(drawer);
        C(drawer);
        String headerMain = drawerConfig.getHeaderMainText();
        if (!TextUtils.isEmpty(headerMain)) {
            this.v = new AppCompatTextView(this.a);
            this.v.setText(headerMain);
            this.v.setTextColor(Color.parseColor(this.e.getTextColorPrimary()));
            ConstraintLayout.LayoutParams params =
                    new ConstraintLayout.LayoutParams(0, -2);
            params.bottomToBottom = 0;
            int padding = this.a.getResources()
                    .getDimensionPixelSize(R.dimen.view_normal_padding);
            params.leftMargin = padding;
            params.topMargin = padding;
            params.rightToRight = 0;
            params.bottomMargin = padding / 2;
            params.rightMargin = padding;
            this.v.setSingleLine();
            this.v.setGravity(0x800003);
            this.v.setEllipsize(TextUtils.TruncateAt.END);
            params.leftToLeft = 0;
            this.v.getPaint().setFakeBoldText(drawerStyle.isHeaderMainTextBold());
            this.v.setTextSize(2, drawerStyle.getHeaderMainTextSize());
            e(drawer).addView(this.v, params);
        }
        String headerSecondary = drawerConfig.getHeaderSecondaryText();
        if (!TextUtils.isEmpty(headerSecondary)) {
            this.w = new AppCompatTextView(this.a);
            this.w.setText(headerSecondary);
            this.w.setTextColor(Color.parseColor(this.e.getTextColorSecondary()));
            ConstraintLayout.LayoutParams params =
                    new ConstraintLayout.LayoutParams(0, -2);
            params.bottomToBottom = 0;
            this.w.setMaxLines(2);
            this.w.setEllipsize(TextUtils.TruncateAt.END);
            int padding = this.a.getResources()
                    .getDimensionPixelSize(R.dimen.view_normal_padding);
            params.leftMargin = padding;
            params.rightToRight = 0;
            params.bottomMargin = padding / 2;
            params.rightMargin = padding;
            params.leftToLeft = 0;
            this.w.setTextSize(2, drawerStyle.getHeaderSecondaryTextSize());
            e(drawer).addView(this.w, params);
            if (f() != null) {
                int secondaryId = R.id.drawer_header_secondary_text_id;
                this.w.setId(secondaryId);
                ConstraintLayout.LayoutParams primaryParams =
                        (ConstraintLayout.LayoutParams) f().getLayoutParams();
                primaryParams.bottomToTop = secondaryId;
                primaryParams.bottomMargin = padding / 8;
            }
        }
        if (this.t == null && !net.fusionapp.core.util.e.a(
                this.u, this.v, this.w)) {
            ViewCompat.setBackground(this.s,
                    new ColorDrawable(Color.parseColor(this.e.getColorPrimary())));
        }
        if (drawer.getChildAt(0).equals(this.m)) {
            LinearLayout.LayoutParams params =
                    (LinearLayout.LayoutParams) this.m.getLayoutParams();
            params.topMargin = UiUtil.getStatusBarHeight(this.a);
            this.m.setLayoutParams(params);
        }
    }

    public void w(FusionToolbar toolbar) {
        this.a.setSupportActionBar(toolbar);
        this.k.setBackgroundColor(y(this.e.getColorPrimary()));
        A(this.f, this.j, toolbar, this.c, this.d, -1);
    }

    public void x(ViewGroup root, ExtendViewPager pager) {
        pager.setBackgroundColor(Color.parseColor(this.e.getWindowBackground()));
        FrameLayout top = this.b.findViewById(R.id.indicator_parent_top);
        FrameLayout bottom = this.b.findViewById(R.id.indicator_parent_bottom);
        ViewConfig.ViewPagerBean pagerConfig = this.c.getViewPager();
        List<ViewConfig.ViewPagerBean.PagesBean> pages = pagerConfig.getPages();
        this.p = new MagicIndicator(this.a);
        pager.setAdapter(h(pages));
        pager.setSaveEnabled(false);
        int transformer = this.c.getViewPager().getTransformer();
        if (transformer >= 1
                && transformer <= net.fusionapp.core.ui.o.h.b()) {
            this.i.setPageTransformer(true,
                    net.fusionapp.core.ui.o.h.a(transformer));
        }
        int limit = pagerConfig.getOffscreenPageLimit();
        if (limit == 0) {
            limit = 1;
        }
        pager.setOffscreenPageLimit(limit);
        pager.setUserInputEnabled(pagerConfig.isUserInputEnabled());
        if (pages.size() <= 1) {
            E(bottom);
            E(top);
            return;
        }
        if (pagerConfig.getIndGravity() == 0) {
            top.addView(this.p);
            E(bottom);
        } else {
            bottom.addView(this.p);
            bottom.setBackgroundColor(y(
                    this.d.getIndicatorStyle().getBackground()));
            E(top);
            if (this.c.getToolbar().isAutoHide()
                    && bottom.getParent() instanceof CoordinatorLayout) {
                CoordinatorLayout.LayoutParams params =
                        (CoordinatorLayout.LayoutParams) bottom.getLayoutParams();
                BottomNavigationViewBehavior behavior =
                        new BottomNavigationViewBehavior();
                behavior.a(this.k.getPaddingTop());
                params.setBehavior(behavior);
            }
        }
        IndicatorController controller = new IndicatorController(this.a, pager,
                pages, pagerConfig.getIndStyle());
        this.r = controller;
        controller.G(z(this.d.getIndicatorStyle().getLineColors()));
        controller.L(y(this.d.getIndicatorStyle().getTitleSelectedColor()));
        controller.K(y(this.d.getIndicatorStyle().getTitleNormalColor()));
        controller.H(this.f);
        controller.I(this.d.getIndicatorStyle().getTextSize());
        controller.m(this.p);
        this.y = controller.x();
        IndicatorController.n(pager, this.p);
    }

    public static class ParserException extends Exception {
        public ParserException(String message) {
            super("ParserException: " + message);
        }
    }
}
