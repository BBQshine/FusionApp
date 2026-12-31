package net.fusionapp.settings;

import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.util.AttributeSet;

import androidx.preference.Preference;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.g.j;

/**
 * Settings row "主题模式": 跟随系统 / 浅色 / 深色.
 *
 * <p>Values are stored in the default SharedPreferences under the same
 * "night_mode_key" that the existing 我的 → 夜间模式 switch uses
 * (1 dark, 0 light, -1 follow system), so the two stay in sync.</p>
 */
public final class ThemeModePreference extends Preference {

    private static final String KEY = "night_mode_key";
    private static final String[] LABELS = {"跟随系统", "浅色", "深色"};
    private static final int[] MODES = {-1, 0, 1};

    private SharedPreferences prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences,
                                                      String key) {
                    if (KEY.equals(key)) {
                        refreshSummary();
                    }
                }
            };

    public ThemeModePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ThemeModePreference(Context context, AttributeSet attrs, int defStyleAttr) {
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

    @Override
    protected void onAttachedToHierarchy(PreferenceManager preferenceManager) {
        super.onAttachedToHierarchy(preferenceManager);
        Context context = getContext();
        if (context != null) {
            prefs = PreferenceManager.getDefaultSharedPreferences(context);
            prefs.registerOnSharedPreferenceChangeListener(listener);
        }
        refreshSummary();
    }

    @Override
    protected void onPrepareForRemoval() {
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(listener);
            prefs = null;
        }
        super.onPrepareForRemoval();
    }

    private void refreshSummary() {
        setSummary(LABELS[indexOf(j.a.f())]);
    }

    private static int indexOf(int mode) {
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i] == mode) {
                return i;
            }
        }
        return 0;
    }

    private void showDialog() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context);
        if (getTitle() != null) {
            builder.setTitle(getTitle());
        }
        builder.setSingleChoiceItems(LABELS, indexOf(j.a.f()),
                new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        j.a.g(MODES[which]);
                        dialog.dismiss();
                        refreshSummary();
                    }
                });
        builder.setNegativeButton(net.fusionapp.R.string.cancel, null);
        builder.show();
    }
}
