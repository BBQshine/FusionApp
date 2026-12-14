package net.fusionapp.editor.ui.activity;

import net.fusionapp.editor.bean.FileBean;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps the code editor's open tabs and current file scoped to the selected project page.
 *
 * <p>The editor model ({@code net.fusionapp.e.c.a}) is activity-scoped and previously kept a
 * single global file list / current file. After switching the page editor from {@code main} to
 * {@code two}, opening the code editor still restored {@code main}'s tabs and file. This helper is
 * called from {@code EditorActivity.C(ProjectPageInfo)} when the page changes: the outgoing page's
 * state is saved, and the incoming page's state is restored (or cleared so its main.lua is
 * opened).</p>
 */
public final class EditorPageState {

    private static final Map<net.fusionapp.e.c.a, Map<String, PageState>> SAVED = new WeakHashMap<>();

    private EditorPageState() {
    }

    /**
     * @param model    the activity-scoped editor model
     * @param oldPage  page currently shown before the switch
     * @param newPage  page being switched to
     */
    public static void onPageChanged(net.fusionapp.e.c.a model, String oldPage, String newPage) {
        if (model == null || newPage == null || newPage.equals(oldPage)) {
            return;
        }

        PageState target;
        synchronized (SAVED) {
            Map<String, PageState> pages = SAVED.get(model);
            if (pages == null) {
                pages = new HashMap<>();
                SAVED.put(model, pages);
            }

            if (oldPage != null) {
                List<FileBean> files = model.a().getValue();
                String current = model.d().getValue();
                if ((files != null && !files.isEmpty()) || current != null) {
                    pages.put(oldPage, new PageState(files, current));
                } else {
                    pages.remove(oldPage);
                }
            }
            target = pages.get(newPage);
        }

        if (target != null) {
            model.a().setValue(new ArrayList<FileBean>(target.files));
            model.f(target.current);
        } else {
            // No state for the new page: force the editor to start from this page's main.lua
            // instead of reusing files/tabs from the previous page.
            model.a().setValue(new ArrayList<FileBean>());
            model.f(null);
        }
    }

    private static final class PageState {
        final List<FileBean> files;
        final String current;

        PageState(List<FileBean> files, String current) {
            this.files = files == null
                    ? new ArrayList<FileBean>()
                    : new ArrayList<FileBean>(files);
            this.current = current;
        }
    }
}
