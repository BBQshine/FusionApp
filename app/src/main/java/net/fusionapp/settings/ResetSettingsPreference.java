package net.fusionapp.settings;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.g.j;
import net.fusionapp.project.ApkOutputFolder;

import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Settings row "恢复默认设置".
 *
 * <p>Only resets the rows shown on the settings page (editor typography, code
 * cache options, build output folder, update check) and the theme mode. User data
 * such as project pins, the quick-function bar, editor colors and the code cache
 * itself are intentionally left alone. The key list is read from the current
 * PreferenceScreen at reset time, so a newly added settings row is reset without
 * editing another hardcoded list here; only keys that are not rendered on the
 * page (or whose data lives elsewhere) need an explicit exception.</p>
 */
public final class ResetSettingsPreference extends Preference {

    private static final String KEY_NIGHT_MODE = "night_mode_key";
    /** Preferences not on the settings page but reset with it. */
    private static final String[] EXTRA_RESET_KEYS = {"code_editor_word_wrap"};
    /** Rendered rows whose storage is elsewhere or must be preserved. */
    private static final Set<String> SKIP_KEYS = new HashSet<>(Arrays.asList(
            "edit_quick_function_bar", "about", "settings_search", "settings_reset",
            "theme_mode", "apk_output_folder",
            "recycle_bin_entry", "recycle_bin_location"));

    public ResetSettingsPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ResetSettingsPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        setPersistent(false);
        setOnPreferenceClickListener(new OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                confirm();
                return true;
            }
        });
    }

    private void confirm() {
        final Context context = getContext();
        if (context == null) {
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle("恢复默认设置")
                .setMessage("将重置编辑器、代码回溯、构建（APK 输出文件夹）、更新和 IDE 预览安全拦截等设置，"
                        + "主题恢复为跟随系统。\n\n不会清除：工程置顶状态、快捷功能栏内容、"
                        + "编辑器配色和代码回溯数据。")
                .setNegativeButton(net.fusionapp.R.string.cancel, null)
                .setPositiveButton("恢复默认", (dialog, which) -> reset(context))
                .show();
    }

    private static void reset(Context context) {
        try {
            SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
            Set<String> keys = new LinkedHashSet<>(Arrays.asList(EXTRA_RESET_KEYS));
            PreferenceFragmentCompat host = SettingsHost.findPreferenceFragment(context);
            if (host != null) {
                SettingsHost.collectPreferenceKeys(host.getPreferenceScreen(), keys);
            }
            keys.removeAll(SKIP_KEYS);
            keys.remove(KEY_NIGHT_MODE);
            SharedPreferences.Editor editor = prefs.edit();
            for (String key : keys) {
                editor.remove(key);
            }
            editor.remove(KEY_NIGHT_MODE);
            editor.apply();
            ApkOutputFolder.clear(context);
            // If the effective dark state changes, AppCompat recreates the activity
            // itself when the delegate switches to FOLLOW_SYSTEM; only trigger a
            // manual recreate when the theme stays the same but the rows still need
            // to refresh from the removed preferences.
            boolean wasDark = j.a.c(context);
            // Apply the theme right away so DayNight activities switch to follow-system.
            j.a.g(-1);
            boolean nowDark = j.a.c(context);
            Toast.makeText(context, "已恢复默认设置", Toast.LENGTH_SHORT).show();
            final Activity activity = SettingsHost.findActivity(context);
            if (activity != null && !activity.isFinishing() && wasDark == nowDark) {
                // Refresh the settings rows (removed prefs) after the theme change;
                // if AppCompat already recreated the activity for the new mode this
                // posted runnable is skipped by the destroyed-activity check.
                activity.getWindow().getDecorView().post(new Runnable() {
                    @Override
                    public void run() {
                        if (!activity.isFinishing() && !activity.isDestroyed()) {
                            activity.recreate();
                        }
                    }
                });
            }
        } catch (Throwable error) {
            Toast.makeText(context, "恢复默认设置失败：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }

}
