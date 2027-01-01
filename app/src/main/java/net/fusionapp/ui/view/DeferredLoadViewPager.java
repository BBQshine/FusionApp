package net.fusionapp.ui.view;

import android.content.Context;
import android.os.Parcelable;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import net.fusionapp.R;
import net.fusionapp.ui.adapter.e;

/**
 * ViewPager for the project view editor that lets the Activity's first frame
 * draw before the editor page hierarchy is inflated.
 *
 * <p>Opening a project synchronously created two editor pages (the current
 * "页与指示器" page and the adjacent "浏览器与脚本" page) before the first
 * frame, which was the long main-thread frame when leaving the project list.
 * The adapter is now attached after the first draw; a small placeholder is
 * shown meanwhile and hidden as soon as the real page hierarchy can draw.</p>
 */
public final class DeferredLoadViewPager extends ViewPager {

    private PagerAdapter pendingAdapter;
    private ViewTreeObserver.OnPreDrawListener firstFrameListener;
    private boolean neighborStaged;
    private boolean skipStaging;

    public DeferredLoadViewPager(@NonNull Context context) {
        super(context);
    }

    public DeferredLoadViewPager(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setAdapter(@Nullable PagerAdapter adapter) {
        removeFirstFrameListener();
        releaseStagedNeighbor();
        pendingAdapter = null;
        if (adapter == null) {
            super.setAdapter(null);
            return;
        }
        pendingAdapter = adapter;
        firstFrameListener = new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                removeFirstFrameListener();
                // Run after this frame has been drawn so the transition is not
                // blocked by the page inflation and row binding.
                post(new Runnable() {
                    @Override
                    public void run() {
                        applyPendingAdapter();
                    }
                });
                return true;
            }
        };
        getViewTreeObserver().addOnPreDrawListener(firstFrameListener);
    }

    @Nullable
    @Override
    public PagerAdapter getAdapter() {
        return pendingAdapter != null ? pendingAdapter : super.getAdapter();
    }

    private void applyPendingAdapter() {
        PagerAdapter adapter = pendingAdapter;
        pendingAdapter = null;
        if (adapter == null || !isAttachedToWindow()) {
            return;
        }
        // Only the visible page is inflated during startup. The adjacent page
        // is created on the first touch/switch instead of competing with the
        // first real page for the same frame budget. Skip staging when a
        // saved state is being restored: clamping getCount() to 1 would force
        // the restored non-zero page back to page 0.
        if (!skipStaging && adapter instanceof e && adapter.getCount() > 1) {
            ((e) adapter).setStagedCount(1);
            neighborStaged = true;
        }
        super.setAdapter(adapter);
        // Keep the placeholder visible until the real page hierarchy is ready
        // to be drawn, then remove it in the same frame.
        getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener() {
            @Override
            public boolean onPreDraw() {
                ViewTreeObserver observer = getViewTreeObserver();
                if (observer.isAlive()) {
                    observer.removeOnPreDrawListener(this);
                }
                View parent = (View) getParent();
                if (parent != null) {
                    View placeholder = parent.findViewById(R.id.editor_startup_loading);
                    if (placeholder != null) {
                        placeholder.setVisibility(View.GONE);
                    }
                }
                return true;
            }
        });
        requestLayout();
    }

    @Override
    public void onRestoreInstanceState(Parcelable state) {
        if (state != null) {
            skipStaging = true;
            // If staging was already applied, restore the full count before
            // ViewPager restores its saved current item.
            releaseStagedNeighbor();
        }
        super.onRestoreInstanceState(state);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent ev) {
        if (neighborStaged && ev != null && ev.getActionMasked() == MotionEvent.ACTION_DOWN) {
            releaseStagedNeighbor();
        }
        return super.dispatchTouchEvent(ev);
    }

    @Override
    public void setCurrentItem(int item) {
        releaseStagedNeighbor();
        super.setCurrentItem(item);
    }

    @Override
    public void setCurrentItem(int item, boolean smoothScroll) {
        releaseStagedNeighbor();
        super.setCurrentItem(item, smoothScroll);
    }

    private void releaseStagedNeighbor() {
        if (!neighborStaged) {
            return;
        }
        neighborStaged = false;
        PagerAdapter adapter = pendingAdapter != null ? pendingAdapter : super.getAdapter();
        if (adapter instanceof e) {
            ((e) adapter).setStagedCount(-1);
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        releaseStagedNeighbor();
        super.onDetachedFromWindow();
    }

    private void removeFirstFrameListener() {
        if (firstFrameListener != null) {
            ViewTreeObserver observer = getViewTreeObserver();
            if (observer.isAlive()) {
                observer.removeOnPreDrawListener(firstFrameListener);
            }
            firstFrameListener = null;
        }
    }
}
