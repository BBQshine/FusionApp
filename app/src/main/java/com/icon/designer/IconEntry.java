package com.icon.designer;

import android.graphics.Path;

import java.util.ArrayList;
import java.util.List;

/** 一个图标条目：分类、名称、viewBox、以及解析好的 Path 列表。 */
public class IconEntry {
    public final String category;
    public final String name;
    /** viewBox 的 4 个值：minX, minY, width, height */
    public final float[] viewBox;

    private final List<Path> paths;
    private final List<String> pathDataForXml;
    /** 原始 SVG 文本（本地 zip / iconfont 均提供）。用于原样落盘，避免重建损失 fill-rule */
    private final String rawSvg;

    IconEntry(String category, String name, float[] viewBox,
              List<Path> paths, List<String> pathDataForXml) {
        this(category, name, viewBox, paths, pathDataForXml, null);
    }

    IconEntry(String category, String name, float[] viewBox,
              List<Path> paths, List<String> pathDataForXml, String rawSvg) {
        this.category = category;
        this.name = name;
        this.viewBox = viewBox;
        this.paths = paths;
        this.pathDataForXml = pathDataForXml;
        this.rawSvg = rawSvg;
    }

    public List<Path> getPaths() { return paths; }

    public float viewWidth() { return viewBox[2]; }
    public float viewHeight() { return viewBox[3]; }

    /**
     * 输出可独立保存的 SVG 文本。
     * 优先原样返回来源 SVG（保留 fill-rule / clip / 多色等原始信息），
     * 仅当来源缺失或不完整时，才用已解析的 pathData 重建单色 SVG。
     * 重建版本对「需要 evenodd 的镂空图标」可能有差异，因此能原样就原样。
     */
    public String toSvgXml() {
        if (rawSvg != null && rawSvg.indexOf("<svg") >= 0) {
            return ensureXmlns(rawSvg.trim());
        }
        StringBuilder sb = new StringBuilder();
        sb.append("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"")
          .append(num(viewBox[0])).append(' ').append(num(viewBox[1])).append(' ')
          .append(num(viewBox[2])).append(' ').append(num(viewBox[3])).append("\">");
        for (String d : pathDataForXml) {
            if (d == null || d.isEmpty()) continue;
            sb.append("<path fill=\"#000000\" d=\"").append(d).append("\"/>");
        }
        sb.append("</svg>");
        return sb.toString();
    }

    /** iconfont 的 show_svg 有的不带 xmlns，补齐后再交给下游解析器 */
    private static String ensureXmlns(String svg) {
        int i = svg.indexOf("<svg");
        if (i < 0) return svg;
        int end = svg.indexOf('>', i);
        if (end < 0) return svg;
        if (svg.substring(i, end).indexOf("xmlns") >= 0) return svg;
        return svg.substring(0, i + 4)
                + " xmlns=\"http://www.w3.org/2000/svg\""
                + svg.substring(i + 4);
    }

    /** 导出为 Android VectorDrawable XML */
    public String toVectorXml(String colorHex) {
        StringBuilder sb = new StringBuilder();
        sb.append("<vector xmlns:android=\"http://schemas.android.com/apk/res/android\"\n")
          .append("    android:width=\"24dp\"\n")
          .append("    android:height=\"24dp\"\n")
          .append("    android:viewportWidth=\"").append(num(viewBox[2])).append("\"\n")
          .append("    android:viewportHeight=\"").append(num(viewBox[3])).append("\">\n");
        for (String d : pathDataForXml) {
            if (d == null || d.isEmpty()) continue;
            sb.append("    <path\n")
              .append("        android:pathData=\"").append(d).append("\"\n")
              .append("        android:fillColor=\"").append(colorHex).append("\" />\n");
        }
        sb.append("</vector>");
        return sb.toString();
    }

    private static String num(float v) {
        if (v == (long) v) return String.valueOf((long) v);
        return String.valueOf(v);
    }
}
