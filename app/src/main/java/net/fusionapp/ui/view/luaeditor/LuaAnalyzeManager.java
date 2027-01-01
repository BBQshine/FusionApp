package net.fusionapp.ui.view.luaeditor;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import io.github.rosemoe.sora.lang.analysis.SimpleAnalyzeManager;
import io.github.rosemoe.sora.lang.styling.CodeBlock;
import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.SpanFactory;
import io.github.rosemoe.sora.lang.styling.Styles;
import io.github.rosemoe.sora.lang.styling.TextStyle;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

/**
 * Lua 高亮：一次分析整篇文本，产出按行组织的 Span。
 *
 * 只做词法着色（注释 / 字符串 / 数字 / 关键字 / 运算符），不做语法分析，
 * 因此任何 Lua 方言（含 FusionApp 的 import/require 写法）都能正常着色。
 */
public class LuaAnalyzeManager extends SimpleAnalyzeManager<Void> {

    /** Lua 词法的三个自定义色号，可由“编辑器配色”单独调整。 */
    public static final int COLOR_BRACKET = EditorColorStore.CUSTOM_BRACKET;
    public static final int COLOR_NUMBER = EditorColorStore.CUSTOM_NUMBER;
    public static final int COLOR_REQUIRE = EditorColorStore.CUSTOM_REQUIRE;

    private static final long STYLE_KEYWORD = TextStyle.makeStyle(
            EditorColorScheme.KEYWORD, 0, true, false, false);
    private static final long STYLE_COMMENT = TextStyle.makeStyle(
            EditorColorScheme.COMMENT, 0, false, true, false);
    /** 字符串与数字：颜色由 LuaEditor 的 LITERAL 色决定。 */
    private static final long STYLE_LITERAL = TextStyle.makeStyle(
            EditorColorScheme.LITERAL);
    /** 数字单独走自定义色号，便于和字符串分别配色。 */
    private static final long STYLE_NUMBER = TextStyle.makeStyle(COLOR_NUMBER);
    /** 函数调用/定义名，以及 require / import。 */
    private static final long STYLE_FUNCTION = TextStyle.makeStyle(
            EditorColorScheme.FUNCTION_NAME);
    /** require / import 单独走自定义色号。 */
    private static final long STYLE_REQUIRE = TextStyle.makeStyle(COLOR_REQUIRE);
    /** 普通变量名字使用独立的 IDENTIFIER_VAR 色号。 */
    private static final long STYLE_VARIABLE = TextStyle.makeStyle(
            EditorColorScheme.IDENTIFIER_VAR);
    /** 类名/类型名（首字母大写）。 */
    private static final long STYLE_TYPE = TextStyle.makeStyle(
            EditorColorScheme.IDENTIFIER_NAME);
    /** 括号符号。 */
    private static final long STYLE_BRACKET = TextStyle.makeStyle(COLOR_BRACKET);

    private static final long STYLE_DEFAULT = TextStyle.makeStyle(
            EditorColorScheme.TEXT_NORMAL);

    @Override
    protected Styles analyze(StringBuilder text, SimpleAnalyzeManager<Void>.Delegate<Void> delegate) {
        String src = text.toString();
        int lineCount = 1;
        for (int i = 0; i < src.length(); i++) {
            if (src.charAt(i) == '\n') {
                lineCount++;
            }
        }

        ArrayList<List<Span>> lines = new ArrayList<>(lineCount);
        for (int i = 0; i < lineCount; i++) {
            lines.add(new ArrayList<>());
        }
        ArrayList<CodeBlock> guideBlocks = new ArrayList<>();
        Deque<GuideStart> blockStack = new ArrayDeque<>();
        Deque<GuideStart> braceStack = new ArrayDeque<>();
        // 与旧 TextWarrior 的缩进参考线算法一致：for/while 自带的 do
        // 不再额外开一层参考线；普通 do 仍然开一层。
        boolean expectDo = false;

        final int n = src.length();
        int i = 0;
        int line = 0;
        int col = 0;

        while (i < n) {
            char c = src.charAt(i);

            if (c == '\n') {
                i++;
                line++;
                col = 0;
                continue;
            }

            // 注释：`--` 后紧跟 [=*[ 时是块注释，需要匹配相同等号数量的 ]=*] 结束；
            // 否则是到行尾的单行注释。
            if (c == '-' && i + 1 < n && src.charAt(i + 1) == '-') {
                int startLine = line;
                int startCol = col;
                i += 2;
                col += 2;
                int endLine = line;
                int endCol = col;
                int commentLevel = longBracketLevel(src, i, n);
                if (commentLevel >= 0) {
                    int openLength = commentLevel + 2;
                    i += openLength;
                    col += openLength;
                    while (i < n) {
                        if (src.charAt(i) == '\n') {
                            line++;
                            col = 0;
                            i++;
                        } else if (src.charAt(i) == ']'
                                && matchesLongBracketClose(src, i, commentLevel, n)) {
                            int closeLength = commentLevel + 2;
                            i += closeLength;
                            col += closeLength;
                            break;
                        } else {
                            i++;
                            col++;
                        }
                    }
                    endLine = line;
                    endCol = col;
                } else {
                    while (i < n && src.charAt(i) != '\n') {
                        i++;
                        col++;
                    }
                    endLine = line;
                    endCol = col;
                }
                addBlockSpan(lines, startLine, startCol, endLine, endCol, STYLE_COMMENT);
                continue;
            }

            // 长字符串 [=*[ ... ]=*]，开闭等号数量一致，规则与块注释相同。
            if (c == '[') {
                int stringLevel = longBracketLevel(src, i, n);
                if (stringLevel >= 0) {
                    int startLine = line;
                    int startCol = col;
                    int openLength = stringLevel + 2;
                    i += openLength;
                    col += openLength;
                    while (i < n) {
                        if (src.charAt(i) == '\n') {
                            line++;
                            col = 0;
                            i++;
                        } else if (src.charAt(i) == ']'
                                && matchesLongBracketClose(src, i, stringLevel, n)) {
                            int closeLength = stringLevel + 2;
                            i += closeLength;
                            col += closeLength;
                            break;
                        } else {
                            i++;
                            col++;
                        }
                    }
                    addBlockSpan(lines, startLine, startCol, line, col, STYLE_LITERAL);
                    continue;
                }
            }

            // 单/双引号字符串
            if (c == '\'' || c == '"') {
                char quote = c;
                int startLine = line;
                int startCol = col;
                i++;
                col++;
                while (i < n) {
                    char d = src.charAt(i);
                    if (d == '\\' && i + 1 < n) {
                        i += 2;
                        col += 2;
                        continue;
                    }
                    if (d == '\n') {
                        line++;
                        col = 0;
                        i++;
                        break;
                    }
                    i++;
                    col++;
                    if (d == quote) {
                        break;
                    }
                }
                addSpan(lines, startLine, startCol, STYLE_LITERAL);
                addSpan(lines, line, col, STYLE_DEFAULT);
                continue;
            }

            // 数字
            if (Character.isDigit(c) || (c == '.' && i + 1 < n && Character.isDigit(src.charAt(i + 1)))) {
                int startLine = line;
                int startCol = col;
                while (i < n) {
                    char d = src.charAt(i);
                    if (Character.isLetterOrDigit(d) || d == '.' || d == '_') {
                        i++;
                        col++;
                    } else {
                        break;
                    }
                }
                addSpan(lines, startLine, startCol, STYLE_NUMBER);
                addSpan(lines, line, col, STYLE_DEFAULT);
                continue;
            }

            // 标识符 / 关键字
            if (Character.isLetter(c) || c == '_') {
                int startLine = line;
                int startCol = col;
                int start = i;
                while (i < n) {
                    char d = src.charAt(i);
                    if (Character.isLetterOrDigit(d) || d == '_') {
                        i++;
                        col++;
                    } else {
                        break;
                    }
                }
                String word = src.substring(start, i);
                if (isKeyword(word)) {
                    if ("end".equals(word)) {
                        closeGuideBlock(blockStack, startLine, startCol, guideBlocks);
                        expectDo = false;
                    } else if ("do".equals(word)) {
                        if (!expectDo) {
                            openGuideBlock(blockStack, startLine, startCol);
                        }
                        expectDo = false;
                    } else if ("while".equals(word) || "for".equals(word)) {
                        openGuideBlock(blockStack, startLine, startCol);
                        expectDo = true;
                    } else if ("function".equals(word) || "if".equals(word)) {
                        openGuideBlock(blockStack, startLine, startCol);
                    }
                    addSpan(lines, startLine, startCol, STYLE_KEYWORD);
                    addSpan(lines, line, col, STYLE_DEFAULT);
                } else if (word.equals("require") || word.equals("import")) {
                    addSpan(lines, startLine, startCol, STYLE_REQUIRE);
                    addSpan(lines, line, col, STYLE_DEFAULT);
                } else if (isCall(src, i)) {
                    // 函数调用 / 函数定义名：名字后（可隔空格）紧跟 '('
                    addSpan(lines, startLine, startCol, STYLE_FUNCTION);
                    addSpan(lines, line, col, STYLE_DEFAULT);
                } else if (Character.isUpperCase(word.charAt(0))) {
                    // 类名 / 类型名（import 进来的 Java 类，如 Snackbar、ArrayList）
                    addSpan(lines, startLine, startCol, STYLE_TYPE);
                    addSpan(lines, line, col, STYLE_DEFAULT);
                } else {
                    addSpan(lines, startLine, startCol, STYLE_VARIABLE);
                    addSpan(lines, line, col, STYLE_DEFAULT);
                }
                continue;
            }

            // 括号符号 ()[]{}
            if ("()[]{}".indexOf(c) >= 0) {
                if (c == '{') {
                    openGuideBlock(braceStack, line, col);
                } else if (c == '}') {
                    closeGuideBlock(braceStack, line, col, guideBlocks);
                }
                addSpan(lines, line, col, STYLE_BRACKET);
                addSpan(lines, line, col + 1, STYLE_DEFAULT);
                i++;
                col++;
                continue;
            }

            i++;
            col++;
        }

        fillDefaultSpan(lines);
        Styles styles = new Styles(new LuaSpans(lines));
        for (CodeBlock block : guideBlocks) {
            styles.addCodeBlock(block);
        }
        if (!guideBlocks.isEmpty()) {
            styles.finishBuilding();
        }
        return styles;
    }

    private static void openGuideBlock(Deque<GuideStart> stack, int line, int column) {
        stack.addLast(new GuideStart(line, column));
    }

    private static void closeGuideBlock(Deque<GuideStart> stack, int endLine, int endColumn,
                                        List<CodeBlock> blocks) {
        if (stack.isEmpty()) {
            return;
        }
        GuideStart start = stack.removeLast();
        // 旧实现只在块内至少有一行内容（起止行号相差大于 1）时才画参考线。
        if (endLine - start.line <= 1) {
            return;
        }
        CodeBlock block = new CodeBlock();
        block.startLine = start.line;
        block.startColumn = start.column;
        block.endLine = endLine;
        block.endColumn = endColumn;
        blocks.add(block);
    }

    private static final class GuideStart {
        final int line;
        final int column;

        GuideStart(int line, int column) {
            this.line = line;
            this.column = column;
        }
    }

    /**
     * 每行必须有一个 column=0 的起始 Span，且列号严格递增。
     * 之前这里无条件往每行塞一个 column=0 的默认 Span，当行首正好是关键字/注释
     * （例如粘贴的关键字表）时就会产生两个 column=0 的 Span，
     * sora 的 TextRow.handleMultiStyledText 里 segmentEnd==lastEnd 不退位 → 死循环卡死。
     * 现在只在行首没有 Span 时补默认 Span。
     */
    private static void fillDefaultSpan(ArrayList<List<Span>> lines) {
        long defaultStyle = TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL);
        for (List<Span> spans : lines) {
            if (spans.isEmpty()) {
                spans.add(SpanFactory.obtainNoExt(0, defaultStyle));
            } else if (spans.get(0).getColumn() != 0) {
                spans.add(0, SpanFactory.obtainNoExt(0, defaultStyle));
            }
        }
    }

    /**
     * 判断 start 处是否为 Lua 长括号起始 [=*[；是则返回等号数量（0 个或多个），
     * 否则返回 -1。`[` 之后必须紧接任意数量 `=` 再以 `[` 结束。
     */
    private static int longBracketLevel(String src, int start, int n) {
        if (start >= n || src.charAt(start) != '[') {
            return -1;
        }
        int k = start + 1;
        int level = 0;
        while (k < n && src.charAt(k) == '=') {
            level++;
            k++;
        }
        return k < n && src.charAt(k) == '[' ? level : -1;
    }

    /**
     * 判断 pos 处是否为与 level 个等号匹配的长括号结束标记 ]=*]。
     * 等号数量必须与起始完全一致。
     */
    private static boolean matchesLongBracketClose(String src, int pos, int level, int n) {
        if (pos >= n || src.charAt(pos) != ']') {
            return false;
        }
        int k = pos + 1;
        int equals = 0;
        while (k < n && equals < level && src.charAt(k) == '=') {
            equals++;
            k++;
        }
        return equals == level && k < n && src.charAt(k) == ']';
    }

    private static void addSpan(ArrayList<List<Span>> lines, int line, int col, long style) {
        if (line < 0 || line >= lines.size()) {
            return;
        }
        lines.get(line).add(SpanFactory.obtainNoExt(col, style));
    }

    /**
     * 跨行注释/长字符串：每一行都要有样式 Span，否则中间行和结尾行会失去颜色。
     * 开始行从 startCol 涂到行尾；中间行整行；结束行从 0 涂到 endCol，
     * endCol 之后再补一个默认 Span，避免把 `]]` 后面的代码也染成注释色。
     */
    private static void addBlockSpan(ArrayList<List<Span>> lines, int startLine, int startCol,
                                     int endLine, int endCol, long style) {
        addSpan(lines, startLine, startCol, style);
        if (endLine > startLine) {
            for (int l = startLine + 1; l <= endLine; l++) {
                addSpan(lines, l, 0, style);
            }
        }
        long defaultStyle = TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL);
        addSpan(lines, endLine, endCol, defaultStyle);
    }

    /** 标识符后（允许空白）紧跟左括号，视为函数调用/定义名。 */
    private static boolean isCall(String src, int from) {
        int k = from;
        while (k < src.length() && (src.charAt(k) == ' ' || src.charAt(k) == '\t')) {
            k++;
        }
        return k < src.length() && src.charAt(k) == '(';
    }

    private static boolean isKeyword(String s) {
        switch (s) {
            case "and": case "break": case "do": case "else": case "elseif":
            case "end": case "false": case "for": case "function": case "goto":
            case "if": case "in": case "local": case "nil": case "not":
            case "or": case "repeat": case "return": case "continue": case "then": case "true":
            case "until": case "while": case "self":
                return true;
            default:
                return false;
        }
    }
}
