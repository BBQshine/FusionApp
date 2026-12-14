package net.fusionapp.crash;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import net.fusionapp.R;
import net.fusionapp.SplashActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;

/**
 * 崩溃展示页，运行在独立进程 :crash，主进程崩溃后仍能显示。
 */
public class ErrorActivity extends AppCompatActivity {

    private String report = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_error);

        report = getIntent().getStringExtra(CrashHandler.EXTRA_REPORT);
        if (report == null || report.length() == 0) {
            report = readLatestReport();
        }
        if (report == null) {
            report = "No crash report.";
        }

        TextView text = findViewById(R.id.error_report);
        text.setText(report);

        findViewById(R.id.error_copy).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                copyReport();
            }
        });
        findViewById(R.id.error_restart).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                restartApp();
            }
        });
    }

    private void copyReport() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("crash", report));
            }
            Toast.makeText(this, R.string.error_copied, Toast.LENGTH_SHORT).show();
        } catch (Throwable ignored) {
        }
    }

    private void restartApp() {
        try {
            Intent intent = new Intent(this, SplashActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        } catch (Throwable ignored) {
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        // 返回桌面，避免回到已崩溃的任务
        finishAffinity();
    }

    private String readLatestReport() {
        try {
            File dir = new File(getFilesDir(), "crash");
            File[] files = dir.listFiles();
            if (files == null || files.length == 0) {
                return null;
            }
            Arrays.sort(files, new Comparator<File>() {
                @Override
                public int compare(File a, File b) {
                    return Long.compare(b.lastModified(), a.lastModified());
                }
            });
            FileInputStream in = new FileInputStream(files[0]);
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                return new String(out.toByteArray(), StandardCharsets.UTF_8);
            } finally {
                in.close();
            }
        } catch (Throwable ignored) {
            return null;
        }
    }
}
