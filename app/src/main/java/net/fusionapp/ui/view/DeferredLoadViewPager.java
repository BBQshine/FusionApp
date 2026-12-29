package net.fusionapp.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.viewpager.widget.PagerAdapter;
import androidx.viewpager.widget.ViewPager;

import net.fusionapp.R;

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

    public DeferredLoadViewPager(@NonNull Context context) {
        super(context);
    }

    public DeferredLoadViewPager(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
    }

    @Override
    public void setAdapter(@Nullable PagerAdapter adapter) {
        removeFirstFrameListener();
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
