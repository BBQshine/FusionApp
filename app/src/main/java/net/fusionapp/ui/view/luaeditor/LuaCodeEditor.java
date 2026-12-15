package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;

import androidx.annotation.NonNull;

import io.github.rosemoe.sora.text.Content;
import io.github.rosemoe.sora.text.ContentLine;
import io.github.rosemoe.sora.widget.CodeEditor;
import io.github.rosemoe.sora.widget.layout.Layout;
import io.github.rosemoe.sora.widget.layout.Row;

/**
 * sora CodeEditor with indent guide rendering.
 */
public class LuaCodeEditor extends CodeEditor {

    private static final int INDENT_UNIT = 2;

    private final Paint guidePaint = new Paint();
    private final float baseTextSizePx;

    public LuaCodeEditor(Context context) {
        this(context, null);
    }

    public LuaCodeEditor(Context context, AttributeSet attrs) {
        super(context, attrs);
        guidePaint.setStyle(Paint.Style.STROKE);
        guidePaint.setAntiAlias(false);
        guidePaint.setStrokeWidth(Math.max(1f, getDpUnit()));
        guidePaint.setColor(0x55FFFFFF);
        // Use density (not scaledDensity) so guide width also follows the
        // system font scale, matching the editor's px text size.
        baseTextSizePx = 16f * getResources().getDisplayMetrics().density;
    }

    public void setIndentGuideColor(int color) {
        guidePaint.setColor(color);
        invalidate();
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
        if (layout == null) {
            return;
        }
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
        // CodeEditor mirrors the scroller offset into View.scrollX/scrollY, so
        // the canvas is already translated by -offset when onDraw() runs.
        // Restore the same offset the text renderer uses before drawing guides;
        // otherwise the guides are shifted twice and drift after scrolling/zoom.
        canvas.translate(offsetX, offsetY);
        canvas.clipRect(0f, 0f, getWidth(), getHeight());
        if (isLineNumberEnabled() && isLineNumberPinned()) {
            canvas.clipRect(textRegion, 0f, getWidth(), getHeight());
        }
        for (int rowIndex = firstRow; rowIndex <= lastRow; rowIndex++) {
            Row row = layout.getRowAt(rowIndex);
            if (row.startColumn != 0) {
                continue;
            }
            int line = row.lineIndex;
            if (line < 0 || line >= getLineCount()) {
                continue;
            }
            ContentLine lineText = content.getLine(line);
            int length = lineText.length();
            if (length == 0) {
                continue;
            }
            float top = getRowTop(rowIndex) - offsetY;
            float bottom = getRowBottom(rowIndex) - offsetY;
            if (bottom < 0f || top > getHeight()) {
                continue;
            }
            float indentWidth = 0f;
            int spaceRun = 0;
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
                        canvas.drawLine(x, top, x, bottom, guidePaint);
                    }
                }
            }
        }
        canvas.restoreToCount(saveCount);
    }
}
