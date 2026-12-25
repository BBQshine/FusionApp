package net.fusionapp.crash;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;

/**
 * Template runtime crash screen (isolated :crash process), using the same
 * activity_error layout/colors/actions as the IDE crash viewer.
 *
 * Resource IDs are resolved by name deliberately: this class is compiled into
 * template module classes.dex, whose runtime R class comes from the engine dex
 * and cannot be regenerated with new fields. No android.R references needed.
 */
public class ErrorActivity extends Activity {

    public static final String EXTRA_REPORT = "crash_report";
    public static final String EXTRA_REPORT_PATH = "crash_report_path";

    private String report = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(resource("activity_error", "layout"));

        report = getIntent().getStringExtra(EXTRA_REPORT);
        String path = getIntent().getStringExtra(EXTRA_REPORT_PATH);
        if ((report == null || report.isEmpty()) && path != null && !path.isEmpty()) {
            report = CrashReportFiles.read(new File(path));
        }
        if (report == null || report.isEmpty()) {
            report = CrashReportFiles.readLatest(this);
        }
        if (report == null || report.isEmpty()) {
            report = "No crash report.";
        }
        // Older/external callers may provide a full IDE-style report; never
        // show thread dumps even in that fallback path.
        report = withoutThreadInfo(report);

        TextView text = findViewById(resource("error_report", "id"));
        if (text != null) {
            text.setText(report);
        }
        View copy = findViewById(resource("error_copy", "id"));
        if (copy != null) {
            copy.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    copyReport();
                }
            });
        }
        View restart = findViewById(resource("error_restart", "id"));
        if (restart != null) {
            restart.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    restartApp();
                }
            });
        }
    }

    private int resource(String name, String type) {
        int id = getResources().getIdentifier(name, type, getPackageName());
        if (id == 0) {
            id = getResources().getIdentifier(name, type, "net.fusionapp.core");
        }
        return id;
    }

    /** Keep Time/App/Device/Android and the exception stack; drop thread dumps. */
    static String withoutThreadInfo(String raw) {
        if (raw == null) {
            return "";
        }
        int allThreads = raw.indexOf("=== All Threads ===");
        if (allThreads >= 0) {
            int lineStart = raw.lastIndexOf('\n', Math.max(0, allThreads - 1));
            raw = raw.substring(0, lineStart >= 0 ? lineStart : allThreads);
        }
        StringBuilder out = new StringBuilder(raw.length());
        int start = 0;
        while (start <= raw.length()) {
            int end = raw.indexOf('\n', start);
            boolean last = end < 0;
            String line = raw.substring(start, last ? raw.length() : end);
            if (!line.startsWith("Thread: ") && !line.startsWith("pid=")) {
                if (out.length() > 0) {
                    out.append('\n');
                }
                out.append(line);
            }
            if (last) {
                break;
            }
            start = end + 1;
        }
        return out.toString().trim();
    }

    private void copyReport() {
        try {
            ClipboardManager manager =
                    (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (manager != null) {
                manager.setPrimaryClip(ClipData.newPlainText("crash", report));
            }
            int message = resource("error_copied", "string");
            if (message != 0) {
                Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
            }
        } catch (Throwable ignored) {
        }
    }

    private void restartApp() {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(getPackageName());
            if (launch == null) {
                launch = new Intent().setClassName(getPackageName(),
                        "net.fusionapp.core.WelcomeActivity");
            }
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            startActivity(launch);
        } catch (Throwable ignored) {
        }
        finish();
    }

    @Override
    public void onBackPressed() {
        finishAffinity();
    }
}
