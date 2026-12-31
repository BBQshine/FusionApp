package net.fusionapp.project;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.PreferenceManager;

import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * Stores the user-selected "回收站位置" using the same Storage Access
 * Framework tree flow as {@link ApkOutputFolder}.
 *
 * <p>The picker returns a tree URI. The folders this app manages are exposed by
 * the system documents providers under a document id that maps directly to a
 * local path, so the actual move/restore/permanent-delete operations keep using
 * {@link File} (the app holds MANAGE_EXTERNAL_STORAGE). Unsupported providers
 * are rejected instead of silently falling back to the default directory.</p>
 */
public final class RecycleBinFolder {

    private static final String TAG = "RecycleBinFolder";
    /** SharedPreferences key for the SAF tree URI selected in settings. */
    public static final String PREF_KEY = "recycle_bin_tree_uri";

    private static final String AUTHORITY_EXTERNAL_STORAGE =
            "com.android.externalstorage.documents";
    private static final String AUTHORITY_DOWNLOADS =
            "com.android.providers.downloads.documents";
    private static final String AUTHORITY_MEDIA =
            "com.android.providers.media.documents";

    private RecycleBinFolder() {
    }

    /** Returns the persisted tree URI, or null when unset or the grant is no longer valid. */
    public static Uri getTreeUri(Context context) {
        if (context == null) {
            return null;
        }
        Uri uri = getRawTreeUri(context);
        if (uri == null) {
            return null;
        }
        if (!hasWriteGrant(context, uri)) {
            // Permission was revoked (or restored from a backup without its grant).
            PreferenceManager.getDefaultSharedPreferences(context)
                    .edit().remove(PREF_KEY).apply();
            return null;
        }
        return uri;
    }

    /** Returns the stored tree URI without checking the persisted grant. */
    public static Uri getRawTreeUri(Context context) {
        if (context == null) {
            return null;
        }
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(context);
        String value = prefs.getString(PREF_KEY, null);
        if (TextUtils.isEmpty(value)) {
            return null;
        }
        try {
            return Uri.parse(value);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Whether the older, directly typed path preference is still in effect. */
    public static boolean hasLegacySelection(Context context) {
        if (context == null) {
            return false;
        }
        try {
            String path = PreferenceManager.getDefaultSharedPreferences(context)
                    .getString(RecycleBin.PREF_KEY, null);
            if (TextUtils.isEmpty(path)) {
                return false;
            }
            return RecycleBin.isSafeRecycleDirectory(new File(path.trim()));
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean hasWriteGrant(Context context, Uri uri) {
        try {
            List<UriPermission> permissions =
                    context.getContentResolver().getPersistedUriPermissions();
            for (UriPermission permission : permissions) {
                if (uri.equals(permission.getUri()) && permission.isWritePermission()) {
                    return true;
                }
            }
        } catch (Throwable error) {
            Log.w(TAG, "cannot read persisted uri permissions", error);
        }
        return false;
    }

    /**
     * Persists the grant for a tree URI returned by ACTION_OPEN_DOCUMENT_TREE,
     * maps it to a local directory and migrates existing recycle items into it.
     * The stored preference is only replaced after the migration succeeds.
     *
     * @return the selected local directory.
     * @throws IOException when the folder cannot be persisted, mapped or used.
     */
    public static File selectTree(Context context, Uri uri, int grantedFlags)
            throws IOException {
        if (context == null || uri == null) {
            throw new IOException("未选择文件夹");
        }
        File directory = resolveLocalDirectory(context, uri);
        if (directory == null) {
            throw new IOException("仅支持选择本机存储中的文件夹，请换一个文件夹");
        }
        if (!RecycleBin.isSafeRecycleDirectory(directory)) {
            throw new IOException("回收站位置不能位于工程目录内，也不能包含工程目录");
        }
        boolean hadWriteGrant = hasWriteGrant(context, uri);
        int takeFlags = grantedFlags
                & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if ((takeFlags & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0) {
            takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        }
        try {
            context.getContentResolver().takePersistableUriPermission(uri, takeFlags);
            if (!hasWriteGrant(context, uri)) {
                throw new IOException("无法获得该文件夹的持久读写权限，请换一个文件夹");
            }
        } catch (IOException error) {
            if (!hadWriteGrant) {
                releaseGrant(context, uri);
            }
            throw error;
        } catch (Throwable error) {
            if (!hadWriteGrant) {
                releaseGrant(context, uri);
            }
            throw new IOException("无法获得该文件夹的持久读写权限，请换一个文件夹", error);
        }
        try {
            RecycleBin.migrateItemsTo(context, directory);
        } catch (Throwable error) {
            if (!hadWriteGrant) {
                releaseGrant(context, uri);
            }
            if (error instanceof IOException) {
                throw (IOException) error;
            }
            throw new IOException(describe(error), error);
        }
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(PREF_KEY, uri.toString())
                .remove(RecycleBin.PREF_KEY)
                .apply();
        return directory;
    }

    /**
     * Moves recycle items back to the default directory, then clears the
     * selection and releases its persisted grant.
     */
    public static void resetToDefault(Context context) throws IOException {
        if (context == null) {
            return;
        }
        RecycleBin.migrateItemsTo(context, RecycleBin.defaultDirectory(context));
        Uri uri = getRawTreeUri(context);
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .remove(PREF_KEY)
                .remove(RecycleBin.PREF_KEY)
                .apply();
        if (uri != null) {
            releaseGrant(context, uri);
        }
    }

    private static void releaseGrant(Context context, Uri uri) {
        if (context == null || uri == null) {
            return;
        }
        try {
            context.getContentResolver().releasePersistableUriPermission(uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        } catch (Throwable ignored) {
            // The grant may already have been revoked by the system.
        }
    }

    /**
     * Maps a tree URI returned by the system folder picker to a local directory.
     *
     * @return the existing directory, or null when the provider cannot be mapped
     *         to a local path (for example a cloud provider).
     */
    public static File resolveLocalDirectory(Context context, Uri treeUri) {
        if (treeUri == null) {
            return null;
        }
        String authority = treeUri.getAuthority();
        String docId;
        try {
            docId = DocumentsContract.getTreeDocumentId(treeUri);
        } catch (Throwable ignored) {
            return null;
        }
        if (TextUtils.isEmpty(docId)) {
            return null;
        }
        File directory = null;
        if (docId.startsWith("raw:")) {
            directory = new File(docId.substring("raw:".length()));
        } else if (AUTHORITY_EXTERNAL_STORAGE.equals(authority)
                || AUTHORITY_MEDIA.equals(authority)) {
            int colon = docId.indexOf(':');
            if (colon <= 0) {
                return null;
            }
            String volume = docId.substring(0, colon);
            String relative = docId.substring(colon + 1);
            File base;
            if ("primary".equalsIgnoreCase(volume)) {
                base = Environment.getExternalStorageDirectory();
            } else {
                base = new File("/storage", volume);
            }
            if (!base.isDirectory()) {
                return null;
            }
            directory = relative.isEmpty() ? base : new File(base, relative);
        } else if (AUTHORITY_DOWNLOADS.equals(authority)) {
            // The Download root is exposed with the id "downloads"; other
            // ids such as "msf:..." are content-provider specific.
            if ("downloads".equals(docId)) {
                directory = Environment.getExternalStoragePublicDirectory(
                        Environment.DIRECTORY_DOWNLOADS);
            } else {
                return null;
            }
        } else {
            return null;
        }
        if (directory == null) {
            return null;
        }
        try {
            File canonical = directory.getCanonicalFile();
            return canonical.isDirectory() ? canonical : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String describe(Throwable error) {
        if (error == null) {
            return "未知错误";
        }
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = error.getClass().getSimpleName();
        }
        return message.replace('\n', ' ').replace('\r', ' ').trim();
    }
}
