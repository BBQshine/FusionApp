package net.fusionapp.settings;

import android.app.Activity;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModelProvider;

import net.fusionapp.g.j;
import net.fusionapp.ui.adapter.bean.ListItemBean;
import net.fusionapp.ui.f.d.b;

import java.util.ArrayList;

/**
 * Refreshes the Mine page's night-mode switch bean when the Mine fragment
 * resumes. The jar's activity-scoped MineViewModel otherwise keeps the checked
 * value it snapshotted when the ViewModel was created, which is stale after the
 * theme is changed from Settings and the user comes back.
 */
public final class MineNightModeSync {

    private MineNightModeSync() {
    }

    public static void sync(Fragment fragment) {
        try {
            if (fragment == null) {
                return;
            }
            Activity activity = fragment.getActivity();
            if (!(activity instanceof FragmentActivity)) {
                return;
            }
            b model = new ViewModelProvider((FragmentActivity) activity).get(b.class);
            LiveData<ArrayList<ListItemBean>> live = model.a();
            ArrayList<ListItemBean> items = live == null ? null : live.getValue();
            if (items == null) {
                return;
            }
            boolean dark = j.a.c(activity);
            boolean changed = false;
            for (ListItemBean item : items) {
                if (item != null && item.getItemType() == ListItemBean.SWITCH
                        && item.isChecked != dark) {
                    item.setChecked(dark);
                    changed = true;
                }
            }
            if (changed) {
                // Re-publishing the same list makes the fragment's LiveData observer
                // bind it again, so the switch reflects the current theme.
                model.b(items);
            }
        } catch (Throwable ignored) {
            // Never let switch synchronisation affect the Mine page.
        }
    }
}
