package net.fusionapp.permission;

import java.util.ArrayList;
import java.util.List;

import io.github.rosemoe.sora.lang.analysis.SimpleAnalyzeManager;
import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.SpanFactory;
import io.github.rosemoe.sora.lang.styling.Styles;
import io.github.rosemoe.sora.lang.styling.TextStyle;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;
import net.fusionapp.ui.view.luaeditor.LuaSpans;

/**
 * A small syntax highlighter for the permission XML fragment. It is lexical only; actual
 * validation is performed by {@link PermissionXml}.
 */
public final class XmlAnalyzeManager extends SimpleAnalyzeManager<Void> {

    public static final int COLOR_XML_PUNCTUATION = 257;

    private static final long STYLE_COMMENT = TextStyle.makeStyle(
            EditorColorScheme.COMMENT, 0, false, true, false);
    private static final long STYLE_TAG = TextStyle.makeStyle(
            EditorColorScheme.KEYWORD, 0, true, false, false);
    private static final long STYLE_ATTRIBUTE = TextStyle.makeStyle(
            EditorColorScheme.IDENTIFIER_NAME);
    private static final long STYLE_STRING = TextStyle.makeStyle(
            EditorColorScheme.LITERAL);
    private static final long STYLE_PUNCTUATION = TextStyle.makeStyle(
            COLOR_XML_PUNCTUATION);
    private static final long STYLE_DEFAULT = TextStyle.makeStyle(
            EditorColorScheme.TEXT_NORMAL);

    @Override
    protected Styles analyze(StringBuilder text, Delegate<Void> delegate) {
        String source = text.toString();
        int lineCount = 1;
        for (int i = 0; i < source.length(); i++) {
            if (source.charAt(i) == '\n') {
                lineCount++;
            }
        }
        ArrayList<List<Span>> lines = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++) {
            lines.add(new ArrayList<>());
        }

        final int length = source.length();
        int index = 0;
        int line = 0;
        int column = 0;
        while (index < length) {
            char c = source.charAt(index);
            if (c == '\n') {
                index++;
                line++;
                column = 0;
                continue;
            }

            if (source.startsWith("<!--", index)) {
                int startLine = line;
                int startColumn = column;
                index += 4;
                column += 4;
                while (index < length) {
                    if (source.startsWith("-->", index)) {
                        index += 3;
                        column += 3;
                        break;
                    }
                    if (source.charAt(index) == '\n') {
                        index++;
                        line++;
                        column = 0;
                    } else {
                        index++;
                        column++;
                    }
                }
                addBlockSpan(lines, startLine, startColumn, line, column, STYLE_COMMENT);
                continue;
            }

            if (source.startsWith("<?", index)) {
                int startLine = line;
                int startColumn = column;
                index += 2;
                column += 2;
                while (index < length) {
                    if (source.startsWith("?>", index)) {
                        index += 2;
                        column += 2;
                        break;
                    }
                    if (source.charAt(index) == '\n') {
                        index++;
                        line++;
                        column = 0;
                    } else {
                        index++;
                        column++;
                    }
                }
                addBlockSpan(lines, startLine, startColumn, line, column, STYLE_COMMENT);
                continue;
            }

            if (source.startsWith("<![CDATA[", index)) {
                int startLine = line;
                int startColumn = column;
                index += 9;
                column += 9;
                while (index < length) {
                    if (source.startsWith("]]>", index)) {
                        index += 3;
                        column += 3;
                        break;
                    }
                    if (source.charAt(index) == '\n') {
                        index++;
                        line++;
                        column = 0;
                    } else {
                        index++;
                        column++;
                    }
                }
                addBlockSpan(lines, startLine, startColumn, line, column, STYLE_STRING);
                continue;
            }

            if (c == '<') {
                addSpan(lines, line, column, STYLE_PUNCTUATION);
                addSpan(lines, line, column + 1, STYLE_DEFAULT);
                index++;
                column++;

                if (index < length && source.charAt(index) == '/') {
                    addSpan(lines, line, column, STYLE_PUNCTUATION);
                    addSpan(lines, line, column + 1, STYLE_DEFAULT);
                    index++;
                    column++;
                }

                if (index < length && isNameStart(source.charAt(index))) {
                    int startLine = line;
                    int startColumn = column;
                    while (index < length && isNameChar(source.charAt(index))) {
                        index++;
                        column++;
                    }
                    addSpan(lines, startLine, startColumn, STYLE_TAG);
                    addSpan(lines, line, column, STYLE_DEFAULT);
                }

                while (index < length) {
                    char d = source.charAt(index);
                    if (d == '\n') {
                        index++;
                        line++;
                        column = 0;
                        continue;
                    }
                    if (d == '>') {
                        addSpan(lines, line, column, STYLE_PUNCTUATION);
                        addSpan(lines, line, column + 1, STYLE_DEFAULT);
                        index++;
                        column++;
                        break;
                    }
                    if (d == '/' && index + 1 < length && source.charAt(index + 1) == '>') {
                        addSpan(lines, line, column, STYLE_PUNCTUATION);
                        addSpan(lines, line, column + 2, STYLE_DEFAULT);
                        index += 2;
                        column += 2;
                        break;
                    }
                    if (d == '"' || d == '\'') {
                        char quote = d;
                        int startLine = line;
                        int startColumn = column;
                        index++;
                        column++;
                        while (index < length) {
                            char e = source.charAt(index);
                            if (e == '\n') {
                                index++;
                                line++;
                                column = 0;
                            } else if (e == quote) {
                                index++;
                                column++;
                                break;
                            } else {
                                index++;
                                column++;
                            }
                        }
                        addBlockSpan(lines, startLine, startColumn, line, column, STYLE_STRING);
                        continue;
                    }
                    if (isNameStart(d)) {
                        int startLine = line;
                        int startColumn = column;
                        while (index < length && isNameChar(source.charAt(index))) {
                            index++;
                            column++;
                        }
                        addSpan(lines, startLine, startColumn, STYLE_ATTRIBUTE);
                        addSpan(lines, line, column, STYLE_DEFAULT);
                        continue;
                    }
                    if (d == '=') {
                        addSpan(lines, line, column, STYLE_PUNCTUATION);
                        addSpan(lines, line, column + 1, STYLE_DEFAULT);
                    }
                    index++;
                    column++;
                }
                continue;
            }

            index++;
            column++;
        }

        fillDefaultSpan(lines);
        return new Styles(new LuaSpans(lines));
    }

    private static boolean isNameStart(char c) {
        return Character.isLetter(c) || c == '_' || c == ':' || c == '-';
    }

    private static boolean isNameChar(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == ':' || c == '-'
                || c == '.' || c == '+';
    }

    private static void fillDefaultSpan(ArrayList<List<Span>> lines) {
        for (List<Span> spans : lines) {
            if (spans.isEmpty()) {
                spans.add(SpanFactory.obtainNoExt(0, STYLE_DEFAULT));
            } else if (spans.get(0).getColumn() != 0) {
                spans.add(0, SpanFactory.obtainNoExt(0, STYLE_DEFAULT));
            }
        }
    }

    private static void addSpan(ArrayList<List<Span>> lines, int line, int column, long style) {
        if (line < 0 || line >= lines.size()) {
            return;
        }
        lines.get(line).add(SpanFactory.obtainNoExt(column, style));
    }

    private static void addBlockSpan(ArrayList<List<Span>> lines, int startLine, int startColumn,
                                     int endLine, int endColumn, long style) {
        addSpan(lines, startLine, startColumn, style);
        if (endLine > startLine) {
            for (int line = startLine + 1; line <= endLine; line++) {
                addSpan(lines, line, 0, style);
            }
        }
        addSpan(lines, endLine, endColumn, STYLE_DEFAULT);
    }
}
