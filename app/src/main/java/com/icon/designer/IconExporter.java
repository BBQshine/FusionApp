package com.icon.designer;

import android.content.ContentValues;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.List;
import java.util.Locale;

/**
 * 图标落盘工具（「图标仓库」的写盘层）。
 *
 * 契约约束（见《图标仓库接管契约》）：
 *  - 回传给宿主的文件【必须】位于 Context.getExternalFilesDir("material-icons") 之下，
 *    否则宿主会走 copyFile 分支，SVG 不会被栅格化成 24dp PNG；
 *  - 返回前必须已写完并 flush，调用方 onActivityResult 会立即读取；
 *  - 文件名会成为项目 mImagesDir 下的资源名，禁止空格/中文/斜杠/冒号，且要带来源前缀，
 *    避免与内置图标同名导致「第二次点击不生效」。
 *
 * 因此真正的矢量缓存统一成：material-icons/<local|online>/<分类>/ic_xxx_<hash>.svg。
 * 项目侧把仓库图标复制到 images 时会栅格化成 24dp PNG，项目内文件名统一为
 * .png；选择模式通过 {@link #cacheSvgForProject} 返回 .png 结尾的交接文件名。
 */
public final class IconExporter {

    public static final String DIR_NAME = "material-icons";

    private IconExporter() {}

    /** 契约目录：getExternalFilesDir("material-icons")，不可用时返回 null */
    public static File materialIconsDir(Context ctx) {
        File dir = ctx.getExternalFilesDir(DIR_NAME);
        if (dir == null) return null;
        if (!dir.exists() && !dir.mkdirs()) return null;
        return dir;
    }

    /** 判断某个文件是否落在契约目录下（供调用方自检） */
    public static boolean isInMaterialIcons(Context ctx, File file) {
        if (file == null) return false;
        File base = ctx.getExternalFilesDir(DIR_NAME);
        if (base == null) return false;
        String p = file.getAbsolutePath();
        String b = base.getAbsolutePath();
        return p.equals(b) || p.startsWith(b + File.separator);
    }

    /**
     * 把图标写成真正的 SVG 缓存并返回 File，供「制作图标」等设计器入口使用。
     * 失败（无外部存储 / IO 异常）返回 null —— 调用方据此【不】setResult。
     */
    public static File cacheSvg(Context ctx, IconEntry icon) {
        return cacheSvg(ctx, icon, ".svg");
    }

    /**
     * 项目选图场景的临时交接文件：内容仍是 SVG，供宿主的 EditorHelper 栅格化为
     * 24dp PNG 后写入 project/images；文件名的 .png 仅用于让宿主按新命名规则
     * 保存目标文件（内容识别仍按 material-icons 路径走 SVG 栅格化）。
     */
    public static File cacheSvgForProject(Context ctx, IconEntry icon) {
        return cacheSvg(ctx, icon, ".png");
    }

    private static File cacheSvg(Context ctx, IconEntry icon, String suffix) {
        if (icon == null) return null;
        File base = materialIconsDir(ctx);
        if (base == null) return null;

        boolean online = "iconfont".equals(icon.category);
        String group = online ? "online" : "local";
        File dir = new File(new File(base, group), safe(icon.category));
        if (!dir.exists() && !dir.mkdirs()) return null;

        // 前缀区分来源；hash 保证不同图标即使重名也不互相覆盖，同一图标始终同一路径
        String name = (online ? "ic_on_" : "ic_local_") + safe(icon.name)
                + "_" + shortHash(icon) + suffix;
        File out = new File(dir, name);
        return writeText(out, icon.toSvgXml()) ? out : null;
    }

    /** 浏览模式「保存 SVG 文件」：写到 material-icons/export/，带回时间戳避免覆盖 */
    public static File exportSvg(Context ctx, IconEntry icon) {
        if (icon == null) return null;
        File base = materialIconsDir(ctx);
        if (base == null) return null;
        File dir = new File(base, "export");
        if (!dir.exists() && !dir.mkdirs()) return null;
        String name = "ic_" + safe(icon.name) + "_" + System.currentTimeMillis() + ".svg";
        File out = new File(dir, name);
        return writeText(out, icon.toSvgXml()) ? out : null;
    }

    /**
     * 把图标栅格化成 PNG 存入系统相册（Pictures/IconLibrary）。
     * @return 成功时返回可读描述；失败返回 null（不抛异常）
     */
    public static String savePngToGallery(Context ctx, IconEntry icon) {
        if (icon == null) return null;
        Bitmap bmp = renderPng(icon, 512);
        if (bmp == null) return null;
        String name = "ic_" + safe(icon.name) + "_" + System.currentTimeMillis() + ".png";
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues v = new ContentValues();
                v.put(MediaStore.Images.Media.DISPLAY_NAME, name);
                v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
                v.put("relative_path", Environment.DIRECTORY_PICTURES + "/IconLibrary"); // API29 字段名，用字符串兼容低 compileSdk
                v.put("is_pending", 1);
                Uri uri = ctx.getContentResolver()
                        .insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
                if (uri == null) return null;
                OutputStream os = ctx.getContentResolver().openOutputStream(uri);
                if (os == null) return null;
                try {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                    os.flush();
                } finally {
                    os.close();
                }
                v.clear();
                v.put("is_pending", 0);
                ctx.getContentResolver().update(uri, v, null, null);
                return "已保存到相册：Pictures/IconLibrary/" + name;
            }
            String url = MediaStore.Images.Media.insertImage(
                    ctx.getContentResolver(), bmp, name, "IconLibrary");
            return url == null ? null : "已保存到相册：" + name;
        } catch (Throwable t) {
            // 权限不足 / 相册不可写：静默失败，由调用方提示
            return null;
        }
    }

    /** 白底 + 深色图标，512×512，四周留 9% 边距 */
    public static Bitmap renderPng(IconEntry icon, int size) {
        if (icon == null || size <= 0) return null;
        List<Path> paths = icon.getPaths();
        if (paths == null || paths.isEmpty()) return null;

        Bitmap bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        c.drawColor(Color.WHITE);

        float vw = Math.max(1f, icon.viewBox[2]);
        float vh = Math.max(1f, icon.viewBox[3]);
        float avail = size * 0.82f;
        float scale = Math.min(avail / vw, avail / vh);

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        p.setColor(0xFF212121);

        c.save();
        c.translate(size / 2f, size / 2f);
        c.scale(scale, scale);
        c.translate(-vw / 2f - icon.viewBox[0], -vh / 2f - icon.viewBox[1]);
        for (Path path : paths) c.drawPath(path, p);
        c.restore();
        return bmp;
    }

    // ==================== 内部 ====================

    private static boolean writeText(File file, String text) {
        FileOutputStream fos = null;
        try {
            fos = new FileOutputStream(file);
            fos.write(text.getBytes("UTF-8"));
            fos.flush();
            try {
                fos.getFD().sync(); // 契约要求返回即可被读取，尽量让数据真正落盘
            } catch (Exception ignored) {
                // 部分设备不支持 fsync，忽略
            }
            return true;
        } catch (Exception e) {
            return false;
        } finally {
            if (fos != null) {
                try { fos.close(); } catch (Exception ignored) {}
            }
        }
    }

    /** 只保留 [A-Za-z0-9_.-]，其余替换为下划线，并限长 48 */
    private static String safe(String s) {
        if (s == null || s.isEmpty()) return "icon";
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length() && sb.length() < 48; i++) {
            char ch = s.charAt(i);
            boolean ok = (ch >= 'a' && ch <= 'z') || (ch >= 'A' && ch <= 'Z')
                    || (ch >= '0' && ch <= '9') || ch == '_' || ch == '-';
            sb.append(ok ? ch : '_');
        }
        String out = sb.toString();
        return out.isEmpty() ? "icon" : out;
    }

    /** 基于名称/路径结构的稳定短哈希：同一图标恒定，不同图标大概率不同 */
    private static String shortHash(IconEntry icon) {
        int h = 17;
        h = h * 31 + icon.name.hashCode();
        List<Path> paths = icon.getPaths();
        h = h * 31 + (paths == null ? 0 : paths.size());
        h = h * 31 + (int) icon.viewBox[2];
        h = h * 31 + (int) icon.viewBox[3];
        String hex = Integer.toHexString(h);
        if (hex.length() > 6) hex = hex.substring(hex.length() - 6);
        return hex.toLowerCase(Locale.US);
    }
}
