package com.icon.designer;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.ContextThemeWrapper;
import androidx.coordinatorlayout.widget.CoordinatorLayout;
import androidx.core.content.FileProvider;
import androidx.core.graphics.ColorUtils;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.slider.Slider;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;

import net.fusionapp.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * 图标设计器主界面（Material 3 样式，纯 Java 代码构建，兼容 minSdk 21）。
 *
 * <p>视觉：顶栏 + 主标签（快速 / 高级）+ 实时预览 + 分组设置卡片。所有颜色取自宿主
 * Material 3 主题角色（?attr/color*），深浅色与动态取色自动跟随；控件使用
 * MaterialToolbar 同级的 IconButton / Filled・Tonal 按钮、TabLayout、FilterChip、
 * MaterialSwitch、MD3 Slider 与 MaterialCardView。</p>
 *
 * <p>功能：撤销 / 重做（50 步）、样式预设与随机配色、从相册 / 文件导入图片（位图与 SVG）、
 * 多密度 PNG 导出与分享、重置可撤销，以及原有的回传图标契约（调用方通过
 * {@code getCallingActivity() != null} 判定，回传 file:// Uri）。</p>
 */
public class IconDesignerActivity extends AppCompatActivity {

    private static final int REQ_PICK_IMAGE = 4102;
    private static final int MAX_HISTORY = 50;
    private static final int MAX_BITMAP_SIDE = 1024;

    // ==================== 主题角色色 ====================
    private int colorSurface;
    private int colorSurfaceContainerLow;
    private int colorSurfaceContainerLowest;
    private int colorOnSurface;
    private int colorOnSurfaceVariant;
    private int colorPrimary;
    private int colorOnPrimary;
    private int colorOutlineVariant;

    // ==================== 核心状态与视图引用 ====================
    private CoordinatorLayout coordinator;
    private DesignState state;
    private DesignCanvas canvas;
    private IconPickerSheet pickerSheet;

    private final List<Runnable> syncTasks = new ArrayList<>();
    private boolean syncing = false;

    private View quickPanel;
    private View advancedPanel;
    private View advMaskPanel;
    private View advIconPanel;
    private TextView iconNameView;
    private TabLayout modeTabs;
    private TabLayout advTabs;
    private MaterialButton undoButton;
    private MaterialButton redoButton;
    private MaterialButton actionButton;

    // ==================== 历史记录 ====================
    private final ArrayDeque<DesignState> undoStack = new ArrayDeque<>();
    private final ArrayDeque<DesignState> redoStack = new ArrayDeque<>();
    private DesignState sliderStartState;

    // 回传防重状态：finish() 为异步流程，连点可能导致重复 setResult
    private boolean returning = false;
    private long lastReturnAt = 0L;

    private boolean needReturn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        readThemeColors();
        applySystemBars();
        state = new DesignState();
        needReturn = getCallingActivity() != null;

        coordinator = new CoordinatorLayout(this);
        coordinator.setBackgroundColor(colorSurface);

        LinearLayout column = new LinearLayout(this);
        column.setOrientation(LinearLayout.VERTICAL);

        column.addView(buildTopBar(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        column.addView(buildModeTabs(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        column.addView(buildPreview(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        ScrollView panelScroll = new ScrollView(this);
        panelScroll.setBackgroundColor(colorSurface);
        panelScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        panelScroll.setClipToPadding(false);

        LinearLayout panelWrap = new LinearLayout(this);
        panelWrap.setOrientation(LinearLayout.VERTICAL);
        panelWrap.setPadding(dp(16), dp(12), dp(16), dp(28));

        quickPanel = buildQuickPanel();
        advancedPanel = buildAdvancedPanel();
        panelWrap.addView(quickPanel, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        panelWrap.addView(advancedPanel, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        advancedPanel.setVisibility(View.GONE);

        panelScroll.addView(panelWrap, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        column.addView(panelScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        coordinator.addView(column, new CoordinatorLayout.LayoutParams(
                CoordinatorLayout.LayoutParams.MATCH_PARENT,
                CoordinatorLayout.LayoutParams.MATCH_PARENT));
        setContentView(coordinator);

        switchMode(true);
        loadIntentImage();
        updateIconName();
        updateHistoryUi();
    }

    @Override
    protected void onDestroy() {
        if (pickerSheet != null) {
            try {
                pickerSheet.dismiss();
            } catch (Throwable ignored) {
            }
            pickerSheet = null;
        }
        super.onDestroy();
    }

    // ==================== 主题与系统栏 ====================

    private void readThemeColors() {
        colorSurface = attrColor(com.google.android.material.R.attr.colorSurface, 0xFFFBF8FF);
        colorSurfaceContainerLow = attrColor(
                com.google.android.material.R.attr.colorSurfaceContainerLow, 0xFFF5F2FA);
        colorSurfaceContainerLowest = attrColor(
                com.google.android.material.R.attr.colorSurfaceContainerLowest, 0xFFFFFFFF);
        colorOnSurface = attrColor(
                com.google.android.material.R.attr.colorOnSurface, 0xFF1B1B21);
        colorOnSurfaceVariant = attrColor(
                com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF45464F);
        colorPrimary = attrColor(androidx.appcompat.R.attr.colorPrimary, 0xFF3F5FCC);
        colorOnPrimary = attrColor(
                com.google.android.material.R.attr.colorOnPrimary, 0xFFFFFFFF);
        colorOutlineVariant = attrColor(
                com.google.android.material.R.attr.colorOutlineVariant, 0xFFC5C6D0);
    }

    private int attrColor(int attr, int fallback) {
        try {
            return MaterialColors.getColor(this, attr, fallback);
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private void applySystemBars() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(colorSurface));
        w.setStatusBarColor(colorSurface);
        w.setNavigationBarColor(colorSurface);
        boolean light = ColorUtils.calculateLuminance(colorSurface) > 0.5;
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(w, w.getDecorView());
        controller.setAppearanceLightStatusBars(light);
        controller.setAppearanceLightNavigationBars(light);
    }

    // ==================== 顶栏 ====================

    private View buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(colorSurface);
        bar.setPadding(dp(4), 0, dp(12), 0);
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(64)));

        bar.addView(iconButton(R.drawable.ic_designer_back_24, "返回",
                colorOnSurface, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        finish();
                    }
                }));

        TextView title = new TextView(this);
        title.setText(R.string.title_icon_designer);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        title.setTextColor(colorOnSurface);
        title.setSingleLine(true);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(dp(4), 0, dp(4), 0);
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(title);

        undoButton = iconButton(R.drawable.ic_designer_undo_24, "撤销",
                colorOnSurfaceVariant, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        undo();
                    }
                });
        redoButton = iconButton(R.drawable.ic_designer_redo_24, "重做",
                colorOnSurfaceVariant, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        redo();
                    }
                });
        bar.addView(undoButton);
        bar.addView(redoButton);

        actionButton = new MaterialButton(this);
        actionButton.setText(needReturn ? "保存" : "导出");
        actionButton.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        actionButton.setInsetTop(0);
        actionButton.setInsetBottom(0);
        actionButton.setMinWidth(0);
        actionButton.setMinimumWidth(0);
        actionButton.setPadding(dp(18), 0, dp(18), 0);
        actionButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (needReturn) {
                    // 点击后立即禁用按钮，配合 returnResult() 内部防重做双保险
                    v.setEnabled(false);
                    returnResult();
                } else {
                    exportDensities();
                }
            }
        });
        LinearLayout.LayoutParams abLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        abLp.setMargins(dp(4), 0, 0, 0);
        actionButton.setLayoutParams(abLp);
        bar.addView(actionButton);

        return bar;
    }

    private MaterialButton iconButton(int iconRes, String desc, int tint,
                                      View.OnClickListener listener) {
        Context themed = new ContextThemeWrapper(this, R.style.IconDesignerOverlay_IconButton);
        MaterialButton button = new MaterialButton(themed);
        button.setIconResource(iconRes);
        button.setIconTint(iconStateTint(tint));
        button.setContentDescription(desc);
        button.setTooltipText(desc);
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setOnClickListener(listener);
        return button;
    }

    private ColorStateList iconStateTint(int color) {
        int[][] states = new int[][]{
                new int[]{-android.R.attr.state_enabled},
                new int[]{}
        };
        int[] colors = new int[]{
                ColorUtils.setAlphaComponent(color, 96),
                color
        };
        return new ColorStateList(states, colors);
    }

    private MaterialButton tonalButton(String text, View.OnClickListener listener) {
        Context themed = new ContextThemeWrapper(this, R.style.IconDesignerOverlay_TonalButton);
        MaterialButton button = new MaterialButton(themed);
        button.setText(text);
        button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        button.setInsetTop(0);
        button.setInsetBottom(0);
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setPadding(dp(16), 0, dp(16), 0);
        button.setOnClickListener(listener);
        return button;
    }

    // ==================== 主模式 Tab（快速 / 高级） ====================

    private View buildModeTabs() {
        modeTabs = new TabLayout(this);
        modeTabs.setBackgroundColor(colorSurface);
        modeTabs.setTabMode(TabLayout.MODE_FIXED);
        modeTabs.setTabGravity(TabLayout.GRAVITY_FILL);
        modeTabs.addTab(modeTabs.newTab().setText("快速"));
        modeTabs.addTab(modeTabs.newTab().setText("高级"));
        modeTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switchMode(tab.getPosition() == 0);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        return modeTabs;
    }

    private void switchMode(boolean quick) {
        quickPanel.setVisibility(quick ? View.VISIBLE : View.GONE);
        advancedPanel.setVisibility(quick ? View.GONE : View.VISIBLE);
        int want = quick ? 0 : 1;
        if (modeTabs != null && modeTabs.getSelectedTabPosition() != want) {
            TabLayout.Tab tab = modeTabs.getTabAt(want);
            if (tab != null) {
                tab.select();
            }
        }
    }

    // ==================== 预览区 ====================

    private View buildPreview() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(colorSurface);
        box.setPadding(dp(16), dp(4), dp(16), dp(8));
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(colorSurfaceContainerLowest);
        card.setRadius(dp(28));
        card.setCardElevation(0);
        card.setStrokeWidth(dp(1));
        card.setStrokeColor(colorOutlineVariant);
        card.setClipToOutline(true);

        canvas = new DesignCanvas(this, state);
        canvas.setContentDescription("图标预览");
        card.addView(canvas, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(dp(156), dp(156));
        box.addView(card, cardLp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(0, dp(8), 0, 0);

        iconNameView = new TextView(this);
        iconNameView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        iconNameView.setTextColor(colorOnSurfaceVariant);
        iconNameView.setText("未选择图标");
        iconNameView.setSingleLine(true);
        iconNameView.setEllipsize(TextUtils.TruncateAt.END);
        iconNameView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        info.addView(iconNameView);

        MaterialButton pick = tonalButton("选择图标", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPicker();
            }
        });
        info.addView(pick);

        MaterialButton resetBtn = iconButton(R.drawable.ic_designer_restore_24, "重置",
                colorOnSurfaceVariant, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        resetDesign();
                    }
                });
        LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        rLp.setMargins(dp(4), 0, 0, 0);
        resetBtn.setLayoutParams(rLp);
        info.addView(resetBtn);

        MaterialButton importBtn = iconButton(R.drawable.ic_designer_image_24, "导入图片",
                colorOnSurfaceVariant, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickImage();
                    }
                });
        LinearLayout.LayoutParams imLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        imLp.setMargins(dp(4), 0, 0, 0);
        importBtn.setLayoutParams(imLp);
        info.addView(importBtn);

        box.addView(info, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        return box;
    }

    private void updateIconName() {
        if (iconNameView == null) return;
        String name;
        if (state.icon != null) {
            name = state.icon.name;
        } else if (state.inputBitmap != null) {
            name = "外部图片";
        } else {
            name = "未选择图标";
        }
        iconNameView.setText(name);
    }

    // ==================== 快速面板 ====================

    private View buildQuickPanel() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        // 样式预设
        LinearLayout presetCard = groupCard("样式预设");
        HorizontalScrollView presetScroll = new HorizontalScrollView(this);
        presetScroll.setHorizontalScrollBarEnabled(false);
        presetScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        presetScroll.setClipToPadding(false);
        LinearLayout presetRow = new LinearLayout(this);
        presetRow.setOrientation(LinearLayout.HORIZONTAL);
        presetRow.setPadding(0, dp(2), 0, dp(4));

        for (final Preset p : presets()) {
            Chip chip = new Chip(this);
            chip.setText(p.label);
            chip.setContentDescription("应用预设：" + p.label);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    applyPreset(p);
                }
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            clp.setMargins(0, 0, dp(8), 0);
            presetRow.addView(chip, clp);
        }

        Chip randomChip = new Chip(this);
        randomChip.setText("随机配色");
        randomChip.setContentDescription("随机生成一组配色");
        randomChip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                applyRandomPreset();
            }
        });
        presetRow.addView(randomChip);

        presetScroll.addView(presetRow);
        presetCard.addView(presetScroll, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        wrap.addView(presetCard, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        // 背景
        LinearLayout bgGroup = groupCard("背景");
        bgGroup.addView(colorRow("背景颜色 / 透明度", new IntGetter() {
            @Override
            public int get() {
                return state.maskBgColor;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.maskBgColor = c;
                state.maskGradient = false;
            }
        }));
        bgGroup.addView(sliderRow("背景圆角", 0, 100, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.maskCorner * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskCorner = v / 100f;
            }
        }, "%"));
        wrap.addView(bgGroup, cardLp());

        // 图标
        LinearLayout iconGroup = groupCard("图标");
        iconGroup.addView(colorRow("图标颜色 / 透明度", new IntGetter() {
            @Override
            public int get() {
                return state.iconColor;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.iconColor = c;
                state.iconGradient = false;
            }
        }));
        iconGroup.addView(sliderRow("图标大小", 20, 80, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.iconScale * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconScale = DesignState.clampScale(v / 100f);
            }
        }, "%"));
        iconGroup.addView(switchRow("图标阴影", new BoolGetter() {
            @Override
            public boolean get() {
                return state.shadowEnabled;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.shadowEnabled = b;
            }
        }));
        iconGroup.addView(switchRow("长阴影", new BoolGetter() {
            @Override
            public boolean get() {
                return state.longShadowEnabled;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.longShadowEnabled = b;
            }
        }));
        wrap.addView(iconGroup, cardLp());

        return wrap;
    }

    // ==================== 高级面板 ====================

    private View buildAdvancedPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        advTabs = new TabLayout(this);
        advTabs.setBackgroundColor(colorSurface);
        advTabs.setTabMode(TabLayout.MODE_FIXED);
        advTabs.setTabGravity(TabLayout.GRAVITY_FILL);
        advTabs.addTab(advTabs.newTab().setText("蒙版"));
        advTabs.addTab(advTabs.newTab().setText("图标"));
        advTabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                switchTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        root.addView(advTabs, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        advMaskPanel = buildAdvMaskPanel();
        advIconPanel = buildAdvIconPanel();
        root.addView(advMaskPanel, cardLp());
        root.addView(advIconPanel, cardLp());
        advIconPanel.setVisibility(View.GONE);
        switchTab(0);
        return root;
    }

    private void switchTab(int index) {
        advMaskPanel.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        advIconPanel.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
    }

    private View buildAdvMaskPanel() {
        LinearLayout g = groupCard("蒙版背景");
        g.addView(switchRow("显示蒙版", new BoolGetter() {
            @Override
            public boolean get() {
                return state.maskEnabled;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.maskEnabled = b;
            }
        }));
        g.addView(switchRow("使用渐变", new BoolGetter() {
            @Override
            public boolean get() {
                return state.maskGradient;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.maskGradient = b;
            }
        }));
        g.addView(segmentRow("渐变方式", new IntGetter() {
            @Override
            public int get() {
                return state.maskGradientType;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskGradientType = v;
            }
        }, new String[]{"线性", "径向"}));
        g.addView(colorRow("背景颜色", new IntGetter() {
            @Override
            public int get() {
                return state.maskBgColor;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.maskBgColor = c;
            }
        }));
        g.addView(colorRow("渐变终点色", new IntGetter() {
            @Override
            public int get() {
                return state.maskBgColorEnd;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.maskBgColorEnd = c;
                state.maskGradient = true;
            }
        }));
        g.addView(sliderRow("渐变角度", 0, 180, new IntGetter() {
            @Override
            public int get() {
                return state.maskGradientAngle;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskGradientAngle = v;
            }
        }, "°"));
        g.addView(sliderRow("透明度", 0, 255, new IntGetter() {
            @Override
            public int get() {
                return state.maskAlpha;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskAlpha = v;
            }
        }, ""));
        g.addView(sliderRow("圆角", 0, 100, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.maskCorner * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskCorner = v / 100f;
            }
        }, "%"));
        g.addView(sliderRow("蒙版内缩", 0, 30, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.maskInset * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.maskInset = v / 100f;
            }
        }, "%"));
        return g;
    }

    private View buildAdvIconPanel() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

        LinearLayout colorGroup = groupCard("颜色与渐变");
        colorGroup.addView(colorRow("图标颜色", new IntGetter() {
            @Override
            public int get() {
                return state.iconColor;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.iconColor = c;
                state.iconGradient = false;
            }
        }));
        colorGroup.addView(colorRow("渐变终点色", new IntGetter() {
            @Override
            public int get() {
                return state.iconColorEnd;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.iconColorEnd = c;
                state.iconGradient = true;
            }
        }));
        colorGroup.addView(switchRow("使用渐变", new BoolGetter() {
            @Override
            public boolean get() {
                return state.iconGradient;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.iconGradient = b;
            }
        }));
        colorGroup.addView(segmentRow("渐变方式", new IntGetter() {
            @Override
            public int get() {
                return state.iconGradientType;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconGradientType = v;
            }
        }, new String[]{"线性", "径向"}));
        colorGroup.addView(sliderRow("渐变角度", 0, 180, new IntGetter() {
            @Override
            public int get() {
                return state.iconGradientAngle;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconGradientAngle = v;
            }
        }, "°"));
        wrap.addView(colorGroup, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        LinearLayout transformGroup = groupCard("变换");
        transformGroup.addView(sliderRow("图标大小", 20, 80, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.iconScale * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconScale = DesignState.clampScale(v / 100f);
            }
        }, "%"));
        transformGroup.addView(sliderRow("旋转", -180, 180, new IntGetter() {
            @Override
            public int get() {
                return (int) state.iconRotation;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconRotation = v;
            }
        }, "°"));
        transformGroup.addView(sliderRow("水平偏移", -60, 60, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.iconOffsetX * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconOffsetX = v / 100f;
            }
        }, "%"));
        transformGroup.addView(sliderRow("垂直偏移", -60, 60, new IntGetter() {
            @Override
            public int get() {
                return (int) (state.iconOffsetY * 100);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconOffsetY = v / 100f;
            }
        }, "%"));
        transformGroup.addView(sliderRow("透明度", 0, 255, new IntGetter() {
            @Override
            public int get() {
                return state.iconAlpha;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.iconAlpha = v;
            }
        }, ""));
        wrap.addView(transformGroup, cardLp());

        LinearLayout shadowGroup = groupCard("阴影");
        shadowGroup.addView(switchRow("启用阴影", new BoolGetter() {
            @Override
            public boolean get() {
                return state.shadowEnabled;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.shadowEnabled = b;
            }
        }));
        shadowGroup.addView(colorRow("阴影颜色", new IntGetter() {
            @Override
            public int get() {
                return state.shadowColor;
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.shadowColor = c;
                state.shadowEnabled = true;
            }
        }));
        shadowGroup.addView(sliderRow("阴影半径", 0, 60, new IntGetter() {
            @Override
            public int get() {
                return (int) state.shadowRadius;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.shadowRadius = v;
            }
        }, ""));
        shadowGroup.addView(sliderRow("阴影偏移X", -30, 30, new IntGetter() {
            @Override
            public int get() {
                return (int) state.shadowDx;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.shadowDx = v;
            }
        }, ""));
        shadowGroup.addView(sliderRow("阴影偏移Y", -30, 30, new IntGetter() {
            @Override
            public int get() {
                return (int) state.shadowDy;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.shadowDy = v;
            }
        }, ""));
        wrap.addView(shadowGroup, cardLp());

        // ---- 长阴影（按图标轮廓挤出的斜向长投影） ----
        LinearLayout longShadowGroup = groupCard("长阴影");
        longShadowGroup.addView(switchRow("启用长阴影", new BoolGetter() {
            @Override
            public boolean get() {
                return state.longShadowEnabled;
            }
        }, new BoolCb() {
            @Override
            public void onBool(boolean b) {
                state.longShadowEnabled = b;
            }
        }));
        longShadowGroup.addView(segmentRow("方向", new IntGetter() {
            @Override
            public int get() {
                return directionIndexFor(state.longShadowAngle);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowAngle = DIRECTION_ANGLES[
                        Math.max(0, Math.min(DIRECTION_ANGLES.length - 1, v))];
            }
        }, new String[]{"右下", "左下", "右上", "左上"}));
        longShadowGroup.addView(sliderRow("角度", -180, 180, new IntGetter() {
            @Override
            public int get() {
                return Math.round(state.longShadowAngle);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowAngle = v;
            }
        }, "°"));
        longShadowGroup.addView(sliderRow("长度", 0, 100, new IntGetter() {
            @Override
            public int get() {
                return Math.round(state.longShadowLength * 100f);
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowLength = v / 100f;
            }
        }, "%"));
        longShadowGroup.addView(colorRow("阴影颜色", new IntGetter() {
            @Override
            public int get() {
                return state.longShadowColor;
            }
        }, new IntGetter() {
            @Override
            public int get() {
                return DesignState.withAlpha(state.longShadowColor,
                        Math.max(0, Math.min(255, state.longShadowAlpha)));
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.longShadowColor = 0xFF000000 | (c & 0x00FFFFFF);
            }
        }));
        longShadowGroup.addView(sliderRow("阴影透明度", 0, 255, new IntGetter() {
            @Override
            public int get() {
                return state.longShadowAlpha;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowAlpha = v;
            }
        }, ""));
        longShadowGroup.addView(segmentRow("阴影样式", new IntGetter() {
            @Override
            public int get() {
                return state.longShadowGradient ? 1 : 0;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowGradient = v == 1;
            }
        }, new String[]{"纯色", "渐变"}));
        longShadowGroup.addView(colorRow("渐变终点色", new IntGetter() {
            @Override
            public int get() {
                return state.longShadowColorEnd;
            }
        }, new IntGetter() {
            @Override
            public int get() {
                return DesignState.withAlpha(state.longShadowColorEnd,
                        Math.max(0, Math.min(255, state.longShadowAlpha)));
            }
        }, new ColorCb() {
            @Override
            public void onColor(int c) {
                state.longShadowColorEnd = 0xFF000000 | (c & 0x00FFFFFF);
                state.longShadowGradient = true;
            }
        }));
        longShadowGroup.addView(segmentRow("裁切范围", new IntGetter() {
            @Override
            public int get() {
                return state.longShadowClip;
            }
        }, new IntCb() {
            @Override
            public void onInt(int v) {
                state.longShadowClip = v;
            }
        }, new String[]{"蒙版", "画布"}));
        longShadowGroup.addView(resetLongShadowRow());
        wrap.addView(longShadowGroup, cardLp());

        return wrap;
    }

    // ==================== 长阴影辅助 ====================

    /** 方向预设：右下 / 左下 / 右上 / 左上（0°=右，90°=下） */
    private static final float[] DIRECTION_ANGLES = {45f, 135f, -45f, -135f};

    private static int directionIndexFor(float angle) {
        float norm = angle;
        while (norm > 180f) norm -= 360f;
        while (norm <= -180f) norm += 360f;
        int best = 0;
        float bestDiff = Float.MAX_VALUE;
        for (int i = 0; i < DIRECTION_ANGLES.length; i++) {
            float diff = Math.abs(norm - DIRECTION_ANGLES[i]);
            if (diff > 180f) diff = 360f - diff;
            if (diff < bestDiff) {
                bestDiff = diff;
                best = i;
            }
        }
        return best;
    }

    private View resetLongShadowRow() {
        LinearLayout row = settingRow();
        MaterialButton reset = tonalButton("复位长阴影参数", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetLongShadow();
            }
        });
        row.addView(reset);
        return row;
    }

    /** 只复位长阴影参数（保留启用开关），可撤销 */
    private void resetLongShadow() {
        DesignState before = state.copy();
        state.resetLongShadow();
        if (!before.sameAs(state)) {
            pushUndo(before);
        }
        syncAll();
        Snackbar.make(coordinator, "已复位长阴影参数", Snackbar.LENGTH_LONG)
                .setAction("撤销", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        undo();
                    }
                })
                .show();
    }

    // ==================== 数据驱动控件工厂 ====================

    private interface IntGetter {
        int get();
    }

    private interface BoolGetter {
        boolean get();
    }

    private interface ColorCb {
        void onColor(int c);
    }

    private interface BoolCb {
        void onBool(boolean b);
    }

    private interface IntCb {
        void onInt(int v);
    }

    /** 触发预览画布重绘 */
    private void apply() {
        if (canvas != null) {
            canvas.refresh();
        }
    }

    /** 将所有已注册控件刷新到当前 {@link DesignState} 值 */
    private void syncAll() {
        syncing = true;
        try {
            for (Runnable r : syncTasks) {
                r.run();
            }
        } finally {
            syncing = false;
        }
        apply();
    }

    /** 执行一次离散修改：记录历史、应用变更并同步全部控件 */
    private void mutate(Runnable change) {
        DesignState before = state.copy();
        change.run();
        if (!before.sameAs(state)) {
            pushUndo(before);
        }
        syncAll();
        updateIconName();
    }

    /** 圆角分组卡片容器，返回内容区 LinearLayout 以便追加设置行 */
    private LinearLayout groupCard(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setShape(GradientDrawable.RECTANGLE);
        bg.setColor(colorSurfaceContainerLow);
        bg.setCornerRadius(dp(20));
        card.setBackground(bg);
        card.setPadding(dp(16), dp(14), dp(16), dp(10));

        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        label.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        label.setTextColor(colorOnSurfaceVariant);
        label.setPadding(0, 0, 0, dp(4));
        card.addView(label);
        return card;
    }

    private LinearLayout.LayoutParams cardLp() {
        LinearLayout.LayoutParams lp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(12);
        return lp;
    }

    /** 颜色设置行：点击弹出取色器，右侧显示当前色块 */
    private View colorRow(String label, final IntGetter getter, final ColorCb cb) {
        return colorRow(label, getter, getter, cb);
    }

    /**
     * 颜色设置行（可单独指定色块显示颜色）：取色器用 getter 初始色，
     * 色块用 display 显示（例如长阴影色需要叠加当前透明度）。
     */
    private View colorRow(String label, final IntGetter getter,
                          final IntGetter display, final ColorCb cb) {
        LinearLayout row = settingRow();
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setTextColor(colorOnSurface);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        final FrameLayout box = new FrameLayout(this);
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(44), dp(44)));
        int[] ripple = new int[]{android.R.attr.selectableItemBackgroundBorderless};
        TypedValue rippleValue = new TypedValue();
        if (getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,
                rippleValue, true)) {
            box.setBackgroundResource(rippleValue.resourceId);
        }
        box.setContentDescription("选择" + label);

        final View swatch = new View(this);
        FrameLayout.LayoutParams swLp = new FrameLayout.LayoutParams(dp(32), dp(32));
        swLp.gravity = Gravity.CENTER;
        swatch.setLayoutParams(swLp);
        swatch.setBackgroundDrawable(swatchDrawable(display.get()));
        box.addView(swatch);
        box.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ColorPickerDialog dlg = new ColorPickerDialog(
                        IconDesignerActivity.this, getter.get());
                dlg.setOnColorPicked(new ColorPickerDialog.OnColorPicked() {
                    @Override
                    public void onPicked(final int c) {
                        mutate(new Runnable() {
                            @Override
                            public void run() {
                                cb.onColor(c);
                            }
                        });
                    }
                });
                dlg.show();
            }
        });
        row.addView(box);

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                swatch.setBackgroundDrawable(swatchDrawable(display.get()));
            }
        });
        return row;
    }

    /** 开关设置行：使用官方 MaterialSwitch，由当前 M3 主题角色自动着色。 */
    private View switchRow(String label, final BoolGetter getter, final BoolCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        labelView.setTextColor(colorOnSurface);
        row.addView(labelView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final MaterialSwitch sw = new MaterialSwitch(this);
        sw.setContentDescription(label);
        row.addView(sw, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, final boolean isChecked) {
                if (syncing) return;
                mutate(new Runnable() {
                    @Override
                    public void run() {
                        cb.onBool(isChecked);
                    }
                });
            }
        });

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                boolean want = getter.get();
                if (sw.isChecked() != want) {
                    sw.setChecked(want);
                }
            }
        });
        row.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
        return row;
    }

    /** 滑块设置行：左侧参数名、右侧当前值，下方为 MD3 Slider */
    private View sliderRow(final String label, final int min, final int max,
                           final IntGetter getter, final IntCb cb, final String suffix) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(8), 0, dp(2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(this);
        nameTv.setText(label);
        nameTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        nameTv.setTextColor(colorOnSurface);
        nameTv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(nameTv);

        final TextView valTv = new TextView(this);
        valTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        valTv.setTextColor(colorOnSurfaceVariant);
        header.addView(valTv);

        box.addView(header, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        final Slider slider = new Slider(this);
        slider.setValueFrom(min);
        slider.setValueTo(max);
        slider.setStepSize(1f);
        slider.setTickVisible(false);
        final int start = clamp(getter.get(), min, max);
        slider.setValue(start);
        valTv.setText(start + suffix);
        slider.setContentDescription(label);
        slider.setLabelFormatter(new com.google.android.material.slider.LabelFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return Math.round(value) + suffix;
            }
        });
        LinearLayout.LayoutParams sbLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = dp(2);
        box.addView(slider, sbLp);

        slider.addOnChangeListener(new Slider.OnChangeListener() {
            @Override
            public void onValueChange(Slider s, float value, boolean fromUser) {
                int v = Math.round(value);
                valTv.setText(v + suffix);
                if (fromUser && !syncing) {
                    cb.onInt(v);
                    apply();
                }
            }
        });
        slider.addOnSliderTouchListener(new Slider.OnSliderTouchListener() {
            @Override
            public void onStartTrackingTouch(Slider s) {
                sliderStartState = state.copy();
            }

            @Override
            public void onStopTrackingTouch(Slider s) {
                if (sliderStartState != null && !state.sameAs(sliderStartState)) {
                    pushUndo(sliderStartState);
                }
                sliderStartState = null;
            }
        });

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                int want = clamp(getter.get(), min, max);
                valTv.setText(want + suffix);
                if (Math.round(slider.getValue()) != want) {
                    slider.setValue(want);
                }
            }
        });
        return box;
    }

    /** 多选项分段设置行（MD3 FilterChip 单选） */
    private View segmentRow(String label, final IntGetter getter,
                            final IntCb cb, final String[] options) {
        LinearLayout row = settingRow();
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        tv.setTextColor(colorOnSurface);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        final ChipGroup group = new ChipGroup(this);
        group.setSingleSelection(true);
        group.setSelectionRequired(true);
        final Chip[] chips = new Chip[options.length];
        for (int i = 0; i < options.length; i++) {
            Chip chip = new Chip(new ContextThemeWrapper(
                    this, R.style.IconDesignerOverlay_FilterChip));
            chip.setId(View.generateViewId());
            chip.setText(options[i]);
            chip.setCheckable(true);
            chips[i] = chip;
            group.addView(chip);
        }
        final int initial = clamp(getter.get(), 0, options.length - 1);
        group.check(chips[initial].getId());
        group.setOnCheckedStateChangeListener(new ChipGroup.OnCheckedStateChangeListener() {
            @Override
            public void onCheckedChanged(ChipGroup g, List<Integer> checkedIds) {
                if (syncing || checkedIds == null || checkedIds.isEmpty()) return;
                final int checkedId = checkedIds.get(0);
                int index = -1;
                for (int i = 0; i < chips.length; i++) {
                    if (chips[i].getId() == checkedId) {
                        index = i;
                        break;
                    }
                }
                if (index < 0) return;
                final int value = index;
                mutate(new Runnable() {
                    @Override
                    public void run() {
                        cb.onInt(value);
                    }
                });
            }
        });
        row.addView(group);

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                int want = clamp(getter.get(), 0, options.length - 1);
                if (!chips[want].isChecked()) {
                    group.check(chips[want].getId());
                }
            }
        });
        return row;
    }

    /** 通用设置行容器 */
    private LinearLayout settingRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));
        return row;
    }

    /**
     * 色块预览背景：含透明通道时叠加棋盘格底纹，便于区分全透明与实色。
     */
    private Drawable swatchDrawable(final int color) {
        final int alpha = Color.alpha(color);
        final GradientDrawable colorLayer = new GradientDrawable();
        colorLayer.setShape(GradientDrawable.RECTANGLE);
        colorLayer.setColor(color);
        colorLayer.setCornerRadius(dp(10));
        colorLayer.setStroke(dp(1), colorOutlineVariant);
        if (alpha >= 255) {
            return colorLayer;
        }
        final int cell = dp(5);
        final boolean night = ColorUtils.calculateLuminance(colorSurface) < 0.5;
        final int lightCell = night ? 0xFF3A3A3A : 0xFFEAEAEA;
        final int darkCell = night ? 0xFF242424 : 0xFFCFCFCF;
        final int radius = dp(10);
        return new Drawable() {
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

            @Override
            public void draw(Canvas c) {
                int save = c.save();
                Path clip = new Path();
                clip.addRoundRect(0, 0, getBounds().width(), getBounds().height(),
                        radius, radius, Path.Direction.CW);
                c.clipPath(clip);

                for (int y = 0; y < getBounds().height(); y += cell) {
                    for (int x = 0; x < getBounds().width(); x += cell) {
                        boolean even = ((x / cell) + (y / cell)) % 2 == 0;
                        paint.setColor(even ? lightCell : darkCell);
                        c.drawRect(x, y, x + cell, y + cell, paint);
                    }
                }
                c.restore();
                colorLayer.setBounds(getBounds());
                colorLayer.draw(c);
            }

            @Override
            public void setAlpha(int a) {
                colorLayer.setAlpha(a);
            }

            @Override
            public void setColorFilter(android.graphics.ColorFilter cf) {
                colorLayer.setColorFilter(cf);
            }

            @Override
            public int getOpacity() {
                return PixelFormat.TRANSLUCENT;
            }
        };
    }

    private LinearLayout.LayoutParams lpMatch(int h) {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    // ==================== 历史记录（撤销 / 重做） ====================

    private void pushUndo(DesignState snapshot) {
        if (snapshot == null) return;
        undoStack.push(snapshot);
        while (undoStack.size() > MAX_HISTORY) {
            undoStack.removeLast();
        }
        redoStack.clear();
        updateHistoryUi();
    }

    private void updateHistoryUi() {
        if (undoButton != null) undoButton.setEnabled(!undoStack.isEmpty());
        if (redoButton != null) redoButton.setEnabled(!redoStack.isEmpty());
    }

    private void undo() {
        if (undoStack.isEmpty()) return;
        redoStack.push(state.copy());
        while (redoStack.size() > MAX_HISTORY) {
            redoStack.removeLast();
        }
        state.copyFrom(undoStack.pop());
        afterHistoryRestore();
    }

    private void redo() {
        if (redoStack.isEmpty()) return;
        undoStack.push(state.copy());
        while (undoStack.size() > MAX_HISTORY) {
            undoStack.removeLast();
        }
        state.copyFrom(redoStack.pop());
        afterHistoryRestore();
    }

    private void afterHistoryRestore() {
        syncAll();
        updateIconName();
        updateHistoryUi();
    }

    /** 重置当前设计参数并刷新全部控件，可通过 Snackbar 撤销 */
    private void resetDesign() {
        DesignState before = state.copy();
        state.reset();
        if (!before.sameAs(state)) {
            pushUndo(before);
        }
        syncAll();
        updateIconName();
        Snackbar.make(coordinator, "已恢复默认样式", Snackbar.LENGTH_LONG)
                .setAction("撤销", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        undo();
                    }
                })
                .show();
    }

    // ==================== 样式预设 ====================

    private static final class Preset {
        final String label;
        final int bgStart;
        final int bgEnd;
        final boolean bgGradient;
        final int bgAngle;
        final float corner;
        final int iconStart;
        final int iconEnd;
        final boolean iconGradient;
        final int iconAngle;
        final float iconScale;
        final boolean shadow;
        final boolean longShadow;

        Preset(String label, int bgStart, int bgEnd, boolean bgGradient, int bgAngle,
               float corner, int iconStart, int iconEnd, boolean iconGradient,
               int iconAngle, float iconScale, boolean shadow) {
            this(label, bgStart, bgEnd, bgGradient, bgAngle, corner, iconStart,
                    iconEnd, iconGradient, iconAngle, iconScale, shadow, false);
        }

        Preset(String label, int bgStart, int bgEnd, boolean bgGradient, int bgAngle,
               float corner, int iconStart, int iconEnd, boolean iconGradient,
               int iconAngle, float iconScale, boolean shadow, boolean longShadow) {
            this.label = label;
            this.bgStart = bgStart;
            this.bgEnd = bgEnd;
            this.bgGradient = bgGradient;
            this.bgAngle = bgAngle;
            this.corner = corner;
            this.iconStart = iconStart;
            this.iconEnd = iconEnd;
            this.iconGradient = iconGradient;
            this.iconAngle = iconAngle;
            this.iconScale = iconScale;
            this.shadow = shadow;
            this.longShadow = longShadow;
        }
    }

    private static List<Preset> presets() {
        List<Preset> list = new ArrayList<>();
        list.add(new Preset("默认", 0xFF3F51B5, 0xFF009688, false, 0, 0.22f,
                0xFFFFFFFF, 0xFFFFFFFF, false, 90, 0.50f, false));
        list.add(new Preset("圆形", 0xFF6750A4, 0xFF6750A4, false, 0, 1.0f,
                0xFFFFFFFF, 0xFFFFFFFF, false, 90, 0.50f, false));
        list.add(new Preset("圆角", 0xFF006A6A, 0xFF006A6A, false, 0, 0.24f,
                0xFFFFFFFF, 0xFFFFFFFF, false, 90, 0.50f, false));
        list.add(new Preset("渐变", 0xFF6750A4, 0xFF00A3A3, true, 45, 0.45f,
                0xFFFFFFFF, 0xFFFFFFFF, false, 90, 0.50f, false));
        list.add(new Preset("日落", 0xFFFF7043, 0xFFEC407A, true, 90, 0.30f,
                0xFFFFFFFF, 0xFFFFFFFF, false, 90, 0.50f, false));
        list.add(new Preset("薄荷", 0xFF00BFA5, 0xFF80CBC4, true, 135, 0.50f,
                0xFF00332F, 0xFF00332F, false, 90, 0.50f, false));
        list.add(new Preset("极夜", 0xFF1C1B1F, 0xFF1C1B1F, false, 0, 0.28f,
                0xFFD0BCFF, 0xFFD0BCFF, false, 90, 0.50f, false));
        list.add(new Preset("霓虹", 0xFF2D0C57, 0xFF0C1E57, true, 135, 0.40f,
                0xFF00E5FF, 0xFF00E5FF, false, 90, 0.50f, false));
        list.add(new Preset("长阴影", 0xFFFFFFFF, 0xFFFFFFFF, false, 0, 0.34f,
                0xFF1E88E5, 0xFF1E88E5, false, 90, 0.50f, false, true));
        return list;
    }

    private void applyPreset(final Preset p) {
        mutate(new Runnable() {
            @Override
            public void run() {
                state.maskEnabled = true;
                state.maskBgColor = p.bgStart;
                state.maskBgColorEnd = p.bgEnd;
                state.maskGradient = p.bgGradient;
                state.maskGradientType = 0;
                state.maskGradientAngle = p.bgAngle;
                state.maskAlpha = 255;
                state.maskCorner = p.corner;
                state.maskInset = 0f;
                state.iconColor = p.iconStart;
                state.iconColorEnd = p.iconEnd;
                state.iconGradient = p.iconGradient;
                state.iconGradientType = 0;
                state.iconGradientAngle = p.iconAngle;
                state.iconAlpha = 255;
                state.iconScale = p.iconScale;
                state.iconRotation = 0f;
                state.iconOffsetX = 0f;
                state.iconOffsetY = 0f;
                state.shadowEnabled = p.shadow;
                state.longShadowEnabled = p.longShadow;
                state.longShadowAngle = 45f;
                state.longShadowLength = 0.62f;
                state.longShadowColor = 0xFF000000;
                state.longShadowColorEnd = 0xFF000000;
                state.longShadowGradient = false;
                state.longShadowAlpha = 55;
                state.longShadowClip = 0;
            }
        });
    }

    private void applyRandomPreset() {
        Random rnd = new Random();
        float hue = rnd.nextFloat() * 360f;
        int bgStart = Color.HSVToColor(new float[]{
                hue, 0.58f + rnd.nextFloat() * 0.18f, 0.62f + rnd.nextFloat() * 0.16f});
        float hue2 = (hue + 30f + rnd.nextFloat() * 60f) % 360f;
        int bgEnd = Color.HSVToColor(new float[]{
                hue2, 0.55f + rnd.nextFloat() * 0.20f, 0.55f + rnd.nextFloat() * 0.20f});
        boolean grad = rnd.nextBoolean();
        float[] corners = {0.16f, 0.22f, 0.28f, 0.36f, 0.50f, 1.0f};
        float corner = corners[rnd.nextInt(corners.length)];
        int angle = rnd.nextInt(181);
        boolean lightBg = ColorUtils.calculateLuminance(bgStart) > 0.5f;
        int iconColor = lightBg ? 0xFF1C1B1F : 0xFFFFFFFF;
        float scale = rnd.nextBoolean() ? 0.50f : 0.42f + rnd.nextInt(3) * 0.06f;
        final Preset p = new Preset("随机", bgStart, bgEnd, grad, angle, corner,
                iconColor, iconColor, false, 90, scale, false);
        applyPreset(p);
    }

    // ==================== 图标选择与图片导入 ====================

    /** 打开内置图标选择器弹层 */
    private void openPicker() {
        if (pickerSheet == null) {
            pickerSheet = new IconPickerSheet(this);
            pickerSheet.setOnIconPicked(new IconPickerSheet.OnIconPicked() {
                @Override
                public void onPicked(final IconEntry icon) {
                    mutate(new Runnable() {
                        @Override
                        public void run() {
                            state.icon = icon;
                            state.inputBitmap = null;
                        }
                    });
                    Toast.makeText(IconDesignerActivity.this,
                            "已添加：" + icon.name, Toast.LENGTH_SHORT).show();
                }
            });
        }
        pickerSheet.show();
    }

    /** 从系统文件选择器导入本地图片（位图或 SVG）作为图标源 */
    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        try {
            startActivityForResult(intent, REQ_PICK_IMAGE);
        } catch (Throwable e) {
            Toast.makeText(this, "无法打开文件选择器", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == Activity.RESULT_OK
                && data != null && data.getData() != null) {
            loadImageUri(data.getData(), true);
        }
    }

    // ==================== 契约：Intent 输入 ====================

    /** 从启动 Intent 的 data Uri 读取外部图片或 SVG 作为图标源；失败时保持空白画布 */
    private void loadIntentImage() {
        Uri uri = getIntent() == null ? null : getIntent().getData();
        if (uri == null) return;
        loadImageUri(uri, false);
    }

    private void loadImageUri(final Uri uri, final boolean interactive) {
        try {
            byte[] data = null;
            ContentResolver cr = getContentResolver();
            try (InputStream is = cr.openInputStream(uri)) {
                if (is != null) {
                    data = readAllBytes(is);
                }
            } catch (Exception ignored) {
            }
            if (data == null && uri.getPath() != null) {
                File file = new File(uri.getPath());
                if (file.isFile()) {
                    try (InputStream is = new FileInputStream(file)) {
                        data = readAllBytes(is);
                    } catch (Exception ignored) {
                    }
                }
            }
            if (data == null) {
                if (interactive) {
                    Toast.makeText(this, "无法读取所选文件", Toast.LENGTH_SHORT).show();
                }
                return;
            }
            final Bitmap bmp = decodeSampled(data);
            if (bmp != null) {
                applyImportedBitmap(bmp, interactive);
                return;
            }
            String svg = new String(data, StandardCharsets.UTF_8);
            if (svg.contains("<svg")) {
                String name = uri.getLastPathSegment();
                if (name == null || name.length() == 0) name = "imported";
                int slash = name.lastIndexOf('/');
                if (slash >= 0) name = name.substring(slash + 1);
                if (name.toLowerCase(Locale.ROOT).endsWith(".svg")) {
                    name = name.substring(0, name.length() - 4);
                }
                final IconEntry entry = IconRepository.parseSvg("imported", name, svg);
                if (entry != null) {
                    if (interactive) {
                        mutate(new Runnable() {
                            @Override
                            public void run() {
                                state.icon = entry;
                                state.inputBitmap = null;
                            }
                        });
                        Toast.makeText(this, "已导入图标：" + entry.name,
                                Toast.LENGTH_SHORT).show();
                    } else {
                        state.icon = entry;
                        state.inputBitmap = null;
                        updateIconName();
                        apply();
                    }
                    return;
                }
            }
            if (interactive) {
                Toast.makeText(this, "无法识别的图片格式", Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable e) {
            if (interactive) {
                Toast.makeText(this, "导入失败：" + e.getMessage(),
                        Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void applyImportedBitmap(final Bitmap bmp, boolean interactive) {
        if (interactive) {
            mutate(new Runnable() {
                @Override
                public void run() {
                    state.inputBitmap = bmp;
                    state.icon = null;
                }
            });
            Toast.makeText(this, "已导入图片", Toast.LENGTH_SHORT).show();
        } else {
            state.inputBitmap = bmp;
            state.icon = null;
            updateIconName();
            apply();
        }
    }

    /** 解码位图并按比例降采样到 {@link #MAX_BITMAP_SIDE} 以内，避免大图 OOM */
    private static Bitmap decodeSampled(byte[] data) {
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            BitmapFactory.decodeByteArray(data, 0, data.length, bounds);
            int maxSide = Math.max(bounds.outWidth, bounds.outHeight);
            if (maxSide <= 0) return null;
            int sample = 1;
            while (maxSide / sample > MAX_BITMAP_SIDE) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.ARGB_8888;
            return BitmapFactory.decodeByteArray(data, 0, data.length, opts);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int count;
        while ((count = in.read(buffer)) > 0) {
            out.write(buffer, 0, count);
        }
        return out.toByteArray();
    }

    // ==================== 导出（多密度 PNG） ====================

    /** 导出标准 Android mipmap 多密度及 512px 商店尺寸 PNG */
    private void exportDensities() {
        int[] sizes = {48, 72, 96, 144, 192, 512};
        String[] dirs = {
                "mipmap-mdpi", "mipmap-hdpi", "mipmap-xhdpi",
                "mipmap-xxhdpi", "mipmap-xxxhdpi", "play-512"
        };
        File folder = newExportFolder();
        boolean ok = true;
        for (int i = 0; i < sizes.length; i++) {
            File sub = new File(folder, dirs[i]);
            if (!sub.exists()) {
                sub.mkdirs();
            }
            Bitmap rendered = canvas.renderToBitmap(sizes[i]);
            if (rendered != null) {
                if (!saveBitmap(rendered, new File(sub, "ic_launcher.png"))) {
                    ok = false;
                }
            } else {
                ok = false;
            }
        }
        if (!ok) {
            Toast.makeText(this, "部分尺寸导出失败", Toast.LENGTH_SHORT).show();
        }
        showExportResult(folder);
    }

    private void showExportResult(final File folder) {
        final File shareFile = new File(folder, "play-512/ic_launcher.png");
        new MaterialAlertDialogBuilder(this)
                .setTitle("导出完成")
                .setMessage("已导出 6 种密度 PNG 到：\n" + folder.getAbsolutePath())
                .setPositiveButton("分享 512 图标", new android.content.DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(android.content.DialogInterface dialog, int which) {
                        shareImage(shareFile);
                    }
                })
                .setNegativeButton("完成", null)
                .show();
    }

    private void shareImage(File file) {
        if (file == null || !file.exists()) {
            Toast.makeText(this, "分享失败：导出文件不存在", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(this, "net.fusionapp.FileProvider", file);
            Intent send = new Intent(Intent.ACTION_SEND);
            send.setType("image/png");
            send.putExtra(Intent.EXTRA_STREAM, uri);
            send.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(send, "分享图标"));
        } catch (Throwable e) {
            Toast.makeText(this, "分享失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    /** 创建按时间戳隔离的导出目录 */
    private File newExportFolder() {
        File dir = getExternalFilesDir("myicon");
        if (dir == null) {
            dir = new File(getCacheDir(), "myicon");
        }
        File folder = new File(dir, String.valueOf(System.currentTimeMillis()));
        if (!folder.exists()) {
            folder.mkdirs();
        }
        return folder;
    }

    /** 将位图无损压缩为 PNG 写入目标文件 */
    private boolean saveBitmap(Bitmap bmp, File file) {
        try {
            FileOutputStream fos = new FileOutputStream(file);
            try {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
            } finally {
                fos.close();
            }
            return true;
        } catch (IOException e) {
            Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    // ==================== 契约：结果回传 ====================

    /**
     * 将 192px 图标渲染写入临时目录，并通过 {@code file://} Uri 回传给调用方。
     * 具备重入锁、生命周期检查与 500ms 时间窗口防抖；落盘失败时释放锁允许重试。
     */
    private void returnResult() {
        if (returning || isFinishing()) return;
        long now = System.currentTimeMillis();
        if (now - lastReturnAt < 500L) return;

        returning = true;
        lastReturnAt = now;

        File base = getExternalCacheDir() != null ? getExternalCacheDir() : getCacheDir();
        final File file = new File(new File(base, "temporary"),
                "ic_launcher_" + now + ".png");
        File parent = file.getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs();
        }

        try {
            FileOutputStream fos = new FileOutputStream(file);
            try {
                Bitmap out = canvas.renderToBitmap(192);
                if (out == null) {
                    throw new IOException("画布渲染结果为空");
                }
                out.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
            } finally {
                fos.close();
            }
        } catch (IOException e) {
            returning = false;
            lastReturnAt = 0L;
            if (actionButton != null) {
                actionButton.setEnabled(true);
            }
            Toast.makeText(this, "回传失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent();
        intent.setData(Uri.fromFile(file));
        setResult(Activity.RESULT_OK, intent);
        finish();
    }

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }
}
