package net.fusionapp.editor.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.util.AttributeSet;

import androidx.annotation.Keep;
import androidx.preference.Preference;

/**
 * Settings entry that opens the code editor quick-insert bar customizer.
 */
@Keep
public final class EditQuickFunctionBarPreference extends Preference {

    public EditQuickFunctionBarPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        setPersistent(false);
        setOnPreferenceClickListener(new OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                Intent intent = new Intent(getContext(), EditQuickFunctionBarActivity.class);
                getContext().startActivity(intent);
                return true;
            }
        });
    }

    public EditQuickFunctionBarPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setPersistent(false);
        setOnPreferenceClickListener(preference -> {
            getContext().startActivity(new Intent(getContext(), EditQuickFunctionBarActivity.class));
            return true;
        });
    }
}
