package androidx.lifecycle;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

import androidx.startup.AppInitializer;

/**
 * Compatibility shim for project manifests created before T2.
 *
 * <p>Those manifests declare {@code androidx.lifecycle.ProcessLifecycleOwnerInitializer}
 * as a ContentProvider. lifecycle-process 2.6.x replaced that class with
 * androidx.startup's {@code ProcessLifecycleInitializer}; this shim keeps older
 * projects working by forwarding to the new initializer.</p>
 */
public class ProcessLifecycleOwnerInitializer extends ContentProvider {
    @Override
    public boolean onCreate() {
        android.content.Context context = getContext();
        if (context == null) {
            return true;
        }
        AppInitializer appInitializer = AppInitializer.getInstance(context);
        if (appInitializer.isEagerlyInitialized(ProcessLifecycleInitializer.class)) {
            // InitializationProvider owns the eager initialization; this just
            // returns the already-created ProcessLifecycleOwner.
            appInitializer.initializeComponent(ProcessLifecycleInitializer.class);
        } else {
            // Unusual manifests without InitializationProvider: replicate what
            // ProcessLifecycleInitializer.create does, bypassing its eager
            // initialization check.
            LifecycleDispatcher.init(context);
            ProcessLifecycleOwner.Companion.init$lifecycle_process_release(context);
        }
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection,
                      String[] selectionArgs) {
        return 0;
    }
}
