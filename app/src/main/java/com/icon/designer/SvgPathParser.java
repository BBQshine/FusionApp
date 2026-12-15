package com.icon.designer;

import android.graphics.Path;
import android.graphics.RectF;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 把 SVG 图形解析为 Android {@link Path}。
 * 支持 path 的 d 属性（M/L/H/V/C/S/Q/T/A/Z 及相对命令、隐式重复），
 * 以及 circle / rect / polygon / polyline / line 基本图形。
 * 纯 Java 实现，不依赖第三方库、不使用 res 资源。
 */
public final class SvgPathParser {

    private static final Pattern NUM = Pattern.compile(
            "[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");

    private SvgPathParser() {}

    /** 解析 path 的 d 属性 */
    public static Path parsePath(String d) {
        Path path = new Path();
        if (d == null || d.trim().isEmpty()) return path;
        new DParser(d).parse(path);
        return path;
    }

    /** 把 <circle> 转成 Path */
    public static Path parseCircle(float cx, float cy, float r) {
        Path p = new Path();
        p.addCircle(cx, cy, r, Path.Direction.CW);
        return p;
    }

    /** 把 <rect> 转成 Path（忽略圆角 rx/ry，Material Icons 中未出现） */
    public static Path parseRect(float x, float y, float w, float h) {
        Path p = new Path();
        p.addRect(new RectF(x, y, x + w, y + h), Path.Direction.CW);
        return p;
    }

    /** 把 <polygon>/<polyline> 的 points 转成 Path */
    public static Path parsePoints(String points, boolean close) {
        Path p = new Path();
        if (points == null) return p;
        Matcher m = NUM.matcher(points);
        Float prevX = null;
        boolean first = true;
        while (m.find()) {
            float v;
            try { v = Float.parseFloat(m.group()); } catch (NumberFormatException e) { continue; }
            if (prevX == null) { prevX = v; }
            else {
                if (first) { p.moveTo(prevX, v); first = false; }
                else p.lineTo(prevX, v);
                prevX = null;
            }
        }
        if (close) p.close();
        return p;
    }

    /** 从元素标签里读取数值属性，缺失返回 defaultVal */
    public static float attrFloat(String tag, String name, float defaultVal) {
        Matcher m = Pattern.compile("\\b" + Pattern.quote(name) + "\\s*=\\s*([\"'])(.*?)\\1")
                .matcher(tag);
        if (!m.find()) return defaultVal;
        try { return Float.parseFloat(m.group(2).trim()); }
        catch (NumberFormatException e) { return defaultVal; }
    }

    // ---------------- d 属性解析 ----------------

    private static final class DParser {
        private final String s;
        private int pos;
        private char cmd;
        private float x, y;
        private float startX, startY;
        private float lastCubicX, lastCubicY;
        private float lastQuadX, lastQuadY;
        private boolean hasCubic, hasQuad;

        DParser(String s) { this.s = s; }

        void parse(Path p) {
            while (pos < s.length()) {
                skipWs();
                if (pos >= s.length()) break;
                char c = s.charAt(pos);
                if ("MmLlHhVvCcSsQqTtAaZz".indexOf(c) >= 0) {
                    cmd = c;
                    pos++;
                    skipWs();
                } else if (isNumStart(c)) {
                    if (cmd == 'M') cmd = 'L';
                    else if (cmd == 'm') cmd = 'l';
                    else if (cmd == 0) { pos++; continue; }
                } else {
                    pos++;
                    continue;
                }
                switch (Character.toUpperCase(cmd)) {
                    case 'M': doMove(p); break;
                    case 'L': doLine(p); break;
                    case 'H': doH(p); break;
                    case 'V': doV(p); break;
                    case 'C': doC(p); break;
                    case 'S': doS(p); break;
                    case 'Q': doQ(p); break;
                    case 'T': doT(p); break;
                    case 'A': doA(p); break;
                    case 'Z': doZ(p); break;
                    default: break;
                }
            }
        }

        private void skipWs() {
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == ',') pos++;
                else break;
            }
        }

        private static boolean isNumStart(char c) {
            return (c >= '0' && c <= '9') || c == '-' || c == '+' || c == '.';
        }

        private float num() {
            skipWs();
            int start = pos;
            if (pos < s.length()) {
                char c = s.charAt(pos);
                if (c == '-' || c == '+') pos++;
            }
            boolean digit = false, dot = false, exp = false;
            while (pos < s.length()) {
                char c = s.charAt(pos);
                if (c >= '0' && c <= '9') { digit = true; pos++; }
                else if (c == '.' && !dot && !exp) { dot = true; pos++; }
                else if ((c == 'e' || c == 'E') && !exp && digit) {
                    exp = true;
                    pos++;
                    if (pos < s.length()) {
                        char d = s.charAt(pos);
                        if (d == '-' || d == '+') pos++;
                    }
                } else break;
            }
            if (!digit) { pos = start; return Float.NaN; }
            try { return Float.parseFloat(s.substring(start, pos)); }
            catch (NumberFormatException e) { return Float.NaN; }
        }

        private boolean rel() { return cmd >= 'a' && cmd <= 'z'; }

        private void doMove(Path p) {
            float nx = num(), ny = num();
            if (Float.isNaN(nx) || Float.isNaN(ny)) return;
            if (rel()) { nx += x; ny += y; }
            p.moveTo(nx, ny);
            x = nx; y = ny; startX = nx; startY = ny;
            hasCubic = false; hasQuad = false;
            cmd = rel() ? 'l' : 'L';
        }

        private void doLine(Path p) {
            while (true) {
                float nx = num(), ny = num();
                if (Float.isNaN(nx) || Float.isNaN(ny)) break;
                if (rel()) { nx += x; ny += y; }
                p.lineTo(nx, ny);
                x = nx; y = ny;
                hasCubic = false; hasQuad = false;
            }
        }

        private void doH(Path p) {
            while (true) {
                float nx = num();
                if (Float.isNaN(nx)) break;
                if (rel()) nx += x;
                p.lineTo(nx, y);
                x = nx;
                hasCubic = false; hasQuad = false;
            }
        }

        private void doV(Path p) {
            while (true) {
                float ny = num();
                if (Float.isNaN(ny)) break;
                if (rel()) ny += y;
                p.lineTo(x, ny);
                y = ny;
                hasCubic = false; hasQuad = false;
            }
        }

        private void doC(Path p) {
            while (true) {
                float x1 = num(), y1 = num(), x2 = num(), y2 = num(), ex = num(), ey = num();
                if (Float.isNaN(x1) || Float.isNaN(ex)) break;
                if (rel()) { x1 += x; y1 += y; x2 += x; y2 += y; ex += x; ey += y; }
                p.cubicTo(x1, y1, x2, y2, ex, ey);
                lastCubicX = x2; lastCubicY = y2; hasCubic = true; hasQuad = false;
                x = ex; y = ey;
            }
        }

        private void doS(Path p) {
            while (true) {
                float x2 = num(), y2 = num(), ex = num(), ey = num();
                if (Float.isNaN(x2) || Float.isNaN(ex)) break;
                float x1 = hasCubic ? (2 * x - lastCubicX) : x;
                float y1 = hasCubic ? (2 * y - lastCubicY) : y;
                if (rel()) { x2 += x; y2 += y; ex += x; ey += y; }
                p.cubicTo(x1, y1, x2, y2, ex, ey);
                lastCubicX = x2; lastCubicY = y2; hasCubic = true; hasQuad = false;
                x = ex; y = ey;
            }
        }

        private void doQ(Path p) {
            while (true) {
                float x1 = num(), y1 = num(), ex = num(), ey = num();
                if (Float.isNaN(x1) || Float.isNaN(ex)) break;
                if (rel()) { x1 += x; y1 += y; ex += x; ey += y; }
                p.quadTo(x1, y1, ex, ey);
                lastQuadX = x1; lastQuadY = y1; hasQuad = true; hasCubic = false;
                x = ex; y = ey;
            }
        }

        private void doT(Path p) {
            while (true) {
                float ex = num(), ey = num();
                if (Float.isNaN(ex) || Float.isNaN(ey)) break;
                float cx = hasQuad ? (2 * x - lastQuadX) : x;
                float cy = hasQuad ? (2 * y - lastQuadY) : y;
                if (rel()) { ex += x; ey += y; }
                p.quadTo(cx, cy, ex, ey);
                lastQuadX = cx; lastQuadY = cy; hasQuad = true; hasCubic = false;
                x = ex; y = ey;
            }
        }

        private void doA(Path p) {
            while (true) {
                float rx = num(), ry = num(), phi = num();
                float large = num(), sweep = num(), ex = num(), ey = num();
                if (Float.isNaN(rx) || Float.isNaN(ey)) break;
                if (rel()) { ex += x; ey += y; }
                arcTo(p, rx, ry, phi, large != 0, sweep != 0, ex, ey);
                x = ex; y = ey;
                hasCubic = false; hasQuad = false;
            }
        }

        private void doZ(Path p) {
            p.close();
            x = startX; y = startY;
            hasCubic = false; hasQuad = false;
        }

        private void arcTo(Path p, float rx, float ry, float phiDeg,
                           boolean large, boolean sweep, float x2, float y2) {
            if (rx == 0 || ry == 0) { p.lineTo(x2, y2); return; }
            rx = Math.abs(rx);
            ry = Math.abs(ry);
            double phi = Math.toRadians(phiDeg);
            double cosP = Math.cos(phi), sinP = Math.sin(phi);
            double dx = (x - x2) / 2.0, dy = (y - y2) / 2.0;
            double x1p = cosP * dx + sinP * dy;
            double y1p = -sinP * dx + cosP * dy;
            double lambda = x1p * x1p / (rx * rx) + y1p * y1p / (ry * ry);
            if (lambda > 1) {
                double sq = Math.sqrt(lambda);
                rx *= sq;
                ry *= sq;
            }
            double num = rx * rx * ry * ry - rx * rx * y1p * y1p - ry * ry * x1p * x1p;
            double den = rx * rx * y1p * y1p + ry * ry * x1p * x1p;
            double coef = Math.sqrt(Math.max(0, den == 0 ? 0 : num / den));
            if (large == sweep) coef = -coef;
            double cxp = coef * rx * y1p / ry;
            double cyp = -coef * ry * x1p / rx;
            double cx = cosP * cxp - sinP * cyp + (x + x2) / 2.0;
            double cy = sinP * cxp + cosP * cyp + (y + y2) / 2.0;
            double ux = (x1p - cxp) / rx, uy = (y1p - cyp) / ry;
            double vx = (-x1p - cxp) / rx, vy = (-y1p - cyp) / ry;
            double start = Math.atan2(uy, ux);
            double delta = Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
            if (!sweep && delta > 0) delta -= 2 * Math.PI;
            else if (sweep && delta < 0) delta += 2 * Math.PI;
            RectF oval = new RectF((float) (cx - rx), (float) (cy - ry),
                                   (float) (cx + rx), (float) (cy + ry));
            p.arcTo(oval, (float) Math.toDegrees(start),
                    (float) Math.toDegrees(delta), false);
        }
    }
}
