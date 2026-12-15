package net.fusionapp.ui.f.e;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.MutableLiveData;

import net.fusionapp.project.g;

import java.util.ArrayList;
import java.util.List;

/**
 * Reload the project list from disk after an import / new-project operation.
 *
 * <p>The old ProjectFragment.B(File) only appended the new project to the existing list. The list
 * is sorted newest-first when the app starts, so the imported project ended up at the bottom
 * (possibly below the fold, making the list look unrefreshed), and importing a project whose name
 * already existed left the stale entry in the list. Reloading from disk keeps the same order as a
 * fresh start and removes duplicate rows.</p>
 *
 * <p>The existing list object is updated in place because the RecyclerView adapter was created
 * with that exact list instance; replacing the LiveData value with a new list would not update the
 * adapter's data.</p>
 */
public final class ProjectListRefresh {

    private ProjectListRefresh() {
    }

    public static void refresh(net.fusionapp.ui.f.e.c model) {
        if (model == null) {
            return;
        }
        final MutableLiveData<List<g>> live = model.a();
        if (live == null) {
            return;
        }
        Runnable action = new Runnable() {
            @Override
            public void run() {
                List<g> fresh = net.fusionapp.project.f.a();
                if (fresh == null) {
                    fresh = new ArrayList<g>();
                }
                List<g> current = live.getValue();
                if (current != null) {
                    // 保持 adapter 持有的 list 实例不变，只替换内容。
                    current.clear();
                    current.addAll(fresh);
                    live.setValue(current);
                } else {
                    live.setValue(fresh);
                }
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action.run();
        } else {
            new Handler(Looper.getMainLooper()).post(action);
        }
    }
}
