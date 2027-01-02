package net.fusionapp.editor.ui.activity;

import android.app.Activity;
import android.content.ClipData;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Build;
import android.text.Spannable;
import android.text.SpannableStringBuilder;
import android.text.TextPaint;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.widget.NestedScrollView;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;
import net.fusionapp.core.config.AppConfig;
import net.fusionapp.project.ProjectBuildConfig;
import net.fusionapp.project.ProjectBuildEvents;
import net.fusionapp.project.ProjectSigningConfig;
import net.fusionapp.project.SigningKeyActivity;
import net.fusionapp.project.g;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Per-project packaging flow opened by the project drawer's 打包 entry.
 *
 * <p>First shows the project's own options in a bottom sheet, saves each change to
 * {@code .build/build_config.json}, then builds and keeps the same bottom-sheet
 * surface updated as a live packaging log.</p>
 */
public final class ProjectBuildUi {

    private static final String TAG = "FusionBuildUi";
    private static final String[][] OPTION_DEFS = {
            {ProjectBuildConfig.KEY_ENCRYPT_LUA, "加密 Lua",
                    "页面与模块脚本编译为字节码，保护源码"},
            {ProjectBuildConfig.KEY_PAGE_GUARD, "页面安全校验",
                    "为每个页面注入包名校验（需开启加密 Lua）"},
            {ProjectBuildConfig.KEY_CONFIG_BASE64, "配置 Base64 加密",
                    "将每个 control.json 与 view.json 转为 Base64，模板启动时自动解码"},
            {ProjectBuildConfig.KEY_PROJECT_BASE64, "应用与主题 Base64 加密",
                    "将项目 app.json 与 theme 主题文件转为 Base64，模板启动时自动解码"},
            {ProjectBuildConfig.KEY_RESOURCE_CLEANUP, "资源清理优化",
                    "移除未引用的模块资源与说明，减小安装包体积"},
            {ProjectBuildConfig.KEY_APK_PERFORMANCE, "APK 性能优化",
                    "resources.arsc 4 字节对齐；媒体资源不压缩且 4K 对齐"},
            {ProjectBuildConfig.KEY_DEX_MIGRATION, "DEX 迁移",
                    "将 assets/libs 下的 DEX 合并到 APK 根目录"},
            {ProjectBuildConfig.KEY_DEX_REPARTITION, "DEX 重新划分",
                    "需先开启 DEX 迁移；把多个 DEX（含模板 classes.dex）重新分配，每个最多 65536 个方法；仅一个 classes.dex 时不执行"},
            {ProjectBuildConfig.KEY_LUA_TO_SO, "Lua 转 SO",
                    "把 Lua 编译进 native 库（实验性功能）"},
            {ProjectBuildConfig.KEY_AUTO_INSTALL, "打包后自动安装",
                    "打包成功后自动拉起系统安装器"}
    };

    private static final String PAGE_GUARD_SUMMARY =
            "为每个页面注入包名校验（需开启加密 Lua）";
    private static final String PAGE_GUARD_DISABLED = "需先开启「加密 Lua」";
    private static final String DEX_REPARTITION_SUMMARY =
            "把多个 DEX（含模板 classes.dex）重新分配，每个最多 65536 个方法；仅一个 classes.dex 时不执行";
    private static final String DEX_REPARTITION_DISABLED = "需先开启「DEX 迁移」";

    private static ProjectBuildUi sBuilding;
    /** Config sheet instance waiting to be reopened after returning from the signing screen. */
    private static ProjectBuildUi sPendingSigningReturn;

    private final EditorActivity activity;
    private final g projectInfo;
    private final File projectDir;
    private final ProjectBuildConfig config;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final List<String> logLines = new ArrayList<>();
    private final List<OptionRow> optionRows = new ArrayList<>();
    /** Incrementally built log spans; rebuilt only when the log dialog view is (re)created. */
    private final SpannableStringBuilder logText = new SpannableStringBuilder();
    private int renderedLogLines;
    private boolean logRefreshScheduled;
    private final Runnable logRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            logRefreshScheduled = false;
            renderLog();
            updateProgressView();
        }
    };

    private BottomSheetDialog configDialog;
    private BottomSheetDialog logDialog;
    private TextView logTextView;
    private NestedScrollView logScrollView;
    private ProgressBar logProgressBar;
    private TextView logStatusView;
    private MaterialButton logSecondaryButton;
    private MaterialButton logShareButton;
    private MaterialButton logPrimaryButton;
    private NestedScrollView pendingLogScrollView;
    private ViewTreeObserver.OnPreDrawListener pendingLogScrollListener;
    private boolean logFollowTail;
    private boolean logScrollingProgrammatically;
    private OptionRow guardRow;
    private OptionRow repartitionRow;
    private File outputApkFile;
    private ProjectBuildConfig buildSnapshot;
    private boolean building;
    private boolean finished;
    private boolean success;
    private int buildProgress;

    private int colorSurface;
    private int colorCard;
    private int colorTextPrimary;
    private int colorTextSecondary;
    private int colorAccent;
    private int colorDivider;

    private static final class OptionRow {
        String key;
        View row;
        TextView title;
        TextView summary;
        MaterialSwitch toggle;
    }

    private ProjectBuildUi(EditorActivity activity, g projectInfo, ProjectBuildConfig config) {
        this.activity = activity;
        this.projectInfo = projectInfo;
        this.projectDir = projectInfo.j();
        this.config = config;
    }

    /** Called from the patched EditorActivity's 打包 navigation branch. */
    public static void open(EditorActivity activity, g projectInfo) {
        if (activity == null || projectInfo == null || projectInfo.j() == null) {
            return;
        }
        if (sBuilding != null) {
            sBuilding.showLogDialog();
            return;
        }
        if (activity.isFinishing()) {
            return;
        }
        ProjectBuildConfig config = ProjectBuildConfig.loadOrCreate(activity, projectInfo.j());
        new ProjectBuildUi(activity, projectInfo, config).showConfigDialog();
    }

    /**
     * Called from {@code EditorActivity.onResume()}: if the sheet was dismissed to open
     * the signing-key screen, reopen it so the refreshed signing summary is shown.
     */
    public static void onHostResume(EditorActivity activity) {
        ProjectBuildUi pending = sPendingSigningReturn;
        if (pending == null) {
            return;
        }
        if (pending.activity != activity || activity.isFinishing()
                || activity.isDestroyed()) {
            sPendingSigningReturn = null;
            return;
        }
        sPendingSigningReturn = null;
        if (sBuilding != null) {
            return;
        }
        if (pending.configDialog == null || !pending.configDialog.isShowing()) {
            pending.showConfigDialog();
        }
    }

    /** Drop the pending reopen reference when the host editor is destroyed. */
    public static void onHostDestroyed(EditorActivity activity) {
        if (sPendingSigningReturn != null && sPendingSigningReturn.activity == activity) {
            sPendingSigningReturn = null;
        }
    }

    private void loadColors(View root) {
        colorTextPrimary = resolveColor(android.R.attr.textColorPrimary, Color.DKGRAY);
        colorTextSecondary = resolveColor(android.R.attr.textColorSecondary, Color.GRAY);
        colorAccent = ContextCompat.getColor(activity, R.color.colorAccent);
        colorSurface = resolveColor(android.R.attr.colorBackground, Color.WHITE);
        if (root.getBackground() instanceof ColorDrawable) {
            colorSurface = ((ColorDrawable) root.getBackground()).getColor();
        }
        colorCard = ColorUtils.blendARGB(colorSurface, colorTextPrimary,
                ColorUtils.calculateLuminance(colorSurface) > 0.5 ? 0.055f : 0.075f);
        colorDivider = ColorUtils.blendARGB(colorCard, colorTextSecondary, 0.20f);
    }

    private int resolveColor(int attr, int fallback) {
        TypedValue value = new TypedValue();
        if (activity.getTheme().resolveAttribute(attr, value, true)) {
            if (value.resourceId != 0) {
                return ContextCompat.getColor(activity, value.resourceId);
            }
            return value.data;
        }
        return fallback;
    }

    private int dp(float value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private int onAccentColor() {
        return ColorUtils.calculateLuminance(colorAccent) > 0.5 ? Color.BLACK : Color.WHITE;
    }

    private void styleButton(MaterialButton button, int background, int foreground) {
        button.setBackgroundTintList(ColorStateList.valueOf(background));
        button.setTextColor(foreground);
    }

    private String subtitle() {
        AppConfig appConfig = projectInfo.b();
        if (appConfig == null) {
            return projectDir.getName();
        }
        return appConfig.getName() + " · v" + appConfig.getVersionName() + " · "
                + appConfig.getPackageName();
    }

    private void sizeSheet(View root, float ratio) {
        int height = (int) (activity.getResources().getDisplayMetrics().heightPixels * ratio);
        ViewGroup.LayoutParams params = root.getLayoutParams();
        if (params != null) {
            params.height = height;
            root.setLayoutParams(params);
        } else {
            root.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, height));
        }
    }

    private void expandSheet(BottomSheetDialog dialog) {
        View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
        if (sheet != null) {
            BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
            behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            behavior.setSkipCollapsed(true);
        }
    }

    /**
     * BottomSheetDialog is a separate window, so the Activity system-bar
     * helper does not reach it. Match its navigation-bar color to the sheet
     * background and use the same gesture-line light/dark appearance as the
     * surrounding IDE pages.
     */
    private void applyBottomSheetNavigationBar(final BottomSheetDialog dialog,
                                               final View root) {
        if (dialog == null || root == null) {
            return;
        }
        Window window = dialog.getWindow();
        if (window == null) {
            return;
        }
        int navigationBarColor = ContextCompat.getColor(activity, R.color.windowLightBackground);
        android.graphics.drawable.Drawable background = root.getBackground();
        if (background instanceof ColorDrawable) {
            navigationBarColor = ((ColorDrawable) background).getColor();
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
        boolean night = (activity.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (night) {
                flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            } else {
                flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
            }
        }
        decor.setSystemUiVisibility(flags);
        installBottomGestureBackdrop(decor, navigationBarColor);
    }

    /**
     * Material keeps the sheet content above the navigation bar even when its
     * dialog window covers the full display. Paint only the physical gesture
     * strip so the transparent navigation area does not reveal the dimmed page
     * underneath. The sheet buttons already end above this strip.
     */
    private void installBottomGestureBackdrop(final View decor, final int color) {
        final String tag = "fa_bottom_gesture_backdrop";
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

    private void showConfigDialog() {
        if (activity.isFinishing()) {
            return;
        }
        configDialog = new BottomSheetDialog(activity);
        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_project_build_config, null);
        loadColors(root);
        sizeSheet(root, 0.80f);
        TextView subtitle = (TextView) root.findViewById(R.id.build_config_subtitle);
        subtitle.setText(subtitle());

        View close = root.findViewById(R.id.build_config_close);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                configDialog.dismiss();
            }
        });
        View cancel = root.findViewById(R.id.build_config_cancel);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                configDialog.dismiss();
            }
        });
        View start = root.findViewById(R.id.build_config_start);
        start.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                beginBuild();
            }
        });
        styleConfigViews(root);
        buildOptionRows(root);
        refreshDependency();
        bindSigningRow(root);

        configDialog.setContentView(root);
        configDialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface dialog) {
                applyBottomSheetNavigationBar(configDialog, root);
                expandSheet(configDialog);
            }
        });
        configDialog.show();
    }

    private void styleConfigViews(View root) {
        MaterialButton cancel = (MaterialButton) root.findViewById(R.id.build_config_cancel);
        MaterialButton start = (MaterialButton) root.findViewById(R.id.build_config_start);
        styleButton(cancel, colorCard, colorTextPrimary);
        styleButton(start, colorAccent, onAccentColor());

        TextView heading = (TextView) root.findViewById(R.id.build_options_heading);
        heading.setTextColor(colorAccent);
        View optionsCard = root.findViewById(R.id.build_options_card);
        optionsCard.setBackground(rounded(colorCard, 18));
        optionsCard.setClipToOutline(true);
        View signingCard = root.findViewById(R.id.build_signing_card);
        signingCard.setBackground(rounded(colorCard, 18));
    }

    private void buildOptionRows(View root) {
        ViewGroup card = (ViewGroup) root.findViewById(R.id.build_options_card);
        LayoutInflater inflater = LayoutInflater.from(activity);
        for (int i = 0; i < OPTION_DEFS.length; i++) {
            if (i > 0) {
                View divider = new View(activity);
                divider.setBackgroundColor(colorDivider);
                LinearLayoutParams dividerParams = new LinearLayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, dp(1));
                dividerParams.leftMargin = dp(18);
                dividerParams.rightMargin = dp(18);
                card.addView(divider, dividerParams);
            }
            final String key = OPTION_DEFS[i][0];
            View rowView = inflater.inflate(R.layout.item_project_build_switch, card, false);
            final OptionRow row = new OptionRow();
            row.key = key;
            row.row = rowView;
            row.title = (TextView) rowView.findViewById(R.id.build_option_title);
            row.summary = (TextView) rowView.findViewById(R.id.build_option_summary);
            row.toggle = (MaterialSwitch) rowView.findViewById(R.id.build_option_switch);
            row.title.setText(OPTION_DEFS[i][1]);
            row.summary.setText(OPTION_DEFS[i][2]);
            row.toggle.setChecked(config.get(key));
            if (ProjectBuildConfig.KEY_PAGE_GUARD.equals(key)) {
                guardRow = row;
            } else if (ProjectBuildConfig.KEY_DEX_REPARTITION.equals(key)) {
                repartitionRow = row;
            }
            rowView.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (!row.row.isEnabled()) {
                        return;
                    }
                    boolean target = !row.toggle.isChecked();
                    ProjectBuildConfig backup = config.copy();
                    config.set(key, target);
                    if (!config.save(projectDir)) {
                        // 保存失败时回滚内存配置与开关状态（含 DEX 迁移联动的 DEX 重新划分）。
                        restoreConfig(config, backup);
                        row.toggle.setChecked(config.get(key));
                        refreshDependency();
                        Toast.makeText(activity, "保存当前项目的打包配置失败",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    row.toggle.setChecked(target);
                    if (ProjectBuildConfig.KEY_ENCRYPT_LUA.equals(key)
                            || ProjectBuildConfig.KEY_DEX_MIGRATION.equals(key)
                            || ProjectBuildConfig.KEY_DEX_REPARTITION.equals(key)) {
                        refreshDependency();
                    }
                }
            });
            card.addView(rowView);
            optionRows.add(row);
        }
    }

    private static void restoreConfig(ProjectBuildConfig target, ProjectBuildConfig source) {
        target.encryptionLua = source.encryptionLua;
        target.pagePackageGuard = source.pagePackageGuard;
        target.configJsonBase64 = source.configJsonBase64;
        target.appThemeJsonBase64 = source.appThemeJsonBase64;
        target.resourceCleanup = source.resourceCleanup;
        target.apkPerformanceOptimize = source.apkPerformanceOptimize;
        target.dexMigration = source.dexMigration;
        target.dexRepartition = source.dexRepartition;
        target.luaToSo = source.luaToSo;
        target.autoInstall = source.autoInstall;
    }

    private void refreshDependency() {
        if (guardRow != null) {
            boolean enabled = config.encryptionLua;
            setOptionEnabled(guardRow, enabled);
            // 依赖关闭时开关显示为未选中（与「打包配置」摘要一致），保存的勾选值保留并在重新开启后恢复。
            guardRow.toggle.setChecked(enabled && config.pagePackageGuard);
            guardRow.summary.setText(enabled ? PAGE_GUARD_SUMMARY : PAGE_GUARD_DISABLED);
        }
        if (repartitionRow != null) {
            // DEX 重新划分 is only available when DEX 迁移 is enabled.
            boolean enabled = config.dexMigration;
            setOptionEnabled(repartitionRow, enabled);
            repartitionRow.toggle.setChecked(enabled && config.dexRepartition);
            repartitionRow.summary.setText(enabled
                    ? DEX_REPARTITION_SUMMARY : DEX_REPARTITION_DISABLED);
        }
    }

    private static void setOptionEnabled(OptionRow row, boolean enabled) {
        row.row.setEnabled(enabled);
        row.title.setEnabled(enabled);
        row.summary.setEnabled(enabled);
        row.toggle.setEnabled(enabled);
        row.row.setAlpha(enabled ? 1.0f : 0.45f);
    }

    private void bindSigningRow(View root) {
        View signingRow = root.findViewById(R.id.build_signing_card);
        TextView summary = (TextView) root.findViewById(R.id.build_signing_summary);
        String text;
        try {
            ProjectSigningConfig.Data data = ProjectSigningConfig.load(projectDir);
            if (data.isJks()) {
                String alias = data.keyAlias == null || data.keyAlias.isEmpty()
                        ? "项目专属密钥" : data.keyAlias;
                text = alias + " · " + data.schemeEnum().label;
            } else {
                text = "IDE 默认签名 · " + data.schemeEnum().label;
            }
        } catch (Throwable error) {
            text = "签名配置损坏，点此检查";
        }
        summary.setText(text);
        signingRow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sPendingSigningReturn = ProjectBuildUi.this;
                if (configDialog != null) {
                    configDialog.dismiss();
                }
                SigningKeyActivity.open(activity, projectDir);
            }
        });
    }

    private static final class LinearLayoutParams
            extends android.widget.LinearLayout.LayoutParams {
        LinearLayoutParams(int width, int height) {
            super(width, height);
        }
    }

    private String configSummary(ProjectBuildConfig snapshot) {
        List<String> enabled = new ArrayList<>();
        if (snapshot.encryptionLua) {
            enabled.add("加密Lua");
        }
        if (snapshot.encryptionLua && snapshot.pagePackageGuard) {
            enabled.add("页面安全校验");
        }
        if (snapshot.configJsonBase64) {
            enabled.add("配置Base64");
        }
        if (snapshot.resourceCleanup) {
            enabled.add("资源清理");
        }
        if (snapshot.apkPerformanceOptimize) {
            enabled.add("APK性能优化");
        }
        if (snapshot.dexMigration) {
            enabled.add("DEX迁移");
        }
        if (snapshot.dexMigration && snapshot.dexRepartition) {
            enabled.add("DEX重新划分");
        }
        if (snapshot.luaToSo) {
            enabled.add("Lua转SO");
        }
        if (snapshot.autoInstall) {
            enabled.add("自动安装");
        }
        return enabled.isEmpty() ? "全部关闭" : join(enabled, "、");
    }

    private static String join(List<String> values, String separator) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(separator);
            }
            builder.append(values.get(i));
        }
        return builder.toString();
    }

    private void beginBuild() {
        if (building) {
            return;
        }
        if (sBuilding != null) {
            sBuilding.showLogDialog();
            return;
        }
        sBuilding = this;
        buildSnapshot = config.copy();
        outputApkFile = outputFile();
        building = true;
        finished = false;
        success = false;
        buildProgress = 0;
        ProjectBuildConfig.activate(buildSnapshot);
        ProjectBuildEvents.setSink(new ProjectBuildEvents.Sink() {
            @Override
            public void onBuildEvent(final String message) {
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        appendLog(message);
                    }
                });
            }
        });
        if (configDialog != null) {
            configDialog.dismiss();
        }
        showLogDialog();
        logLines.add(projectDir.getAbsolutePath());
        logLines.add("打包配置：" + configSummary(buildSnapshot));
        renderLog();
        try {
            Object luaSupport = activity.getLuaSupport();
            net.fusionapp.project.c builder = new net.fusionapp.project.c(
                    activity, projectInfo, net.fusionapp.c.e.a.b(activity),
                    outputApkFile, (net.fusionapp.core.h) luaSupport);
            builder.g(new net.fusionapp.project.c.a() {
                @Override
                public void a(final String error) {
                    onBuilderFailed(error);
                }

                @Override
                public void b(final File file) {
                    onBuilderSucceeded(file);
                }

                @Override
                public void c(String prompt) {
                    onBuilderPrompt(prompt);
                }
            });
            builder.b();
        } catch (Throwable error) {
            onBuilderFailed(error.toString());
        }
    }

    private File outputFile() {
        File releaseDir = net.fusionapp.core.util.b.a(activity, "release");
        AppConfig appConfig = projectInfo.b();
        String name = appConfig == null ? projectDir.getName() : appConfig.getName();
        String version = appConfig == null ? "1.0.0" : appConfig.getVersionName();
        return new File(releaseDir, name + "_" + version + "_release.apk");
    }

    private void onBuilderPrompt(String prompt) {
        if (prompt == null || prompt.isEmpty() || finished) {
            return;
        }
        String line;
        if ("Extracting resources..".equals(prompt)) {
            line = "▶ 解压模板 APK…";
        } else if ("Building manifest..".equals(prompt)) {
            line = "▶ 编译 AndroidManifest.xml…";
        } else if ("Optimizing the Build..".equals(prompt)) {
            line = "▶ 资源清理优化：清理构建产物…";
        } else if ("Compiling lua..".equals(prompt)) {
            line = "▶ 编译并加密 Lua…";
        } else if ("Building APK..".equals(prompt)) {
            line = "▶ 生成 APK…";
        } else if ("Debug signing for APK..".equals(prompt)) {
            line = "▶ 对齐并签名 APK…";
        } else {
            line = prompt;
        }
        appendLog(line);
    }

    private void onBuilderFailed(final String error) {
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (finished) {
                    return;
                }
                appendLog("打包失败：" + error);
                finish(false, null);
            }
        });
    }

    private void onBuilderSucceeded(final File file) {
        final boolean ok = file != null && file.isFile();
        // Copy to the user-selected APK output folder (SAF) off the main thread.
        // Returns null when no custom folder is configured, so the default output
        // directory behaviour is unchanged.
        if (ok && net.fusionapp.project.ApkOutputFolder.getTreeUri(activity) != null) {
            ProjectBuildEvents.log("正在输出 APK 到自定义文件夹…");
        }
        final String customOutputLog = ok
                ? net.fusionapp.project.ApkOutputFolder.export(activity, file, file.getName())
                : null;
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                if (finished) {
                    return;
                }
                outputApkFile = file;
                if (customOutputLog != null) {
                    appendLog(customOutputLog);
                }
                appendLog(ok ? "打包成功：" + file.getAbsolutePath() : "打包结束，但输出 APK 不存在");
                finish(ok, file);
            }
        });
    }

    private void finish(boolean ok, File output) {
        if (finished) {
            return;
        }
        finished = true;
        building = false;
        success = ok;
        if (ok) {
            buildProgress = 100;
        }
        ProjectBuildConfig.clearActive();
        ProjectBuildEvents.clearSink();
        sBuilding = null;
        mainHandler.removeCallbacks(logRefreshRunnable);
        logRefreshScheduled = false;
        updateProgressView();
        updateLogFooter();
        renderLog();
        if (ok && buildSnapshot != null && buildSnapshot.autoInstall) {
            install(output);
        } else if (!isLogShowing()) {
            Toast.makeText(activity, ok ? "打包成功：" + output.getAbsolutePath()
                    : "打包失败，请重新打开打包查看日志", Toast.LENGTH_LONG).show();
        }
    }

    private void install(File apk) {
        if (apk == null || !apk.isFile()) {
            return;
        }
        try {
            com.yanzhenjie.permission.b.d(activity).a().b(apk).start();
        } catch (Throwable error) {
            Toast.makeText(activity, "无法拉起系统安装器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /** Shares the finished APK as a readable content URI through the system chooser. */
    private void shareApk(File apk) {
        if (apk == null || !apk.isFile()) {
            Toast.makeText(activity, "安装包不存在，无法分享", Toast.LENGTH_SHORT).show();
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(activity,
                    "net.fusionapp.FileProvider", apk);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("application/vnd.android.package-archive");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, apk.getName());
            share.setClipData(ClipData.newUri(activity.getContentResolver(),
                    apk.getName(), uri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(share, "分享 APK"));
        } catch (Throwable error) {
            Toast.makeText(activity, "无法分享安装包：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private boolean isLogShowing() {
        return logDialog != null && logDialog.isShowing();
    }

    private void showLogDialog() {
        if (isLogShowing() || activity.isFinishing()) {
            return;
        }
        cancelPendingLogScroll();
        logDialog = new BottomSheetDialog(activity);
        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_project_build_log, null);
        loadColors(root);
        sizeSheet(root, 0.79f);
        ((TextView) root.findViewById(R.id.build_log_subtitle)).setText(subtitle());
        logTextView = (TextView) root.findViewById(R.id.build_log_text);
        logScrollView = (NestedScrollView) root.findViewById(R.id.build_log_scroll);
        logProgressBar = (ProgressBar) root.findViewById(R.id.build_log_progress);
        logStatusView = (TextView) root.findViewById(R.id.build_log_status);
        logSecondaryButton = (MaterialButton) root.findViewById(R.id.build_log_secondary);
        logShareButton = (MaterialButton) root.findViewById(R.id.build_log_share);
        logPrimaryButton = (MaterialButton) root.findViewById(R.id.build_log_primary);
        styleButton(logSecondaryButton, colorCard, colorTextPrimary);
        styleButton(logShareButton, colorCard, colorTextPrimary);
        styleButton(logPrimaryButton, colorAccent, onAccentColor());
        MaterialButton saveLog = (MaterialButton) root.findViewById(R.id.build_log_save_log);
        if (saveLog != null) {
            saveLog.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            saveLog.setTextColor(colorAccent);
        }
        NestedScrollView scroll = logScrollView;
        scroll.setBackground(rounded(colorCard, 18));
        installLogFollowTracking(root, scroll);
        // 新视图从完整日志构建一次 span，后续只做增量追加。
        logText.clear();
        renderedLogLines = 0;
        root.findViewById(R.id.build_log_secondary).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (building) {
                    logDialog.dismiss();
                } else if (finished && !success) {
                    logDialog.dismiss();
                    ProjectBuildUi.open(activity, projectInfo);
                } else {
                    logDialog.dismiss();
                }
            }
        });
        root.findViewById(R.id.build_log_primary).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (finished) {
                    if (success) {
                        install(outputApkFile);
                    } else {
                        logDialog.dismiss();
                        ProjectBuildUi.open(activity, projectInfo);
                    }
                }
            }
        });
        root.findViewById(R.id.build_log_share).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (finished && success) {
                    shareApk(outputApkFile);
                }
            }
        });
        if (saveLog != null) {
            saveLog.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    saveAndShareLog();
                }
            });
        }
        logDialog.setContentView(root);
        logDialog.setOnShowListener(new android.content.DialogInterface.OnShowListener() {
            @Override
            public void onShow(android.content.DialogInterface dialog) {
                applyBottomSheetNavigationBar(logDialog, root);
                expandSheet(logDialog);
                renderLog();
            }
        });
        logDialog.setOnDismissListener(new android.content.DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(android.content.DialogInterface dialog) {
                cancelPendingLogScroll();
                mainHandler.removeCallbacks(logRefreshRunnable);
                logRefreshScheduled = false;
                logFollowTail = false;
                logScrollingProgrammatically = false;
                logDialog = null;
                logTextView = null;
                logScrollView = null;
                logProgressBar = null;
                logStatusView = null;
                logSecondaryButton = null;
                logShareButton = null;
                logPrimaryButton = null;
                logText.clear();
                renderedLogLines = 0;
            }
        });
        logDialog.show();
        updateLogFooter();
        updateProgressView();
        renderLog();
    }

    private void updateLogFooter() {
        if (logDialog == null) {
            return;
        }
        TextView status = logStatusView;
        MaterialButton secondary = logSecondaryButton;
        MaterialButton share = logShareButton;
        MaterialButton primary = logPrimaryButton;
        if (status == null || secondary == null || share == null || primary == null) {
            return;
        }
        int statusColor;
        String statusText;
        if (building) {
            statusText = buildProgress > 0 ? "打包中 " + buildProgress + "%" : "打包中…";
            statusColor = colorAccent;
            secondary.setText("后台运行");
            secondary.setEnabled(true);
            share.setVisibility(View.GONE);
            primary.setText("正在打包…");
            primary.setEnabled(false);
            primary.setAlpha(0.55f);
        } else if (finished && success) {
            statusText = "打包完成";
            statusColor = Color.rgb(67, 160, 71);
            secondary.setText("关闭");
            secondary.setEnabled(true);
            share.setVisibility(View.VISIBLE);
            share.setEnabled(true);
            share.setAlpha(1f);
            primary.setText("安装");
            primary.setEnabled(true);
            primary.setAlpha(1f);
        } else if (finished) {
            statusText = "打包失败";
            statusColor = Color.rgb(229, 57, 53);
            secondary.setText("重新打包");
            secondary.setEnabled(true);
            share.setVisibility(View.GONE);
            primary.setText("关闭");
            primary.setEnabled(true);
            primary.setAlpha(1f);
        } else {
            return;
        }
        status.setText(statusText);
        status.setTextColor(statusColor);
        status.setBackground(rounded(ColorUtils.setAlphaComponent(statusColor, 38), 20));
        ProgressBar progress = logProgressBar;
        if (progress != null) {
            progress.setProgress(Math.max(0, Math.min(100, buildProgress)));
            progress.setProgressTintList(ColorStateList.valueOf(statusColor));
        }
        styleButton(secondary, colorCard, colorTextPrimary);
        styleButton(share, colorCard, colorTextPrimary);
        styleButton(primary, colorAccent, onAccentColor());
    }

    private void appendLog(String line) {
        if (line == null || line.isEmpty()) {
            return;
        }
        logLines.add(line);
        advanceProgress(line);
        scheduleLogRefresh();
    }

    /** 合并同一帧内的多行日志，避免每来一行就重建并重排整段文本。 */
    private void scheduleLogRefresh() {
        if (logRefreshScheduled) {
            return;
        }
        logRefreshScheduled = true;
        mainHandler.post(logRefreshRunnable);
    }

    /** Advances the progress by log milestone; it never moves backwards. */
    private void advanceProgress(String line) {
        int target = buildProgress;
        if (line.startsWith("▶ 解压模板")) {
            target = 5;
        } else if (line.startsWith("▶ 编译 AndroidManifest")) {
            target = 15;
        } else if (line.startsWith("AndroidManifest.xml 编译完成")) {
            target = 20;
        } else if (line.startsWith("▶ 资源清理优化")) {
            target = 22;
        } else if (line.startsWith("DEX 迁移")) {
            target = 30;
        } else if (line.startsWith("DEX 重新划分")) {
            target = 35;
        } else if (line.startsWith("配置 Base64")) {
            target = 40;
        } else if (line.startsWith("应用与主题 Base64")) {
            target = 42;
        } else if (line.startsWith("页面安全校验")) {
            target = 45;
        } else if (line.startsWith("▶ 编译并加密 Lua")) {
            target = 48;
        } else if (line.startsWith("Lua 转 SO：正在")) {
            target = 52;
        } else if (line.startsWith("Lua 转 SO：已生成")) {
            target = 70;
        } else if (line.startsWith("▶ 生成 APK")) {
            target = 60;
        } else if (line.startsWith("APK 性能优化")) {
            target = 80;
        } else if (line.startsWith("▶ 对齐并签名 APK")) {
            target = 75;
        } else if (line.startsWith("APK 对齐完成")) {
            target = 86;
        } else if (line.startsWith("APK 签名：")) {
            target = 90;
        } else if (line.startsWith("APK 签名完成")) {
            target = 95;
        } else if (line.startsWith("正在输出 APK 到自定义文件夹")) {
            target = 97;
        } else if (line.startsWith("打包成功")) {
            target = 100;
        }
        if (target > buildProgress) {
            buildProgress = target;
        }
    }

    private void updateProgressView() {
        if (logDialog == null) {
            return;
        }
        if (logProgressBar != null) {
            logProgressBar.setProgress(Math.max(0, Math.min(100, buildProgress)));
        }
        if (building && logStatusView != null) {
            logStatusView.setText(buildProgress > 0
                    ? "打包中 " + buildProgress + "%" : "打包中…");
        }
    }

    /** Writes the current log to the app's external files dir and shares it as text. */
    private void saveAndShareLog() {
        try {
            File base = activity.getExternalFilesDir(null);
            if (base == null) {
                base = activity.getFilesDir();
            }
            File dir = new File(base, "logs");
            if (!dir.exists() && !dir.mkdirs()) {
                throw new IOException("无法创建日志目录");
            }
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
                    .format(new Date());
            File file = new File(dir, projectDir.getName() + "_build_" + stamp + ".log");
            StringBuilder builder = new StringBuilder();
            for (String line : logLines) {
                builder.append(line).append('\n');
            }
            try (FileOutputStream output = new FileOutputStream(file)) {
                output.write(builder.toString().getBytes(StandardCharsets.UTF_8));
            }
            Toast.makeText(activity, "日志已保存：" + file.getAbsolutePath(),
                    Toast.LENGTH_LONG).show();
            Uri uri = FileProvider.getUriForFile(activity,
                    "net.fusionapp.FileProvider", file);
            Intent share = new Intent(Intent.ACTION_SEND);
            share.setType("text/plain");
            share.putExtra(Intent.EXTRA_STREAM, uri);
            share.putExtra(Intent.EXTRA_SUBJECT, file.getName());
            share.putExtra(Intent.EXTRA_TEXT, builder.toString());
            share.setClipData(ClipData.newUri(activity.getContentResolver(),
                    file.getName(), uri));
            share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(Intent.createChooser(share, "分享打包日志"));
        } catch (Throwable error) {
            Toast.makeText(activity, "无法保存日志：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    /** 只把尚未渲染的日志行追加进持久化 SpannableStringBuilder，避免每次重扫全部日志。 */
    private boolean appendPendingLogLines() {
        int total = logLines.size();
        if (renderedLogLines >= total) {
            return false;
        }
        for (int i = renderedLogLines; i < total; i++) {
            String line = logLines.get(i);
            int start = logText.length();
            logText.append(line).append('\n');
            int end = logText.length();
            if (line.startsWith("▶")) {
                logText.setSpan(new ForegroundColorSpan(colorAccent), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                logText.setSpan(new StyleSpan(Typeface.BOLD), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (line.startsWith("[")) {
                int close = line.indexOf(']');
                if (close > 0) {
                    logText.setSpan(new ForegroundColorSpan(colorAccent), start, start + close + 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                    logText.setSpan(new StyleSpan(Typeface.BOLD), start, start + close + 1,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                }
            } else if (line.startsWith("打包成功")) {
                logText.setSpan(new ForegroundColorSpan(Color.rgb(67, 160, 71)), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
                logText.setSpan(new StyleSpan(Typeface.BOLD), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (line.startsWith("打包失败") || line.contains("失败：")) {
                logText.setSpan(new ForegroundColorSpan(Color.rgb(229, 57, 53)), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            } else if (line.startsWith("打包配置：")) {
                logText.setSpan(new StyleSpan(Typeface.BOLD), start, end,
                        Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        renderedLogLines = total;
        return true;
    }

    private void renderLog() {
        if (logDialog == null || logTextView == null || logScrollView == null) {
            return;
        }
        boolean changed = appendPendingLogLines();
        if (!changed && logTextView.getText().length() == logText.length()) {
            if (logFollowTail) {
                scrollLogToEndAfterLayout(logScrollView);
            }
            return;
        }
        logTextView.setText(new SpannableStringBuilder(logText));
        if (logFollowTail) {
            scrollLogToEndAfterLayout(logScrollView);
        }
    }

    /**
     * Keeps one explicit follow-tail state per dialog. Probing isLogAtBottom()
     * at every render raced with TextView layout and the BottomSheet's height
     * changes, and could stop following in the middle of a build. Only a real
     * user scroll changes this state; programmatic scrolls do not.
     */
    private void installLogFollowTracking(View root, final NestedScrollView scroll) {
        logFollowTail = true;
        logScrollingProgrammatically = false;
        scroll.setOnScrollChangeListener(new NestedScrollView.OnScrollChangeListener() {
            @Override
            public void onScrollChange(NestedScrollView v, int scrollX, int scrollY,
                                       int oldScrollX, int oldScrollY) {
                if (!logScrollingProgrammatically) {
                    logFollowTail = isLogAtBottom(v);
                }
            }
        });
        View.OnLayoutChangeListener layoutListener = new View.OnLayoutChangeListener() {
            @Override
            public void onLayoutChange(View v, int left, int top, int right, int bottom,
                                       int oldLeft, int oldTop, int oldRight, int oldBottom) {
                if (logFollowTail) {
                    scrollLogToEndAfterLayout(scroll);
                }
            }
        };
        scroll.addOnLayoutChangeListener(layoutListener);
        View text = root.findViewById(R.id.build_log_text);
        if (text != null) {
            text.addOnLayoutChangeListener(layoutListener);
        }
    }

    private void scrollLogToBottom(NestedScrollView scroll) {
        View content = scroll.getChildAt(0);
        if (content == null) {
            return;
        }
        int bottom = content.getBottom() + scroll.getPaddingBottom();
        ViewGroup.LayoutParams params = content.getLayoutParams();
        if (params instanceof ViewGroup.MarginLayoutParams) {
            bottom += ((ViewGroup.MarginLayoutParams) params).bottomMargin;
        }
        int targetY = Math.max(0, bottom - scroll.getHeight());
        logScrollingProgrammatically = true;
        try {
            // fullScroll() is animated in this AndroidX version. During its
            // intermediate frames the scroll listener cannot tell that this is
            // programmatic, marks the log as scrolled-up, and auto-follow stops.
            // A direct scrollTo reaches the newest line in the same frame.
            scroll.scrollTo(0, targetY);
        } finally {
            logScrollingProgrammatically = false;
        }
    }

    /**
     * TextView#setText schedules a layout pass. A plain post() can run before that
     * pass and fullScroll() would then use the old content height, leaving newly
     * appended lines below the viewport. Wait for pre-draw, when the new bounds are
     * available, and scroll once for the whole batch of pending log updates.
     */
    private void scrollLogToEndAfterLayout(final NestedScrollView scroll) {
        if (pendingLogScrollListener != null) {
            return;
        }
        final ViewTreeObserver observer = scroll.getViewTreeObserver();
        if (!observer.isAlive()) {
            if (logFollowTail) {
                scrollLogToBottom(scroll);
            }
            return;
        }
        pendingLogScrollView = scroll;
        pendingLogScrollListener = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                if (pendingLogScrollListener == this) {
                    ViewTreeObserver current = scroll.getViewTreeObserver();
                    if (current.isAlive()) {
                        current.removeOnPreDrawListener(this);
                    }
                    pendingLogScrollListener = null;
                    pendingLogScrollView = null;
                }
                if (logDialog != null && logFollowTail) {
                    scrollLogToBottom(scroll);
                }
                return true;
            }
        };
        observer.addOnPreDrawListener(pendingLogScrollListener);
    }

    private void cancelPendingLogScroll() {
        if (pendingLogScrollListener != null && pendingLogScrollView != null) {
            ViewTreeObserver observer = pendingLogScrollView.getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnPreDrawListener(pendingLogScrollListener);
            }
        }
        pendingLogScrollListener = null;
        pendingLogScrollView = null;
    }

    private boolean isLogAtBottom(NestedScrollView scroll) {
        View child = scroll.getChildAt(0);
        if (child == null || child.getHeight() <= scroll.getHeight()) {
            return true;
        }
        int tolerance = Math.max(1, Math.round(
                activity.getResources().getDisplayMetrics().density * 6f));
        return scroll.getScrollY() + scroll.getHeight() + tolerance >= child.getBottom();
    }
}
