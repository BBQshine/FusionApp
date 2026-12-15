package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;

/**
 * Invisible activity used only to show the Android runtime-permission dialog for
 * WebView media requests. Using a separate activity keeps FusionActivity's existing
 * onRequestPermissionsResult() Lua callback untouched.
 */
public final class WebMediaPermissionActivity extends Activity {

    private static final int REQUEST_CODE = 0x574D;
    private static final String STATE_TOKEN = "net.fusionapp.web.token";
    private static final String STATE_PERMISSIONS = "net.fusionapp.web.permissions";
    private static final String STATE_HANDLED = "net.fusionapp.web.handled";

    private int token = -1;
    private String[] permissions;
    private boolean handled;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            token = savedInstanceState.getInt(STATE_TOKEN, -1);
            permissions = savedInstanceState.getStringArray(STATE_PERMISSIONS);
            handled = savedInstanceState.getBoolean(STATE_HANDLED, false);
        } else {
            Intent intent = getIntent();
            if (intent != null) {
                token = intent.getIntExtra(WebMediaPermissionHelper.EXTRA_TOKEN, -1);
                permissions = intent.getStringArrayExtra(
                        WebMediaPermissionHelper.EXTRA_PERMISSIONS);
            }
        }

        if (handled || token < 0 || permissions == null || permissions.length == 0) {
            finish();
            return;
        }

        if (Build.VERSION.SDK_INT < 23) {
            int[] results = new int[permissions.length];
            for (int i = 0; i < results.length; i++) {
                results[i] = android.content.pm.PackageManager.PERMISSION_GRANTED;
            }
            handled = true;
            WebMediaPermissionHelper.onPermissionResult(token, permissions, results);
            finish();
            return;
        }

        requestPermissions(permissions, REQUEST_CODE);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode != REQUEST_CODE) {
            return;
        }
        handled = true;
        WebMediaPermissionHelper.onPermissionResult(token, permissions, grantResults);
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TOKEN, token);
        outState.putStringArray(STATE_PERMISSIONS, permissions);
        outState.putBoolean(STATE_HANDLED, handled);
    }

    @Override
    protected void onDestroy() {
        if (!handled) {
            WebMediaPermissionHelper.cancel(token);
        }
        super.onDestroy();
    }
}
