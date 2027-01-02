package net.fusionapp.settings;

import android.app.Dialog;
import android.content.DialogInterface;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceDialogFragmentCompat;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

/**
 * Material 3 单选列表弹窗（用于设置页的 ListPreference，如「文件树显示方式」「缓存时效」）。
 *
 * <p>AndroidX 默认的 {@code ListPreferenceDialogFragmentCompat} 使用 AppCompat
 * {@code AlertDialog.Builder}，在本应用主题下会回退成灰色方角的旧式对话框。
 * 这里改为 {@link MaterialAlertDialogBuilder}，与设置页其它弹窗一致：M3 圆角容器、
 * 主题色标题、单选圆点与文字按钮；选中即保存并关闭，取消不做修改。</p>
 */
public final class MaterialListPreferenceDialogFragment extends PreferenceDialogFragmentCompat {

    private static final String SAVE_STATE_INDEX = "MaterialListPreferenceDialogFragment.index";

    private int clickedIndex = -1;
    private CharSequence[] entries;
    private CharSequence[] entryValues;

    public static MaterialListPreferenceDialogFragment newInstance(String key) {
        MaterialListPreferenceDialogFragment fragment = new MaterialListPreferenceDialogFragment();
        Bundle args = new Bundle(1);
        args.putString(ARG_KEY, key);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ListPreference preference = (ListPreference) getPreference();
        entries = preference.getEntries();
        entryValues = preference.getEntryValues();
        if (savedInstanceState == null) {
            clickedIndex = preference.findIndexOfValue(preference.getValue());
        } else {
            clickedIndex = savedInstanceState.getInt(SAVE_STATE_INDEX, -1);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(SAVE_STATE_INDEX, clickedIndex);
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        final ListPreference preference = (ListPreference) getPreference();
        final CharSequence[] useEntries = entries != null ? entries : preference.getEntries();
        final CharSequence[] useValues = entryValues != null ? entryValues : preference.getEntryValues();

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        CharSequence title = preference.getDialogTitle();
        if (title == null) {
            title = preference.getTitle();
        }
        builder.setTitle(title);
        if (useEntries != null && useEntries.length > 0) {
            builder.setSingleChoiceItems(useEntries, clickedIndex,
                    new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            clickedIndex = which;
                            if (useValues != null && clickedIndex >= 0
                                    && clickedIndex < useValues.length) {
                                String value = useValues[clickedIndex].toString();
                                if (preference.callChangeListener(value)) {
                                    preference.setValue(value);
                                }
                            }
                            if (dialog != null) {
                                dialog.dismiss();
                            }
                        }
                    });
        }
        CharSequence negative = preference.getNegativeButtonText();
        builder.setNegativeButton(
                negative == null || negative.length() == 0 ? "取消" : negative, null);
        return builder.create();
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {
        // 选项点击时已经保存，关闭对话框无需重复处理
    }
}
