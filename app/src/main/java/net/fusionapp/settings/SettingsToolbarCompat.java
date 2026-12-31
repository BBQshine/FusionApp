package net.fusionapp.settings;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

/**
 * Shared toolbar setup for the settings page. Used both by the rebuilt jar
 * fragment (via PatchSettingsToolbar) and by GeneralActivity after a
 * configuration change, when the fragment was restored before the activity had
 * a content view and therefore skipped the toolbar setup.
 *
 * <p>The base IDE activity's setSupportActionBar() reads toolbar.getTitle() as a
 * non-null String, so the title must be set before that call. A null toolbar
 * (fragment restored in super.onCreate before setContentView) is simply
 * ignored; GeneralActivity applies the same setup once its layout exists.</p>
 */
public final class SettingsToolbarCompat {

    private SettingsToolbarCompat() {
    }

    public static void apply(AppCompatActivity activity, Toolbar toolbar, int titleRes) {
        if (activity == null || toolbar == null) {
            return;
        }
        toolbar.setTitle(titleRes);
        activity.setSupportActionBar(toolbar);
    }
}
