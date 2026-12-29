package net.fusionapp.ui.view;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.animation.DecelerateInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import net.fusionapp.R;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/**
 * Press feedback for home project cards.
 *
 * <p>The AppCompat theme used by this screen resolves its selectable item background
 * to a holo selector, which paints a flat grey overlay instead of an animated ripple.
 * A platform RippleDrawable gives the right shape, but its enter animation develops too
 * slowly for a large card whose click immediately starts another activity. This
 * drawable starts a soft radial glow immediately on press, keeps expanding it after
 * release and fades it out independently of the card's click handling.</p>
 *
 * <p>Inflated from res/drawable/project_card_ripple.xml and used as the foreground
 * of the card's content view (MaterialCardView replaces its own foreground).
 * Drawable state and hotspot updates are propagated down from the card.</p>
 */
public final class SoftPressRippleDrawable extends Drawable {

    private static final long EXPAND_DURATION_MS = 200L;
    private static final long RELEASE_FADE_DURATION_MS = 190L;
    private static final float MIN_RADIUS_FRACTION = 0.18f;
    private static final float MAX_RADIUS_DP = 140f;
    private static final float CORNER_RADIUS_DP = 16f;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.DITHER_FLAG);
    private final Path clipPath = new Path();
    private final RectF clipBounds = new RectF();

    private int rippleColor;
    private float maxRadius;
    private float cornerRadius;
    private float hotspotX;
    private float hotspotY;
    private boolean hasHotspot;
    private boolean pressed;
    private boolean visible = true;
    private int alphaMultiplier = 255;

    private float expand = 0f;
    private float glowAlpha = 0f;
    private ValueAnimator expandAnimator;
    private ValueAnimator fadeAnimator;

    public SoftPressRippleDrawable() {
        paint.setStyle(Paint.Style.FILL);
    }

    @Override
    public boolean isStateful() {
        return true;
    }

    @Override
    public void inflate(@NonNull Resources resources, @NonNull XmlPullParser parser,
            @NonNull AttributeSet attrs, @Nullable Resources.Theme theme)
            throws XmlPullParserException, IOException {
        super.inflate(resources, parser, attrs, theme);
        float density = resources.getDisplayMetrics().density;
        maxRadius = MAX_RADIUS_DP * density;
        cornerRadius = CORNER_RADIUS_DP * density;
        rippleColor = resources.getColor(R.color.projectCardRippleColor, theme);
        rebuildClip();
    }

    @Override
    public boolean setState(@NonNull int[] stateSet) {
        boolean nowPressed = false;
        for (int state : stateSet) {
            if (state == android.R.attr.state_pressed) {
                nowPressed = true;
                break;
            }
        }
        if (nowPressed != pressed) {
            pressed = nowPressed;
            if (pressed) {
                startPressAnimation();
            } else {
                startReleaseAnimation();
            }
        }
        return super.setState(stateSet);
    }

    @Override
    public void setHotspot(float x, float y) {
        hotspotX = x;
        hotspotY = y;
        hasHotspot = true;
        invalidateSelf();
    }

    @Override
    public void setHotspotBounds(int left, int top, int right, int bottom) {
        // The view's hotspot coordinates already describe the touch point.
    }

    @Override
    public void onBoundsChange(@NonNull Rect rect) {
        clipBounds.set(rect);
        if (!hasHotspot) {
            hotspotX = rect.exactCenterX();
            hotspotY = rect.exactCenterY();
        }
        rebuildClip();
    }

    private void rebuildClip() {
        clipPath.rewind();
        if (!clipBounds.isEmpty()) {
            clipPath.addRoundRect(clipBounds, cornerRadius, cornerRadius, Path.Direction.CW);
        }
    }

    private void startPressAnimation() {
        cancelAnimator(expandAnimator);
        cancelAnimator(fadeAnimator);
        expand = 0f;
        glowAlpha = 1f;
        expandAnimator = ValueAnimator.ofFloat(0f, 1f);
        expandAnimator.setDuration(EXPAND_DURATION_MS);
        expandAnimator.setInterpolator(new DecelerateInterpolator(1.6f));
        expandAnimator.addUpdateListener(animation -> {
            expand = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
        expandAnimator.start();
        invalidateSelf();
    }

    private void startReleaseAnimation() {
        cancelAnimator(fadeAnimator);
        fadeAnimator = ValueAnimator.ofFloat(glowAlpha, 0f);
        fadeAnimator.setDuration(RELEASE_FADE_DURATION_MS);
        fadeAnimator.setInterpolator(new DecelerateInterpolator());
        fadeAnimator.addUpdateListener(animation -> {
            glowAlpha = (float) animation.getAnimatedValue();
            invalidateSelf();
        });
        fadeAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                if (animation == fadeAnimator && !pressed) {
                    glowAlpha = 0f;
                    invalidateSelf();
                }
            }
        });
        fadeAnimator.start();
        invalidateSelf();
    }

    private void cancelAnimator(ValueAnimator animator) {
        if (animator != null) {
            animator.cancel();
        }
    }

    private void cancelAnimations() {
        cancelAnimator(expandAnimator);
        cancelAnimator(fadeAnimator);
        expandAnimator = null;
        fadeAnimator = null;
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        if (!visible) {
            cancelAnimations();
            glowAlpha = 0f;
        }
        this.visible = visible;
        return super.setVisible(visible, restart);
    }

    @Override
    public void jumpToCurrentState() {
        super.jumpToCurrentState();
        cancelAnimations();
        if (!pressed) {
            glowAlpha = 0f;
        }
        invalidateSelf();
    }

    @Override
    public void draw(@NonNull Canvas canvas) {
        if (!visible || glowAlpha <= 0.001f || rippleColor == 0) {
            return;
        }
        float radius = maxRadius * (MIN_RADIUS_FRACTION
                + (1f - MIN_RADIUS_FRACTION) * expand);
        if (radius <= 0f) {
            return;
        }
        int colorAlpha = Math.round(Color.alpha(rippleColor) * glowAlpha
                * (alphaMultiplier / 255f));
        if (colorAlpha <= 0) {
            return;
        }
        int centerColor = (rippleColor & 0x00FFFFFF) | (colorAlpha << 24);
        int edgeColor = centerColor & 0x00FFFFFF;
        RadialGradient gradient = new RadialGradient(hotspotX, hotspotY, radius,
                new int[] {centerColor, centerColor, edgeColor},
                new float[] {0f, 0.52f, 1f}, Shader.TileMode.CLAMP);
        paint.setShader(gradient);
        paint.setAlpha(255);

        int saveCount = canvas.save();
        canvas.clipPath(clipPath);
        canvas.drawCircle(hotspotX, hotspotY, radius, paint);
        canvas.restoreToCount(saveCount);
    }

    @Override
    public void setAlpha(int alpha) {
        alphaMultiplier = Math.max(0, Math.min(255, alpha));
        invalidateSelf();
    }

    @Override
    public void setColorFilter(@Nullable ColorFilter colorFilter) {
        paint.setColorFilter(colorFilter);
        invalidateSelf();
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
