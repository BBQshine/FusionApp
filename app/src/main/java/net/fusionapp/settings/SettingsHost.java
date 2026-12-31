package net.fusionapp.settings;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroup;

import java.util.Set;

/**
 * Locates the current settings page from a Preference's context and collects the
 * keys that are rendered on it. Shared by the settings search/reset rows so there
 * is one place that knows how the settings Activity is wrapped.
 */
public final class SettingsHost {

    private SettingsHost() {
    }

    public static PreferenceFragmentCompat findPreferenceFragment(Context context) {
        Activity activity = findActivity(context);
        if (!(activity instanceof FragmentActivity)) {
            return null;
        }
        return findIn(((FragmentActivity) activity).getSupportFragmentManager());
    }

    public static Activity findActivity(Context context) {
        Context current = context;
        while (current instanceof ContextWrapper) {
            if (current instanceof Activity) {
                return (Activity) current;
            }
            Context base = ((ContextWrapper) current).getBaseContext();
            if (base == null || base == current) {
                break;
            }
            current = base;
        }
        return current instanceof Activity ? (Activity) current : null;
    }

    /** Adds the key of every preference (including nested groups) to the set. */
    public static void collectPreferenceKeys(PreferenceGroup group, Set<String> out) {
        if (group == null || out == null) {
            return;
        }
        for (int i = 0; i < group.getPreferenceCount(); i++) {
            Preference preference = group.getPreference(i);
            String key = preference.getKey();
            if (key != null && !key.isEmpty()) {
                out.add(key);
            }
            if (preference instanceof PreferenceGroup) {
                collectPreferenceKeys((PreferenceGroup) preference, out);
            }
        }
    }

    private static PreferenceFragmentCompat findIn(FragmentManager manager) {
        if (manager == null) {
            return null;
        }
        for (Fragment fragment : manager.getFragments()) {
            PreferenceFragmentCompat found = findInFragment(fragment);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static PreferenceFragmentCompat findInFragment(Fragment fragment) {
        if (fragment instanceof PreferenceFragmentCompat) {
            return (PreferenceFragmentCompat) fragment;
        }
        if (fragment == null) {
            return null;
        }
        for (Fragment child : fragment.getChildFragmentManager().getFragments()) {
            PreferenceFragmentCompat found = findInFragment(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
