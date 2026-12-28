package com.icon.designer;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import net.fusionapp.ui.view.Material3Switch;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * 图标设计器主界面（纯 Java 代码构建，零项目 res 资源依赖，兼容 minSdk 21）。
 *
 * 视觉与布局原则：
 * - 深浅色自适应：颜色由 {@link Theme} 在 {@link #onCreate} 中按系统夜间模式解析，避免浅色硬编码残留。
 * - 现代清爽层次：整体背景使用 {@code background}，各功能分组采用大圆角 {@code surface} 色块承载，
 *   组内控件靠留白拉开层级，取消应用栏下方与行间冗余分割线。
 * - 自上而下结构：应用栏（重置 + 胶囊主操作）→ 快速/高级 Tab → 预览区 → 可滚动分组设置区。
 * - 主操作互斥：存在 callingActivity 时显示「回传图标」，否则显示「保存 PNG」。
 * - 控件规范：交互按钮统一基于 {@link TextView} 构建，绕开主题对原生 Button 的默认 tint 干扰。
 *
 * 状态与契约：
 * - 单向数据流与统一刷新：控件变更回写 {@link DesignState} 并刷新画布；{@link #syncAll()} 通过 {@code syncing}
 *   标志阻断控件监听器的重入回写，保证重置、切换模式或色板联动后所有控件状态一致。
 * - 外部输入与回传：支持 {@code Intent.data} 载入外部图片；回传时先落盘 PNG 再 {@code setResult(RESULT_OK, file://)}
 *   并 {@code finish()}，同时通过标志位与时间窗口防止连点重复回传。
 */
public class IconDesignerActivity extends AppCompatActivity {

    // ==================== 主题配色缓存 ====================
    private Theme theme;
    private int primary;
    private int accent;
    private int surface;
    private int background;
    private int textColor;
    private int textSecondary;
    private int lineColor;

    private static final int TRANSPARENT = Color.TRANSPARENT;

    // 主模式与高级子面板标识
    private static final int ID_MODE_QUICK = 2001;
    private static final int ID_MODE_ADV = 2002;
    private static final int ID_TAB_MASK = 3001;
    private static final int ID_TAB_ICON = 3002;

    // ==================== 核心状态与视图引用 ====================
    private DesignState state;
    private DesignCanvas canvas;
    private IconPickerSheet pickerSheet;

    /** 所有动态控件的状态同步回调集合，由 {@link #syncAll()} 统一触发 */
    private final List<Runnable> syncTasks = new ArrayList<>();
    /** 批量同步开关：为 true 时忽略控件自身的变更事件，防止循环更新 */
    private boolean syncing = false;

    private View quickPanel;
    private View advancedPanel;
    private View advMaskPanel;
    private View advIconPanel;
    private TextView iconNameView;

    // 主模式 Tab（按索引 0=快速、1=高级 匹配，不依赖 View#getId()）
    private final List<TextView> modeButtons = new ArrayList<>();
    private final List<View> modeIndicators = new ArrayList<>();

    // 高级模式子 Tab（按索引 0=蒙版、1=图标 匹配）
    private final List<TextView> tabButtons = new ArrayList<>();
    private final List<View> tabIndicators = new ArrayList<>();

    // 回传防重状态：finish() 为异步流程，连点可能导致重复 setResult
    private boolean returning = false;
    private long lastReturnAt = 0L;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applyTheme();
        setupStatusBar();
        state = new DesignState();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(background);

        // 顶部固定区：应用栏、模式切换 Tab、实时预览区（不加应用栏下方分割线）
        root.addView(buildTitleBar(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(buildModeTabs(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(buildPreview(), lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        // 底部可滚动分组设置区
        ScrollView panelScroll = new ScrollView(this);
        panelScroll.setBackgroundColor(background);
        panelScroll.setOverScrollMode(View.OVER_SCROLL_NEVER);

        LinearLayout panelWrap = new LinearLayout(this);
        panelWrap.setOrientation(LinearLayout.VERTICAL);
        panelWrap.setPadding(dp(12), dp(10), dp(12), dp(20));

        quickPanel = buildQuickPanel();
        advancedPanel = buildAdvancedPanel();
        panelWrap.addView(quickPanel, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        panelWrap.addView(advancedPanel, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        advancedPanel.setVisibility(View.GONE);

        panelScroll.addView(panelWrap, new ScrollView.LayoutParams(
                ScrollView.LayoutParams.MATCH_PARENT, ScrollView.LayoutParams.WRAP_CONTENT));
        root.addView(panelScroll, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);

        switchMode(true);
        loadIntentImage();
    }

    /** 解析系统深浅色配置并缓存常用颜色值 */
    private void applyTheme() {
        theme = Theme.of(this);
        primary = theme.primary;
        accent = theme.accent;
        surface = theme.surface;
        background = theme.background;
        textColor = theme.text;
        textSecondary = theme.textSecondary;
        lineColor = theme.divider;
    }

    /**
     * 配置状态栏背景与图标明暗模式。
     * 浅色模式使用浅色状态栏（深色图标，API 23+）；深色模式清除该标志以显示浅色图标。
     */
    private void setupStatusBar() {
        Window w = getWindow();
        w.setBackgroundDrawable(new ColorDrawable(background));
        w.setStatusBarColor(surface);
        w.setNavigationBarColor(background);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            View decor = w.getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (theme.night) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            View decor = w.getDecorView();
            int flags = decor.getSystemUiVisibility();
            if (theme.night) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
            decor.setSystemUiVisibility(flags);
        }
    }

    // ==================== 应用栏 ====================

    /** 构建顶部应用栏：左侧标题，右侧「重置」与胶囊主操作（「回传图标」或「保存 PNG」） */
    private View buildTitleBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(surface);
        bar.setPadding(dp(14), dp(10), dp(12), dp(6));

        TextView title = new TextView(this);
        title.setText("图标设计器");
        title.setTextSize(18);
        title.setTextColor(textColor);
        title.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        bar.addView(title);

        bar.addView(flatButton("重置", textSecondary, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                resetDesign();
            }
        }));

        boolean needReturn = getCallingActivity() != null;
        TextView actionBtn = needReturn
                ? primaryPillButton("保存", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        // 点击后立即禁用按钮，配合 returnResult() 内部防重做双保险
                        v.setEnabled(false);
                        returnResult();
                    }
                })
                : primaryPillButton("导出", new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        exportDensities();
                    }
                });

        LinearLayout.LayoutParams actionLp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        actionLp.setMargins(dp(4), 0, 0, 0);
        actionBtn.setLayoutParams(actionLp);
        bar.addView(actionBtn);

        return bar;
    }

    // ==================== 主模式 Tab（快速 / 高级） ====================

    /** 构建快速/高级模式切换栏 */
    private View buildModeTabs() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setBackgroundColor(surface);
        addModeTab(row, "快速", ID_MODE_QUICK);
        addModeTab(row, "高级", ID_MODE_ADV);
        return row;
    }

    /** 添加单个主模式 Tab（包含文字与底部居中短横线指示器） */
    private void addModeTab(LinearLayout row, String text, final int id) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setLayoutParams(lpWeight());

        View.OnClickListener click = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchMode(id == ID_MODE_QUICK);
            }
        };
        cell.setOnClickListener(click);
        applyPressFeedback(cell);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(14);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(8), 0, dp(6));
        tv.setOnClickListener(click);
        cell.addView(tv, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        modeButtons.add(tv);

        View indicator = new View(this);
        LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(dp(20), dp(3));
        indLp.setMargins(0, 0, 0, dp(4));
        indicator.setLayoutParams(indLp);
        cell.addView(indicator);
        modeIndicators.add(indicator);

        row.addView(cell);
    }

    /** 切换快速模式与高级模式，并同步控件状态 */
    private void switchMode(boolean quick) {
        quickPanel.setVisibility(quick ? View.VISIBLE : View.GONE);
        advancedPanel.setVisibility(quick ? View.GONE : View.VISIBLE);
        for (int i = 0; i < modeButtons.size(); i++) {
            boolean selected = (i == 0) == quick;
            modeButtons.get(i).setTextColor(selected ? accent : textSecondary);
            modeIndicators.get(i).setBackgroundColor(selected ? primary : TRANSPARENT);
        }
        syncAll();
    }

    // ==================== 预览区 ====================

    /** 构建图标实时预览画布及当前图标名称/选择器入口 */
    private View buildPreview() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackgroundColor(surface);
        box.setPadding(dp(12), dp(8), dp(12), dp(10));
        box.setGravity(Gravity.CENTER_HORIZONTAL);

        canvas = new DesignCanvas(this, state);
        LinearLayout.LayoutParams canvasLp = new LinearLayout.LayoutParams(
                dp(148), dp(148));
        box.addView(canvas, canvasLp);

        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setGravity(Gravity.CENTER_VERTICAL);
        info.setPadding(dp(2), dp(6), dp(2), 0);

        iconNameView = new TextView(this);
        iconNameView.setTextSize(12);
        iconNameView.setTextColor(textSecondary);
        iconNameView.setText("未选择图标");
        iconNameView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        info.addView(iconNameView);

        info.addView(flatButton("＋ 添加图标", accent, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openPicker();
            }
        }));

        box.addView(info, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        return box;
    }

    // ==================== 快速面板 ====================

    /** 构建快速调整面板：拆分为「背景」与「图标」两个圆角分组块 */
    private View buildQuickPanel() {
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);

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
                apply();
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
                apply();
            }
        }, "%"));
        wrap.addView(bgGroup, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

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
                apply();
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
                apply();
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
                apply();
            }
        }));

        LinearLayout.LayoutParams iconLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        iconLp.topMargin = dp(10);
        wrap.addView(iconGroup, iconLp);

        return wrap;
    }

    // ==================== 高级面板 ====================

    /** 构建高级面板容器及「蒙版 / 图标」子 Tab */
    private View buildAdvancedPanel() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setBackgroundDrawable(solidRound(surface, dp(12), 0));
        addAdvTab(tabs, "蒙版", ID_TAB_MASK);
        addAdvTab(tabs, "图标", ID_TAB_ICON);
        root.addView(tabs, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        advMaskPanel = buildAdvMaskPanel();
        advIconPanel = buildAdvIconPanel();

        LinearLayout.LayoutParams subLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        subLp.topMargin = dp(10);
        root.addView(advMaskPanel, subLp);

        LinearLayout.LayoutParams iconSubLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        iconSubLp.topMargin = dp(10);
        root.addView(advIconPanel, iconSubLp);
        advIconPanel.setVisibility(View.GONE);

        switchTab(ID_TAB_MASK);
        return root;
    }

    /** 添加高级子面板 Tab */
    private void addAdvTab(LinearLayout tabs, String text, final int id) {
        LinearLayout cell = new LinearLayout(this);
        cell.setOrientation(LinearLayout.VERTICAL);
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        cell.setLayoutParams(lpWeight());

        View.OnClickListener click = new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                switchTab(id);
            }
        };
        cell.setOnClickListener(click);
        applyPressFeedback(cell);

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(13);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(0, dp(8), 0, dp(5));
        tv.setOnClickListener(click);
        cell.addView(tv, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));
        tabButtons.add(tv);

        View indicator = new View(this);
        LinearLayout.LayoutParams indLp = new LinearLayout.LayoutParams(dp(18), dp(2));
        indLp.setMargins(0, 0, 0, dp(5));
        indicator.setLayoutParams(indLp);
        cell.addView(indicator);
        tabIndicators.add(indicator);

        tabs.addView(cell);
    }

    /** 切换高级子面板（蒙版 / 图标） */
    private void switchTab(int id) {
        int idx = id == ID_TAB_ICON ? 1 : 0;
        advMaskPanel.setVisibility(idx == 0 ? View.VISIBLE : View.GONE);
        advIconPanel.setVisibility(idx == 1 ? View.VISIBLE : View.GONE);
        for (int i = 0; i < tabButtons.size(); i++) {
            boolean selected = i == idx;
            tabButtons.get(i).setTextColor(selected ? accent : textSecondary);
            tabIndicators.get(i).setBackgroundColor(selected ? primary : TRANSPARENT);
        }
    }

    /** 构建高级「蒙版」设置项 */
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
                apply();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
                syncAll();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
            }
        }, "%"));
        return g;
    }

    /** 构建高级「图标」设置项：拆分为颜色渐变、几何变换、阴影三组卡片 */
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
                apply();
                syncAll();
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
                apply();
                syncAll();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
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
                apply();
            }
        }, ""));

        LinearLayout.LayoutParams trLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        trLp.topMargin = dp(10);
        wrap.addView(transformGroup, trLp);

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
                apply();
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
                apply();
                syncAll();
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
                apply();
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
                apply();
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
                apply();
            }
        }, ""));

        LinearLayout.LayoutParams shLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        shLp.topMargin = dp(10);
        wrap.addView(shadowGroup, shLp);

        return wrap;
    }

    // ==================== 数据驱动控件工厂 ====================

    // 显式定义函数式接口，避免 java.util.function 在 minSdk 21（API 24 才引入）下报错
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

    /** 带组标题的纯色圆角分组块，靠间距与留白区分层级 */
    private LinearLayout groupCard(String title) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackgroundDrawable(solidRound(surface, dp(14), 0));
        card.setPadding(dp(14), dp(10), dp(14), dp(10));

        TextView label = new TextView(this);
        label.setText(title);
        label.setTextSize(12);
        label.setTextColor(accent);
        label.setPadding(0, 0, 0, dp(4));
        card.addView(label);
        return card;
    }

    /** 颜色设置行：点击弹出取色器，右侧显示当前色块 */
    private View colorRow(String label, final IntGetter getter, final ColorCb cb) {
        LinearLayout row = settingRow();
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTextColor(textColor);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        final View swatch = new View(this);
        swatch.setLayoutParams(new LinearLayout.LayoutParams(dp(30), dp(30)));
        swatch.setBackgroundDrawable(swatchDrawable(getter.get()));
        applyPressFeedback(swatch);
        swatch.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ColorPickerDialog dlg = new ColorPickerDialog(IconDesignerActivity.this, getter.get());
                dlg.setOnColorPicked(new ColorPickerDialog.OnColorPicked() {
                    @Override
                    public void onPicked(int c) {
                        cb.onColor(c);
                        syncAll();
                    }
                });
                dlg.show();
            }
        });
        row.addView(swatch);

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                swatch.setBackgroundDrawable(swatchDrawable(getter.get()));
            }
        });
        return row;
    }

    /** 开关设置行：深色模式下显式设置轨道与滑块颜色，保证对比度 */
    private View switchRow(String label, final BoolGetter getter, final BoolCb cb) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, dp(6), 0, dp(6));

        TextView labelView = new TextView(this);
        labelView.setText(label);
        labelView.setTextSize(13);
        labelView.setTextColor(textColor);
        row.addView(labelView, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final Material3Switch sw = new Material3Switch(this);
        sw.setSwitchColors(theme.night ? 0xFF4A4A4A : 0xFFD8D8D8, primary,
                theme.night ? 0xFFE8E8E8 : 0xFFFFFFFF);
        sw.setContentDescription(label);
        row.addView(sw, new LinearLayout.LayoutParams(dp(60), dp(40)));

        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean isChecked) {
                if (syncing) return;
                cb.onBool(isChecked);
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

    /** 滑块设置行：左侧参数名、右侧当前值，下方为滑动条 */
    private View sliderRow(final String label, final int min, final int max,
                           final IntGetter getter, final IntCb cb, final String suffix) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, dp(8), 0, dp(6));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        TextView nameTv = new TextView(this);
        nameTv.setText(label);
        nameTv.setTextSize(13);
        nameTv.setTextColor(textColor);
        nameTv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(nameTv);

        final TextView valTv = new TextView(this);
        valTv.setTextSize(12);
        valTv.setTextColor(textSecondary);
        header.addView(valTv);

        box.addView(header, lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT));

        final SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        final int start = clamp(getter.get(), min, max);
        sb.setProgress(start - min);
        valTv.setText(start + suffix);

        LinearLayout.LayoutParams sbLp = lpMatch(LinearLayout.LayoutParams.WRAP_CONTENT);
        sbLp.topMargin = dp(4);
        box.addView(sb, sbLp);

        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                int v = min + progress;
                valTv.setText(v + suffix);
                if (!syncing && fromUser) {
                    cb.onInt(v);
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar s) {
            }
        });

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                int want = clamp(getter.get(), min, max);
                valTv.setText(want + suffix);
                if (sb.getProgress() != want - min) {
                    sb.setProgress(want - min);
                }
            }
        });

        return box;
    }

    /** 多选项分段设置行 */
    private View segmentRow(String label, final IntGetter getter,
                            final IntCb cb, final String[] options) {
        LinearLayout row = settingRow();
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextSize(13);
        tv.setTextColor(textColor);
        tv.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(tv);

        final TextView[] segs = new TextView[options.length];
        for (int i = 0; i < options.length; i++) {
            final int idx = i;
            segs[i] = flatButton(options[i], textSecondary, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    cb.onInt(idx);
                    syncAll();
                }
            });
            segs[i].setPadding(dp(4), dp(5), dp(4), dp(5));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    dp(50), LinearLayout.LayoutParams.WRAP_CONTENT);
            if (i > 0) {
                lp.setMargins(dp(6), 0, 0, 0);
            }
            segs[i].setLayoutParams(lp);
            row.addView(segs[i]);
        }

        syncTasks.add(new Runnable() {
            @Override
            public void run() {
                int want = clamp(getter.get(), 0, options.length - 1);
                for (int i = 0; i < segs.length; i++) {
                    boolean active = i == want;
                    segs[i].setTextColor(active ? Color.WHITE : textSecondary);
                    segs[i].setBackgroundDrawable(active
                            ? solidRound(primary, dp(6), 0)
                            : solidRound(background, dp(6), lineColor));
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
        row.setPadding(0, dp(9), 0, dp(9));
        return row;
    }

    /**
     * 色块预览背景：含透明通道时叠加棋盘格底纹，便于区分全透明与实色。
     */
    private Drawable swatchDrawable(final int color) {
        final int alpha = Color.alpha(color);
        final GradientDrawable colorLayer = solidRound(color, dp(6), lineColor);
        if (alpha >= 255) {
            return colorLayer;
        }
        final int cell = dp(5);
        final int lightCell = theme.night ? 0xFF3A3A3A : 0xFFEAEAEA;
        final int darkCell = theme.night ? 0xFF242424 : 0xFFCFCFCF;
        final int radius = dp(6);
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

    /** 基于 TextView 的轻量文字按钮，避免 Material 主题覆盖原生 Button 样式 */
    private TextView flatButton(String text, int color, View.OnClickListener listener) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(13);
        b.setTextColor(color);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(10), dp(7), dp(10), dp(7));
        b.setOnClickListener(listener);
        applyPressFeedback(b);
        return b;
    }

    /** 应用栏主操作胶囊按钮：圆角主色填充 + 白字，突出主要动作 */
    private TextView primaryPillButton(String text, View.OnClickListener listener) {
        TextView b = new TextView(this);
        b.setText(text);
        b.setTextSize(13);
        b.setTextColor(Color.WHITE);
        b.setGravity(Gravity.CENTER);
        b.setBackgroundDrawable(solidRound(primary, dp(16), 0));
        b.setPadding(dp(14), dp(7), dp(14), dp(7));
        b.setOnClickListener(listener);
        applyPressFeedback(b);
        return b;
    }

    /** 为可点击控件提供轻量按压透明度反馈 */
    private void applyPressFeedback(View target) {
        target.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent event) {
                if (!v.isEnabled()) return false;
                switch (event.getActionMasked()) {
                    case MotionEvent.ACTION_DOWN:
                        v.setAlpha(0.65f);
                        break;
                    case MotionEvent.ACTION_UP:
                    case MotionEvent.ACTION_CANCEL:
                        v.setAlpha(1f);
                        break;
                    default:
                        break;
                }
                return false;
            }
        });
    }

    private GradientDrawable solidRound(int fill, int radius, int stroke) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setColor(fill);
        d.setCornerRadius(radius);
        if (stroke != 0) {
            d.setStroke(dp(1), stroke);
        }
        return d;
    }

    private LinearLayout.LayoutParams lpMatch(int h) {
        return new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, h);
    }

    private LinearLayout.LayoutParams lpWeight() {
        return new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    /** 重置当前设计参数并刷新全部控件 */
    private void resetDesign() {
        state.reset();
        syncAll();
        Toast.makeText(this, "已恢复默认样式", Toast.LENGTH_SHORT).show();
    }

    // ==================== 图标选择 ====================

    /** 打开内置图标选择器弹层 */
    private void openPicker() {
        if (pickerSheet == null) {
            pickerSheet = new IconPickerSheet(this);
            pickerSheet.setOnIconPicked(new IconPickerSheet.OnIconPicked() {
                @Override
                public void onPicked(IconEntry icon) {
                    state.icon = icon;
                    state.inputBitmap = null;
                    iconNameView.setText(icon.name);
                    apply();
                    Toast.makeText(IconDesignerActivity.this,
                            "已添加：" + icon.name, Toast.LENGTH_SHORT).show();
                }
            });
        }
        pickerSheet.show();
    }

    // ==================== 契约：Intent 输入 ====================

    /** 从启动 Intent 的 data Uri 读取外部图片或 SVG 作为图标源；失败时保持空白画布 */
    private void loadIntentImage() {
        Uri uri = getIntent() == null ? null : getIntent().getData();
        if (uri == null) return;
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
            if (data == null) return;
            Bitmap bmp = BitmapFactory.decodeByteArray(data, 0, data.length);
            if (bmp != null) {
                state.inputBitmap = bmp;
                state.icon = null;
                iconNameView.setText("外部图片");
                apply();
                return;
            }
            String svg = new String(data, StandardCharsets.UTF_8);
            if (svg.contains("<svg")) {
                String name = uri.getLastPathSegment();
                if (name == null || name.length() == 0) name = "imported";
                if (name.toLowerCase().endsWith(".svg")) {
                    name = name.substring(0, name.length() - 4);
                }
                IconEntry entry = IconRepository.parseSvg("imported", name, svg);
                if (entry != null) {
                    state.icon = entry;
                    state.inputBitmap = null;
                    iconNameView.setText(entry.name);
                    apply();
                }
            }
        } catch (Exception ignored) {
            // 外部 Uri 不可读或格式不支持时静默降级，不阻断正常编辑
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
        for (int i = 0; i < sizes.length; i++) {
            File sub = new File(folder, dirs[i]);
            if (!sub.exists()) {
                sub.mkdirs();
            }
            Bitmap rendered = canvas.renderToBitmap(sizes[i]);
            if (rendered != null) {
                saveBitmap(rendered, new File(sub, "ic_launcher.png"));
            }
        }
        Toast.makeText(this, "已导出 6 种密度：" + folder.getAbsolutePath(),
                Toast.LENGTH_LONG).show();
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
    private void saveBitmap(Bitmap bmp, File file) {
        try {
            FileOutputStream fos = new FileOutputStream(file);
            try {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                fos.flush();
            } finally {
                fos.close();
            }
        } catch (IOException e) {
            Toast.makeText(this, "保存失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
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
