package net.fusionapp.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.shape.ShapeAppearanceModel;

import net.fusionapp.R;

import java.lang.ref.WeakReference;

/**
 * Home project card container with a left-swipe action drawer.
 *
 * <p>The foreground project card is the only clickable child and keeps the
 * existing {@code FastLongPressProjectCardView} behaviour. The two action
 * buttons live behind it and are only made visible while a drag is in progress
 * or while the row is opened.</p>
 */
public final class ProjectSwipeLayout extends FrameLayout {

    private static WeakReference<ProjectSwipeLayout> sOpen;

    private View actionsView;
    private View contentView;
    private MaterialCardView cardView;
    private ShapeAppearanceModel roundedModel;
    private ShapeAppearanceModel openModel;
    private boolean rightCornersSquare;
    private float cornerRadius;
    private final Path clipPath = new Path();
    private final RectF clipBounds = new RectF();
    private int actionsWidth;
    private int touchSlop;
    private float downX;
    private float downY;
    private float startTranslationX;
    private boolean open;
    private boolean dragging;
    private boolean parentDisallowed;

    public ProjectSwipeLayout(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ProjectSwipeLayout(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ProjectSwipeLayout(@NonNull Context context, @Nullable AttributeSet attrs,
            int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(@NonNull Context context) {
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setClipChildren(true);
        setClipToPadding(true);
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        actionsView = findViewById(R.id.project_swipe_actions);
        contentView = findViewById(R.id.project_card);
        if (actionsView != null) {
            actionsView.setVisibility(View.INVISIBLE);
        }
        if (contentView != null) {
            contentView.setTranslationX(0f);
        }
        if (contentView instanceof MaterialCardView) {
            cardView = (MaterialCardView) contentView;
            roundedModel = cardView.getShapeAppearanceModel();
            openModel = roundedModel.toBuilder()
                    .setTopRightCornerSize(0f)
                    .setBottomRightCornerSize(0f)
                    .build();
            cornerRadius = cardView.getRadius();
            if (cornerRadius <= 0f) {
                cornerRadius = 16f * getResources().getDisplayMetrics().density;
            }
        }
    }

    /**
     * The card keeps its normal translationX slide (content and background move
     * left together, just like before). Once it slides past the row's left edge
     * its own 16dp left corners leave the screen and the visible left edge is
     * cut square. Clip the drawing to the card's original horizontal bounds with
     * only the two left corners rounded, so the visible left edge always keeps
     * the same rounded corners as the closed card while the content keeps
     * sliding inside it. Right corners stay square (see setRightCornersSquare)
     * so the seam joins the action drawer.
     */
    @Override
    protected boolean drawChild(Canvas canvas, View child, long drawingTime) {
        if (child != contentView || cardView == null || cornerRadius <= 0f
                || contentView.getTranslationX() >= -0.5f) {
            return super.drawChild(canvas, child, drawingTime);
        }
        clipBounds.set(child.getLeft(), child.getTop(), child.getRight(), child.getBottom());
        clipPath.reset();
        float[] radii = {
                cornerRadius, cornerRadius, // top-left
                0f, 0f,                     // top-right (seam is square)
                0f, 0f,                     // bottom-right (seam is square)
                cornerRadius, cornerRadius  // bottom-left
        };
        clipPath.addRoundRect(clipBounds, radii, Path.Direction.CW);
        int save = canvas.save();
        canvas.clipPath(clipPath);
        boolean drawn = super.drawChild(canvas, child, drawingTime);
        canvas.restoreToCount(save);
        return drawn;
    }

    /**
     * While the card slides over the action drawer its right edge is an inner
     * edge, so the two right corners must be square to join the blue pin
     * button (whose left edge is square too). Once the card is fully closed
     * again, restore the original rounded shape from the layout.
     */
    private void setRightCornersSquare(boolean square) {
        if (cardView == null || roundedModel == null || openModel == null) {
            return;
        }
        if (rightCornersSquare == square) {
            return;
        }
        rightCornersSquare = square;
        cardView.setShapeAppearanceModel(square ? openModel : roundedModel);
    }

    /**
     * Keeps the red/blue action drawer out of sight unless the card is actually
     * displaced or open. A MaterialCardView's press animation scales the card
     * down, so a drawer left visible behind a resting card would peek through
     * its rounded right corners as red slivers while the user holds it.
     */
    private void syncActionsVisibility() {
        if (actionsView == null || contentView == null) {
            return;
        }
        boolean visible = open || contentView.getTranslationX() < -0.5f;
        actionsView.setVisibility(visible ? View.VISIBLE : View.INVISIBLE);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int contentHeight = 0;
        if (contentView != null) {
            measureChildWithMargins(contentView, widthMeasureSpec, 0, heightMeasureSpec, 0);
            ViewGroup.LayoutParams contentParams = contentView.getLayoutParams();
            int margins = 0;
            if (contentParams instanceof MarginLayoutParams) {
                MarginLayoutParams marginsParams = (MarginLayoutParams) contentParams;
                margins = marginsParams.topMargin + marginsParams.bottomMargin;
            }
            contentHeight = contentView.getMeasuredHeight() + margins;
        }
        int actionsHeight = 0;
        if (actionsView != null) {
            MarginLayoutParams params = (MarginLayoutParams) actionsView.getLayoutParams();
            // measureChildWithMargins already subtracts this child's own
            // top/bottom margins from an EXACTLY height spec. Passing the full
            // row height makes the action drawer match the card instead of
            // subtracting the margins twice and ending up 8dp too short.
            int exactHeight = Math.max(0, contentHeight);
            measureChildWithMargins(actionsView, widthMeasureSpec, 0,
                    MeasureSpec.makeMeasureSpec(exactHeight, MeasureSpec.EXACTLY), 0);
            actionsHeight = actionsView.getMeasuredHeight()
                    + params.topMargin + params.bottomMargin;
        }
        setMeasuredDimension(resolveSize(width, widthMeasureSpec),
                resolveSize(Math.max(contentHeight, actionsHeight), heightMeasureSpec));
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (actionsView != null) {
            actionsWidth = Math.max(0, actionsView.getWidth());
            if (!dragging && contentView != null) {
                contentView.setTranslationX(open ? -actionsWidth : 0f);
            }
            if (!dragging && contentView != null) {
                setRightCornersSquare(open && actionsWidth > 0);
            }
            syncActionsVisibility();
        }
    }

    public boolean isOpen() {
        return open;
    }

    public void open(boolean animate) {
        if (actionsView == null || contentView == null || actionsWidth <= 0) {
            return;
        }
        closeOther(this);
        actionsView.setVisibility(View.VISIBLE);
        open = true;
        sOpen = new WeakReference<>(this);
        moveTo(-actionsWidth, animate);
    }

    public void close(boolean animate) {
        if (contentView == null) {
            return;
        }
        open = false;
        WeakReference<ProjectSwipeLayout> current = sOpen;
        if (current != null && current.get() == this) {
            sOpen = null;
        }
        moveTo(0f, animate);
    }

    public static void closeCurrent(boolean animate) {
        WeakReference<ProjectSwipeLayout> current = sOpen;
        ProjectSwipeLayout layout = current == null ? null : current.get();
        if (layout != null) {
            layout.close(animate);
        }
    }

    private void moveTo(float translationX, boolean animate) {
        if (contentView == null) {
            return;
        }
        contentView.animate().cancel();
        if (!animate) {
            contentView.setTranslationX(translationX);
            setRightCornersSquare(translationX < 0f);
            finishMove();
            return;
        }
        if (translationX < 0f) {
            // Opening: square the right edge before the slide starts so the
            // fading-in blue button never shows two notched corners.
            setRightCornersSquare(true);
        }
        contentView.animate().translationX(translationX).setDuration(180L)
                .withEndAction(this::finishMove).start();
    }

    private void finishMove() {
        if (!open && !dragging && contentView != null
                && Math.abs(contentView.getTranslationX()) < 0.5f) {
            setRightCornersSquare(false);
        }
        syncActionsVisibility();
    }

    private void beginDrag() {
        if (dragging) {
            return;
        }
        dragging = true;
        closeOther(this);
        if (actionsView != null) {
            actionsView.setVisibility(View.VISIBLE);
        }
        startTranslationX = contentView == null ? 0f : contentView.getTranslationX();
        disallowParentIntercept(true);
    }

    private void updateDrag(MotionEvent event) {
        if (contentView == null) {
            return;
        }
        float dx = event.getX() - downX;
        float target = startTranslationX + dx;
        if (target > 0f) {
            target = 0f;
        } else if (target < -actionsWidth) {
            target = -actionsWidth;
        }
        contentView.setTranslationX(target);
        setRightCornersSquare(target < 0f);
        syncActionsVisibility();
    }

    private void disallowParentIntercept(boolean disallow) {
        parentDisallowed = disallow;
        ViewParentCompat.disallowIntercept(this, disallow);
    }

    private void settle() {
        if (contentView == null) {
            dragging = false;
            return;
        }
        disallowParentIntercept(false);
        boolean shouldOpen = contentView.getTranslationX() < -actionsWidth * 0.5f;
        dragging = false;
        if (shouldOpen) {
            open(true);
        } else {
            close(true);
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (actionsWidth <= 0 || contentView == null) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                syncActionsVisibility();
                // Keep the home ViewPager from turning a card swipe into a tab
                // change. A vertical move releases this again below so the
                // surrounding NestedScrollView can still scroll normally.
                disallowParentIntercept(true);
                return false;
            case MotionEvent.ACTION_MOVE:
                if (dragging) {
                    return true;
                }
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (parentDisallowed && Math.abs(dy) > touchSlop
                        && Math.abs(dy) > Math.abs(dx)) {
                    disallowParentIntercept(false);
                    return false;
                }
                if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)
                        && (!open || dx > 0f)) {
                    beginDrag();
                    updateDrag(event);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (parentDisallowed) {
                    disallowParentIntercept(false);
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (actionsWidth <= 0 || contentView == null) {
            return false;
        }
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = event.getX();
                downY = event.getY();
                dragging = false;
                syncActionsVisibility();
                disallowParentIntercept(true);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (!dragging) {
                    float dx = event.getX() - downX;
                    float dy = event.getY() - downY;
                    if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy)
                            && (!open || dx > 0f)) {
                        beginDrag();
                    }
                }
                if (dragging) {
                    updateDrag(event);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    settle();
                    return true;
                }
                if (parentDisallowed) {
                    disallowParentIntercept(false);
                }
                return false;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    settle();
                    return true;
                }
                if (parentDisallowed) {
                    disallowParentIntercept(false);
                }
                return false;
            default:
                return false;
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        if (contentView != null) {
            contentView.animate().cancel();
            contentView.setTranslationX(0f);
            setRightCornersSquare(false);
        }
        if (actionsView != null) {
            actionsView.setVisibility(View.INVISIBLE);
        }
        WeakReference<ProjectSwipeLayout> current = sOpen;
        if (current != null && current.get() == this) {
            sOpen = null;
        }
        open = false;
        dragging = false;
        super.onDetachedFromWindow();
    }

    private static void closeOther(ProjectSwipeLayout target) {
        WeakReference<ProjectSwipeLayout> current = sOpen;
        ProjectSwipeLayout layout = current == null ? null : current.get();
        if (layout != null && layout != target) {
            layout.close(true);
        }
    }

    /**
     * Minimal ViewParent compatibility helper so this view does not need a
     * compile-time dependency on a particular AndroidX core version.
     */
    private static final class ViewParentCompat {
        static void disallowIntercept(View view, boolean disallow) {
            if (view != null && view.getParent() != null) {
                view.getParent().requestDisallowInterceptTouchEvent(disallow);
            }
        }
    }
}
