package net.fusionapp.project;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.preference.Preference;
import androidx.preference.PreferenceManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import net.fusionapp.R;

/**
 * "APK 输出文件夹" preference in 我的 → 设置.
 *
 * <p>Shows the default output directory when no folder has been picked, otherwise the
 * selected SAF tree. Tapping opens the system folder picker (or offers re-pick /
 * restore default when a folder is already selected). The summary keeps in sync via
 * the default SharedPreferences listener.</p>
 */
public class ApkOutputFolderPreference extends Preference {

    private SharedPreferences prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences,
                                                      String key) {
                    if (ApkOutputFolder.PREF_KEY.equals(key)) {
                        updateSummary();
                    }
                }
            };

    public ApkOutputFolderPreference(Context context) {
        super(context);
        init();
    }

    public ApkOutputFolderPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public ApkOutputFolderPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public ApkOutputFolderPreference(Context context, AttributeSet attrs, int defStyleAttr,
                                     int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        setPersistent(false);
        updateSummary();
    }

    @Override
    protected void onAttachedToHierarchy(PreferenceManager preferenceManager) {
        super.onAttachedToHierarchy(preferenceManager);
        Context context = getContext();
        if (context != null) {
            prefs = PreferenceManager.getDefaultSharedPreferences(context);
            prefs.registerOnSharedPreferenceChangeListener(listener);
        }
        updateSummary();
    }

    @Override
    protected void onPrepareForRemoval() {
        if (prefs != null) {
            prefs.unregisterOnSharedPreferenceChangeListener(listener);
            prefs = null;
        }
        super.onPrepareForRemoval();
    }

    private void updateSummary() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        Uri uri = ApkOutputFolder.getTreeUri(context);
        String tail = "打包成功后 APK 直接输出到这里";
        if (uri != null) {
            setSummary("当前：" + ApkOutputFolder.displayName(uri) + "\n" + tail);
        } else {
            setSummary("默认：" + ApkOutputFolder.defaultOutputDir(context).getAbsolutePath()
                    + "\n" + tail);
        }
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        Uri uri = ApkOutputFolder.getTreeUri(context);
        if (uri == null) {
            launchPicker(context);
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(getTitle() == null ? "APK 输出文件夹" : getTitle().toString())
                .setMessage("当前文件夹：" + ApkOutputFolder.displayName(uri))
                .setPositiveButton("重新选择", (dialog, which) -> launchPicker(context))
                .setNeutralButton("恢复默认", (dialog, which) -> {
                    ApkOutputFolder.clear(context);
                    updateSummary();
                    Toast.makeText(context, "已恢复默认输出文件夹", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void launchPicker(Context context) {
        try {
            Intent intent = new Intent(context, ApkOutputFolderPickerActivity.class);
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Throwable error) {
            Toast.makeText(context, "无法打开文件夹选择器：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
        }
    }
}
