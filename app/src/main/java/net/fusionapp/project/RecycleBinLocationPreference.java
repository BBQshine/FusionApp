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
 * "回收站位置" preference in 我的 → 设置.
 *
 * <p>Uses the same SAF folder picker and persisted tree grant as
 * {@link ApkOutputFolderPreference}. Existing recycle items are migrated before
 * the new selection is stored; "恢复默认" moves them back to the default
 * {@code files/.recycle} directory.</p>
 */
public class RecycleBinLocationPreference extends Preference {

    private SharedPreferences prefs;
    private final SharedPreferences.OnSharedPreferenceChangeListener listener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override
                public void onSharedPreferenceChanged(SharedPreferences sharedPreferences,
                                                      String key) {
                    if (RecycleBinFolder.PREF_KEY.equals(key)
                            || RecycleBin.PREF_KEY.equals(key)) {
                        updateSummary();
                    }
                }
            };

    public RecycleBinLocationPreference(Context context) {
        super(context);
        init();
    }

    public RecycleBinLocationPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RecycleBinLocationPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public RecycleBinLocationPreference(Context context, AttributeSet attrs, int defStyleAttr,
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

    private boolean hasCustomLocation(Context context) {
        Uri uri = RecycleBinFolder.getTreeUri(context);
        return uri != null || RecycleBinFolder.hasLegacySelection(context);
    }

    private void updateSummary() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        String tail = "删除工程时会移动到这里，可在回收站恢复或永久删除";
        if (hasCustomLocation(context)) {
            setSummary("当前：" + RecycleBin.getDirectory(context).getAbsolutePath()
                    + "\n" + tail);
        } else {
            setSummary("默认：" + RecycleBin.defaultDirectory(context).getAbsolutePath()
                    + "\n" + tail);
        }
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        if (!hasCustomLocation(context)) {
            launchPicker(context);
            return;
        }
        new MaterialAlertDialogBuilder(context)
                .setTitle(getTitle() == null ? "回收站位置" : getTitle().toString())
                .setMessage("当前文件夹：" + RecycleBin.getDirectory(context).getAbsolutePath())
                .setPositiveButton("重新选择", (dialog, which) -> launchPicker(context))
                .setNeutralButton("恢复默认", (dialog, which) -> restoreDefault(context))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void restoreDefault(Context context) {
        try {
            RecycleBinFolder.resetToDefault(context);
        } catch (Throwable error) {
            String message = error.getMessage();
            Toast.makeText(context, "恢复默认回收站位置失败：" + (message == null
                            ? error.getClass().getSimpleName() : message),
                    Toast.LENGTH_LONG).show();
            updateSummary();
            return;
        }
        updateSummary();
        Toast.makeText(context, "已恢复默认回收站位置", Toast.LENGTH_SHORT).show();
    }

    private static void launchPicker(Context context) {
        try {
            Intent intent = new Intent(context, RecycleBinFolderPickerActivity.class);
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Throwable error) {
            String message = error.getMessage();
            Toast.makeText(context, "无法打开文件夹选择器：" + (message == null
                            ? error.getClass().getSimpleName() : message),
                    Toast.LENGTH_LONG).show();
        }
    }
}
