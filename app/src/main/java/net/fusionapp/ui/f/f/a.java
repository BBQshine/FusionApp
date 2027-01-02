package net.fusionapp.ui.f.f;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceCategory;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceGroupAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import net.fusionapp.R;
import net.fusionapp.settings.MaterialListPreferenceDialogFragment;
import net.fusionapp.settings.SettingsToolbarCompat;

/**
 * Settings page fragment, restored from the prebuilt fusionapp-libs.jar
 * (formerly net.fusionapp.ui.f.f.a and its inner class a$a).
 *
 * <p>This class is now compiled from source, so it is listed in
 * tools/compiled-classes.txt and is stripped from the rebuilt jar; the old
 * PatchSettingsToolbar is no longer applied.</p>
 */
public final class a extends PreferenceFragmentCompat {

    private static final String DIALOG_TAG = "androidx.preference.PreferenceFragment.DIALOG";

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.root_preferences, rootKey);
        AppCompatActivity activity = (AppCompatActivity) requireActivity();
        Toolbar toolbar = activity.findViewById(R.id.toolbar);
        // On recreation FragmentManager restores this fragment during
        // FragmentActivity.onCreate(), before GeneralActivity.setContentView(), so
        // the toolbar is still null here. SettingsToolbarCompat skips it in that
        // case; GeneralActivity applies the toolbar after its content view exists.
        SettingsToolbarCompat.apply(activity, toolbar, R.string.title_settings);
    }

    @Override
    public void onDisplayPreferenceDialog(@NonNull Preference preference) {
        // ListPreference（文件树显示方式、缓存时效等）改用 Material 3 对话框，
        // 避免 AndroidX 默认 AppCompat AlertDialog 回退成旧式灰色方角弹窗。
        if (preference instanceof ListPreference) {
            if (getParentFragmentManager().findFragmentByTag(DIALOG_TAG) != null) {
                return;
            }
            MaterialListPreferenceDialogFragment dialog =
                    MaterialListPreferenceDialogFragment.newInstance(preference.getKey());
            dialog.setTargetFragment(this, 0);
            dialog.show(getParentFragmentManager(), DIALOG_TAG);
            return;
        }
        super.onDisplayPreferenceDialog(preference);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final RecyclerView list = getListView();
        if (list == null) {
            return;
        }
        // 分组列表：页面底色用 surface（与示例页面底色一致），卡片 surfaceContainerLow；
        // 左右 16dp 页边距；同一分组内的条目上下相接，仅在分组首尾切圆角、组内画分割线。
        list.setBackgroundResource(R.color.windowBackground);
        list.setClipToPadding(false);
        int side = dp(list, 16f);
        int bottom = dp(list, 16f);
        list.setPadding(side, dp(list, 4f), side, bottom);
        list.addOnChildAttachStateChangeListener(new RecyclerView.OnChildAttachStateChangeListener() {
            @Override
            public void onChildViewAttachedToWindow(@NonNull View child) {
                styleSettingRow(list, child);
            }

            @Override
            public void onChildViewDetachedFromWindow(@NonNull View child) {
            }
        });
    }

    /** 按分组位置设置卡片圆角与行间分割线：组首上圆角、组尾下圆角、中间直角 */
    private void styleSettingRow(RecyclerView list, View child) {
        if (!(child instanceof MaterialCardView)) {
            return;
        }
        RecyclerView.Adapter<?> raw = list.getAdapter();
        if (!(raw instanceof PreferenceGroupAdapter)) {
            return;
        }
        PreferenceGroupAdapter adapter = (PreferenceGroupAdapter) raw;
        int position = list.getChildAdapterPosition(child);
        if (position == RecyclerView.NO_POSITION) {
            RecyclerView.ViewHolder holder = list.getChildViewHolder(child);
            if (holder != null) {
                position = holder.getBindingAdapterPosition();
            }
        }
        int count = adapter.getItemCount();
        if (position == RecyclerView.NO_POSITION || position < 0 || position >= count) {
            return;
        }
        Preference current = adapter.getItem(position);
        if (current == null || current instanceof PreferenceCategory) {
            return;
        }
        boolean first = true;
        boolean last = true;
        if (position > 0) {
            Preference prev = adapter.getItem(position - 1);
            first = prev instanceof PreferenceCategory;
        }
        if (position + 1 < count) {
            Preference next = adapter.getItem(position + 1);
            last = next instanceof PreferenceCategory;
        }
        float radius = dp(list, 18f);
        MaterialCardView card = (MaterialCardView) child;
        card.setShapeAppearanceModel(card.getShapeAppearanceModel().toBuilder()
                .setTopLeftCornerSize(first ? radius : 0f)
                .setTopRightCornerSize(first ? radius : 0f)
                .setBottomLeftCornerSize(last ? radius : 0f)
                .setBottomRightCornerSize(last ? radius : 0f)
                .build());
        View divider = child.findViewById(R.id.settings_row_divider);
        if (divider != null) {
            divisorVisibility(divider, last);
        }
    }

    private void divisorVisibility(View divider, boolean last) {
        // 用 INVISIBLE 而非 GONE 保持行高一致，避免分组末尾少 1dp
        divider.setVisibility(last ? View.INVISIBLE : View.VISIBLE);
    }

    private int dp(View view, float value) {
        return Math.round(value * view.getResources().getDisplayMetrics().density);
    }
}
