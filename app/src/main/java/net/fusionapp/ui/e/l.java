package net.fusionapp.ui.e;

import android.app.Activity;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;

/**
 * Shared bottom-sheet base styled like the project build-config sheet: drag
 * handle, large title row, rounded cards, accent primary button and the same
 * navigation-bar / gesture-strip handling.
 */
public class l extends BottomSheetDialog {

    Activity d;
    private View e;

    protected final int colorTextPrimary;
    protected final int colorTextSecondary;
    protected final int colorAccent;
    protected final int colorSurface;
    protected final int colorCard;
    protected final int colorOnAccent;

    public l(@NonNull Activity activity) {
        super(activity, R.style.BottomSheetDialog);
        this.d = activity;
        colorTextPrimary = resolveColor(activity, android.R.attr.textColorPrimary, Color.DKGRAY);
        colorTextSecondary = resolveColor(activity, android.R.attr.textColorSecondary, Color.GRAY);
        colorAccent = ContextCompat.getColor(activity, R.color.colorAccent);
        colorSurface = ContextCompat.getColor(activity, R.color.windowLightBackground);
        colorCard = ColorUtils.blendARGB(colorSurface, colorTextPrimary,
                ColorUtils.calculateLuminance(colorSurface) > 0.5 ? 0.055f : 0.075f);
        colorOnAccent = ColorUtils.calculateLuminance(colorAccent) > 0.5 ? Color.BLACK : Color.WHITE;
    }

    protected static int resolveColor(Context context, int attr, int fallback) {
        TypedValue value = new TypedValue();
        if (context != null && context.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(context, value.resourceId);
            }
            return value.data;
        }
        return fallback;
    }

    protected int dp(float value) {
        return Math.round(value * d.getResources().getDisplayMetrics().density);
    }

    protected GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    protected void styleButton(MaterialButton button, int background, int foreground) {
        if (button == null) {
            return;
        }
        button.setBackgroundTintList(android.content.res.ColorStateList.valueOf(background));
        button.setTextColor(foreground);
        button.setAllCaps(false);
        button.setTextSize(17.0f);
        button.setCornerRadius(dp(16));
    }

    public void a() {
        expandSheet();
    }

    @Override
    public void setContentView(int layoutResID) {
        View inflate = this.d.getLayoutInflater().inflate(layoutResID, null);
        this.e = inflate;
        super.setContentView(inflate);
    }

    @Override
    public void setContentView(View view) {
        this.e = view;
        super.setContentView(view);
    }

    @Override
    public void show() {
        super.show();
        applyNavigationBar();
        expandSheet();
    }

    protected void expandSheet() {
        try {
            View sheet = findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                behavior.setSkipCollapsed(true);
            }
        } catch (Throwable ignored) {
        }
    }

    private void applyNavigationBar() {
        Window window = getWindow();
        if (window == null) {
            return;
        }
        int navigationBarColor = colorSurface;
        if (this.e != null) {
            android.graphics.drawable.Drawable background = this.e.getBackground();
            if (background instanceof ColorDrawable) {
                navigationBarColor = ((ColorDrawable) background).getColor();
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_INSET_DECOR
                | WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams windowParams = window.getAttributes();
            windowParams.setFitInsetsTypes(0);
            windowParams.setFitInsetsSides(0);
            window.setAttributes(windowParams);
        }
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
        window.setNavigationBarColor(navigationBarColor);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.setNavigationBarContrastEnforced(false);
        }
        View decor = window.getDecorView();
        int flags = decor.getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_HIDE_NAVIGATION;
        flags |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION;
        boolean night = (d.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (night) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
        installGestureBackdrop(decor, navigationBarColor);
    }

    private void installGestureBackdrop(final View decor, final int color) {
        final String tag = "fa_sheet_gesture_backdrop";
        if (decor.findViewWithTag(tag) != null) {
            return;
        }
        decor.post(new Runnable() {
            @Override
            public void run() {
                if (decor.findViewWithTag(tag) != null) {
                    return;
                }
                WindowInsets insets = decor.getRootWindowInsets();
                int height;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    height = insets == null ? 0 : insets.getInsetsIgnoringVisibility(
                            WindowInsets.Type.navigationBars()).bottom;
                } else {
                    height = insets == null ? 0 : insets.getStableInsetBottom();
                }
                if (height <= 0) {
                    return;
                }
                View backdrop = new View(decor.getContext());
                backdrop.setTag(tag);
                backdrop.setBackgroundColor(color);
                backdrop.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
                if (decor instanceof ViewGroup) {
                    ((ViewGroup) decor).addView(backdrop, new FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT, height, Gravity.BOTTOM));
                }
            }
        });
    }
}
