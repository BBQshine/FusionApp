package net.fusionapp.editor.ui.activity;

import android.view.View;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import net.fusionapp.R;
import net.fusionapp.core.ui.indicator.IndicatorController;
import net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor;
import net.fusionapp.editor.ui.fragment.s;
import net.fusionapp.editor.ui.fragment.x.j0;
import net.lucode.hackware.magicindicator.MagicIndicator;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.WeakHashMap;

/**
 * Owns rebuilding of the activity-wide MagicIndicator tab strip.
 *
 * <p>{@link EditorActivity} originally rebuilt the strip in the
 * {@code LiveData<String[]>} observer (its private {@code w(String[])}), and that
 * observer only fires when a fragment emits its tab titles. After
 * {@link EditorTabs} started keeping fragments alive with hide/show, two problems
 * appeared:</p>
 *
 * <ul>
 *   <li>A cached fragment never emits again, so switching project page -> code ->
 *       project page left the strip showing {@code main.lua} while the project page
 *       content was visible.</li>
 *   <li>{@code w} looked the fragment up with
 *       {@code getSupportFragmentManager().findFragmentById(fragment_container_view)}.
 *       Once several cached fragments are added to the same container that lookup can
 *       return a hidden fragment, and hidden tabs (the code editor still observes the
 *       shared model while merely paused) could publish their titles while another
 *       tab was visible.</li>
 * </ul>
 *
 * <p>{@code w(String[])} is therefore routed here through the EditorActivity ASM
 * patch. An emission is only applied when it belongs to the actually visible tab,
 * and {@link EditorTabs#show} calls {@link #sync} after a cached tab is shown again.</p>
 */
public final class EditorTabIndicator {

    /** Pagers that already have the indicator's page-change listener attached. */
    private static final WeakHashMap<ViewPager, Boolean> ATTACHED_PAGERS = new WeakHashMap<>();

    /**
     * Last strip built per activity. Creating an IndicatorController installs
     * adapters and views on the MagicIndicator; when a tab emits its titles and
     * EditorTabs.show() then calls sync() for the same page, the second call
     * used to rebuild the identical strip in the same frame. Reuse the live
     * strip instead (only refreshing the selected child page).
     */
    private static final WeakHashMap<EditorActivity, Session> SESSIONS = new WeakHashMap<>();

    private static final class Session {
        final Fragment page;
        final ViewPager pager;
        final String[] titles;
        final IndicatorController controller;

        Session(Fragment page, ViewPager pager, String[] titles,
                IndicatorController controller) {
            this.page = page;
            this.pager = pager;
            this.titles = titles;
            this.controller = controller;
        }
    }

    private EditorTabIndicator() {
    }

    /**
     * Replacement for {@code EditorActivity.w(String[])}: handles a tab-title
     * emission from the shared editor model.
     */
    public static void onTabs(EditorActivity activity, String[] tabs) {
        if (activity == null) {
            return;
        }
        Fragment visible = EditorTabs.current(activity);
        if (!(visible instanceof s)) {
            hide(activity);
            return;
        }
        String[] expected = titlesFor((s) visible);
        if (expected == null) {
            // The visible tab does not own the strip (theme / manifest / plugin
            // editors). Ignore emissions that come from hidden cached tabs.
            return;
        }
        if (tabs == null || !Arrays.equals(tabs, expected)) {
            // Stale titles, or a hidden cached fragment publishing its own tabs
            // while another tab is visible. The visible tab's strip must win.
            return;
        }
        show(activity, (s) visible, tabs);
    }

    /**
     * Rebuilds the strip for a cached tab that has just become visible again
     * without its view being recreated.
     */
    public static void sync(EditorActivity activity, Fragment fragment) {
        if (activity == null || !(fragment instanceof s)) {
            return;
        }
        String[] titles = titlesFor((s) fragment);
        if (titles == null) {
            // The manifest tab collapses the strip from its onCreate; a cached
            // manifest fragment no longer runs onCreate, so collapse it here
            // on every entry to keep the same behavior as the first visit.
            if ("d".equals(fragment.getClass().getName())) {
                activity.j(false);
            }
            return;
        }
        show(activity, (s) fragment, titles);
    }

    private static String[] titlesFor(s page) {
        if (page instanceof LuaEditorFragmentEditor) {
            return ((LuaEditorFragmentEditor) page).indicatorTabs();
        }
        if (page instanceof j0) {
            return page.getResources().getStringArray(R.array.project_view_modules);
        }
        return null;
    }

    private static void show(EditorActivity activity, s page, String[] titles) {
        MagicIndicator indicator = activity.findViewById(R.id.indicator);
        if (indicator == null) {
            return;
        }
        if (titles == null || titles.length == 0) {
            hide(activity);
            return;
        }
        // The manifest tab collapses the strip via EditorActivity.j(false). A
        // cached page / code tab does not run its creation code again, so the
        // strip height has to be restored here as well, not just its visibility.
        activity.j(true);
        // Same construction sequence as the original EditorActivity.w(String[]).
        ViewPager pager = page.getViewPager();
        Session existing = SESSIONS.get(activity);
        if (existing != null && existing.page == page && existing.pager == pager
                && Arrays.equals(existing.titles, titles)
                && indicator.getVisibility() == View.VISIBLE) {
            IndicatorController controller = existing.controller;
            if (pager != null) {
                controller.w().onPageSelected(pager.getCurrentItem());
            }
            return;
        }
        IndicatorController controller = new IndicatorController(activity, pager, titles, 3);
        int accent = ContextCompat.getColor(activity, R.color.colorAccent);
        controller.L(accent);
        controller.K(net.fusionapp.core.util.d.a(accent, 0.5f));
        List<Integer> colors = new ArrayList<>();
        colors.add(ColorUtils.setAlphaComponent(accent, 20));
        controller.G(colors);
        controller.m(indicator);
        page.g(controller, titles);
        SESSIONS.put(activity, new Session(page, pager, titles, controller));
        indicator.setVisibility(View.VISIBLE);
        if (pager != null) {
            // The code editor's g() already highlights its current file; for the
            // project pager restore the currently selected child page.
            controller.w().onPageSelected(pager.getCurrentItem());
            synchronized (ATTACHED_PAGERS) {
                if (!ATTACHED_PAGERS.containsKey(pager)) {
                    IndicatorController.n(pager, indicator);
                    ATTACHED_PAGERS.put(pager, Boolean.TRUE);
                }
            }
        }
    }

    /**
     * Releases the Session when the owning editor activity is destroyed.
     * Session holds the fragment / pager / controller which all reference the
     * activity, so a WeakHashMap key alone would never clear after finish().
     */
    public static void clear(EditorActivity activity) {
        if (activity != null) {
            SESSIONS.remove(activity);
        }
    }

    /** Drops the cached session when its page fragment is being evicted. */
    public static void forget(EditorActivity activity, Fragment page) {
        if (activity == null || page == null) {
            return;
        }
        Session existing = SESSIONS.get(activity);
        if (existing != null && existing.page == page) {
            SESSIONS.remove(activity);
        }
    }

    private static void hide(EditorActivity activity) {
        SESSIONS.remove(activity);
        MagicIndicator indicator = activity.findViewById(R.id.indicator);
        if (indicator == null) {
            return;
        }
        indicator.setNavigator(null);
        indicator.setVisibility(View.GONE);
    }
}
