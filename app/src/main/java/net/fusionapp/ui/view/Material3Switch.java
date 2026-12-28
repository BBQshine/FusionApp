package net.fusionapp.ui.view;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.animation.DecelerateInterpolator;

import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import net.fusionapp.R;

/**
 * Compact Material 3-style switch: a rounded 52x32dp track with a circular
 * white thumb that grows slightly and slides to the end when checked.
 *
 * <p>The bundled Material Components library predates MaterialSwitch, so the
 * project build-options sheet draws this small self-contained equivalent with
 * the current theme accent. It is intentionally non-clickable in that sheet:
 * the whole option row is the touch target and calls setChecked().</p>
 */
public final class Material3Switch extends SwitchCompat {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private float density;
    private int checkedTrackColor = Color.BLUE;
    private int uncheckedTrackColor = Color.GRAY;
    private int thumbColor = Color.WHITE;
    private float progress;
    private ValueAnimator animator;

    public Material3Switch(Context context) {
        this(context, null);
    }

    public Material3Switch(Context context, AttributeSet attrs) {
        super(context, attrs);
        density = context.getResources().getDisplayMetrics().density;
        applyThemeColors(context);
        progress = isChecked() ? 1f : 0f;
    }

    public Material3Switch(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = context.getResources().getDisplayMetrics().density;
        applyThemeColors(context);
        progress = isChecked() ? 1f : 0f;
    }

    /**
     * Default for all callers (settings, MCP, editor colors, file previews):
     * checked track follows the app accent, unchecked track is a translucent
     * neutral derived from the current text theme, thumb stays white.
     */
    private void applyThemeColors(Context context) {
        checkedTrackColor = ContextCompat.getColor(context, R.color.colorAccent);
        int secondary = 0xFF8A8A8A;
        TypedValue value = new TypedValue();
        if (context.getTheme().resolveAttribute(
                android.R.attr.textColorSecondary, value, true)) {
            if (value.resourceId != 0) {
                secondary = ContextCompat.getColor(context, value.resourceId);
            } else {
                secondary = value.data;
            }
        }
        uncheckedTrackColor = ColorUtils.setAlphaComponent(secondary, 0x66);
        thumbColor = Color.WHITE;
    }

    public void setSwitchColors(int unchecked, int checked, int thumb) {
        this.uncheckedTrackColor = unchecked;
        this.checkedTrackColor = checked;
        this.thumbColor = thumb;
        invalidate();
    }

    private float dp(float value) {
        return value * density;
    }

    @Override
    public void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        // The track is 52x32dp; extra room lets the thumb shadow breathe.
        setMeasuredDimension(resolveSize((int) dp(60), widthMeasureSpec),
                resolveSize((int) dp(40), heightMeasureSpec));
    }

    @Override
    public void setChecked(boolean checked) {
        boolean changed = isChecked() != checked;
        super.setChecked(checked);
        if (!changed) {
            return;
        }
        float target = checked ? 1f : 0f;
        if (isAttachedToWindow() && isLaidOut() && isEnabled()) {
            animateTo(target);
        } else {
            cancelAnimator();
            progress = target;
            invalidate();
        }
    }

    private void cancelAnimator() {
        if (animator != null) {
            animator.cancel();
            animator = null;
        }
    }

    private void animateTo(float target) {
        cancelAnimator();
        animator = ValueAnimator.ofFloat(progress, target);
        animator.setDuration(180L);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator valueAnimator) {
                progress = (Float) valueAnimator.getAnimatedValue();
                invalidate();
            }
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        cancelAnimator();
        super.onDetachedFromWindow();
    }

    @Override
    public void jumpDrawablesToCurrentState() {
        super.jumpDrawablesToCurrentState();
        cancelAnimator();
        progress = isChecked() ? 1f : 0f;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float w = getWidth();
        float h = getHeight();
        // A few legacy rows still give their switch an exact compact height.
        // Scale the whole silhouette down there instead of clipping a 32dp
        // track into a flat pill; normal wrap_content rows use scale 1.
        float scale = Math.min(1f, Math.min(w / dp(60), h / dp(40)));
        float trackWidth = dp(52) * scale;
        float trackHeight = dp(32) * scale;
        float left = (w - trackWidth) * 0.5f;
        float top = (h - trackHeight) * 0.5f;
        trackRect.set(left, top, left + trackWidth, top + trackHeight);

        int trackColor = blend(uncheckedTrackColor, checkedTrackColor, progress);
        paint.setColor(trackColor);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRoundRect(trackRect, trackHeight * 0.5f, trackHeight * 0.5f, paint);

        // Thumb: 20dp resting, 24dp checked, centered 16dp from either track end.
        float radius = dp(10f + 2f * progress) * scale;
        float centerX = left + trackHeight * 0.5f
                + progress * (trackWidth - trackHeight);
        float centerY = top + trackHeight * 0.5f;
        paint.setColor((thumbColor & 0x00FFFFFF) | 0x26000000);
        canvas.drawCircle(centerX, centerY + dp(0.8f) * scale,
                radius + dp(1f) * scale, paint);
        paint.setColor(thumbColor);
        canvas.drawCircle(centerX, centerY, radius, paint);
    }

    private static int blend(int from, int to, float fraction) {
        float f = Math.max(0f, Math.min(1f, fraction));
        int a = Math.round(Color.alpha(from) + (Color.alpha(to) - Color.alpha(from)) * f);
        int r = Math.round(Color.red(from) + (Color.red(to) - Color.red(from)) * f);
        int g = Math.round(Color.green(from) + (Color.green(to) - Color.green(from)) * f);
        int b = Math.round(Color.blue(from) + (Color.blue(to) - Color.blue(from)) * f);
        return Color.argb(a, r, g, b);
    }
}
