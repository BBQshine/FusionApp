package net.fusionapp.ui.fragment.about;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import net.fusionapp.R;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

/** Actions used by the About page (share installed APK, QQ group, author contact). */
public final class AboutActions {

    public static final String QQ_GROUP_NUMBER = "568348308";
    public static final String AUTHOR_QQ = "3052673198";

    private static final String[] QQ_PACKAGES = {
            "com.tencent.mobileqq", "com.tencent.qqlite", "com.tencent.minihd.qq"
    };
    private static final String QQ_GROUP_URI =
            "mqqapi://card/show_pslcard?src_type=internal&version=1&uin="
                    + QQ_GROUP_NUMBER + "&card_type=group&source=qrcode";

    private AboutActions() {
    }

    /** Shares the APK of the currently installed FusionApp with other apps. */
    public static void shareCurrentApk(final Activity activity) {
        if (activity == null || activity.isFinishing()) {
            return;
        }
        final Context appContext = activity.getApplicationContext();
        new Thread(() -> {
            try {
                ApplicationInfo info = appContext.getPackageManager()
                        .getApplicationInfo(appContext.getPackageName(), 0);
                File source = new File(info.sourceDir);
                if (!source.isFile()) {
                    throw new IllegalStateException("找不到当前安装包");
                }
                File dir = new File(appContext.getCacheDir(), "share");
                if (!dir.isDirectory() && !dir.mkdirs()) {
                    throw new IllegalStateException("无法创建分享缓存目录");
                }
                String version = versionName(appContext);
                File target = new File(dir, "FusionApp-" + version + ".apk");
                copyFile(source, target);
                Uri uri = FileProvider.getUriForFile(appContext,
                        "net.fusionapp.FileProvider", target);
                final String apkName = target.getName();
                activity.runOnUiThread(() -> {
                    if (activity.isFinishing()) {
                        return;
                    }
                    Intent share = new Intent(Intent.ACTION_SEND);
                    share.setType("application/vnd.android.package-archive");
                    share.putExtra(Intent.EXTRA_STREAM, uri);
                    share.putExtra(Intent.EXTRA_SUBJECT, apkName);
                    share.setClipData(ClipData.newUri(activity.getContentResolver(),
                            apkName, uri));
                    share.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    try {
                        activity.startActivity(Intent.createChooser(share, "分享当前安装包"));
                    } catch (Throwable error) {
                        Toast.makeText(activity,
                                "无法分享安装包：" + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Throwable error) {
                activity.runOnUiThread(() -> {
                    if (!activity.isFinishing()) {
                        Toast.makeText(activity,
                                "分享安装包失败：" + error.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }, "about-share-apk").start();
    }

    public static String versionName(Context context) {
        try {
            String name = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
            if (name != null && !name.isEmpty()) {
                return name;
            }
        } catch (Throwable ignored) {
        }
        return net.fusionapp.BuildConfig.VERSION_NAME;
    }

    /** Opens QQ's group card/join page when QQ is installed; otherwise prompts. */
    public static void joinQqGroup(Activity activity) {
        if (activity == null) {
            return;
        }
        String qqPackage = findInstalledQq(activity);
        if (qqPackage == null) {
            Toast.makeText(activity, R.string.qq_not_installed, Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(QQ_GROUP_URI));
        intent.setPackage(qqPackage);
        try {
            activity.startActivity(intent);
        } catch (Throwable first) {
            try {
                Intent fallback = new Intent(Intent.ACTION_VIEW, Uri.parse(QQ_GROUP_URI));
                activity.startActivity(fallback);
            } catch (Throwable second) {
                Toast.makeText(activity, R.string.qq_join_failed, Toast.LENGTH_SHORT).show();
            }
        }
    }

    public static void copyAuthorQq(Activity activity) {
        if (activity == null) {
            return;
        }
        try {
            ClipboardManager clipboard = (ClipboardManager)
                    activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("author_qq", AUTHOR_QQ));
            }
            Toast.makeText(activity, R.string.author_qq_copied, Toast.LENGTH_SHORT).show();
        } catch (Throwable error) {
            Toast.makeText(activity,
                    activity.getString(R.string.author_qq_format, AUTHOR_QQ),
                    Toast.LENGTH_SHORT).show();
        }
    }

    private static String findInstalledQq(Context context) {
        PackageManager manager = context.getPackageManager();
        for (String pkg : QQ_PACKAGES) {
            try {
                manager.getPackageInfo(pkg, 0);
                return pkg;
            } catch (PackageManager.NameNotFoundException ignored) {
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static void copyFile(File source, File target) throws Exception {
        File parent = target.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
            throw new IllegalStateException("无法创建分享缓存目录");
        }
        File temp = new File(target.getParentFile(), target.getName() + ".tmp");
        byte[] buffer = new byte[64 * 1024];
        try (InputStream in = new BufferedInputStream(new FileInputStream(source));
             OutputStream out = new BufferedOutputStream(new FileOutputStream(temp))) {
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        }
        if (target.exists() && !target.delete()) {
            // If the old copy cannot be replaced, fall through and reuse it only
            // when it has the same size; otherwise fail explicitly.
            if (target.length() != source.length()) {
                temp.delete();
                throw new IllegalStateException("无法更新分享缓存文件");
            }
            temp.delete();
            return;
        }
        if (!temp.renameTo(target)) {
            temp.delete();
            throw new IllegalStateException("无法写入分享缓存文件");
        }
    }
}
