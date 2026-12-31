package net.fusionapp.project;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.card.MaterialCardView;

import net.fusionapp.R;
import net.fusionapp.ui.f.e.c;

import org.json.JSONArray;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Home page project pinning ("置顶" / "取消置顶" in the project card long-press menu).
 *
 * <p>The project list fragment lives in the prebuilt jar. Its precompiled bytecode is
 * routed here by the PatchProjectPin ASM patch:</p>
 * <ul>
 *   <li>{@code ProjectFragment.w(View,int)} (the long-press menu builder) gets its
 *       label array extended by {@link #decorateMenuLabels} with a trailing
 *       "置顶"/"取消置顶" item, so the original delete/export handling is untouched.</li>
 *   <li>{@code ProjectFragment$d.onMenuItemSelected} calls {@link #handleMenu} first;
 *       only the trailing pin label is handled here.</li>
 *   <li>{@code ProjectFragment$b.a(List)} (the LiveData observer of the project list)
 *       calls {@link #applyOrder}, which moves pinned projects to the top in pin
 *       order while leaving the remaining projects in their original (newest-first)
 *       order.</li>
 * </ul>
 *
 * <p>Pinned project directories are stored as a JSON array (newest pin first) in the
 * default SharedPreferences; entries whose directory no longer exists are dropped.</p>
 */
public final class ProjectPin {

    private static final String PREF_KEY = "home_pinned_project_paths";
    private static final String LABEL_PIN = "置顶";
    private static final String LABEL_UNPIN = "取消置顶";

    private ProjectPin() {
    }

    /** Pinned project directory paths, newest pin first. Stale/missing dirs are dropped. */
    public static List<String> getPinned(Context context) {
        List<String> out = new ArrayList<>();
        if (context == null) {
            return out;
        }
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            String raw = prefs.getString(PREF_KEY, null);
            if (raw == null || raw.isEmpty()) {
                return out;
            }
            JSONArray array = new JSONArray(raw);
            boolean changed = false;
            for (int i = 0; i < array.length(); i++) {
                String path = array.optString(i, null);
                if (path == null || path.isEmpty()) {
                    changed = true;
                    continue;
                }
                if (new File(path).isDirectory()) {
                    if (!out.contains(path)) {
                        out.add(path);
                    }
                } else {
                    changed = true;
                }
            }
            if (changed) {
                save(context, out);
            }
        } catch (Throwable ignored) {
            // Corrupt preferences: treat as empty.
        }
        return out;
    }

    private static void save(Context context, List<String> paths) {
        try {
            JSONArray array = new JSONArray();
            for (String path : paths) {
                array.put(path);
            }
            PreferenceManager.getDefaultSharedPreferences(context)
                    .edit().putString(PREF_KEY, array.toString()).apply();
        } catch (Throwable ignored) {
            // ignore
        }
    }

    public static boolean isPinned(Context context, String path) {
        return path != null && !path.isEmpty() && getPinned(context).contains(path);
    }

    private static void setPinned(Context context, String path, boolean pinned) {
        if (context == null || path == null || path.isEmpty()) {
            return;
        }
        List<String> list = getPinned(context);
        list.remove(path);
        if (pinned) {
            // Newest pin goes first.
            list.add(0, path);
        }
        save(context, list);
    }

    /** Removes a deleted project from the pinned list. */
    public static void remove(Context context, String path) {
        setPinned(context, path, false);
    }

    private static c model(Fragment fragment) {
        return new ViewModelProvider(fragment).get(c.class);
    }

    private static List<g> currentProjects(Fragment fragment) {
        try {
            MutableLiveData<List<g>> live = model(fragment).a();
            return live == null ? null : live.getValue();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String projectPath(Fragment fragment, int position) {
        List<g> list = currentProjects(fragment);
        if (list == null || position < 0 || position >= list.size()) {
            return null;
        }
        g info = list.get(position);
        if (info == null || info.j() == null) {
            return null;
        }
        return info.j().getAbsolutePath();
    }

    /**
     * Called from patched ProjectFragment.w(View,int): appends the pin/unpin label after
     * the two original labels (删除 / 导出). The original menu callback handles the
     * first two by their titles, which stay unchanged.
     */
    public static String[] decorateMenuLabels(Fragment fragment, int position, String[] original) {
        if (fragment == null || original == null) {
            return original;
        }
        String path = projectPath(fragment, position);
        if (path == null) {
            return original;
        }
        Context context = fragment.getContext();
        if (context == null) {
            return original;
        }
        String[] out = new String[original.length + 1];
        System.arraycopy(original, 0, out, 0, original.length);
        out[original.length] = isPinned(context, path) ? LABEL_UNPIN : LABEL_PIN;
        return out;
    }

    /**
     * Called from patched ProjectFragment$d.onMenuItemSelected for every menu click.
     * Only the trailing pin label is acted on; all other labels are left to the
     * original code that runs right after this call.
     */
    public static void handleMenu(Fragment fragment, String[] labels, int position, String title) {
        if (fragment == null || labels == null || labels.length < 3
                || title == null || !title.equals(labels[labels.length - 1])) {
            return;
        }
        List<g> projects = currentProjects(fragment);
        if (projects == null || position < 0 || position >= projects.size()) {
            return;
        }
        ProjectDialogs.confirmTogglePin(fragment, projects.get(position));
    }

    public static void applyPinChange(Fragment fragment, Context context, String path,
                                      boolean pin) {
        setPinned(context, path, pin);
        List<g> list = currentProjects(fragment);
        if (list != null) {
            // Reload the fresh (newest-first) order from disk and re-apply the pin
            // order, so unpinning restores the original order instead of keeping the
            // previously pinned position.
            List<g> fresh = net.fusionapp.project.f.a();
            if (fresh != null) {
                sortInPlace(context, fresh);
                list.clear();
                list.addAll(fresh);
            } else {
                sortInPlace(context, list);
            }
            MutableLiveData<List<g>> live = model(fragment).a();
            if (live != null) {
                // Same list instance the adapter holds; the observer notifies the adapter.
                live.setValue(list);
            }
        }
        Toast.makeText(context, pin ? "已置顶" : "已取消置顶", Toast.LENGTH_SHORT).show();
    }

    /**
     * Called from patched ProjectFragment$b.a(List) before notifyDataSetChanged: move
     * pinned projects to the top (in pin order), keep the rest in their original order.
     */
    public static void applyOrder(Fragment fragment, List<g> list) {
        if (fragment == null || list == null || list.size() < 2) {
            return;
        }
        Context context = fragment.getContext();
        if (context == null) {
            return;
        }
        sortInPlace(context, list);
    }

    private static void sortInPlace(Context context, List<g> list) {
        final List<String> pinned = getPinned(context);
        if (pinned.isEmpty()) {
            return;
        }
        try {
            ProjectPinOrder.sortInPlace(list, pinned, new ProjectPinOrder.PathProvider<g>() {
                @Override
                public String pathOf(g item) {
                    return ProjectPin.pathOf(item);
                }
            });
        } catch (Throwable ignored) {
            // Never let pin ordering break the project list.
        }
    }

    private static String pathOf(g info) {
        if (info == null || info.j() == null) {
            return "";
        }
        return info.j().getAbsolutePath();
    }

    /**
     * Called from the patched project adapter convert method for every bound card:
     * shows the blue "置顶" label at the top-right of a pinned project card and gives
     * pinned cards a slightly lighter background than unpinned cards. Colors are
     * resolved from resources with separate values/values-night definitions.
     */
    public static void decorateCard(Context context, View itemView, g info) {
        if (context == null || itemView == null || info == null) {
            return;
        }
        String path = pathOf(info);
        boolean pinned = !path.isEmpty() && isPinned(context, path);
        View badge = itemView.findViewById(R.id.project_pin_badge);
        if (badge != null) {
            badge.setVisibility(pinned ? View.VISIBLE : View.GONE);
        }
        int background = ContextCompat.getColor(context,
                pinned ? R.color.project_card_pinned_bg : R.color.project_card_bg);
        View card = itemView.findViewById(R.id.project_card);
        if (card == null && itemView instanceof MaterialCardView) {
            card = itemView;
        }
        if (card instanceof MaterialCardView) {
            ((MaterialCardView) card).setCardBackgroundColor(background);
        }
        View content = itemView.findViewById(R.id.project_card_content);
        if (content != null) {
            content.setBackgroundColor(background);
        } else if (itemView instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) itemView;
            if (group.getChildCount() > 0) {
                View inner = group.getChildAt(0);
                if (inner != null) {
                    inner.setBackgroundColor(background);
                }
            }
        }
    }
}
