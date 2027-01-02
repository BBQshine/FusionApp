package com.icon.designer;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.view.ContextThemeWrapper;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;

/**
 * 模态底部面板（Modal Bottom Sheet）：设计器里的图标选择器（Material 3 样式）。
 *
 * 内容区整体复用 {@link IconBrowserPanel}（与「图标仓库」页面同一套本地/网络浏览逻辑），
 * 本类只负责：
 *  - M3 拖拽把手、标题、图标关闭按钮（配色取宿主主题角色色）
 *  - 面板高度策略：默认 75% 屏高、最低 75%、上滑可全屏，仅关闭按钮/点击外部消失
 *  - 选中图标后关闭弹窗并回调
 */
public class IconPickerSheet {

    public interface OnIconPicked { void onPicked(IconEntry icon); }

    private final BottomSheetDialog sheet;
    private final Context ctx;
    private final IconBrowserPanel panel;
    private final int surface;
    private final int textColor;
    private final int textSecondary;
    private final int primary;
    private final int divider;
    private OnIconPicked callback;

    private final LinearLayout root;

    public IconPickerSheet(Context context) {
        ctx = context;
        sheet = new BottomSheetDialog(context);

        Theme theme = Theme.of(context);
        surface = theme.surface;
        textColor = theme.text;
        textSecondary = theme.textSecondary;
        primary = theme.primary;
        divider = theme.divider;

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(surface);
        // 水平留白交给 IconBrowserPanel 自己处理，这里只留上下
        root.setPadding(0, 0, 0, dp(12));

        // M3 拖拽把手
        View handle = new View(context);
        GradientDrawable handleBg = new GradientDrawable();
        handleBg.setShape(GradientDrawable.RECTANGLE);
        handleBg.setColor(divider);
        handleBg.setCornerRadius(dp(2));
        handle.setBackground(handleBg);
        LinearLayout.LayoutParams handleLp = new LinearLayout.LayoutParams(dp(32), dp(4));
        handleLp.gravity = Gravity.CENTER_HORIZONTAL;
        handleLp.topMargin = dp(10);
        handleLp.bottomMargin = dp(4);
        root.addView(handle, handleLp);

        // 标题 + 关闭
        LinearLayout head = new LinearLayout(context);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(20), 0, dp(8), 0);

        TextView title = new TextView(context);
        title.setText("选择图标");
        title.setTextSize(20);
        title.setTextColor(textColor);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        head.addView(title);

        MaterialButton close = new MaterialButton(new ContextThemeWrapper(
                context, R.style.IconDesignerOverlay_IconButton));
        close.setIconResource(R.drawable.ic_icon_library_clear_24);
        close.setIconTint(android.content.res.ColorStateList.valueOf(textSecondary));
        close.setContentDescription("关闭");
        close.setTooltipText("关闭");
        close.setInsetTop(0);
        close.setInsetBottom(0);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sheet.dismiss(); }
        });
        head.addView(close);
        root.addView(head);

        // 内容区：与「图标仓库」页面同一套本地/网络浏览逻辑
        panel = new IconBrowserPanel(context);
        panel.setOnIconClicked(new IconBrowserPanel.OnIconClicked() {
            @Override public void onIconClicked(IconEntry icon) {
                if (callback != null) callback.onPicked(icon);
                sheet.dismiss();
            }
        });
        root.addView(panel, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        sheet.setContentView(root);

        // 面板高度锁定：默认/最低 75% 屏高，不随内容变化；上滑可到全屏；仅关闭按钮/点外部消失。
        // 一、必须用 root.post 等视图 attach 到窗口后再操作 Behavior，否则内部 view 为空会闪退；
        // 二、不能调用 setOnShowListener，否则会覆盖 BottomSheetDialog 内部的初始化监听；
        // 三、root 固定 MATCH_PARENT，内容区 weight=1 填满，内容增减不改变面板高度。
        root.post(new Runnable() {
            @Override public void run() { applySheetHeight(); }
        });
    }

    public void setOnIconPicked(OnIconPicked cb) { callback = cb; }

    public void show() {
        sheet.show();
        // 兜底：dialog 显示后再强制一次高度，防止 Material 在 onStart 时用 wrap_content 覆盖
        root.post(new Runnable() {
            @Override public void run() { applySheetHeight(); }
        });
    }

    public void dismiss() { sheet.dismiss(); }

    private void applySheetHeight() {
        View parent = root.getParent() instanceof View ? (View) root.getParent() : null;
        if (parent == null) return;
        try {
            // 关键：Behavior 测量的是外层 design_bottom_sheet（parent），
            // 必须把它本身设为全高，展开态才是全屏；只改内层 root 无效。
            ViewGroup.LayoutParams plp = parent.getLayoutParams();
            if (plp != null && plp.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                plp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                parent.setLayoutParams(plp);
            }
            ViewGroup.LayoutParams rlp = root.getLayoutParams();
            if (rlp != null && rlp.height != ViewGroup.LayoutParams.MATCH_PARENT) {
                rlp.height = ViewGroup.LayoutParams.MATCH_PARENT;
                root.setLayoutParams(rlp);
            }
            BottomSheetBehavior behavior = BottomSheetBehavior.from(parent);
            int screenH = ctx.getResources().getDisplayMetrics().heightPixels;
            behavior.setPeekHeight((int) (screenH * 0.75f + 0.5f));
            behavior.setSkipCollapsed(false);
            behavior.setHideable(false);
            behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
            tintSheetBackground(parent);
        } catch (IllegalArgumentException ignored) {
            // 父视图不是 CoordinatorLayout 子 view 时跳过，保持默认行为
        }
    }

    private int dp(float v) {
        return (int) (v * ctx.getResources().getDisplayMetrics().density + 0.5f);
    }

    /**
     * 面板容器（design_bottom_sheet）自带固定底色背景，统一着色为当前主题面板色，
     * 保留原有 28dp 顶部圆角形状。
     */
    private void tintSheetBackground(View parent) {
        if (parent == null) return;
        try {
            android.graphics.drawable.Drawable bg = parent.getBackground();
            if (bg == null) {
                parent.setBackgroundColor(surface);
                return;
            }
            android.graphics.drawable.Drawable tinted = bg.mutate();
            tinted.setTint(surface);
            parent.setBackgroundDrawable(tinted);
        } catch (Throwable ignored) {
            parent.setBackgroundColor(surface);
        }
    }
}
