package net.fusionapp.editor.ui.fragment.x;

import android.util.Log;

import androidx.lifecycle.Observer;

import net.fusionapp.core.config.ViewConfig;
import net.fusionapp.e.c.c;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Guards the page-properties fragment h0 against a null ViewConfig while an
 * Activity/task is being restored (for example after the process was killed in
 * the background). The fragment can be restored from FragmentManager before
 * its parent has populated the shared ViewConfig ViewModel; onViewCreated must
 * not dereference a null config in that state.
 *
 * The compiled h0 fragment is not backed by a source file, so this helper is
 * referenced from a small ASM hook. When the ViewModel later receives a
 * config, it also rebuilds the already-created fragment so recovery is not just
 * an empty-screen fallback.
 */
public final class ViewConfigRestoreGuard {

    private static final String TAG = "FusionEditor";

    private ViewConfigRestoreGuard() {
    }

    /** Prefer the latest non-null ViewModel value, otherwise retain current. */
    public static ViewConfig preferConfig(ViewConfig current, ViewConfig latest) {
        return latest != null ? latest : current;
    }

    /**
     * h0.G() enumerates getViewPager().getPages(). A missing config (or a
     * partial config from old/corrupt data) acts as zero pages instead of
     * throwing.
     */
    public static ViewConfig.ViewPagerBean safeViewPager(ViewConfig config) {
        try {
            ViewConfig.ViewPagerBean pager = config == null ? null : config.getViewPager();
            if (pager != null) {
                if (pager.getPages() == null) {
                    pager.setPages(new ArrayList<ViewConfig.ViewPagerBean.PagesBean>());
                }
                return pager;
            }
        } catch (Throwable error) {
            Log.w(TAG, "could not read ViewConfig.viewPager; using empty list", error);
        }
        ViewConfig.ViewPagerBean empty = new ViewConfig.ViewPagerBean();
        empty.setPages(new ArrayList<ViewConfig.ViewPagerBean.PagesBean>());
        return empty;
    }

    /**
     * Called at the end of h0.onViewCreated. If the config was unavailable
     * there, watch the parent-scoped ViewModel and rebuild this fragment once
     * it arrives (the normal already-populated case is a no-op).
     */
    public static void observeWhenReady(final h0 fragment) {
        try {
            Field modelField = h0.class.getDeclaredField("e");
            modelField.setAccessible(true);
            Object model = modelField.get(fragment);
            if (!(model instanceof c)) {
                return;
            }
            ((c) model).b().observe(fragment.getViewLifecycleOwner(),
                    new Observer<ViewConfig>() {
                        @Override
                        public void onChanged(ViewConfig config) {
                            if (config == null) {
                                return;
                            }
                            try {
                                applyLateConfig(fragment, config);
                            } catch (Throwable error) {
                                Log.w(TAG, "late ViewConfig refresh failed", error);
                            }
                        }
                    });
        } catch (Throwable error) {
            Log.w(TAG, "ViewConfig observer install failed", error);
        }
    }

    private static void applyLateConfig(h0 fragment, ViewConfig config) throws Exception {
        Field configField = h0.class.getDeclaredField("o");
        configField.setAccessible(true);
        Field topListField = h0.class.getDeclaredField("f");
        topListField.setAccessible(true);
        boolean topListWasNull = topListField.get(fragment) == null;
        // onViewCreated's G() may already have copied the ViewModel's config
        // into o (recovering the bottom rows) while onCreate's r() still ran
        // too early and left the top-row list f null. Therefore same config is
        // NOT a reason to skip: still rebuild when f was never initialized.
        if (configField.get(fragment) == config && !topListWasNull) {
            return;
        }
        configField.set(fragment, config);

        Method resetRows = h0.class.getDeclaredMethod("r");
        resetRows.setAccessible(true);
        resetRows.invoke(fragment);
        if (topListWasNull) {
            Object newRows = topListField.get(fragment);
            Field adapterField = h0.class.getDeclaredField("d");
            adapterField.setAccessible(true);
            Object adapter = adapterField.get(fragment);
            if (adapter != null && newRows instanceof List) {
                Method setNewInstance = adapter.getClass().getMethod(
                        "R", java.util.Collection.class);
                setNewInstance.invoke(adapter, newRows);
            }
        }
        Method rebuild = h0.class.getDeclaredMethod("G");
        rebuild.setAccessible(true);
        rebuild.invoke(fragment);
    }
}
