package net.fusionapp.update;

import android.app.Activity;
import android.content.ClipData;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.graphics.ColorUtils;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import net.fusionapp.R;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** The GitHub update BottomSheet with changelog, link and resumable download controls. */
final class UpdateDialog implements UpdateDownloader.Listener {

    private static final String APK_MIME = "application/vnd.android.package-archive";

    private final Activity activity;
    private final UpdateInfo info;
    private final UpdateDownloader downloader;
    private final Runnable onDismiss;
    private BottomSheetDialog dialog;
    private MaterialButton action;
    private MaterialButton skip;
    private ProgressBar progress;
    private TextView percent;
    private TextView status;
    private int accent;

    private UpdateDialog(Activity activity, UpdateInfo info, Runnable onDismiss) {
        this.activity = activity;
        this.info = info;
        this.onDismiss = onDismiss;
        this.downloader = UpdateDownloader.get(activity);
    }

    static void show(Activity activity, UpdateInfo info, Runnable onDismiss) {
        if (activity == null || activity.isFinishing() || info == null) {
            if (onDismiss != null) {
                onDismiss.run();
            }
            return;
        }
        new UpdateDialog(activity, info, onDismiss).open();
    }

    private void open() {
        dialog = new BottomSheetDialog(activity);
        View root = LayoutInflater.from(activity).inflate(R.layout.dialog_app_update, null);
        int height = (int) (activity.getResources().getDisplayMetrics().heightPixels * 0.87f);
        root.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, height));
        dialog.setContentView(root);
        accent = ContextCompat.getColor(activity, R.color.colorAccent);
        int textPrimary = resolveColor(android.R.attr.textColorPrimary, Color.DKGRAY);
        int textSecondary = resolveColor(android.R.attr.textColorSecondary, Color.GRAY);
        int surface = resolveColor(android.R.attr.colorBackground, Color.WHITE);
        if (dialog.getWindow() != null && dialog.getWindow().getDecorView().getBackground()
                instanceof ColorDrawable) {
            surface = ((ColorDrawable) dialog.getWindow().getDecorView().getBackground()).getColor();
        }
        int card = ColorUtils.blendARGB(surface, textPrimary,
                ColorUtils.calculateLuminance(surface) > 0.5 ? 0.055f : 0.075f);
        int onAccent = ColorUtils.calculateLuminance(accent) > 0.5 ? Color.BLACK : Color.WHITE;

        TextView title = (TextView) root.findViewById(R.id.update_title);
        title.setText("发现新版本 " + info.displayVersion());
        String currentName = UpdatePreferences.currentVersionName(activity);
        String currentLabel = currentName.isEmpty() ? "当前版本" : "当前 v" + currentName;
        ((TextView) root.findViewById(R.id.update_subtitle))
                .setText(currentLabel + "  →  最新 " + info.displayVersion());
        TextView badge = (TextView) root.findViewById(R.id.update_badge);
        badge.setTextColor(accent);
        GradientDrawable badgeBg = rounded(ColorUtils.setAlphaComponent(accent, 40), 20);
        badge.setBackground(badgeBg);
        TextView releaseName = (TextView) root.findViewById(R.id.update_release_name);
        releaseName.setText(info.releaseName.isEmpty() ? info.tagName : info.releaseName);
        TextView meta = (TextView) root.findViewById(R.id.update_meta);
        StringBuilder metaText = new StringBuilder();
        if (!info.tagName.isEmpty()) {
            metaText.append(info.tagName);
        }
        if (info.publishedAtMillis > 0) {
            if (metaText.length() > 0) {
                metaText.append(" · ");
            }
            metaText.append(new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                    .format(new Date(info.publishedAtMillis)));
        }
        if (info.assetSize > 0) {
            if (metaText.length() > 0) {
                metaText.append(" · ");
            }
            metaText.append(formatBytes(info.assetSize));
        }
        meta.setText(metaText);

        View scroll = root.findViewById(R.id.update_changelog_scroll);
        scroll.setBackground(rounded(card, 18));
        TextView changelog = (TextView) root.findViewById(R.id.update_changelog);
        changelog.setTextColor(textPrimary);
        changelog.setText(UpdateChangelogFormatter.format(activity, info.changelog));

        View linkBox = root.findViewById(R.id.update_link_box);
        linkBox.setBackground(rounded(card, 14));
        TextView link = (TextView) root.findViewById(R.id.update_link);
        final String linkUrl = !info.assetUrl.isEmpty() ? info.assetUrl : info.releaseUrl;
        link.setText(linkUrl.isEmpty() ? "该版本暂未提供安装包链接" : linkUrl);
        link.setTextColor(accent);
        link.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openInBrowser(linkUrl);
            }
        });

        progress = (ProgressBar) root.findViewById(R.id.update_progress);
        progress.setProgressTintList(ColorStateList.valueOf(accent));
        percent = (TextView) root.findViewById(R.id.update_percent);
        status = (TextView) root.findViewById(R.id.update_status);
        status.setTextColor(textSecondary);
        action = (MaterialButton) root.findViewById(R.id.update_action);
        skip = (MaterialButton) root.findViewById(R.id.update_skip);
        styleButton(action, accent, onAccent);
        styleButton(skip, card, textPrimary);
        action.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleAction();
            }
        });
        skip.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                UpdateDownloader.State state = downloader.getState();
                if (state == UpdateDownloader.State.DOWNLOADING
                        || state == UpdateDownloader.State.VERIFYING) {
                    return;
                }
                UpdatePreferences.skipTag(activity, info.tagName);
                Toast.makeText(activity, "已跳过 " + info.displayVersion()
                        + "，发布新版本时会再次提醒", Toast.LENGTH_SHORT).show();
                dialog.dismiss();
            }
        });
        dialog.setOnShowListener(new DialogInterface.OnShowListener() {
            @Override
            public void onShow(DialogInterface d) {
                View sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
                if (sheet != null) {
                    BottomSheetBehavior<View> behavior = BottomSheetBehavior.from(sheet);
                    behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
                    behavior.setSkipCollapsed(true);
                }
                refreshUi();
            }
        });
        dialog.setOnDismissListener(new DialogInterface.OnDismissListener() {
            @Override
            public void onDismiss(DialogInterface d) {
                downloader.removeListener(UpdateDialog.this);
                if (onDismiss != null) {
                    onDismiss.run();
                }
            }
        });
        downloader.addListener(this);
        dialog.show();
        downloader.bind(info);
        refreshUi();
    }

    @Override
    public void onUpdateDownloadChanged() {
        if (activity.isFinishing() || dialog == null || !dialog.isShowing()) {
            return;
        }
        refreshUi();
    }

    private void handleAction() {
        UpdateDownloader.State state = downloader.getState();
        if (state == UpdateDownloader.State.FAILED && info.assetUrl.isEmpty()) {
            openInBrowser(info.releaseUrl);
            return;
        }
        if (state == UpdateDownloader.State.IDLE
                || state == UpdateDownloader.State.PAUSED
                || state == UpdateDownloader.State.FAILED) {
            downloader.startOrResume();
        } else if (state == UpdateDownloader.State.DOWNLOADING) {
            if (!downloader.isPauseRequested()) {
                downloader.pause();
                refreshUi();
            }
        } else if (state == UpdateDownloader.State.COMPLETE) {
            installDownloadedApk();
        }
    }

    private void refreshUi() {
        if (dialog == null || action == null) {
            return;
        }
        UpdateDownloader.State state = downloader.getState();
        long done = downloader.getDownloadedBytes();
        long total = downloader.getTotalBytes();
        int p = downloader.getProgressPercent();
        progress.setIndeterminate(state == UpdateDownloader.State.VERIFYING
                || (state == UpdateDownloader.State.DOWNLOADING && total <= 0));
        if (!progress.isIndeterminate()) {
            progress.setProgress(p);
        }
        percent.setText(downloader.isPauseRequested()
                && state == UpdateDownloader.State.DOWNLOADING ? "暂停中" : p + "%");
        String stateText;
        String actionText;
        boolean actionEnabled = true;
        boolean skipEnabled = true;
        boolean cancelable = true;
        if (state == UpdateDownloader.State.IDLE) {
            stateText = total > 0
                    ? "点击下载开始，支持暂停、继续和断点续传"
                    : "点击下载开始，支持暂停、继续和断点续传";
            actionText = "下载并安装";
        } else if (state == UpdateDownloader.State.DOWNLOADING) {
            if (downloader.isPauseRequested()) {
                stateText = "正在暂停，已保留 " + formatBytes(done);
                actionText = "正在暂停…";
                actionEnabled = false;
            } else {
                stateText = "正在下载 " + formatBytes(done)
                        + (total > 0 ? " / " + formatBytes(total) : "");
                actionText = "暂停下载";
            }
            skipEnabled = false;
            cancelable = false;
        } else if (state == UpdateDownloader.State.PAUSED) {
            stateText = "已暂停，已下载 " + formatBytes(done)
                    + (total > 0 ? " / " + formatBytes(total) : "")
                    + "；点击继续会从断点接着下载";
            actionText = "继续下载";
        } else if (state == UpdateDownloader.State.VERIFYING) {
            stateText = "下载完成，正在校验安装包…";
            actionText = "正在校验…";
            actionEnabled = false;
            skipEnabled = false;
            cancelable = false;
        } else if (state == UpdateDownloader.State.COMPLETE) {
            stateText = "安装包已下载并校验完成，点击“安装更新”打开系统安装器";
            actionText = "安装更新";
            actionEnabled = downloader.getFile() != null && downloader.getFile().isFile();
        } else {
            String error = downloader.getErrorMessage();
            stateText = "下载失败：" + (error.isEmpty() ? "未知错误" : error);
            if (done > 0 && total > 0) {
                stateText += "\n已保留 " + formatBytes(done) + " / " + formatBytes(total)
                        + "，重试会从断点继续";
            }
            actionText = done > 0 ? "重试并继续下载" : "重试下载";
            if (info.assetUrl.isEmpty()) {
                actionText = "打开发布页";
            }
        }
        status.setText(stateText);
        action.setText(actionText);
        action.setEnabled(actionEnabled);
        action.setAlpha(actionEnabled ? 1f : 0.55f);
        skip.setEnabled(skipEnabled);
        skip.setAlpha(skipEnabled ? 1f : 0.5f);
        dialog.setCancelable(cancelable);
        dialog.setCanceledOnTouchOutside(cancelable);
    }

    private void installDownloadedApk() {
        final File apk = downloader.getFile();
        if (apk == null || !apk.isFile()) {
            Toast.makeText(activity, "安装包文件不存在，请重新下载", Toast.LENGTH_SHORT).show();
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                && !activity.getPackageManager().canRequestPackageInstalls()) {
            Toast.makeText(activity, "请允许本应用“安装未知应用”，返回后再次点击安装更新",
                    Toast.LENGTH_LONG).show();
            try {
                Intent permission = new Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:" + activity.getPackageName()));
                activity.startActivity(permission);
            } catch (Throwable error) {
                Toast.makeText(activity, "无法打开安装权限设置：" + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
            return;
        }
        try {
            Uri uri = FileProvider.getUriForFile(activity,
                    "net.fusionapp.FileProvider", apk);
            Intent install = new Intent(Intent.ACTION_VIEW);
            install.setDataAndType(uri, APK_MIME);
            install.setClipData(ClipData.newRawUri(apk.getName(), uri));
            install.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            activity.startActivity(install);
        } catch (Throwable error) {
            Toast.makeText(activity, "无法拉起系统安装器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void openInBrowser(String url) {
        if (url == null || url.isEmpty()) {
            return;
        }
        try {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.addCategory(Intent.CATEGORY_BROWSABLE);
            activity.startActivity(intent);
        } catch (Throwable error) {
            Toast.makeText(activity, "没有可用的浏览器", Toast.LENGTH_SHORT).show();
        }
    }

    private static String formatBytes(long bytes) {
        if (bytes <= 0) {
            return "0 B";
        }
        if (bytes >= 1024L * 1024L * 1024L) {
            return String.format(Locale.US, "%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
        }
        if (bytes >= 1024L * 1024L) {
            return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0));
        }
        if (bytes >= 1024L) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return bytes + " B";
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

    private GradientDrawable rounded(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(radiusDp * activity.getResources().getDisplayMetrics().density);
        return drawable;
    }

    private static void styleButton(MaterialButton button, int background, int foreground) {
        button.setBackgroundTintList(ColorStateList.valueOf(background));
        button.setTextColor(foreground);
    }
}
