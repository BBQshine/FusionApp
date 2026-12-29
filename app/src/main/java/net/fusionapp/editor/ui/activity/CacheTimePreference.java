package net.fusionapp.editor.ui.activity;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceViewHolder;

import net.fusionapp.R;

/** Cache duration row: shows the currently selected entry on the right. */
@Keep
public final class CacheTimePreference extends ListPreference {

    public CacheTimePreference(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public CacheTimePreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
    }

    @Override
    public void onBindViewHolder(@NonNull PreferenceViewHolder holder) {
        super.onBindViewHolder(holder);
        View bound = holder.findViewById(R.id.preference_cache_value);
        if (!(bound instanceof TextView)) {
            return;
        }
        TextView value = (TextView) bound;
        CharSequence entry = getEntry();
        boolean visible = entry != null && entry.length() > 0;
        value.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (visible) {
            value.setText(entry);
        }
        value.setAlpha(isEnabled() ? 1f : 0.5f);
    }
}
