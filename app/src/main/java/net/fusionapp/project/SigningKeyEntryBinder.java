package net.fusionapp.project;

import android.app.Activity;
import android.view.View;

import androidx.fragment.app.Fragment;

import net.fusionapp.R;

/**
 * Bridge called from the compiled project 清单 fragment (d.onViewCreated) to bind
 * the 签名密钥 row added to fragment_app_config_editor.xml to SigningKeyActivity.
 */
public final class SigningKeyEntryBinder {

    private SigningKeyEntryBinder() {
    }

    public static void bind(Fragment fragment, View root, g projectInfo) {
        if (fragment == null || root == null || projectInfo == null) {
            return;
        }
        View entry = root.findViewById(R.id.signing_key_entry);
        if (entry == null) {
            return;
        }
        entry.setOnClickListener(v -> {
            Activity activity = fragment.getActivity();
            if (activity != null) {
                SigningKeyActivity.openFromProject(activity, projectInfo);
            }
        });
    }
}
