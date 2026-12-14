package net.fusionapp.core.ui;

import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.Keep;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;
import com.google.android.material.appbar.AppBarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import net.fusionapp.core.config.ThemeConfig;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.ui.fragment.IFusionPage;
import net.lucode.hackware.magicindicator.MagicIndicator;

@Keep
/* loaded from: classes2.dex */
public interface UiManager {
    void closeSearchBar();

    AppBarLayout getAppBarLayout();

    ThemeConfig.ColorsBean getColors();

    CoordinatorLayout getCoordinatorLayout();

    @Deprecated
    IFusionPage getCurrentFragment();

    IFusionPage getCurrentPage();

    ImageView getDrawerHeaderAvatarImageView();

    TextView getDrawerHeaderMainTextView();

    TextView getDrawerHeaderSecondaryTextView();

    DrawerLayout getDrawerLayout();

    RecyclerView getDrawerRecyclerView();

    ImageView getDrawerWallpaper();

    FloatingActionButton getFloatingActionButton();

    @Deprecated
    IFusionPage getFragment(int i2);

    MagicIndicator getIndicatorView();

    IFusionPage getPage(int i2);

    PagerAdapter getPagerAdapter();

    View getRootView();

    EditText getSearchEditText();

    ThemeConfig getThemeConfig();

    FusionToolbar getToolbar();

    m getUiColorChanger();

    ViewConfig getViewConfig();

    ViewPager getViewPager();

    ViewShader getViewShader();

    boolean isNeedPost();

    boolean isUnfoldSearchBar();

    void removeAllViews();

    void toggleDrawer();
}
