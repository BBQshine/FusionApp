package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;

import io.github.rosemoe.sora.lang.styling.CodeBlock;
import io.github.rosemoe.sora.lang.styling.Styles;
import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentLine;
import io.github.rosemoe.sora.text.Cursor;
import io.github.rosemoe.sora.util.IntPair;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.layout.Layout;
import io.github.rosemoe.sora.widget.layout.Row;

/**
 * sora CodeEditor with indent guide rendering.
 */
public class LuaCodeEditor extends CodeEditor {

    private static final int INDENT_UNIT = 2;

    private final Paint guidePaint = new Paint();
    private int[] guideColors = {0x55FFFFFF};
    private final float baseTextSizePx;

    public LuaCodeEditor(Context context) {
        this(context, null);
    }

    public LuaCodeEditor(Context context, AttributeSet attrs) {
        super(context, attrs);
        // 参考线统一由本类绘制：关闭 sora 自带的代码块辅助线和当前块
        // 侧边线，避免启用 Styles.blocks 后两套绘制叠加。
        setBlockLineEnabled(false);
        getProps().drawSideBlockLine = false;
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setAntiAlias(false);
        guidePaint.setStrokeWidth(Math.max(1f, getDpUnit()));
        guidePaint.setColor(0x55FFFFFF);
        // Use density (not scaledDensity) so guide width also follows the
        // system font scale, matching the editor's px text size.
        baseTextSizePx = 16f * getResources().getDisplayMetrics().density;
    }

    public void setIndentGuideColor(int color) {
        setIndentGuideColors(new int[]{color});
    }

    /**
     * Set one color per indentation level, outermost first. Levels beyond the
     * end of the array cycle back to its start.
     */
    public void setIndentGuideColors(int[] colors) {
        if (colors == null || colors.length == 0) {
            return;
        }
        guideColors = colors.clone();
        invalidate();
    }

    private int guideColorForLevel(int level) {
        int[] colors = guideColors;
        if (colors == null || colors.length == 0) {
            return 0x55FFFFFF;
        }
        int index = level % colors.length;
        if (index < 0) {
            index += colors.length;
        }
        return colors[index];
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        drawIndentGuides(canvas);
    }

    private void drawIndentGuides(Canvas canvas) {
        if (getLineCount() <= 0) {
            return;
        }
        Layout layout = getLayout();
        Styles styles = getStyles();
        if (layout == null) {
            return;
        }
        boolean hasBlocks = styles != null && styles.blocks != null
                && !styles.blocks.isEmpty();
        if (!hasBlocks) {
            // 权限编辑器使用 XmlLanguage，没有生成代码块数据；继续沿用
            // 原来的按前导空格/Tab 绘制。Lua 编辑器会用块数据，不在未分析
            // 完成时退回旧算法，避免出现短暂的错位参考线。
            if (!(getEditorLanguage() instanceof LuaLanguage)) {
                drawLeadingSpaceIndentGuides(canvas, layout);
            }
            return;
        }
        int firstVisibleLine = getFirstVisibleLine();
        int lastVisibleLine = getLastVisibleLine();
        if (lastVisibleLine < firstVisibleLine) {
            return;
        }
        float offsetX = getOffsetX();
        float offsetY = getOffsetY();
        float textRegion = measureTextRegionOffset();
        float textStartX = textRegion - offsetX;
        float textSizeRatio = baseTextSizePx > 0f ? getTextSizePx() / baseTextSizePx : 1f;
        guidePaint.setStrokeWidth(Math.max(1f, getDpUnit() * textSizeRatio));
        int saveCount = canvas.save();
        // CodeEditor mirrors the scroller offset into View.scrollX/scrollY, so
        // the canvas is already translated by -offset when onDraw() runs.
        // Restore the same offset the text renderer uses before drawing guides;
        // otherwise the guides are shifted twice and drift after scrolling/zoom.
        canvas.translate(offsetX, offsetY);
        canvas.clipRect(0f, 0f, getWidth(), getHeight());
        if (isLineNumberEnabled() && isLineNumberPinned()) {
            canvas.clipRect(textRegion, 0f, getWidth(), getHeight());
        }
        int lineCount = getLineCount();
        for (CodeBlock block : styles.blocks) {
            if (block == null) {
                continue;
            }
            int startLine = block.startLine;
            int endLine = block.endLine;
            if (startLine < 0 || endLine >= lineCount || endLine - startLine <= 1) {
                continue;
            }
            // 块的主体是开块行之后到关块行之前的部分；整块都在可见区外时跳过。
            if (endLine <= firstVisibleLine || startLine >= lastVisibleLine) {
                continue;
            }
            int startLength = getText().getLine(startLine).length();
            int endLength = getText().getLine(endLine).length();
            int startColumn = Math.max(0, Math.min(block.startColumn, startLength));
            int endColumn = Math.max(0, Math.min(block.endColumn, endLength));
            // 与旧编辑器一致：参考线画在开块关键字和关块关键字两者
            // 更靠左的列上，这样开块行/关块行缩进不一致时也不会画偏。
            float startX = textStartX + layout.getCharLayoutOffset(startLine, startColumn)[1];
            float endX = textStartX + layout.getCharLayoutOffset(endLine, endColumn)[1];
            float x = Math.min(startX, endX);
            if (x < 0f || x > getWidth()) {
                continue;
            }
            // getCharLayoutOffset 的 y 是行底（也就是下一行的行顶）：
            // 取开块行的行底，参考线从块内第一行开始，和旧编辑器一致。
            float top = layout.getCharLayoutOffset(startLine, 0)[0] - offsetY;
            // getCharLayoutOffset 的 y 是行底（也就是下一行的行顶）；
            // 参考线应在关块行之前结束，所以取 endLine - 1 的行底。
            float bottom = layout.getCharLayoutOffset(endLine - 1, 0)[0] - offsetY;
            if (bottom < 0f || top > getHeight()) {
                continue;
            }
            // Guide x is at the indentation column of the block boundary.
            // Convert that visual offset to a level: 0 spaces -> color 1,
            // 2 spaces -> color 2, 4 spaces -> color 3, and so on.
            float unitWidth = getTextPaint().getSpaceWidth() * INDENT_UNIT;
            float indentWidth = Math.max(0f, x - textStartX);
            int level = unitWidth > 0f ? Math.round(indentWidth / unitWidth) : 0;
            guidePaint.setColor(guideColorForLevel(level));
            canvas.drawLine(x, top, x, bottom, guidePaint);
        }
        canvas.restoreToCount(saveCount);
    }

    /** 没有代码块数据的语言（例如权限 XML 编辑器）沿用原来的逐行参考线画法。 */
    private void drawLeadingSpaceIndentGuides(Canvas canvas, Layout layout) {
        int firstRow = Math.max(0, getFirstVisibleRow());
        int lastRow = Math.min(layout.getRowCount() - 1, getLastVisibleRow());
        if (lastRow < firstRow) {
            return;
        }
        Content content = getText();
        float offsetX = getOffsetX();
        float offsetY = getOffsetY();
        float textRegion = measureTextRegionOffset();
        float textStartX = textRegion - offsetX;
        float spaceWidth = getTextPaint().getSpaceWidth();
        int tabWidth = getTabWidth();
        float textSizeRatio = baseTextSizePx > 0f ? getTextSizePx() / baseTextSizePx : 1f;
        guidePaint.setStrokeWidth(Math.max(1f, getDpUnit() * textSizeRatio));
        int saveCount = canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.clipRect(0f, 0f, getWidth(), getHeight());
        if (isLineNumberEnabled() && isLineNumberPinned()) {
            canvas.clipRect(textRegion, 0f, getWidth(), getHeight());
        }
        for (int rowIndex = firstRow; rowIndex <= lastRow; rowIndex++) {
            Row row = layout.getRowAt(rowIndex);
            int line = row.lineIndex;
            if (line < 0 || line >= getLineCount()) {
                continue;
            }
            ContentLine lineText = content.getLine(line);
            int length = lineText.length();
            float top = getRowTop(rowIndex) - offsetY;
            float bottom = getRowBottom(rowIndex) - offsetY;
            if (bottom < 0f || top > getHeight()) {
                continue;
            }
            if (isBlankLine(lineText)) {
                // Bridge blank lines inside an indented block. Use the shallower
                // of the nearest non-blank lines above and below so a guide
                // stops at a real dedent instead of stopping at every empty line.
                int before = previousNonBlankLine(content, line);
                int after = nextNonBlankLine(content, line);
                int beforeLevels = before >= 0
                        ? leadingGuideCount(content.getLine(before)) : Integer.MAX_VALUE;
                int afterLevels = after >= 0
                        ? leadingGuideCount(content.getLine(after)) : Integer.MAX_VALUE;
                int levels = Math.min(beforeLevels, afterLevels);
                if (levels == Integer.MAX_VALUE) {
                    levels = 0;
                }
                float indentUnit = spaceWidth * INDENT_UNIT;
                for (int level = 0; level < levels; level++) {
                    float x = textStartX + indentUnit * (level + 1);
                    if (x >= 0f && x <= getWidth()) {
                        guidePaint.setColor(guideColorForLevel(level));
                        canvas.drawLine(x, top, x, bottom, guidePaint);
                    }
                }
                continue;
            }
            float indentWidth = 0f;
            int spaceRun = 0;
            int level = 0;
            for (int col = 0; col < length; col++) {
                char ch = lineText.charAt(col);
                boolean guide = false;
                if (ch == ' ') {
                    indentWidth += spaceWidth;
                    spaceRun++;
                    if (spaceRun >= INDENT_UNIT) {
                        spaceRun = 0;
                        guide = true;
                    }
                } else if (ch == '\t') {
                    indentWidth += tabWidth * spaceWidth;
                    spaceRun = 0;
                    guide = true;
                } else {
                    break;
                }
                if (guide) {
                    float x = textStartX + indentWidth;
                    if (x >= 0f && x <= getWidth()) {
                        guidePaint.setColor(guideColorForLevel(level));
                        canvas.drawLine(x, top, x, bottom, guidePaint);
                    }
                    level++;
                }
            }
        }
        canvas.restoreToCount(saveCount);
    }

    private static boolean isBlankLine(ContentLine line) {
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch != ' ' && ch != '\t') {
                return false;
            }
        }
        return true;
    }

    private static int leadingGuideCount(ContentLine line) {
        int count = 0;
        int spaceRun = 0;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == ' ') {
                spaceRun++;
                if (spaceRun >= INDENT_UNIT) {
                    spaceRun = 0;
                    count++;
                }
            } else if (ch == '\t') {
                spaceRun = 0;
                count++;
            } else {
                break;
            }
        }
        return count;
    }

    private static int previousNonBlankLine(Content content, int line) {
        for (int i = line - 1; i >= 0; i--) {
            if (!isBlankLine(content.getLine(i))) {
                return i;
            }
        }
        return -1;
    }

    private static int nextNonBlankLine(Content content, int line) {
        int lineCount = content.getLineCount();
        for (int i = line + 1; i < lineCount; i++) {
            if (!isBlankLine(content.getLine(i))) {
                return i;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------------
    // Keep a text selection when the user taps inside the selected text.
    // sora-editor's default single tap collapses the selection and moves the
    // caret, so a tap inside a large selection lost it instead of letting the
    // user type over it. The touch is still forwarded to the editor (so
    // scrolling, long-press/double-tap selection and handle dragging keep
    // working); only when the forwarded tap turned the selection into a
    // collapsed caret is the previous selection restored and the IME shown.
    // ---------------------------------------------------------------------
    private boolean preserveSelectionTap;
    private float preserveDownX;
    private float preserveDownY;
    private long preserveDownTime;
    private int preserveLeftLine;
    private int preserveLeftColumn;
    private int preserveRightLine;
    private int preserveRightColumn;

    // After the first tap inside an existing selection keeps the selection and
    // shows the IME, remember that selection so a second tap on the same still
    // selected text collapses it and puts the caret at the tapped position.
    // Only enabled for the Lua code editor (XML / other LuaCodeEditor users keep
    // the original always-preserve behaviour).
    private boolean collapseOnNextSelectionTap;
    private int collapseSelectionLeftLine;
    private int collapseSelectionLeftColumn;
    private int collapseSelectionRightLine;
    private int collapseSelectionRightColumn;
    private boolean collapseSelectionTapActive;
    private int collapseTapLine;
    private int collapseTapColumn;

    private boolean isLuaCodeEditor() {
        return getEditorLanguage() instanceof LuaLanguage;
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            preserveSelectionTap = false;
            collapseSelectionTapActive = false;
            if (event.getPointerCount() == 1) {
                Cursor cursor = getCursor();
                if (cursor != null && cursor.isSelected()) {
                    long position = getPointPositionOnScreen(event.getX(), event.getY());
                    int line = IntPair.getFirst(position);
                    int column = IntPair.getSecond(position);
                    if (comparePosition(line, column, cursor.getLeftLine(),
                            cursor.getLeftColumn()) >= 0
                            && comparePosition(line, column, cursor.getRightLine(),
                            cursor.getRightColumn()) <= 0) {
                        boolean samePendingSelection =
                                collapseOnNextSelectionTap
                                        && cursor.getLeftLine() == collapseSelectionLeftLine
                                        && cursor.getLeftColumn() == collapseSelectionLeftColumn
                                        && cursor.getRightLine() == collapseSelectionRightLine
                                        && cursor.getRightColumn() == collapseSelectionRightColumn;
                        if (samePendingSelection && isLuaCodeEditor()) {
                            // Second tap on the same still-selected text: let the
                            // normal tap collapse it and place the caret at the tap.
                            collapseOnNextSelectionTap = false;
                            collapseSelectionTapActive = true;
                            collapseTapLine = line;
                            collapseTapColumn = column;
                            preserveDownX = event.getX();
                            preserveDownY = event.getY();
                            preserveDownTime = event.getEventTime();
                        } else {
                            // A new selection (or first tap) keeps the existing
                            // behaviour: preserve the selection and show the IME.
                            collapseOnNextSelectionTap = false;
                            preserveSelectionTap = true;
                            preserveDownX = event.getX();
                            preserveDownY = event.getY();
                            preserveDownTime = event.getEventTime();
                            preserveLeftLine = cursor.getLeftLine();
                            preserveLeftColumn = cursor.getLeftColumn();
                            preserveRightLine = cursor.getRightLine();
                            preserveRightColumn = cursor.getRightColumn();
                        }
                    } else {
                        collapseOnNextSelectionTap = false;
                    }
                } else {
                    collapseOnNextSelectionTap = false;
                }
            } else {
                collapseOnNextSelectionTap = false;
            }
        } else if (action == MotionEvent.ACTION_POINTER_DOWN) {
            preserveSelectionTap = false;
            collapseSelectionTapActive = false;
        } else if (action == MotionEvent.ACTION_MOVE) {
            int slop = ViewConfiguration.get(getContext()).getScaledTouchSlop();
            boolean moved = event.getPointerCount() != 1
                    || Math.abs(event.getX() - preserveDownX) > slop
                    || Math.abs(event.getY() - preserveDownY) > slop;
            if (preserveSelectionTap && moved) {
                preserveSelectionTap = false;
            }
            if (collapseSelectionTapActive && moved) {
                collapseSelectionTapActive = false;
            }
        } else if (action == MotionEvent.ACTION_UP) {
            boolean restore = preserveSelectionTap;
            if (restore) {
                long duration = event.getEventTime() - preserveDownTime;
                Cursor cursor = getCursor();
                if (duration > ViewConfiguration.getLongPressTimeout()
                        || cursor == null || !cursor.isSelected()
                        || cursor.getLeftLine() != preserveLeftLine
                        || cursor.getLeftColumn() != preserveLeftColumn
                        || cursor.getRightLine() != preserveRightLine
                        || cursor.getRightColumn() != preserveRightColumn) {
                    restore = false;
                }
            }
            boolean collapseTap = collapseSelectionTapActive;
            if (collapseTap) {
                long duration = event.getEventTime() - preserveDownTime;
                if (duration > ViewConfiguration.getLongPressTimeout()) {
                    collapseTap = false;
                }
            }
            preserveSelectionTap = false;
            collapseSelectionTapActive = false;
            boolean handled = super.dispatchTouchEvent(event);
            if (collapseTap) {
                // Collapse the selection to a caret at the tapped position.
                collapseOnNextSelectionTap = false;
                setSelection(collapseTapLine, collapseTapColumn, false);
            } else if (restore) {
                Cursor cursor = getCursor();
                if (cursor == null || !cursor.isSelected()) {
                    // The default single tap collapsed the selection to a caret:
                    // put the previously selected region back.
                    setSelectionRegion(preserveLeftLine, preserveLeftColumn,
                            preserveRightLine, preserveRightColumn, false);
                }
                requestFocus();
                showSoftInput();
                if (isLuaCodeEditor()) {
                    collapseOnNextSelectionTap = true;
                    collapseSelectionLeftLine = preserveLeftLine;
                    collapseSelectionLeftColumn = preserveLeftColumn;
                    collapseSelectionRightLine = preserveRightLine;
                    collapseSelectionRightColumn = preserveRightColumn;
                }
            }
            return handled;
        } else if (action == MotionEvent.ACTION_CANCEL) {
            preserveSelectionTap = false;
            collapseSelectionTapActive = false;
        }
        return super.dispatchTouchEvent(event);
    }

    private static int comparePosition(int line1, int column1, int line2, int column2) {
        if (line1 != line2) {
            return line1 < line2 ? -1 : 1;
        }
        if (column1 != column2) {
            return column1 < column2 ? -1 : 1;
        }
        return 0;
    }
}
