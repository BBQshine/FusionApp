package net.fusionapp.project;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.AttributeSet;
import android.widget.Toast;

import androidx.preference.Preference;

/**
 * "回收站" entry in 我的 → 设置. Opens the recycle bin screen where deleted
 * projects can be restored or removed permanently.
 */
public class RecycleBinEntryPreference extends Preference {

    public RecycleBinEntryPreference(Context context) {
        super(context);
        init();
    }

    public RecycleBinEntryPreference(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public RecycleBinEntryPreference(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    public RecycleBinEntryPreference(Context context, AttributeSet attrs, int defStyleAttr,
                                     int defStyleRes) {
        super(context, attrs, defStyleAttr, defStyleRes);
        init();
    }

    private void init() {
        setPersistent(false);
    }

    @Override
    protected void onClick() {
        Context context = getContext();
        if (context == null) {
            return;
        }
        try {
            Intent intent = new Intent(context, RecycleBinActivity.class);
            if (!(context instanceof Activity)) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            }
            context.startActivity(intent);
        } catch (Throwable error) {
            String message = error.getMessage();
            Toast.makeText(context, "无法打开回收站：" + (message == null
                            ? error.getClass().getSimpleName() : message),
                    Toast.LENGTH_LONG).show();
        }
    }
}
