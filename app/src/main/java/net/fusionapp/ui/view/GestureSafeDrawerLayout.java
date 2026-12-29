package net.fusionapp.ui.view;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

/**
 * A DrawerLayout whose drawers can be opened programmatically only.
 *
 * <p>When both drawers are closed, DrawerLayout's edge-drag tracking is
 * deliberately skipped. This keeps the code editor's scrollbar and edge
 * swipes from pulling either file tree out. Once a drawer has been opened by
 * its toolbar button, normal DrawerLayout touch handling remains enabled so
 * the scrim and swipe-to-close continue to work.</p>
 */
public class GestureSafeDrawerLayout extends DrawerLayout {
    private boolean mTouchInteractionAllowed;

    public GestureSafeDrawerLayout(Context context) {
        super(context);
    }

    public GestureSafeDrawerLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public GestureSafeDrawerLayout(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);
    }

    private boolean hasOpenDrawer() {
        return isDrawerOpen(GravityCompat.START) || isDrawerOpen(GravityCompat.END);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            // Keep the decision for the whole gesture. A swipe that started
            // while the drawer was open must still finish closing it after
            // the drawer is no longer reported as open.
            mTouchInteractionAllowed = hasOpenDrawer();
        }
        return mTouchInteractionAllowed && super.onInterceptTouchEvent(event);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        return mTouchInteractionAllowed && super.onTouchEvent(event);
    }
}
