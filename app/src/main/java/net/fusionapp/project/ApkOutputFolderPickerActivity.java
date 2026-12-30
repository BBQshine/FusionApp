package net.fusionapp.project;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.Toast;

/**
 * Tiny transparent activity that launches the Storage Access Framework folder picker
 * and persists the returned tree grant.
 *
 * <p>ACTION_OPEN_DOCUMENT_TREE exists since API 21 (this app's minSdk is 23), needs no
 * storage permission and keeps working under scoped storage on Android 10/11+; the
 * system enforces its own restrictions there (e.g. the storage root or Download root
 * cannot be granted on Android 11+, so the user picks a subfolder).</p>
 */
public class ApkOutputFolderPickerActivity extends Activity {

    private static final int REQUEST_TREE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            // A configuration change recreated us while the picker was open; finish
            // quietly instead of launching a second picker on top of it.
            finish();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 26) {
            Uri current = ApkOutputFolder.getTreeUri(this);
            if (current != null) {
                intent.putExtra(DocumentsContract.EXTRA_INITIAL_URI, current);
            }
        }
        try {
            startActivityForResult(intent, REQUEST_TREE);
        } catch (Throwable error) {
            Toast.makeText(this, "系统不支持选择文件夹：" + error.getMessage(),
                    Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_TREE) {
            return;
        }
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            boolean saved = ApkOutputFolder.setTreeUri(this, uri, data.getFlags());
            if (saved) {
                Toast.makeText(this, "APK 输出文件夹：" + ApkOutputFolder.displayName(uri),
                        Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
            } else {
                Toast.makeText(this, "无法获得该文件夹的持久读写权限，请换一个文件夹",
                        Toast.LENGTH_LONG).show();
                setResult(RESULT_CANCELED);
            }
        }
        finish();
    }
}
