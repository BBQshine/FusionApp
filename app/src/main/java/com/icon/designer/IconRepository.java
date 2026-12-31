package com.icon.designer;

import android.content.Context;
import android.graphics.Path;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * 从 assets/material-icons.zip 加载图标。
 *
 * 真实 zip 结构（已核对）：
 *   - 路径形如 \"category/icon_name.svg\"，所有图标文件统一带 .svg 后缀
 *   - 内容为标准 SVG，元素包含 path / circle / rect / polygon / g / defs / clipPath / use
 *   - viewBox 多数为 0 0 24 24，少数为 12 12（如 priority_high_12px）
 *
 * 纯 Java + Android SDK，不读取任何 res 资源。
 */
public class IconRepository {
    private static final Pattern TAG = Pattern.compile("<(/?)([a-zA-Z][\\w:-]*)([^>]*?)(/?)>");
    private static final Pattern D_ATTR = Pattern.compile("\\bd\\s*=\\s*([\"'])(.*?)\\1", Pattern.DOTALL);
    private static final Pattern FILL_ATTR = Pattern.compile("\\bfill\\s*=\\s*([\"'])(.*?)\\1", Pattern.CASE_INSENSITIVE);
    private static final Pattern VIEWBOX_ATTR = Pattern.compile("\\bviewBox\\s*=\\s*([\"'])(.*?)\\1", Pattern.CASE_INSENSITIVE);
    private static final Pattern NUMBER = Pattern.compile("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");

    private static IconRepository instance;

    private final List<String> categories = new ArrayList<>();
    private final Map<String, List<IconEntry>> byCategory = new LinkedHashMap<>();
    private final List<IconEntry> all = new ArrayList<>();
    private boolean loaded;

    private IconRepository() {}

    public static synchronized IconRepository get(Context ctx) {
        if (instance == null) instance = new IconRepository();
        instance.load(ctx.getApplicationContext());
        return instance;
    }

    /**
     * 后台预热：972 个 SVG 解析在主线程做会明显卡首屏。
     * 调用方先显示占位/进度，回调后再构建列表视图（此时 get() 命中已加载实例，零耗时）。
     */
    public static void preload(Context ctx, final Runnable onDone) {
        final Context app = ctx.getApplicationContext();
        new Thread(new Runnable() {
            @Override public void run() {
                try {
                    get(app);
                } catch (Throwable t) {
                    // 后台线程的未捕获异常会直接终止整个进程（用户看到的就是"闪退"），
                    // 这里吞掉并照常回调，让界面显示空列表 + 提示，而不是崩掉。
                    t.printStackTrace();
                }
                if (onDone != null) {
                    new android.os.Handler(android.os.Looper.getMainLooper()).post(onDone);
                }
            }
        }, "icon-repo-preload").start();
    }

    /** 解析期间不加锁读字段：只有 loaded=true 之后对外可见，故不会看到半成品 */
    private synchronized void load(Context ctx) {
        if (loaded) return;

        // 先构建局部副本，全部解析完成后再一次性发布，避免并发读到空列表
        List<IconEntry> allList = new ArrayList<IconEntry>();
        Map<String, List<IconEntry>> catMap = new LinkedHashMap<String, List<IconEntry>>();

        try (InputStream in = ctx.getAssets().open("material-icons.zip");
             ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry ze;
            while ((ze = zis.getNextEntry()) != null) {
                if (ze.isDirectory()) continue;
                String path = ze.getName().replace('\\', '/');
                String[] parts = path.split("/");
                if (parts.length < 2) continue;
                String cat = parts[parts.length - 2];

                // 图标文件统一以 .svg 结尾；对外仍使用去后缀的逻辑图标名。保留无后缀
                // 条目的兼容处理，避免未来替换素材包时误裁名称。
                String name = parts[parts.length - 1];
                if (name.toLowerCase(Locale.US).endsWith(".svg")) {
                    name = name.substring(0, name.length() - 4);
                }
                if (name.isEmpty()) continue;

                // 单个 SVG 出问题（畸形路径数据）只跳过这一个，不能让整包加载失败
                String svg;
                try {
                    svg = readAll(zis);
                } catch (IOException e) {
                    break;
                }
                IconEntry entry;
                try {
                    entry = parseSvg(cat, name, svg);
                } catch (Throwable t) {
                    t.printStackTrace();
                    continue;
                }
                if (entry == null) continue;
                allList.add(entry);
                List<IconEntry> list = catMap.get(cat);
                if (list == null) catMap.put(cat, list = new ArrayList<IconEntry>());
                list.add(entry);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }

        for (List<IconEntry> list : catMap.values()) {
            Collections.sort(list, new Comparator<IconEntry>() {
                @Override public int compare(IconEntry a, IconEntry b) { return a.name.compareTo(b.name); }
            });
        }
        Collections.sort(allList, new Comparator<IconEntry>() {
            @Override public int compare(IconEntry a, IconEntry b) {
                int c = a.category.compareTo(b.category);
                return c != 0 ? c : a.name.compareTo(b.name);
            }
        });

        // 一次性发布：先填内容，最后置 loaded，读方见到 loaded=true 时数据已完整
        categories.clear();
        categories.addAll(catMap.keySet());
        byCategory.clear();
        byCategory.putAll(catMap);
        all.clear();
        all.addAll(allList);
        loaded = true;
    }

    private static String readAll(InputStream is) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = is.read(buf)) != -1) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }

    /**
     * 解析 SVG：
     *  - 跳过 defs / clipPath 内的元素（它们是裁剪定义，不是可见图形）
     *  - 跳过 fill="none" 的元素（含 g 继承）
     *  - 把 path / circle / rect / polygon / polyline / line 转为 Path
     */
    public static IconEntry parseSvg(String cat, String name, String svg) {
        float[] viewBox = parseViewBox(svg);
        List<Path> paths = new ArrayList<Path>();
        List<String> pathData = new ArrayList<String>();

        Matcher m = TAG.matcher(svg);
        int defsDepth = 0;
        // 用栈记录 g 的 fill=none 继承状态
        List<Boolean> fillNoneStack = new ArrayList<Boolean>();
        boolean inheritedFillNone = false;

        while (m.find()) {
            String closing = m.group(1);
            String tagName = m.group(2).toLowerCase(Locale.US);
            String attrs = m.group(3);
            boolean selfClose = "/".equals(m.group(4));

            if ("defs".equals(tagName) || "clippath".equals(tagName)) {
                if ("".equals(closing)) defsDepth++;
                else if (defsDepth > 0) defsDepth--;
                continue;
            }
            if (defsDepth > 0) continue;

            if ("g".equals(tagName)) {
                if ("".equals(closing)) {
                    fillNoneStack.add(inheritedFillNone);
                    String fill = attr(attrs, FILL_ATTR);
                    if (fill != null && "none".equalsIgnoreCase(fill.trim())) inheritedFillNone = true;
                } else if (!fillNoneStack.isEmpty()) {
                    inheritedFillNone = fillNoneStack.remove(fillNoneStack.size() - 1);
                }
                continue;
            }

            if (!"".equals(closing)) continue; // 其它闭合标签忽略
            if (inheritedFillNone) continue;

            String ownFill = attr(attrs, FILL_ATTR);
            if (ownFill != null && "none".equalsIgnoreCase(ownFill.trim())) continue;

            if ("path".equals(tagName)) {
                String d = attr(attrs, D_ATTR);
                if (d == null || d.trim().isEmpty()) continue;
                d = d.trim();
                paths.add(SvgPathParser.parsePath(d));
                pathData.add(d);
            } else if ("circle".equals(tagName)) {
                float cx = SvgPathParser.attrFloat(attrs, "cx", 0);
                float cy = SvgPathParser.attrFloat(attrs, "cy", 0);
                float r = SvgPathParser.attrFloat(attrs, "r", 0);
                paths.add(SvgPathParser.parseCircle(cx, cy, r));
                pathData.add(circleToPathData(cx, cy, r));
            } else if ("rect".equals(tagName)) {
                float x = SvgPathParser.attrFloat(attrs, "x", 0);
                float y = SvgPathParser.attrFloat(attrs, "y", 0);
                float w = SvgPathParser.attrFloat(attrs, "width", 0);
                float h = SvgPathParser.attrFloat(attrs, "height", 0);
                paths.add(SvgPathParser.parseRect(x, y, w, h));
                pathData.add(rectToPathData(x, y, w, h));
            } else if ("polygon".equals(tagName) || "polyline".equals(tagName)) {
                String pts = attr(attrs, Pattern.compile("\\bpoints\\s*=\\s*([\"'])(.*?)\\1", Pattern.DOTALL));
                if (pts == null) continue;
                boolean close = "polygon".equals(tagName);
                paths.add(SvgPathParser.parsePoints(pts, close));
                pathData.add(pointsToPathData(pts, close));
            } else if ("line".equals(tagName)) {
                float x1 = SvgPathParser.attrFloat(attrs, "x1", 0);
                float y1 = SvgPathParser.attrFloat(attrs, "y1", 0);
                float x2 = SvgPathParser.attrFloat(attrs, "x2", 0);
                float y2 = SvgPathParser.attrFloat(attrs, "y2", 0);
                Path p = new Path();
                p.moveTo(x1, y1);
                p.lineTo(x2, y2);
                paths.add(p);
                pathData.add("M" + f(x1) + " " + f(y1) + "L" + f(x2) + " " + f(y2));
            }
        }

        if (paths.isEmpty()) return null;
        return new IconEntry(cat, name, viewBox, paths, pathData, svg);
    }

    /**
     * 解析 Iconify 的图标数据：body 是若干 <path/> 片段，没有外层 <svg> 与 viewBox。
     * 这里补一个 viewBox="0 0 width height" 后复用同一套解析逻辑。
     * @param width/height 可能是 24 或 24x24（Iconify 顶层 width/height）
     */
    public static IconEntry parseIconifyBody(String prefix, String name,
                                             int width, int height, String body) {
        if (body == null) body = "";
        String svg = "<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 "
                + width + " " + height + "\">" + body + "</svg>";
        return parseSvg(prefix, name, svg);
    }

    private static float[] parseViewBox(String svg) {
        Matcher m = VIEWBOX_ATTR.matcher(svg);
        if (!m.find()) return new float[]{0, 0, 24, 24};
        List<Float> nums = new ArrayList<Float>();
        Matcher nm = NUMBER.matcher(m.group(2));
        while (nm.find()) {
            try { nums.add(Float.parseFloat(nm.group())); }
            catch (NumberFormatException ignored) {}
        }
        if (nums.size() < 4) return new float[]{0, 0, 24, 24};
        return new float[]{nums.get(0), nums.get(1), nums.get(2), nums.get(3)};
    }

    private static String attr(String attrs, Pattern pattern) {
        Matcher m = pattern.matcher(attrs);
        return m.find() ? m.group(2) : null;
    }

    private static String f(float v) {
        if (v == (long) v) return String.valueOf((long) v);
        return String.valueOf(v);
    }

    private static String circleToPathData(float cx, float cy, float r) {
        return "M" + f(cx - r) + " " + f(cy) + "a" + f(r) + " " + f(r) +
               " 0 1 0 " + f(2 * r) + " 0a" + f(r) + " " + f(r) +
               " 0 1 0 " + f(-2 * r) + " 0z";
    }

    private static String rectToPathData(float x, float y, float w, float h) {
        return "M" + f(x) + " " + f(y) + "h" + f(w) + "v" + f(h) + "h" + f(-w) + "z";
    }

    private static String pointsToPathData(String pts, boolean close) {
        StringBuilder sb = new StringBuilder();
        Matcher nm = NUMBER.matcher(pts);
        boolean first = true;
        Float prevX = null;
        while (nm.find()) {
            float v;
            try { v = Float.parseFloat(nm.group()); } catch (NumberFormatException e) { continue; }
            if (prevX == null) prevX = v;
            else {
                if (first) { sb.append("M").append(f(prevX)).append(" ").append(f(v)); first = false; }
                else sb.append("L").append(f(prevX)).append(" ").append(f(v));
                prevX = null;
            }
        }
        if (close) sb.append("z");
        return sb.toString();
    }

    public List<String> getCategories() { return categories; }

    public List<IconEntry> getIcons(String category) {
        List<IconEntry> list = byCategory.get(category);
        return list == null ? Collections.<IconEntry>emptyList() : list;
    }

    public List<IconEntry> getAll() { return all; }

    /** 按图标名或分类名模糊搜索 */
    public List<IconEntry> search(String query) {
        List<IconEntry> result = new ArrayList<IconEntry>();
        if (query == null || query.trim().isEmpty()) return result;
        String q = query.trim().toLowerCase(Locale.US);
        for (IconEntry e : all) {
            if (e.name.toLowerCase(Locale.US).contains(q)
                    || e.category.toLowerCase(Locale.US).contains(q)) result.add(e);
        }
        return result;
    }
}
