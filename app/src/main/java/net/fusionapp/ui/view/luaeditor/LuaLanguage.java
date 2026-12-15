package net.fusionapp.ui.view.luaeditor;

import android.os.Bundle;

import io.github.rosemoe.sora.lang.EmptyLanguage;
import io.github.rosemoe.sora.lang.Language;
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.format.Formatter;
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandler;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.SymbolPairMatch;

/**
 * Lua 语言定义：高亮用 {@link LuaAnalyzeManager}，补全只提供关键字与常用内置函数。
 */
public class LuaLanguage implements Language {

    private final LuaAnalyzeManager manager = new LuaAnalyzeManager();
    private final LuaCompletionEngine completionEngine = new LuaCompletionEngine();

    public void setSourceFile(String path) {
        completionEngine.setSourceFile(path);
    }

    @Override
    public AnalyzeManager getAnalyzeManager() {
        return manager;
    }

    @Override
    public int getInterruptionLevel() {
        return INTERRUPTION_LEVEL_STRONG;
    }

    @Override
    public void requireAutoComplete(ContentReference content, CharPosition position,
                                    CompletionPublisher publisher, Bundle extraArguments) {
        completionEngine.complete(content, position, publisher);
    }

    /**
     * 回车时的自动缩进增量：sora 会把“当前行已有缩进”加上这里的返回值。
     * 对齐旧版 TextWarrior/LuaEditor 的 AutoIndent 算法（缩进宽度 2）：
     * 行首已有空白字符数 + 2 * 当前行到光标处的块平衡数。
     * 块平衡：if/for/while/function/repeat/switch/{ 记 +1，end/until/} 记 -1，
     * else/elseif/then/do 等不改变平衡。
     */
    @Override
    public int getIndentAdvance(ContentReference content, int line, int column) {
        if (line < 0 || line >= content.getLineCount()) {
            return 0;
        }
        String text = content.getLine(line);
        if (text == null) {
            return 0;
        }
        int col = Math.max(0, Math.min(column, text.length()));
        int spaceCount = 0;
        int tabCount = 0;
        int lead = 0;
        while (lead < col) {
            char c = text.charAt(lead);
            if (c == ' ') {
                spaceCount++;
            } else if (c == '\t') {
                tabCount++;
            } else {
                break;
            }
            lead++;
        }
        int balance = computeBalance(text, col);
        int target = spaceCount + tabCount + 2 * balance;
        if (target < 0) {
            target = 0;
        }
        // sora 的基础缩进是 spaceCount + tabCount * tabWidth（默认 tabWidth=4），这里做补偿
        int base = spaceCount + tabCount * 4;
        return target - base;
    }

    /** 统计从行首到 col 之间的 Lua 块平衡（旧 AutoIndent.a 的 token 规则）。 */
    private static int computeBalance(String text, int end) {
        int balance = 0;
        int i = 0;
        while (i < end) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t' || c == '\r' || c == '\n') {
                i++;
                continue;
            }
            if (c == '-' && i + 1 < end && text.charAt(i + 1) == '-') {
                int longLevel = longBracketLevel(text, i + 2, end);
                if (longLevel >= 0) {
                    int close = findLongBracketClose(text, i + 2 + longLevel + 2, longLevel, end);
                    i = close < 0 ? end : close + longLevel + 2;
                } else {
                    i = end;
                }
                continue;
            }
            if (c == '"' || c == '\'') {
                i = skipQuoted(text, i, end);
                continue;
            }
            if (c == '[') {
                int longLevel = longBracketLevel(text, i, end);
                if (longLevel >= 0) {
                    int close = findLongBracketClose(text, i + longLevel + 2, longLevel, end);
                    i = close < 0 ? end : close + longLevel + 2;
                    continue;
                }
            }
            if (c == '{') {
                balance++;
                i++;
                continue;
            }
            if (c == '}') {
                balance--;
                i++;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int start = i;
                i++;
                while (i < end) {
                    char d = text.charAt(i);
                    if (Character.isLetterOrDigit(d) || d == '_') {
                        i++;
                    } else {
                        break;
                    }
                }
                String word = text.substring(start, i);
                if ("if".equals(word) || "for".equals(word) || "while".equals(word)
                        || "function".equals(word) || "repeat".equals(word)
                        || "switch".equals(word)) {
                    balance++;
                } else if ("end".equals(word) || "until".equals(word)) {
                    balance--;
                }
                continue;
            }
            i++;
        }
        return balance;
    }

    /** 若 start 处是 [=*[ 形式的长括号则返回等号个数，否则返回 -1。 */
    private static int longBracketLevel(String text, int start, int end) {
        if (start >= end || text.charAt(start) != '[') {
            return -1;
        }
        int i = start + 1;
        int level = 0;
        while (i < end && text.charAt(i) == '=') {
            level++;
            i++;
        }
        if (i < end && text.charAt(i) == '[') {
            return level;
        }
        return -1;
    }

    private static int findLongBracketClose(String text, int from, int level, int end) {
        for (int i = from; i < end; i++) {
            if (text.charAt(i) != ']') {
                continue;
            }
            int j = i + 1;
            int eq = 0;
            while (j < end && text.charAt(j) == '=') {
                eq++;
                j++;
            }
            if (eq == level && j < end && text.charAt(j) == ']') {
                return i;
            }
        }
        return -1;
    }

    private static int skipQuoted(String text, int start, int end) {
        char quote = text.charAt(start);
        int i = start + 1;
        while (i < end) {
            char c = text.charAt(i);
            if (c == '\\') {
                i += 2;
                continue;
            }
            if (c == quote) {
                return i + 1;
            }
            i++;
        }
        return end;
    }

    @Override
    public boolean useTab() {
        return false;
    }

    @Override
    public Formatter getFormatter() {
        return EmptyLanguage.EmptyFormatter.INSTANCE;
    }

    @Override
    public SymbolPairMatch getSymbolPairs() {
        return new SymbolPairMatch.DefaultSymbolPairs();
    }

    @Override
    public NewlineHandler[] getNewlineHandlers() {
        return new NewlineHandler[0];
    }

    @Override
    public void destroy() {
        manager.destroy();
    }
}
