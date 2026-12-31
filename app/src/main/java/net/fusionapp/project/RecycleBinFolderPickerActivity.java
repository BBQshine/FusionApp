package net.fusionapp.project;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.widget.Toast;

import java.io.File;

/**
 * Transparent activity that launches the system SAF folder picker for the
 * recycle bin location, mirroring {@link ApkOutputFolderPickerActivity}.
 */
public class RecycleBinFolderPickerActivity extends Activity {

    private static final int REQUEST_TREE = 1002;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            // A configuration change recreated us while the picker was open;
            // finish quietly instead of launching a second picker on top.
            finish();
            return;
        }
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        if (Build.VERSION.SDK_INT >= 26) {
            Uri current = RecycleBinFolder.getTreeUri(this);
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
            try {
                File directory = RecycleBinFolder.selectTree(this, uri, data.getFlags());
                Toast.makeText(this, "回收站位置：" + directory.getAbsolutePath(),
                        Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
            } catch (Throwable error) {
                String message = error.getMessage();
                if (message == null || message.trim().isEmpty()) {
                    message = error.getClass().getSimpleName();
                }
                Toast.makeText(this, "无法使用该文件夹：" + message,
                        Toast.LENGTH_LONG).show();
                setResult(RESULT_CANCELED);
            }
        }
        finish();
    }
}
