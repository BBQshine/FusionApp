package net.fusionapp.ui.view.luaeditor;

import android.os.Bundle;

import java.util.HashSet;
import java.util.Set;

import io.github.rosemoe.sora.lang.EmptyLanguage;
import io.github.rosemoe.sora.lang.Language;
import io.github.rosemoe.sora.lang.analysis.AnalyzeManager;
import io.github.rosemoe.sora.lang.completion.CompletionHelper;
import io.github.rosemoe.sora.lang.completion.CompletionItemKind;
import io.github.rosemoe.sora.lang.completion.CompletionPublisher;
import io.github.rosemoe.sora.lang.completion.SimpleCompletionItem;
import io.github.rosemoe.sora.lang.format.Formatter;
import io.github.rosemoe.sora.lang.smartEnter.NewlineHandler;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.text.ContentReference;
import io.github.rosemoe.sora.widget.SymbolPairMatch;

/**
 * Lua 语言定义：高亮用 {@link LuaAnalyzeManager}，补全只提供关键字与常用内置函数。
 */
public class LuaLanguage implements Language {

    private static final String[] KEYWORDS = {
            "and", "break", "do", "else", "elseif", "end", "false", "for", "function",
            "goto", "if", "in", "local", "nil", "not", "or", "repeat", "return",
            "then", "true", "until", "while", "self"
    };

    private static final String[] BUILTINS = {
            "assert", "collectgarbage", "dofile", "error", "getmetatable", "ipairs",
            "load", "loadfile", "loadstring", "next", "pairs", "pcall", "print",
            "rawequal", "rawget", "rawlen", "rawset", "require", "select", "setmetatable",
            "tonumber", "tostring", "type", "unpack", "xpcall",
            "string.byte", "string.char", "string.find", "string.format", "string.gmatch",
            "string.gsub", "string.len", "string.lower", "string.match", "string.rep",
            "string.reverse", "string.sub", "string.upper",
            "table.concat", "table.insert", "table.remove", "table.sort", "table.unpack",
            "math.abs", "math.ceil", "math.floor", "math.max", "math.min", "math.random",
            "math.randomseed", "math.sqrt",
            "os.clock", "os.date", "os.difftime", "os.getenv", "os.remove", "os.rename",
            "os.time",
            "io.open", "io.read", "io.write", "io.close",
            "coroutine.create", "coroutine.resume", "coroutine.status", "coroutine.wrap",
            "coroutine.yield",
            "luajava.new", "luajava.bindClass", "luajava.newInstance", "import"
    };

    private final LuaAnalyzeManager manager = new LuaAnalyzeManager();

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
        String prefix = CompletionHelper.computePrefix(content, position, LuaLanguage::isIdentifierPart);
        if (prefix.isEmpty()) {
            return;
        }
        Set<String> added = new HashSet<>();
        int prefixLength = prefix.length();
        for (String keyword : KEYWORDS) {
            if (keyword.startsWith(prefix) && added.add(keyword)) {
                publisher.addItem(new SimpleCompletionItem(keyword, "关键字", prefixLength, keyword)
                        .kind(CompletionItemKind.Keyword));
            }
        }
        for (String builtin : BUILTINS) {
            if (builtin.startsWith(prefix) && added.add(builtin)) {
                publisher.addItem(new SimpleCompletionItem(builtin, "内置", prefixLength, builtin)
                        .kind(CompletionItemKind.Function));
            }
        }
    }

    private static boolean isIdentifierPart(char c) {
        return Character.isLetterOrDigit(c) || c == '_' || c == '.';
    }

    /**
     * 回车时的自动缩进增量：sora 会把“当前行已有缩进”加上这里的返回值。
     * 对齐旧 LuaEditor 的行为：then/do/function/else/repeat/{/( 结尾 +1 级，end/else/elseif/until/}/\)
     * 开头 -1 级。
     */
    @Override
    public int getIndentAdvance(ContentReference content, int line, int column) {
        if (line < 0 || line >= content.getLineCount()) {
            return 0;
        }
        String contentLine = content.getLine(line);
        if (contentLine == null) {
            return 0;
        }
        String text = contentLine;
        // 去掉注释再判断，避免 "-- then" 之类误触发
        int comment = text.indexOf("--");
        if (comment >= 0) {
            text = text.substring(0, comment);
        }
        text = text.trim();
        if (text.isEmpty()) {
            return 0;
        }
        if (text.endsWith("then") || text.endsWith("do") || text.endsWith("function")
                || text.endsWith("else") || text.endsWith("repeat")
                || text.endsWith("{") || text.endsWith("(")) {
            return 4;
        }
        // function f(...) 这种行尾是 ')'，但函数体要缩进一级
        if ((text.startsWith("function ") || text.startsWith("local function "))
                && !text.endsWith("end")) {
            return 4;
        }
        if (text.equals("end") || text.startsWith("end ") || text.startsWith("end)")
                || text.startsWith("else") || text.startsWith("elseif")
                || text.startsWith("until") || text.startsWith("}")
                || text.startsWith(")")) {
            return -4;
        }
        return 0;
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
