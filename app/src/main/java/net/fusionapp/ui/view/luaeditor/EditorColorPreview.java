package net.fusionapp.ui.view.luaeditor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.View;

/**
 * A small live preview for the editor palette. It uses the same color ids as the real
 * Lua editor and is redrawn whenever the color activity switches tab or saves a row.
 */
public final class EditorColorPreview extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path clipPath = new Path();
    private final RectF cardRect = new RectF();
    private boolean dark;

    public EditorColorPreview(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setTypeface(Typeface.MONOSPACE);
    }

    public void setDarkMode(boolean dark) {
        this.dark = dark;
        invalidate();
    }

    private int color(int slot) {
        return EditorColorStore.getColor(getContext(), dark, slot);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = getWidth();
        float height = getHeight();
        if (width <= 0 || height <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        float radius = dp(14, density);
        paint.setStyle(Paint.Style.FILL);

        // Use the user's editor background; clip the decoration to the rounded card.
        paint.setColor(color(4));
        canvas.drawRoundRect(0f, 0f, width, height, radius, radius, paint);
        cardRect.set(0f, 0f, width, height);
        clipPath.reset();
        clipPath.addRoundRect(cardRect, radius, radius, Path.Direction.CW);
        int saveCount = canvas.save();
        canvas.clipPath(clipPath);

        float textSize = sp(12.5f, density);
        float lineHeight = textSize * 1.78f;
        float top = dp(13, density);
        float textStart = dp(35, density);
        float lineNumberRight = dp(24, density);
        paint.setTextSize(textSize);
        paint.setTextAlign(Paint.Align.LEFT);
        Paint.FontMetrics fm = paint.getFontMetrics();
        float centerOffset = (lineHeight - (fm.descent - fm.ascent)) / 2f - fm.ascent;
        float baseline0 = top + centerOffset;

        // The third row is the current line in the reference preview.
        paint.setColor(color(9));
        canvas.drawRect(0f, top + lineHeight * 2f, width, top + lineHeight * 3f, paint);

        // Line numbers, including the current-line number color.
        paint.setTextAlign(Paint.Align.RIGHT);
        for (int i = 0; i < 5; i++) {
            paint.setColor(i == 2 ? color(45) : color(2));
            canvas.drawText(String.valueOf(i + 1), lineNumberRight,
                    baseline0 + i * lineHeight, paint);
        }
        paint.setTextAlign(Paint.Align.LEFT);

        // Line 1: local function greet(name)
        float x = textStart;
        x = draw(canvas, "local", 21, x, baseline0);
        x = draw(canvas, " ", 5, x, baseline0);
        x = draw(canvas, "function", 21, x, baseline0);
        x = draw(canvas, " ", 5, x, baseline0);
        x = draw(canvas, "greet", 27, x, baseline0);
        x = drawOn(canvas, "(", 100, 41, x, baseline0, top, lineHeight);
        x = draw(canvas, "name", 25, x, baseline0);
        drawOn(canvas, ")", 100, 41, x, baseline0, top, lineHeight);

        // Line 2: -- say hello
        draw(canvas, "-- say hello", 22, textStart, baseline0 + lineHeight);

        // Line 3: print(42, "hello " .. name)
        float y3 = baseline0 + lineHeight * 2f;
        x = textStart;
        x = draw(canvas, "  ", 5, x, y3);
        x = draw(canvas, "print", 27, x, y3);
        x = draw(canvas, "(", 100, x, y3);
        x = draw(canvas, "42", 101, x, y3);
        x = draw(canvas, ", ", 5, x, y3);
        x = drawOn(canvas, "\"hello \"", 30, 6, x, y3, top + lineHeight * 2f, lineHeight);
        x = draw(canvas, " .. ", 23, x, y3);
        x = draw(canvas, "name", 25, x, y3);
        draw(canvas, ")", 100, x, y3);

        // Line 4: return name  (show a matched-text background behind name)
        float y4 = baseline0 + lineHeight * 3f;
        x = textStart;
        x = draw(canvas, "return", 21, x, y4);
        x = draw(canvas, " ", 5, x, y4);
        drawOn(canvas, "name", 25, 29, x, y4, top + lineHeight * 3f, lineHeight);

        // Line 5: local json = require("json")
        float y5 = baseline0 + lineHeight * 4f;
        x = textStart;
        x = draw(canvas, "local", 21, x, y5);
        x = draw(canvas, " ", 5, x, y5);
        x = draw(canvas, "json", 25, x, y5);
        x = draw(canvas, " = ", 23, x, y5);
        x = draw(canvas, "require", 102, x, y5);
        x = draw(canvas, "(", 100, x, y5);
        x = draw(canvas, "\"json\"", 24, x, y5);
        draw(canvas, ")", 100, x, y5);

        // Completion window preview.
        float boxWidth = Math.min(dp(182, density), width - dp(24, density));
        float boxHeight = dp(50, density);
        float left = width - boxWidth - dp(16, density);
        float boxTop = height - boxHeight - dp(14, density);

        // Live indent-guide palette strip: one vertical guide per level, in
        // the same outer-to-inner order used by LuaCodeEditor. Kept left of
        // the completion card so every custom color remains visible here.
        float guideTop = height - dp(84, density);
        float guideBottom = height - dp(18, density);
        int guideCount = EditorColorStore.INDENT_GUIDE_COUNT;
        boolean coloredGuides = EditorColorStore.isIndentGuideColored(getContext(), dark);
        int originalGuideColor = EditorColorStore.originalIndentGuideColor(dark);
        float guideSpacing = Math.min(dp(9, density),
                (left - textStart - dp(8, density)) / Math.max(1, guideCount - 1));
        if (guideSpacing > 0f) {
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeCap(Paint.Cap.ROUND);
            paint.setStrokeWidth(Math.max(dp(1.4f, density), 1f));
            for (int i = 0; i < guideCount; i++) {
                paint.setColor(coloredGuides
                        ? color(EditorColorStore.INDENT_GUIDE_FIRST + i) : originalGuideColor);
                float guideX = textStart + guideSpacing * i;
                canvas.drawLine(guideX, guideTop, guideX, guideBottom, paint);
            }
            paint.setStrokeCap(Paint.Cap.BUTT);
            paint.setStyle(Paint.Style.FILL);
        }

        paint.setColor(color(19));
        canvas.drawRoundRect(left, boxTop, left + boxWidth, boxTop + boxHeight,
                dp(8, density), dp(8, density), paint);
        paint.setColor(color(44));
        canvas.drawRoundRect(left + dp(4, density), boxTop + dp(4, density),
                left + boxWidth - dp(4, density), boxTop + boxHeight / 2f,
                dp(5, density), dp(5, density), paint);
        float popupText = sp(11.5f, density);
        paint.setTextSize(popupText);
        paint.setColor(color(42));
        canvas.drawText("print", left + dp(12, density),
                boxTop + dp(19, density), paint);
        paint.setColor(color(43));
        canvas.drawText("function print(...)", left + dp(12, density),
                boxTop + dp(37, density), paint);

        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(1f, density));
        paint.setColor(color(20));
        canvas.drawRoundRect(left, boxTop, left + boxWidth, boxTop + boxHeight,
                dp(8, density), dp(8, density), paint);
        paint.setStyle(Paint.Style.FILL);

        canvas.restoreToCount(saveCount);
    }

    private float draw(Canvas canvas, String text, int slot, float x, float baseline) {
        paint.setColor(color(slot));
        canvas.drawText(text, x, baseline, paint);
        return x + paint.measureText(text);
    }

    private float drawOn(Canvas canvas, String text, int textSlot, int backgroundSlot,
                         float x, float baseline, float top, float lineHeight) {
        float width = paint.measureText(text);
        paint.setColor(color(backgroundSlot));
        canvas.drawRect(x, top, x + width, top + lineHeight, paint);
        paint.setColor(color(textSlot));
        canvas.drawText(text, x, baseline, paint);
        return x + width;
    }

    private float dp(float value, float density) {
        return value * density;
    }

    private float sp(float value, float density) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, value,
                getResources().getDisplayMetrics());
    }
}
