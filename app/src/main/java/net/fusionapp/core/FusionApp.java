package net.fusionapp.core;

import android.view.KeyEvent;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.Keep;
import androidx.appcompat.app.AppCompatActivity;
import com.androlua.LuaContext;
import java.util.List;
import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.core.loader.Loader;
import net.fusionapp.core.ui.UiManager;
import net.fusionapp.core.ui.l;

@Keep
/* loaded from: classes2.dex */
public interface FusionApp extends l, net.fusionapp.core.ui.adapter.e, View.OnClickListener {
    AppCompatActivity getActivity();

    Loader getLoader();

    LuaContext getLuaSupport();

    UiManager getUiManager();

    ViewConfig getViewConfig();

    boolean isDevMode();

    /* synthetic */ void onDrawerItemClick(List<List<ViewConfig.DrawerBean.ListBean>> list, int i2, int i3);

    @Override // net.fusionapp.core.ui.l, android.widget.TextView.OnEditorActionListener
    /* synthetic */ boolean onEditorAction(TextView textView, int i2, KeyEvent keyEvent);

    @Override // net.fusionapp.core.ui.l
    /* synthetic */ void onHomeButtonClick(View view);

    @Override // net.fusionapp.core.ui.l
    /* synthetic */ void onMenuItemClick(String str);
}
