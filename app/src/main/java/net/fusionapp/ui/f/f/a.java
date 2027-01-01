package net.fusionapp.ui.f.f;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.PreferenceFragmentCompat;

import net.fusionapp.R;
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
}
