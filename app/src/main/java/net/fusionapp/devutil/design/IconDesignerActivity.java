package net.fusionapp.devutil.design;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

/**
 * IDE compatibility entry for the new icon designer.
 *
 * <p>Existing IDE code launches this class name and reads the file path through the
 * historical {@code m.a(Intent)} helper. The implementation now lives in
 * {@code com.icon.designer.IconDesignerActivity}; this subclass keeps the old launch and
 * result contracts intact while following the IDE theme.</p>
 */
public final class IconDesignerActivity extends com.icon.designer.IconDesignerActivity {

    /** Historical helper used by the manifest page's onActivityResult. */
    public static final a m = new a();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        net.fusionapp.c.d.b().d(this);
        super.onCreate(savedInstanceState);
    }

    public static final class a {
        public final String a(Intent intent) {
            Uri data = intent == null ? null : intent.getData();
            return data == null ? null : data.getPath();
        }
    }
}
