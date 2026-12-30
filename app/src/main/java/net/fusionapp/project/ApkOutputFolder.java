package net.fusionapp.project;

import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.database.Cursor;
import android.net.Uri;
import android.provider.DocumentsContract;
import android.text.TextUtils;
import android.util.Log;

import androidx.preference.PreferenceManager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;

/**
 * Stores the user-selected "APK 输出文件夹" (a SAF tree URI) and copies a finished APK
 * into it. SAF is available from API 21, so the same picker and grant flow works on
 * Android 6 (minSdk 23) through current versions without any storage permission; on
 * Android 11+ the system itself restricts picking the storage root / Download root
 * and offers a writable subfolder instead.
 */
public final class ApkOutputFolder {

    private static final String TAG = "ApkOutputFolder";
    /** SharedPreferences key in the default preferences used by the settings screen. */
    public static final String PREF_KEY = "apk_output_folder_uri";
    public static final String MIME_APK = "application/vnd.android.package-archive";

    private ApkOutputFolder() {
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

    private static Uri getRawTreeUri(Context context) {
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
     * Persists the grant for a tree URI returned by ACTION_OPEN_DOCUMENT_TREE.
     * Returns false if the provider does not allow a persistent write grant.
     */
    public static boolean setTreeUri(Context context, Uri uri, int grantedFlags) {
        if (context == null || uri == null) {
            return false;
        }
        try {
            int takeFlags = grantedFlags
                    & (Intent.FLAG_GRANT_READ_URI_PERMISSION
                    | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            if ((takeFlags & Intent.FLAG_GRANT_WRITE_URI_PERMISSION) == 0) {
                takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                        | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            }
            context.getContentResolver().takePersistableUriPermission(uri, takeFlags);
            if (!hasWriteGrant(context, uri)) {
                return false;
            }
            PreferenceManager.getDefaultSharedPreferences(context)
                    .edit().putString(PREF_KEY, uri.toString()).apply();
            return true;
        } catch (Throwable error) {
            Log.w(TAG, "cannot persist tree permission", error);
            return false;
        }
    }

    /** Clears the selection and releases its persisted grant. */
    public static void clear(Context context) {
        if (context == null) {
            return;
        }
        Uri uri = getRawTreeUri(context);
        if (uri != null) {
            try {
                context.getContentResolver().releasePersistableUriPermission(uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
            } catch (Throwable ignored) {
                // The grant may already have been revoked by the system.
            }
        }
        PreferenceManager.getDefaultSharedPreferences(context)
                .edit().remove(PREF_KEY).apply();
    }

    /** The default output folder used when no custom folder is configured. */
    public static File defaultOutputDir(Context context) {
        File dir = context.getExternalFilesDir("release");
        return dir != null ? dir : new File(context.getFilesDir(), "release");
    }

    /** Human readable label for a tree URI (internal storage/SD card/document id). */
    public static String displayName(Uri treeUri) {
        if (treeUri == null) {
            return "";
        }
        try {
            String docId = DocumentsContract.getTreeDocumentId(treeUri);
            if (docId != null) {
                if (docId.startsWith("primary:")) {
                    String rest = docId.substring("primary:".length());
                    return rest.isEmpty() ? "内部存储" : "内部存储/" + rest;
                }
                return docId;
            }
        } catch (Throwable ignored) {
            // fall through to the path segment
        }
        String path = treeUri.getLastPathSegment();
        return path == null ? treeUri.toString() : path;
    }

    /**
     * Copies the finished APK into the configured folder.
     *
     * @return null when no custom folder is configured; otherwise a line for the
     *         packaging log (success or failure).
     */
    public static String export(Context context, File apk, String fileName) {
        if (context == null || apk == null || !apk.isFile()) {
            return null;
        }
        Uri raw = getRawTreeUri(context);
        if (raw == null) {
            return null;
        }
        if (!hasWriteGrant(context, raw)) {
            return "自定义 APK 输出文件夹授权已失效，请到 设置 → APK 输出文件夹 重新选择；本次保留默认输出";
        }
        try {
            copyToTree(context, raw, apk, fileName);
            return "已输出到自定义文件夹：" + displayName(raw) + "/" + fileName;
        } catch (Throwable error) {
            Log.w(TAG, "copy apk to selected folder failed", error);
            return "输出到自定义文件夹失败：" + describe(error) + "；默认输出仍保留";
        }
    }

    private static void copyToTree(Context context, Uri treeUri, File apk, String fileName)
            throws IOException {
        ContentResolver resolver = context.getContentResolver();
        String parentId = DocumentsContract.getTreeDocumentId(treeUri);
        Uri parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentId);

        // Overwrite an existing file with the same name when the provider allows it.
        String existingId = null;
        Cursor cursor = null;
        try {
            Uri childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId);
            cursor = resolver.query(childrenUri, new String[]{
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
            }, null, null, null);
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    String id = cursor.getString(0);
                    String name = cursor.getString(1);
                    if (fileName.equals(name)) {
                        existingId = id;
                        break;
                    }
                }
            }
        } catch (Throwable ignored) {
            // Some providers do not support listing; fall back to plain create.
        } finally {
            if (cursor != null) {
                try {
                    cursor.close();
                } catch (Throwable ignored) {
                    // ignore
                }
            }
        }
        if (existingId != null) {
            try {
                DocumentsContract.deleteDocument(resolver,
                        DocumentsContract.buildDocumentUriUsingTree(treeUri, existingId));
            } catch (Throwable ignored) {
                // Ignore; createDocument may auto-rename in this case.
            }
        }

        Uri created = DocumentsContract.createDocument(resolver, parentDocUri, MIME_APK, fileName);
        if (created == null) {
            throw new IOException("无法在该文件夹创建文件");
        }
        OutputStream out = resolver.openOutputStream(created, "w");
        if (out == null) {
            throw new IOException("无法写入目标文件");
        }
        InputStream in = new FileInputStream(apk);
        try {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            out.flush();
        } finally {
            try {
                in.close();
            } catch (IOException ignored) {
                // ignore
            }
            try {
                out.close();
            } catch (IOException ignored) {
                // ignore
            }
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
        message = message.replace('\n', ' ').replace('\r', ' ').trim();
        if (message.length() > 160) {
            message = message.substring(0, 157) + "...";
        }
        return message;
    }
}
