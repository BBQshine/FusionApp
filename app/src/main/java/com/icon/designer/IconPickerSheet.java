package com.icon.designer;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;

/**
 * 模态底部面板（Modal Bottom Sheet）：设计器里的图标选择器。
 *
 * 内容区整体复用 {@link IconBrowserPanel}（与「图标仓库」页面同一套本地/网络浏览逻辑），
 * 本类只负责：
 *  - 抓手、标题、关闭按钮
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
    private final int hint;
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
        hint = theme.hint;

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(surface);
        // 水平留白交给 IconBrowserPanel 自己处理，这里只留上下
        root.setPadding(0, dp(12), 0, dp(12));

        // 抓手
        TextView handle = new TextView(context);
        handle.setText("━━━━━");
        handle.setTextSize(12);
        handle.setGravity(Gravity.CENTER);
        handle.setTextColor(hint);
        root.addView(handle, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));

        // 标题 + 关闭
        LinearLayout head = new LinearLayout(context);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setPadding(dp(16), dp(6), dp(16), dp(6));
        TextView title = new TextView(context);
        title.setText("添加图标");
        title.setTextSize(17);
        title.setTextColor(textColor);
        title.setLayoutParams(new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        TextView close = new TextView(context);
        close.setText("关闭");
        close.setTextSize(14);
        close.setTextColor(primary);
        close.setPadding(dp(10), dp(4), dp(4), dp(4));
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { sheet.dismiss(); }
        });
        head.addView(title);
        head.addView(close);
        root.addView(head);

        // 内容区：与「图标仓库」页面完全同一实现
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
     * 面板容器（design_bottom_sheet）自带白色圆角背景，深色模式下会从圆角处露出白边。
     * 这里只给背景 drawable 着色，保留原有圆角形状。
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
