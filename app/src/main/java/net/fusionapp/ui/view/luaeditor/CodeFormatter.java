package net.fusionapp.ui.view.luaeditor;

import org.json.JSONException;
import org.json.JSONTokener;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Small dependency-free formatters for the project code editor.
 *
 * <p>JSON is formatted from its existing tokens, so key order, numeric
 * spellings and duplicate keys are preserved; org.json is only used to
 * validate the document first. HTML keeps text and raw script/style/pre
 * content intact while giving nested block elements two-space indentation.</p>
 */
public final class CodeFormatter {

    private static final Set<String> HTML_VOID = new HashSet<>(Arrays.asList(
            "area", "base", "br", "col", "embed", "hr", "img", "input", "link",
            "meta", "param", "source", "track", "wbr"));
    private static final Set<String> HTML_INLINE = new HashSet<>(Arrays.asList(
            "a", "abbr", "b", "bdi", "bdo", "br", "button", "cite", "code", "data",
            "del", "dfn", "em", "i", "img", "input", "ins", "kbd", "label", "mark",
            "q", "rp", "rt", "ruby", "s", "samp", "select", "small", "span", "strong",
            "sub", "sup", "time", "title", "u", "var", "wbr"));
    private static final Set<String> HTML_RAW = new HashSet<>(Arrays.asList(
            "script", "style", "pre", "textarea"));

    private CodeFormatter() {
    }

    public static boolean isJsonFile(String path) {
        return path != null && path.toLowerCase(Locale.ROOT).endsWith(".json");
    }

    public static boolean isHtmlFile(String path) {
        if (path == null) {
            return false;
        }
        String lower = path.toLowerCase(Locale.ROOT);
        return lower.endsWith(".html") || lower.endsWith(".htm");
    }

    public static String formatJson(String source) throws JSONException {
        String input = stripBom(source).trim();
        if (input.isEmpty()) {
            throw new JSONException("JSON 内容为空");
        }
        JSONTokener validator = new JSONTokener(input);
        validator.nextValue();
        char extra = validator.nextClean();
        if (extra != 0) {
            throw new JSONException("JSON 末尾存在多余内容：" + extra);
        }
        StringBuilder out = new StringBuilder(input.length() + 64);
        int indent = 0;
        int i = 0;
        int n = input.length();
        while (i < n) {
            char c = input.charAt(i);
            if (Character.isWhitespace(c)) {
                i++;
                continue;
            }
            if (c == '"') {
                int start = i++;
                boolean closed = false;
                while (i < n) {
                    char ch = input.charAt(i++);
                    if (ch == '\\') {
                        if (i < n) {
                            i++;
                        }
                    } else if (ch == '"') {
                        closed = true;
                        break;
                    }
                }
                if (!closed) {
                    throw new JSONException("JSON 字符串没有闭合");
                }
                out.append(input, start, i);
                continue;
            }
            if (c == '{' || c == '[') {
                char close = c == '{' ? '}' : ']';
                int next = skipWhitespace(input, i + 1);
                out.append(c);
                if (next < n && input.charAt(next) == close) {
                    out.append(close);
                    i = next + 1;
                } else {
                    indent++;
                    newline(out, indent);
                    i++;
                }
                continue;
            }
            if (c == '}' || c == ']') {
                indent = Math.max(0, indent - 1);
                newline(out, indent);
                out.append(c);
                i++;
                continue;
            }
            if (c == ',') {
                trimHorizontalSpace(out);
                out.append(',');
                newline(out, indent);
                i++;
                continue;
            }
            if (c == ':') {
                trimHorizontalSpace(out);
                out.append(": ");
                i++;
                continue;
            }
            int start = i;
            while (i < n) {
                char ch = input.charAt(i);
                if (Character.isWhitespace(ch) || ch == ',' || ch == ':' || ch == '{'
                        || ch == '}' || ch == '[' || ch == ']' || ch == '"') {
                    break;
                }
                i++;
            }
            if (i == start) {
                throw new JSONException("无法识别的 JSON 字符：" + c);
            }
            out.append(input, start, i);
        }
        return out.toString();
    }

    private static String stripBom(String source) {
        if (source != null && !source.isEmpty() && source.charAt(0) == '\uFEFF') {
            return source.substring(1);
        }
        return source == null ? "" : source;
    }

    private static int skipWhitespace(String text, int i) {
        while (i < text.length() && Character.isWhitespace(text.charAt(i))) {
            i++;
        }
        return i;
    }

    private static void trimHorizontalSpace(StringBuilder out) {
        while (out.length() > 0) {
            char last = out.charAt(out.length() - 1);
            if (last != ' ' && last != '\t') {
                break;
            }
            out.setLength(out.length() - 1);
        }
    }

    private static void newline(StringBuilder out, int indent) {
        trimHorizontalSpace(out);
        out.append('\n');
        for (int i = 0; i < indent; i++) {
            out.append("  ");
        }
    }

    // ------------------------------------------------------------------ HTML

    private static final int HTML_START = 1;
    private static final int HTML_END = 2;
    private static final int HTML_SELF = 3;
    private static final int HTML_TEXT = 4;
    private static final int HTML_DECL = 5;
    private static final int HTML_RAW_BLOCK = 6;

    private static final class HtmlToken {
        final int kind;
        final String raw;
        final String name;
        final String rawContent;
        final String rawClose;

        HtmlToken(int kind, String raw, String name) {
            this(kind, raw, name, null, null);
        }

        HtmlToken(int kind, String raw, String name, String rawContent, String rawClose) {
            this.kind = kind;
            this.raw = raw;
            this.name = name;
            this.rawContent = rawContent;
            this.rawClose = rawClose;
        }
    }

    public static String formatHtml(String source) {
        if (source == null) {
            return "";
        }
        String input = source.replace("\r\n", "\n").replace('\r', '\n');
        List<HtmlToken> tokens = tokenizeHtml(input);
        StringBuilder out = new StringBuilder(input.length() + 64);
        StringBuilder line = new StringBuilder();
        int depth = 0;
        for (HtmlToken token : tokens) {
            switch (token.kind) {
                case HTML_TEXT:
                    appendHtmlText(line, token.raw);
                    break;
                case HTML_DECL:
                    flushHtmlLine(out, line, depth);
                    out.append(token.raw.trim()).append('\n');
                    break;
                case HTML_SELF: {
                    if (HTML_INLINE.contains(token.name)) {
                        line.append(token.raw);
                    } else {
                        flushHtmlLine(out, line, depth);
                        indent(out, depth);
                        out.append(token.raw).append('\n');
                    }
                    break;
                }
                case HTML_START:
                    if (HTML_INLINE.contains(token.name)) {
                        line.append(token.raw);
                    } else {
                        flushHtmlLine(out, line, depth);
                        indent(out, depth);
                        out.append(token.raw).append('\n');
                        depth++;
                    }
                    break;
                case HTML_END:
                    if (HTML_INLINE.contains(token.name)) {
                        line.append(token.raw);
                    } else {
                        flushHtmlLine(out, line, depth);
                        depth = Math.max(0, depth - 1);
                        indent(out, depth);
                        out.append(token.raw).append('\n');
                    }
                    break;
                case HTML_RAW_BLOCK:
                    flushHtmlLine(out, line, depth);
                    indent(out, depth);
                    if (token.rawContent.indexOf('\n') >= 0) {
                        out.append(token.raw).append('\n');
                        out.append(token.rawContent);
                        if (!token.rawContent.endsWith("\n")) {
                            out.append('\n');
                        }
                        if (token.rawClose != null) {
                            indent(out, depth);
                            out.append(token.rawClose).append('\n');
                        }
                    } else {
                        out.append(token.raw).append(token.rawContent);
                        if (token.rawClose != null) {
                            out.append(token.rawClose);
                        }
                        out.append('\n');
                    }
                    break;
                default:
                    break;
            }
        }
        flushHtmlLine(out, line, depth);
        int end = out.length();
        while (end > 0 && out.charAt(end - 1) == '\n') {
            end--;
        }
        out.setLength(end);
        return out.toString();
    }

    private static void indent(StringBuilder out, int depth) {
        for (int i = 0; i < depth; i++) {
            out.append("  ");
        }
    }

    private static void flushHtmlLine(StringBuilder out, StringBuilder line, int depth) {
        int end = line.length();
        while (end > 0 && (line.charAt(end - 1) == ' ' || line.charAt(end - 1) == '\t')) {
            end--;
        }
        if (end == 0) {
            line.setLength(0);
            return;
        }
        indent(out, depth);
        out.append(line, 0, end).append('\n');
        line.setLength(0);
    }

    private static void appendHtmlText(StringBuilder line, String raw) {
        boolean hasNonSpace = false;
        for (int i = 0; i < raw.length(); i++) {
            if (!Character.isWhitespace(raw.charAt(i))) {
                hasNonSpace = true;
                break;
            }
        }
        if (!hasNonSpace) {
            if (line.length() > 0 && !endsWithSpace(line)) {
                line.append(' ');
            }
            return;
        }
        StringBuilder collapsed = new StringBuilder();
        boolean pendingSpace = false;
        boolean started = false;
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isWhitespace(c)) {
                if (started) {
                    pendingSpace = true;
                }
            } else {
                if (pendingSpace && collapsed.length() > 0) {
                    collapsed.append(' ');
                }
                pendingSpace = false;
                collapsed.append(c);
                started = true;
            }
        }
        if (line.length() == 0) {
            line.append(collapsed);
        } else {
            if (Character.isWhitespace(raw.charAt(0)) && !endsWithSpace(line)) {
                line.append(' ');
            }
            line.append(collapsed);
        }
        if (pendingSpace) {
            line.append(' ');
        }
    }

    private static boolean endsWithSpace(StringBuilder line) {
        return line.length() > 0 && Character.isWhitespace(line.charAt(line.length() - 1));
    }

    private static List<HtmlToken> tokenizeHtml(String input) {
        List<HtmlToken> tokens = new ArrayList<>();
        int i = 0;
        int n = input.length();
        StringBuilder text = new StringBuilder();
        while (i < n) {
            char c = input.charAt(i);
            if (c != '<' || i + 1 >= n) {
                text.append(c);
                i++;
                continue;
            }
            char next = input.charAt(i + 1);
            boolean comment = input.startsWith("<!--", i);
            boolean declaration = next == '!' || next == '?';
            boolean end = next == '/';
            boolean start = Character.isLetter(next);
            if (!comment && !declaration && !end && !start) {
                text.append(c);
                i++;
                continue;
            }
            if (text.length() > 0) {
                tokens.add(new HtmlToken(HTML_TEXT, text.toString(), null));
                text.setLength(0);
            }
            if (comment) {
                int close = input.indexOf("-->", i + 4);
                int endIndex = close < 0 ? n : close + 3;
                tokens.add(new HtmlToken(HTML_DECL, input.substring(i, endIndex), "#comment"));
                i = endIndex;
                continue;
            }
            if (declaration) {
                int close = input.indexOf('>', i + 2);
                int endIndex = close < 0 ? n : close + 1;
                tokens.add(new HtmlToken(HTML_DECL, input.substring(i, endIndex), "#decl"));
                i = endIndex;
                continue;
            }
            int close = findTagEnd(input, i + 1);
            if (close < 0) {
                text.append(input, i, n);
                i = n;
                continue;
            }
            String raw = input.substring(i, close + 1);
            if (end) {
                tokens.add(new HtmlToken(HTML_END, raw, tagName(input, i + 2)));
                i = close + 1;
                continue;
            }
            String name = tagName(input, i + 1);
            boolean selfClosing = name.isEmpty() || HTML_VOID.contains(name);
            int slash = close - 1;
            while (slash > i && Character.isWhitespace(input.charAt(slash))) {
                slash--;
            }
            if (input.charAt(slash) == '/') {
                selfClosing = true;
            }
            int after = close + 1;
            if (!selfClosing && HTML_RAW.contains(name)) {
                int closing = findClosingTag(input, after, name);
                String rawContent = closing < 0 ? input.substring(after) : input.substring(after, closing);
                // Wrapper newlines are layout around the raw block, not content.
                // Trimming them also keeps repeated formatting idempotent.
                int contentStart = 0;
                int contentEnd = rawContent.length();
                while (contentStart < contentEnd && rawContent.charAt(contentStart) == '\n') {
                    contentStart++;
                }
                while (contentEnd > contentStart && rawContent.charAt(contentEnd - 1) == '\n') {
                    contentEnd--;
                }
                rawContent = rawContent.substring(contentStart, contentEnd);
                String rawClose = null;
                int nextIndex = n;
                if (closing >= 0) {
                    int closingEnd = input.indexOf('>', closing + 2 + name.length());
                    if (closingEnd >= 0) {
                        rawClose = input.substring(closing, closingEnd + 1);
                        nextIndex = closingEnd + 1;
                    }
                }
                tokens.add(new HtmlToken(HTML_RAW_BLOCK, raw, name, rawContent, rawClose));
                i = nextIndex;
                continue;
            }
            tokens.add(new HtmlToken(selfClosing ? HTML_SELF : HTML_START, raw, name));
            i = after;
        }
        if (text.length() > 0) {
            tokens.add(new HtmlToken(HTML_TEXT, text.toString(), null));
        }
        return tokens;
    }

    private static int findTagEnd(String input, int from) {
        char quote = 0;
        for (int i = from; i < input.length(); i++) {
            char c = input.charAt(i);
            if (quote != 0) {
                if (c == quote) {
                    quote = 0;
                }
            } else if (c == '"' || c == '\'') {
                quote = c;
            } else if (c == '>') {
                return i;
            }
        }
        return -1;
    }

    private static String tagName(String input, int from) {
        int i = from;
        while (i < input.length() && Character.isWhitespace(input.charAt(i))) {
            i++;
        }
        int start = i;
        while (i < input.length()) {
            char c = input.charAt(i);
            if (Character.isLetterOrDigit(c) || c == '-' || c == '_' || c == ':' || c == '.') {
                i++;
            } else {
                break;
            }
        }
        return input.substring(start, i).toLowerCase(Locale.ROOT);
    }

    private static int findClosingTag(String input, int from, String name) {
        String lower = input.toLowerCase(Locale.ROOT);
        String needle = "</" + name;
        int pos = from;
        while (true) {
            int hit = lower.indexOf(needle, pos);
            if (hit < 0) {
                return -1;
            }
            int after = hit + needle.length();
            if (after >= input.length()) {
                return hit;
            }
            char c = input.charAt(after);
            if (c == '>' || Character.isWhitespace(c) || c == '/') {
                return hit;
            }
            pos = hit + 2;
        }
    }
}
