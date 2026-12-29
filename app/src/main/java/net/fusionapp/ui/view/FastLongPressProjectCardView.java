package net.fusionapp.ui.view;

import android.content.Context;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;

/**
 * Project card on the home screen with a quicker long-press response.
 *
 * <p>The project actions menu is wired as a normal View long-click listener.
 * That means it only fires after the system long-press timeout (about half a
 * second on the default configuration), even though opening the two-item
 * menu itself is cheap. This view starts its own hold timer while the card is
 * pressed and invokes the original long-click listener earlier. Moving beyond
 * touch slop, lifting or cancelling still cancels it, and the framework's own
 * pending long-press callback is cancelled as soon as the early one fires.</p>
 *
 * <p>Only {@code list_item_projects.xml} uses this view; all other long-press
 * views keep the system timeout.</p>
 */
public final class FastLongPressProjectCardView extends MaterialCardView {

    private static final float LONG_PRESS_RATIO = 0.55f;
    private static final long MIN_EARLY_LONG_PRESS_MS = 200L;

    private int touchSlop;
    private float downLocalX;
    private float downLocalY;
    private float downRawX;
    private float downRawY;
    private long downTime;
    private boolean touchDown;
    private boolean longPressTriggered;

    private final Runnable earlyLongPress = new Runnable() {
        @Override
        public void run() {
            handleEarlyLongPress();
        }
    };

    public FastLongPressProjectCardView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public FastLongPressProjectCardView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public FastLongPressProjectCardView(@NonNull Context context, @Nullable AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downLocalX = event.getX();
                downLocalY = event.getY();
                downRawX = event.getRawX();
                downRawY = event.getRawY();
                downTime = event.getDownTime();
                touchDown = true;
                longPressTriggered = false;
                removeCallbacks(earlyLongPress);
                boolean handled = super.onTouchEvent(event);
                if (handled && isLongClickable()) {
                    long delay = Math.max(MIN_EARLY_LONG_PRESS_MS,
                            Math.round(ViewConfiguration.getLongPressTimeout() * LONG_PRESS_RATIO));
                    postDelayed(earlyLongPress, delay);
                }
                return handled;
            case MotionEvent.ACTION_MOVE:
                if (touchDown && !longPressTriggered) {
                    float dx = event.getRawX() - downRawX;
                    float dy = event.getRawY() - downRawY;
                    if (dx * dx + dy * dy > (float) touchSlop * touchSlop) {
                        removeCallbacks(earlyLongPress);
                    }
                }
                if (longPressTriggered) {
                    return true;
                }
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_UP:
                removeCallbacks(earlyLongPress);
                touchDown = false;
                if (longPressTriggered) {
                    longPressTriggered = false;
                    return true;
                }
                return super.onTouchEvent(event);
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(earlyLongPress);
                touchDown = false;
                longPressTriggered = false;
                return super.onTouchEvent(event);
            default:
                return super.onTouchEvent(event);
        }
    }

    private void handleEarlyLongPress() {
        if (!touchDown || longPressTriggered || !isPressed()) {
            return;
        }
        if (!performLongClick()) {
            return;
        }
        longPressTriggered = true;
        // Remove the framework's pending long-press runnable and drop the
        // pressed visual state now that the menu is open. Returning true for the
        // remaining events of this gesture also prevents a normal click on lift.
        MotionEvent cancel = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(),
                MotionEvent.ACTION_CANCEL, downLocalX, downLocalY, 0);
        super.onTouchEvent(cancel);
        cancel.recycle();
    }

    @Override
    protected void onDetachedFromWindow() {
        removeCallbacks(earlyLongPress);
        touchDown = false;
        longPressTriggered = false;
        super.onDetachedFromWindow();
    }
}
