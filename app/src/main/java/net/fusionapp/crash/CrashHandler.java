package net.fusionapp.crash;

import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Process;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 全局未捕获异常处理：生成报告 -> 落盘 -> 拉起独立进程的 ErrorActivity -> 结束当前进程。
 */
public final class CrashHandler implements Thread.UncaughtExceptionHandler {

    public static final String EXTRA_REPORT = "crash_report";
    private static final int MAX_SAVED = 20;

    private static volatile boolean handling;
    private final Context app;
    private final Thread.UncaughtExceptionHandler previous;

    private CrashHandler(Context app, Thread.UncaughtExceptionHandler previous) {
        this.app = app.getApplicationContext();
        this.previous = previous;
    }

    public static void install(Context context) {
        Thread.UncaughtExceptionHandler current = Thread.getDefaultUncaughtExceptionHandler();
        if (current instanceof CrashHandler) {
            return;
        }
        Thread.setDefaultUncaughtExceptionHandler(new CrashHandler(context, current));
    }

    @Override
    public void uncaughtException(Thread thread, Throwable throwable) {
        if (handling) {
            fallback(thread, throwable);
            return;
        }
        handling = true;
        try {
            String report = buildReport(thread, throwable);
            try {
                saveReport(report);
            } catch (Throwable ignored) {
            }
            // 崩溃展示进程自身再崩时不再拉起 ErrorActivity，避免循环
            if (isCrashProcess()) {
                fallback(thread, throwable);
                return;
            }
            Intent intent = new Intent(app, ErrorActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK
                    | Intent.FLAG_ACTIVITY_CLEAR_TASK
                    | Intent.FLAG_ACTIVITY_NO_ANIMATION);
            intent.putExtra(EXTRA_REPORT, report);
            app.startActivity(intent);
        } catch (Throwable t) {
            fallback(thread, throwable);
            return;
        }
        // ErrorActivity 在 :crash 独立进程里，这里可以安全结束崩溃进程
        Process.killProcess(Process.myPid());
        System.exit(10);
    }

    private boolean isCrashProcess() {
        try {
            byte[] buf = new byte[128];
            java.io.FileInputStream in = new java.io.FileInputStream("/proc/self/cmdline");
            int n;
            try {
                n = in.read(buf);
            } finally {
                in.close();
            }
            if (n <= 0) {
                return false;
            }
            int len = 0;
            while (len < n && buf[len] != 0) {
                len++;
            }
            String name = new String(buf, 0, len, "UTF-8");
            return name.endsWith(":crash");
        } catch (Throwable ignored) {
            return false;
        }
    }

    private void fallback(Thread thread, Throwable throwable) {        if (previous != null) {
            previous.uncaughtException(thread, throwable);
        } else {
            Process.killProcess(Process.myPid());
            System.exit(10);
        }
    }

    private String buildReport(Thread thread, Throwable throwable) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        throwable.printStackTrace(pw);
        pw.flush();

        StringBuilder sb = new StringBuilder(8192);
        sb.append("=== Crash Report ===\n");
        sb.append("Time: ").append(new SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
                .format(new Date())).append('\n');
        sb.append("App: ").append(app.getPackageName()).append('\n');
        sb.append("Device: ").append(deviceName()).append('\n');
        sb.append("Android: ").append(Build.VERSION.RELEASE)
                .append(" (SDK ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Thread: ").append(thread.getName()).append('\n');
        sb.append("\n=== Stack Trace ===\n");
        sb.append(sw);

        sb.append("\n=== All Threads ===\n");
        Map<Thread, StackTraceElement[]> traces = Thread.getAllStackTraces();
        for (Map.Entry<Thread, StackTraceElement[]> entry : traces.entrySet()) {
            Thread t = entry.getKey();
            sb.append("Thread: ").append(t.getName())
                    .append(" (id=").append(t.getId())
                    .append(", state=").append(t.getState()).append(")\n");
            for (StackTraceElement e : entry.getValue()) {
                sb.append("    at ").append(e).append('\n');
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    private static String deviceName() {
        String manufacturer = Build.MANUFACTURER == null ? "" : Build.MANUFACTURER;
        if (manufacturer.length() > 0) {
            manufacturer = Character.toUpperCase(manufacturer.charAt(0)) + manufacturer.substring(1);
        }
        String model = Build.MODEL == null ? "" : Build.MODEL;
        if (model.startsWith(manufacturer)) {
            return model;
        }
        return (manufacturer + " " + model).trim();
    }

    private void saveReport(String report) throws Exception {
        File dir = new File(app.getFilesDir(), "crash");
        if (!dir.exists() && !dir.mkdirs()) {
            return;
        }
        String name = "crash-" + new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US)
                .format(new Date()) + ".log";
        FileWriter writer = new FileWriter(new File(dir, name));
        try {
            writer.write(report);
        } finally {
            writer.close();
        }
        prune(dir);
    }

    private static void prune(File dir) {
        File[] files = dir.listFiles();
        if (files == null || files.length <= MAX_SAVED) {
            return;
        }
        List<File> list = new ArrayList<>();
        for (File f : files) {
            if (f.isFile()) {
                list.add(f);
            }
        }
        list.sort((a, b) -> Long.compare(a.lastModified(), b.lastModified()));
        for (int i = 0; i < list.size() - MAX_SAVED; i++) {
            //noinspection ResultOfMethodCallIgnored
            list.get(i).delete();
        }
    }
}
