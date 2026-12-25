package net.fusionapp.crash;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Stores fatal crash reports as plain UTF-8 logs in the app's crash folder. */
final class CrashReportFiles {

    private static final Object LOCK = new Object();
    private static final int MAX_READ_BYTES = 1024 * 1024;

    private CrashReportFiles() {
    }

    static File save(Context context, String report) {
        synchronized (LOCK) {
            try {
                File dir = null;
                try {
                    dir = context.getExternalFilesDir("crash");
                } catch (Throwable ignored) {
                }
                if (dir == null) {
                    dir = new File(context.getFilesDir(), "crash");
                }
                if (!dir.exists() && !dir.mkdirs()) {
                    return null;
                }
                String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss-SSS", Locale.US)
                        .format(new Date());
                File file = new File(dir, "crash-" + stamp + ".log");
                try (FileOutputStream out = new FileOutputStream(file, false)) {
                    out.write(report.getBytes(StandardCharsets.UTF_8));
                    out.flush();
                    try {
                        out.getFD().sync();
                    } catch (Throwable ignored) {
                    }
                }
                return file;
            } catch (Throwable ignored) {
                return null;
            }
        }
    }

    static String read(File file) {
        if (file == null || !file.isFile() || file.length() > MAX_READ_BYTES) {
            return null;
        }
        try (FileInputStream in = new FileInputStream(file)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int count;
            while ((count = in.read(buffer)) != -1) {
                out.write(buffer, 0, count);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Latest fatal crash report; lua-*.log diagnostic logs are not display reports. */
    static String readLatest(Context context) {
        File newest = null;
        File[] locations = new File[2];
        try {
            locations[0] = context.getExternalFilesDir("crash");
        } catch (Throwable ignored) {
        }
        try {
            locations[1] = new File(context.getFilesDir(), "crash");
        } catch (Throwable ignored) {
        }
        for (File dir : locations) {
            if (dir == null || !dir.isDirectory()) {
                continue;
            }
            File[] files = dir.listFiles();
            if (files == null) {
                continue;
            }
            for (File file : files) {
                String name = file.getName();
                if (file.isFile() && name.startsWith("crash-") && name.endsWith(".log")
                        && (newest == null || file.lastModified() > newest.lastModified())) {
                    newest = file;
                }
            }
        }
        return newest == null ? null : read(newest);
    }
}
