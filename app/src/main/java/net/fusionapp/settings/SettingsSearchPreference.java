package net.fusionapp.settings;

import android.content.Context;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewTreeObserver;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Settings row "搜索设置": opens a dialog with a filter field and the list of
 * settings on this page; picking a result scrolls the real settings page to it.
 */
public final class SettingsSearchPreference extends Preference {

    private static final String NO_RESULT = "没有找到匹配的设置";

    public SettingsSearchPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public SettingsSearchPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setPersistent(false);
        setOnPreferenceClickListener(new OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                showDialog();
                return true;
            }
        });
    }

    private void showDialog() {
        final Context context = getContext();
        if (context == null) {
            return;
        }
        final PreferenceFragmentCompat host = SettingsHost.findPreferenceFragment(context);
        final List<Preference> all = new ArrayList<>();
        if (host != null && host.getPreferenceScreen() != null) {
            collect(host.getPreferenceScreen(), this, all);
        }
        View content = LayoutInflater.from(context)
                .inflate(R.layout.dialog_settings_search, null, false);
        final EditText input = (EditText) content.findViewById(R.id.settings_search_input);
        final ListView list = (ListView) content.findViewById(R.id.settings_search_list);
        final List<Preference> shown = new ArrayList<>();
        final ArrayAdapter<String> adapter = new ArrayAdapter<>(context,
                android.R.layout.simple_list_item_1, new ArrayList<String>());
        list.setAdapter(adapter);
        filter(all, shown, adapter, "");
        input.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter(all, shown, adapter, s == null ? "" : s.toString());
            }
        });
        final MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle("搜索设置")
                .setView(content)
                .setNegativeButton(R.string.cancel, null);
        final androidx.appcompat.app.AlertDialog dialog = builder.create();
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                if (position < 0 || position >= shown.size()) {
                    return;
                }
                final Preference target = shown.get(position);
                dialog.dismiss();
                PreferenceFragmentCompat fragment = host != null
                        ? host : SettingsHost.findPreferenceFragment(context);
                scheduleScroll(fragment, target);
            }
        });
        dialog.show();
    }

    /**
     * Scroll after the settings window has its focus back. Scrolling immediately is
     * undone by the RecyclerView focusing its previously focused row as the dialog
     * window closes, so wait for the window-focus callback instead of guessing a
     * fixed delay; a delayed fallback only covers a missing focus event.
     */
    private static void scheduleScroll(final PreferenceFragmentCompat fragment,
                                       final Preference target) {
        if (fragment == null || target == null) {
            return;
        }
        final RecyclerView list = fragment.getListView();
        if (list == null) {
            return;
        }
        final boolean[] done = {false};
        final Runnable scroll = new Runnable() {
            @Override
            public void run() {
                if (done[0]) {
                    return;
                }
                done[0] = true;
                scrollToTarget(fragment, list, target);
            }
        };
        if (list.hasWindowFocus()) {
            list.post(scroll);
            return;
        }
        final ViewTreeObserver.OnWindowFocusChangeListener focusListener =
                new ViewTreeObserver.OnWindowFocusChangeListener() {
                    @Override
                    public void onWindowFocusChanged(boolean hasFocus) {
                        if (hasFocus) {
                            removeFocusListener(list, this);
                            list.post(scroll);
                        }
                    }
                };
        list.getViewTreeObserver().addOnWindowFocusChangeListener(focusListener);
        list.postDelayed(new Runnable() {
            @Override
            public void run() {
                removeFocusListener(list, focusListener);
                scroll.run();
            }
        }, 800);
    }

    private static void scrollToTarget(PreferenceFragmentCompat fragment, RecyclerView list,
                                       Preference target) {
        try {
            fragment.scrollToPreference(target);
            RecyclerView.Adapter<?> adapter = list.getAdapter();
            if (adapter instanceof PreferenceGroupAdapter) {
                int position = ((PreferenceGroupAdapter) adapter)
                        .getPreferenceAdapterPosition(target);
                if (position != RecyclerView.NO_POSITION) {
                    RecyclerView.LayoutManager manager = list.getLayoutManager();
                    if (manager instanceof LinearLayoutManager) {
                        ((LinearLayoutManager) manager)
                                .scrollToPositionWithOffset(position, 0);
                    } else {
                        list.scrollToPosition(position);
                    }
                }
            }
        } catch (Throwable ignored) {
        }
    }

    private static void removeFocusListener(RecyclerView list,
                                            ViewTreeObserver.OnWindowFocusChangeListener listener) {
        ViewTreeObserver observer = list.getViewTreeObserver();
        if (observer.isAlive()) {
            observer.removeOnWindowFocusChangeListener(listener);
        }
    }

    private static void filter(List<Preference> all, List<Preference> shown,
                               ArrayAdapter<String> adapter, String query) {
        String needle = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        adapter.clear();
        for (Preference preference : all) {
            CharSequence title = preference.getTitle();
            CharSequence summary = preference.getSummary();
            String haystack = (title == null ? "" : title.toString()) + " "
                    + (summary == null ? "" : summary.toString());
            if (!needle.isEmpty()
                    && !haystack.toLowerCase(Locale.ROOT).contains(needle)) {
                continue;
            }
            shown.add(preference);
            adapter.add(title == null ? "" : title.toString());
        }
        if (shown.isEmpty()) {
            adapter.add(NO_RESULT);
        }
        adapter.notifyDataSetChanged();
    }

    private static void collect(PreferenceGroup group, Preference self,
                                List<Preference> out) {
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference preference = group.getPreference(i);
            if (preference == self) {
                continue;
            }
            String key = preference.getKey();
            if ("settings_search".equals(key) || "settings_reset".equals(key)) {
                continue;
            }
            if (preference instanceof PreferenceGroup) {
                collect((PreferenceGroup) preference, self, out);
            } else if (preference.getTitle() != null && key != null) {
                out.add(preference);
            }
        }
    }

}
