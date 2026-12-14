package net.fusionapp.core.util;

import android.annotation.TargetApi;
import android.app.Activity;
import android.content.Context;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import androidx.annotation.Keep;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import com.androlua.LuaApplication;
import com.google.android.material.snackbar.Snackbar;
import net.fusionapp.core.FusionApp;
import net.fusionapp.core.R;
import net.fusionapp.core.ui.UiManager;

@Keep
/* loaded from: classes2.dex */
public class UiUtil {
    private static int STATUSBAR_HEIGHT;

    public static int dp2px(Context context, float f2) {
        return (int) ((f2 * context.getResources().getDisplayMetrics().density) + 0.5f);
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static CoordinatorLayout getCoordinator(Activity activity) {
        return activity instanceof FusionApp ? ((FusionApp) activity).getUiManager().getCoordinatorLayout() : (CoordinatorLayout) activity.findViewById(R.id.coordinator_content);
    }

    public static Drawable getDrawable(Context context, int i2) {
        TypedValue typedValue = new TypedValue();
        context.getTheme().resolveAttribute(i2, typedValue, true);
        return context.getTheme().obtainStyledAttributes(typedValue.resourceId, new int[]{i2}).getDrawable(0);
    }

    public static Drawable getRippleBorderlessDrawable(Context context) {
        return getDrawable(context, android.R.attr.selectableItemBackgroundBorderless);
    }

    public static Drawable getRippleDrawable(Context context) {
        return getDrawable(context, android.R.attr.selectableItemBackground);
    }

    public static int getScreenHeight(Context context) {
        return context.getResources().getDisplayMetrics().heightPixels;
    }

    public static int getScreenWidth(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels;
    }

    public static int getStatusBarHeight(Context context) {
        int identifier;
        if (STATUSBAR_HEIGHT <= 0 && (identifier = context.getResources().getIdentifier("status_bar_height", "dimen", "android")) > 0) {
            try {
                STATUSBAR_HEIGHT = context.getResources().getDimensionPixelSize(identifier);
            } catch (Exception unused) {
            }
        }
        return STATUSBAR_HEIGHT;
    }

    /* JADX WARN: Multi-variable type inference failed */
    public static UiManager getUiManagerByContext(Context context) {
        if (context instanceof FusionApp) {
            return ((FusionApp) context).getUiManager();
        }
        return null;
    }

    public static void hideKeyboard(View view) {
        ((InputMethodManager) view.getContext().getSystemService("input_method")).hideSoftInputFromWindow(view.getWindowToken(), 0);
    }

    public static void notify(Activity activity, int i2) {
        CoordinatorLayout coordinator = getCoordinator(activity);
        if (coordinator == null) {
            Toast.makeText(activity, i2, 0).show();
        } else {
            Snackbar.make(coordinator, i2, -1).show();
        }
    }

    public static int px2dp(Context context, float f2) {
        return (int) ((f2 / context.getResources().getDisplayMetrics().density) + 0.5f);
    }

    public static void setLightStatusBar(boolean z, View view) {
        if (z) {
            view.setSystemUiVisibility(8192);
        } else {
            view.setSystemUiVisibility(view.getSystemUiVisibility() & (-8193));
        }
    }

    @TargetApi(19)
    public static void setTranslucentStatus(Window window) {
        int i2 = Build.VERSION.SDK_INT;
        if (i2 >= 21) {
            window.getDecorView().setSystemUiVisibility(1280);
            window.addFlags(Integer.MIN_VALUE);
            window.setStatusBarColor(0);
        } else if (i2 >= 19) {
            WindowManager.LayoutParams attributes = window.getAttributes();
            attributes.flags = 67108864 | attributes.flags;
            window.setAttributes(attributes);
        }
    }

    public static void showKeyboard(Context context) {
        ((InputMethodManager) context.getSystemService("input_method")).toggleSoftInput(0, 2);
    }

    public static int dp2px(float f2) {
        return dp2px(LuaApplication.getInstance(), f2);
    }
}
