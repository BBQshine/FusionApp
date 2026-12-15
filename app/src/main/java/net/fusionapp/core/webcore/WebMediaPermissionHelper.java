package net.fusionapp.core.webcore;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.SparseArray;
import android.webkit.PermissionRequest;

import java.util.LinkedHashSet;

/**
 * Bridges WebChromeClient.onPermissionRequest() to Android runtime permissions.
 *
 * The WebView only invokes onPermissionRequest for secure origins. The app must still
 * ask the user for the corresponding Android permissions (CAMERA / RECORD_AUDIO) and
 * then grant the WebView request. The actual permission dialog is shown by
 * {@link WebMediaPermissionActivity}, which also avoids relying on the host activity's
 * onRequestPermissionsResult().
 */
public final class WebMediaPermissionHelper {

    static final String EXTRA_PERMISSIONS = "net.fusionapp.web.permissions";
    static final String EXTRA_TOKEN = "net.fusionapp.web.token";

    private static final SparseArray<Pending> PENDING = new SparseArray<Pending>();
    private static int nextToken = 1;

    private WebMediaPermissionHelper() {
    }

    /**
     * Called from the WebChromeClient. Must be called on the UI thread.
     */
    public static void request(Activity activity, PermissionRequest request) {
        if (request == null) {
            return;
        }
        if (activity == null || activity.isFinishing()) {
            request.deny();
            return;
        }

        String[] resources = request.getResources();
        if (resources == null || resources.length == 0) {
            request.deny();
            return;
        }

        LinkedHashSet<String> required = new LinkedHashSet<String>();
        for (int i = 0; i < resources.length; i++) {
            String resource = resources[i];
            if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(resource)) {
                required.add(android.Manifest.permission.CAMERA);
            } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(resource)) {
                required.add(android.Manifest.permission.RECORD_AUDIO);
            } else if (PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID.equals(resource)) {
                // No Android runtime permission is needed for protected media ids.
            } else {
                // Do not silently grant resources we do not understand.
                request.deny();
                return;
            }
        }

        String[] permissions = required.toArray(new String[0]);
        if (permissions.length == 0) {
            request.grant(resources);
            return;
        }

        if (Build.VERSION.SDK_INT < 23) {
            request.grant(resources);
            return;
        }

        boolean granted = true;
        for (int i = 0; i < permissions.length; i++) {
            if (activity.checkSelfPermission(permissions[i])
                    != PackageManager.PERMISSION_GRANTED) {
                granted = false;
                break;
            }
        }
        if (granted) {
            request.grant(resources);
            return;
        }

        int token;
        synchronized (WebMediaPermissionHelper.class) {
            token = nextToken++;
            if (nextToken <= 0) {
                nextToken = 1;
            }
            PENDING.put(token, new Pending(request, resources, permissions));
        }

        try {
            Intent intent = new Intent(activity, WebMediaPermissionActivity.class);
            intent.putExtra(EXTRA_PERMISSIONS, permissions);
            intent.putExtra(EXTRA_TOKEN, token);
            intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
            activity.startActivity(intent);
        } catch (Throwable ignored) {
            Pending pending;
            synchronized (WebMediaPermissionHelper.class) {
                pending = PENDING.get(token);
                PENDING.remove(token);
            }
            if (pending != null) {
                pending.request.deny();
            } else {
                request.deny();
            }
        }
    }

    static void onPermissionResult(int token, String[] permissions, int[] grantResults) {
        Pending pending;
        synchronized (WebMediaPermissionHelper.class) {
            pending = PENDING.get(token);
            PENDING.remove(token);
        }
        if (pending == null) {
            return;
        }
        boolean allGranted = grantResults != null
                && grantResults.length == pending.permissions.length;
        if (allGranted) {
            for (int i = 0; i < grantResults.length; i++) {
                if (grantResults[i] != PackageManager.PERMISSION_GRANTED) {
                    allGranted = false;
                    break;
                }
            }
        }
        if (allGranted) {
            pending.request.grant(pending.resources);
        } else {
            pending.request.deny();
        }
    }

    static void cancel(int token) {
        Pending pending;
        synchronized (WebMediaPermissionHelper.class) {
            pending = PENDING.get(token);
            PENDING.remove(token);
        }
        if (pending != null) {
            pending.request.deny();
        }
    }

    private static final class Pending {
        final PermissionRequest request;
        final String[] resources;
        final String[] permissions;

        Pending(PermissionRequest request, String[] resources, String[] permissions) {
            this.request = request;
            this.resources = resources;
            this.permissions = permissions;
        }
    }
}
