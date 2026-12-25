package net.fusionapp.crash;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Process;

import java.io.File;
import java.io.FileInputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.Thread.UncaughtExceptionHandler;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Fatal-crash handler for packaged template apps.
 *
 * It saves the report first, then opens the isolated-process ErrorActivity.
 * The displayed/saved report contains only the report header (time/app/device/
 * Android) and the exception stack trace; background/all-thread dumps are
 * deliberately not included.
 */
public final class RuntimeCrashHandler implements UncaughtExceptionHandler {

    private static boolean sInstalled;
    private static boolean sHandling;
    private final Context app;
    private final UncaughtExceptionHandler previous;

    private RuntimeCrashHandler(Context app, UncaughtExceptionHandler previous) {
        this.app = app.getApplicationContext();
        this.previous = previous;
    }

    /** Installed from CrashLogger.init after the engine's default handler. */
    public static synchronized void install(Context context) {
        if (context == null) {
            return;
        }
        if (currentInstance() != null) {
            sInstalled = true;
            return;
        }
        Context app = context.getApplicationContext();
        UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new RuntimeCrashHandler(app, previous));
        sInstalled = true;
    }

    private static RuntimeCrashHandler currentInstance() {
        UncaughtExceptionHandler current = Thread.getDefaultUncaughtExceptionHandler();
        return current instanceof RuntimeCrashHandler ? (RuntimeCrashHandler) current : null;
    }

    @Override
    public void uncaughtException(Thread thread, Throwable throwable) {
        if (sHandling) {
            terminate();
            return;
        }
        sHandling = true;
        if (isCrashProcess()) {
            // Never recursively open another ErrorActivity from the :crash UI process.
            terminate();
            return;
        }
        try {
            String report = buildReport(app.getPackageName(), throwable);
            File saved = CrashReportFiles.save(app, report);
            Intent intent = new Intent(app, ErrorActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            if (saved != null) {
                intent.putExtra(ErrorActivity.EXTRA_REPORT_PATH, saved.getAbsolutePath());
            } else {
                intent.putExtra(ErrorActivity.EXTRA_REPORT, report);
            }
            app.startActivity(intent);
        } catch (Throwable error) {
            try {
                if (previous != null) {
                    previous.uncaughtException(thread, throwable);
                }
            } catch (Throwable ignored) {
            }
        }
        terminate();
    }

    private static void terminate() {
        Process.killProcess(Process.myPid());
        System.exit(10);
    }

    private static boolean isCrashProcess() {
        try (FileInputStream in = new FileInputStream("/proc/self/cmdline")) {
            byte[] buffer = new byte[256];
            int count = in.read(buffer);
            if (count <= 0) {
                return false;
            }
            int length = 0;
            while (length < count && buffer[length] != 0) {
                length++;
            }
            return new String(buffer, 0, length, StandardCharsets.UTF_8).endsWith(":crash");
        } catch (Throwable ignored) {
            return false;
        }
    }

    /**
     * Display-safe crash report: phone/app info + the actual exception/causes.
     * No thread name, PID or all-thread stack dump is included.
     */
    static String buildReport(String packageName, Throwable throwable) {
        StringWriter trace = new StringWriter();
        PrintWriter printer = new PrintWriter(trace);
        if (throwable != null) {
            throwable.printStackTrace(printer);
        } else {
            printer.println("Unknown error");
        }
        printer.flush();

        StringBuilder report = new StringBuilder(4096);
        report.append("=== Crash Report ===\n");
        report.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
                .format(new Date())).append('\n');
        report.append("App: ").append(packageName == null ? "" : packageName).append('\n');
        report.append("Device: ").append(deviceName()).append('\n');
        report.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        report.append("\n=== Stack Trace ===\n");
        report.append(trace);
        return report.toString();
    }

    private static String deviceName() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        if (!manufacturer.isEmpty()) {
            manufacturer = Character.toUpperCase(manufacturer.charAt(0))
                    + manufacturer.substring(1);
        }
        String model = Build.MODEL == null ? "" : Build.MODEL;
        if (model.startsWith(manufacturer)) {
            return model;
        }
        return (manufacturer + " " + model).trim();
    }
}
