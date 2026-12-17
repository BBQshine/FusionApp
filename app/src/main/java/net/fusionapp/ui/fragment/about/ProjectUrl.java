package net.fusionapp.ui.fragment.about;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import net.fusionapp.R;

/** Opens the project URL from the About page in the system browser. */
public final class ProjectUrl {

    private static final String FALLBACK_URL = "https://github.com/BBQshine/FusionApp/";

    private ProjectUrl() {
    }

    public static void open(Activity activity) {
        if (activity == null) {
            return;
        }
        String url = activity.getString(R.string.summary_add_group);
        if (url == null || url.trim().isEmpty()) {
            url = FALLBACK_URL;
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url.trim()));
        intent.addCategory(Intent.CATEGORY_BROWSABLE);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException error) {
            Toast.makeText(activity, "没有可用的浏览器", Toast.LENGTH_SHORT).show();
        }
    }
}
