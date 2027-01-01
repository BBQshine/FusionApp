package net.fusionapp.editor.ui.activity;

import androidx.annotation.Keep;
import androidx.appcompat.app.ActionBar;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.lifecycle.Lifecycle;

import net.fusionapp.R;
import net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor;
import net.fusionapp.editor.ui.fragment.s;
import net.fusionapp.editor.ui.fragment.x.j0;
import net.fusionapp.project.ProjectPageInfo;

import android.content.ComponentCallbacks2;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps the editor's top-level tabs alive instead of replacing and rebuilding
 * their views on every drawer selection.
 *
 * <p>Only one cached fragment is shown at a time. The visible fragment is
 * RESUMED; hidden tabs are capped at STARTED, which pauses them (and therefore
 * lets the code editor autosave) without destroying their view hierarchy.
 * Fragments are tagged so a FragmentManager state restore after process death
 * or an activity recreation can be adopted without creating duplicates.</p>
 */
@Keep
public final class EditorTabs {

    private static final String TAG_PREFIX = "fa2_tab:";
    /**
     * Upper bound for cached top-level tabs per editor activity (including the
     * visible one). Projects with many pages used to keep every opened page
     * fragment (and its whole view hierarchy) alive for the whole session;
     * least-recently-used hidden tabs are now removed once the cap is exceeded.
     */
    private static final int MAX_CACHED_TABS = 6;
    private static final WeakHashMap<EditorActivity, State> STATES = new WeakHashMap<>();

    // The original nav_code branch creates a disposable candidate and posts
    // q0(file) on that local object after u(candidate). With caching, show()
    // displays the existing instance; this short-lived alias makes the posted
    // file-open run land on the live Code fragment instead of the discarded one.
    private static final WeakHashMap<Fragment, Fragment> CODE_ALIASES = new WeakHashMap<>();

    private EditorTabs() {
    }

    private static final class State {
        // accessOrder = true: get()/put() refresh recency so eviction drops
        // the least recently shown hidden tabs first.
        final Map<String, Fragment> cached =
                new LinkedHashMap<>(16, 0.75f, true);
        final Map<Fragment, Header> headers = new HashMap<>();
        Fragment current;
        boolean adopted;
    }

    /** Toolbar title/subtitle are activity-wide, so each hidden tab keeps its own. */
    private static final class Header {
        final CharSequence title;
        final CharSequence subtitle;

        Header(CharSequence title, CharSequence subtitle) {
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    private static State stateFor(EditorActivity activity) {
        State state = STATES.get(activity);
        if (state == null) {
            state = new State();
            STATES.put(activity, state);
        }
        if (!state.adopted) {
            state.adopted = true;
            List<Fragment> restored = activity.getSupportFragmentManager().getFragments();
            if (restored != null) {
                for (Fragment fragment : restored) {
                    if (fragment == null || fragment.getId() != R.id.fragment_container_view) {
                        continue;
                    }
                    String tag = fragment.getTag();
                    if (tag != null && tag.startsWith(TAG_PREFIX)) {
                        state.cached.put(tag.substring(TAG_PREFIX.length()), fragment);
                    }
                    if (state.current == null && !fragment.isHidden() && fragment.isAdded()) {
                        state.current = fragment;
                    }
                }
            }
            if (state.current != null) {
                String key = keyOf(state.current);
                if (key != null && !state.cached.containsKey(key)) {
                    state.cached.put(key, state.current);
                }
            }
        }
        return state;
    }

    private static String keyOf(Fragment fragment) {
        if (fragment instanceof LuaEditorFragmentEditor) {
            return "code";
        }
        if (fragment instanceof j0) {
            try {
                ProjectPageInfo info = ((j0) fragment).s();
                if (info != null && info.getPageName() != null) {
                    return "view:" + info.getPageName();
                }
            } catch (Throwable ignored) {
                // Fall through to the class key; the tab still works without
                // sharing an instance between different pages.
            }
        }
        return "class:" + fragment.getClass().getName();
    }

    /**
     * Replacement for the original EditorActivity.u(Fragment) replace()
     * transaction. Called for every top-level editor tab and view page.
     */
    public static void show(EditorActivity activity, Fragment candidate) {
        if (activity == null || candidate == null) {
            return;
        }
        State state = stateFor(activity);
        String key = keyOf(candidate);
        Fragment target = state.cached.get(key);
        if (target == null) {
            target = candidate;
        } else if (target != candidate && candidate instanceof LuaEditorFragmentEditor) {
            CODE_ALIASES.put(candidate, target);
        }
        state.cached.put(key, target);
        if (state.current == target) {
            return;
        }

        FragmentManager manager = activity.getSupportFragmentManager();
        FragmentTransaction transaction = manager.beginTransaction();
        transaction.setReorderingAllowed(true);
        Fragment old = state.current;
        ActionBar actionBar = activity.getSupportActionBar();
        if (old != null && old != target && actionBar != null) {
            state.headers.put(old, new Header(actionBar.getTitle(), actionBar.getSubtitle()));
        }
        if (old != null && old != target && old.isAdded()) {
            transaction.hide(old);
            // Pause without destroying the retained views. This preserves
            // each tab's scroll/form state and stops background work such as
            // Code's autosave while another tab is visible.
            transaction.setMaxLifecycle(old, Lifecycle.State.STARTED);
        }
        if (target.isAdded()) {
            transaction.show(target);
        } else {
            transaction.add(R.id.fragment_container_view, target, TAG_PREFIX + key);
        }
        transaction.setMaxLifecycle(target, Lifecycle.State.RESUMED);
        state.current = target;
        try {
            transaction.commitNowAllowingStateLoss();
        } catch (Throwable error) {
            state.current = old;
            throw error;
        }
        state.current = target;
        Header header = state.headers.get(target);
        if (header != null && actionBar != null) {
            actionBar.setTitle(header.title);
            actionBar.setSubtitle(header.subtitle);
        }
        // Cached fragments do not run their creation code again, so the tab strip
        // they set up the first time is usually still showing the previous tab's
        // labels (project page -> code -> project page left "main.lua" selected
        // while the project page was visible). Rebuild it for the visible tab.
        EditorTabIndicator.sync(activity, target);
        evictOverflow(activity, state);
    }

    /** Removes least-recently-used hidden tabs once the cache exceeds its cap. */
    private static void evictOverflow(EditorActivity activity, State state) {
        if (state.cached.size() <= MAX_CACHED_TABS) {
            return;
        }
        List<Map.Entry<String, Fragment>> candidates = new ArrayList<>();
        int needToRemove = state.cached.size() - MAX_CACHED_TABS;
        for (Map.Entry<String, Fragment> entry : state.cached.entrySet()) {
            if (needToRemove <= 0) {
                break;
            }
            Fragment candidate = entry.getValue();
            if (candidate == null || candidate == state.current) {
                continue;
            }
            candidates.add(entry);
            needToRemove--;
        }
        dropEntries(activity, state, candidates);
    }

    /**
     * Removes the fragments in {@code entries} first and only then forgets
     * them in the cache. If commitNowAllowingStateLoss throws, the fragments
     * are still attached, so removing their map entries up front would let a
     * later show() add a duplicate fragment with the same tag.
     */
    private static void dropEntries(EditorActivity activity, State state,
            List<Map.Entry<String, Fragment>> entries) {
        if (entries.isEmpty()) {
            return;
        }
        try {
            FragmentTransaction transaction = null;
            for (Map.Entry<String, Fragment> entry : entries) {
                Fragment victim = entry.getValue();
                if (victim != null && victim.isAdded()) {
                    if (transaction == null) {
                        transaction =
                                activity.getSupportFragmentManager().beginTransaction();
                    }
                    transaction.remove(victim);
                }
            }
            if (transaction != null) {
                transaction.commitNowAllowingStateLoss();
            }
        } catch (Throwable error) {
            // Keep cache and headers intact: the fragments stay attached and
            // tracked when the transaction did not commit.
            return;
        }
        for (Map.Entry<String, Fragment> entry : entries) {
            Fragment victim = entry.getValue();
            if (victim == null) {
                continue;
            }
            if (state.cached.get(entry.getKey()) == victim) {
                state.cached.remove(entry.getKey());
            }
            state.headers.remove(victim);
            CODE_ALIASES.values().removeAll(java.util.Collections.singleton(victim));
            EditorTabIndicator.forget(activity, victim);
        }
    }

    /**
     * Called from EditorActivity.onTrimMemory: under memory pressure release
     * hidden cached tabs so only the visible tab keeps its view hierarchy.
     */
    public static void trimMemory(EditorActivity activity, int level) {
        if (activity == null || level < ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
            return;
        }
        State state = STATES.get(activity);
        if (state == null || state.cached.size() <= 1) {
            return;
        }
        List<Map.Entry<String, Fragment>> candidates = new ArrayList<>();
        for (Map.Entry<String, Fragment> entry : state.cached.entrySet()) {
            Fragment candidate = entry.getValue();
            if (candidate == null || candidate == state.current) {
                continue;
            }
            candidates.add(entry);
        }
        dropEntries(activity, state, candidates);
    }

    /**
     * Current visible editor fragment. Used by patched EditorActivity.x().
     */
    public static s current(EditorActivity activity) {
        if (activity == null) {
            return null;
        }
        Fragment current = stateFor(activity).current;
        if (current instanceof s) {
            return (s) current;
        }
        // Compatibility for an activity restored from an older state where
        // the single fragment was added without one of our cache tags.
        Fragment legacy = activity.getSupportFragmentManager()
                .findFragmentById(R.id.fragment_container_view);
        return legacy instanceof s ? (s) legacy : null;
    }

    /**
     * Redirect the nav_code branch's posted q0(file) from its discarded new
     * candidate to the cached Code fragment that show() actually displayed.
     */
    public static LuaEditorFragmentEditor resolveCodeTarget(LuaEditorFragmentEditor candidate) {
        if (candidate == null) {
            return null;
        }
        Fragment target = CODE_ALIASES.remove(candidate);
        return target instanceof LuaEditorFragmentEditor
                ? (LuaEditorFragmentEditor) target : candidate;
    }

    public static void clear(EditorActivity activity) {
        if (activity == null) {
            return;
        }
        State state = STATES.remove(activity);
        EditorTabIndicator.clear(activity);
        if (state != null) {
            for (Fragment fragment : state.cached.values()) {
                if (fragment instanceof LuaEditorFragmentEditor) {
                    CODE_ALIASES.values().removeAll(java.util.Collections.singleton(fragment));
                }
            }
        }
    }
}
