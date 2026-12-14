package net.fusionapp.ui.view.luaeditor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import io.github.rosemoe.sora.lang.styling.Span;
import io.github.rosemoe.sora.lang.styling.SpanFactory;
import io.github.rosemoe.sora.lang.styling.Spans;
import io.github.rosemoe.sora.lang.styling.TextStyle;
import io.github.rosemoe.sora.text.CharPosition;
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme;

/**
 * 按行保存 Span 的简单容器，仅用于“整篇重新分析”的高亮器。
 */
public class LuaSpans implements Spans {

    private final ArrayList<List<Span>> lines;

    public LuaSpans(ArrayList<List<Span>> lines) {
        this.lines = sanitize(lines);
    }

    /**
     * sora 的 TextRow 在画一行时会按 Span 列号推进；如果同一行出现列号相同或倒序的 Span，
     * 行内循环就不会前进（卡死）。这里做一次兜底清理：列号严格递增、第一个 Span 在 0 列。
     */
    private static ArrayList<List<Span>> sanitize(ArrayList<List<Span>> src) {
        long defaultStyle = io.github.rosemoe.sora.lang.styling.TextStyle.makeStyle(
                io.github.rosemoe.sora.widget.schemes.EditorColorScheme.TEXT_NORMAL);
        ArrayList<List<Span>> out = new ArrayList<>(src.size());
        for (List<Span> line : src) {
            ArrayList<Span> fixed = new ArrayList<>(line == null ? 0 : line.size() + 1);
            if (line != null) {
                for (Span span : line) {
                    if (span == null) {
                        continue;
                    }
                    if (!fixed.isEmpty()) {
                        int last = fixed.get(fixed.size() - 1).getColumn();
                        if (span.getColumn() == last) {
                            // 同一列只保留后加入的（更具体的）那个
                            fixed.set(fixed.size() - 1, span);
                            continue;
                        }
                        if (span.getColumn() < last) {
                            continue;
                        }
                    }
                    fixed.add(span);
                }
            }
            if (fixed.isEmpty()) {
                fixed.add(SpanFactory.obtainNoExt(0, defaultStyle));
            } else if (fixed.get(0).getColumn() != 0) {
                fixed.add(0, SpanFactory.obtainNoExt(0, defaultStyle));
            }
            out.add(fixed);
        }
        return out;
    }

    public ArrayList<List<Span>> getLines() {
        return lines;
    }

    @Override
    public void adjustOnInsert(CharPosition start, CharPosition end) {
        // 整篇重分析，无需增量调整
    }

    @Override
    public void adjustOnDelete(CharPosition start, CharPosition end) {
        // 整篇重分析，无需增量调整
    }

    @Override
    public Reader read() {
        return new ReaderImpl();
    }

    @Override
    public boolean supportsModify() {
        return false;
    }

    @Override
    public Modifier modify() {
        throw new UnsupportedOperationException("LuaSpans is read-only");
    }

    @Override
    public int getLineCount() {
        return lines.size();
    }

    private static final List<Span> DEFAULT_LINE = Collections.singletonList(
            SpanFactory.obtainNoExt(0, TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL)));

    private final class ReaderImpl implements Reader {
        private int line = 0;

        @Override
        public void moveToLine(int line) {
            this.line = line;
        }

        @Override
        public int getSpanCount() {
            List<Span> spans = safeLine(line);
            return spans.size();
        }

        @Override
        public Span getSpanAt(int index) {
            List<Span> spans = safeLine(line);
            if (index < 0 || index >= spans.size()) {
                return null;
            }
            return spans.get(index);
        }

        @Override
        public List<Span> getSpansOnLine(int line) {
            return safeLine(line);
        }

        /**
         * 越界行（分析还没跟上、行数比编辑器少）也必须返回非空 Span 列表：
         * sora 的 TextRow.handleMultiStyledText 在空列表上会 binarySearch 得到 -1 然后 get(-1) 崩溃。
         */
        private List<Span> safeLine(int index) {
            if (index < 0 || index >= lines.size()) {
                return DEFAULT_LINE;
            }
            List<Span> spans = lines.get(index);
            return spans == null || spans.isEmpty() ? DEFAULT_LINE : spans;
        }
    }
}
