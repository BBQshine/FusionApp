package net.fusionapp.update;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.net.UnknownHostException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Resumable APK downloader for one offered GitHub release.
 *
 * <p>The partial file and byte counters live outside the BottomSheet, so pausing,
 * leaving and reopening, retrying after a network error, or restarting the IDE
 * continues from the existing file length with an HTTP Range request.</p>
 */
public final class UpdateDownloader {

    private static final String TAG = "FusionUpdate";
    private static volatile UpdateDownloader instance;

    public enum State {
        IDLE, DOWNLOADING, PAUSED, VERIFYING, COMPLETE, FAILED
    }

    public interface Listener {
        void onUpdateDownloadChanged();
    }

    private final Context appContext;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Set<Listener> listeners = Collections.newSetFromMap(
            new ConcurrentHashMap<Listener, Boolean>());
    private final Object lock = new Object();

    private volatile UpdateInfo info;
    private volatile File file;
    private volatile State state = State.IDLE;
    private volatile long downloaded;
    private volatile long total;
    private volatile String errorMessage = "";
    private volatile boolean pauseRequested;
    private volatile HttpURLConnection activeConnection;
    private volatile Thread worker;
    private long lastPublishAt;

    private UpdateDownloader(Context context) {
        appContext = context.getApplicationContext();
    }

    public static UpdateDownloader get(Context context) {
        if (instance == null) {
            synchronized (UpdateDownloader.class) {
                if (instance == null) {
                    instance = new UpdateDownloader(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public void addListener(Listener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    public UpdateInfo getInfo() {
        return info;
    }

    public State getState() {
        return state;
    }

    public long getDownloadedBytes() {
        return downloaded;
    }

    public long getTotalBytes() {
        return total;
    }

    public String getErrorMessage() {
        return errorMessage == null ? "" : errorMessage;
    }

    public boolean isPauseRequested() {
        return pauseRequested;
    }

    public File getFile() {
        return file;
    }

    public int getProgressPercent() {
        if (state == State.COMPLETE) {
            return 100;
        }
        if (total <= 0 || downloaded <= 0) {
            return 0;
        }
        return (int) Math.max(0, Math.min(100, downloaded * 100L / total));
    }

    /** Binds the dialog to a release, discovering an existing full/partial APK. */
    public void bind(UpdateInfo update) {
        if (update == null) {
            return;
        }
        boolean startVerify = false;
        synchronized (lock) {
            if (info != null && info.tagName.equals(update.tagName)
                    && (state == State.DOWNLOADING || state == State.VERIFYING)) {
                return;
            }
            info = update;
            File dir = new File(appContext.getFilesDir(), "updates");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            file = new File(dir, safeFileName(update));
            total = update.assetSize;
            downloaded = file.exists() ? file.length() : 0L;
            errorMessage = "";
            pauseRequested = false;
            if (update.assetUrl.isEmpty()) {
                state = State.FAILED;
                errorMessage = "这个版本没有提供 APK 安装包";
            } else if (downloaded > 0 && total > 0 && downloaded > total) {
                file.delete();
                downloaded = 0L;
                state = State.IDLE;
            } else if (downloaded > 0 && total > 0 && downloaded == total) {
                if (hasDigest(update)) {
                    state = State.VERIFYING;
                    startVerify = true;
                } else {
                    state = State.COMPLETE;
                }
            } else if (downloaded > 0) {
                state = State.PAUSED;
            } else if (file.exists() && total == 0) {
                state = State.VERIFYING;
                startVerify = true;
            } else {
                state = State.IDLE;
            }
        }
        if (startVerify) {
            startVerifyThread(update);
        }
        publish(true);
    }

    public void startOrResume() {
        final UpdateInfo target;
        final File targetFile;
        synchronized (lock) {
            if (info == null || file == null || info.assetUrl.isEmpty()) {
                return;
            }
            if (state != State.IDLE && state != State.PAUSED && state != State.FAILED) {
                return;
            }
            target = info;
            targetFile = file;
            pauseRequested = false;
            errorMessage = "";
            if (targetFile.exists()) {
                downloaded = targetFile.length();
            } else {
                downloaded = 0L;
            }
            if (total <= 0) {
                total = target.assetSize;
            }
            state = State.DOWNLOADING;
        }
        publish(true);
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                download(target, targetFile);
            }
        }, "FusionUpdateDownload");
        worker = thread;
        thread.start();
    }

    public void pause() {
        if (state != State.DOWNLOADING || pauseRequested) {
            return;
        }
        pauseRequested = true;
        HttpURLConnection connection = activeConnection;
        if (connection != null) {
            try {
                connection.disconnect();
            } catch (Throwable ignored) {
            }
        }
        Thread thread = worker;
        if (thread != null) {
            thread.interrupt();
        }
        publish(true);
    }

    private void startVerifyThread(final UpdateInfo target) {
        final File targetFile = file;
        Thread thread = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (hasDigest(target) && !matchesDigest(targetFile, target.assetDigest)) {
                        targetFile.delete();
                        downloaded = 0L;
                        throw new IOException("安装包 SHA-256 校验失败，请重新下载");
                    }
                    downloaded = targetFile.length();
                    if (total <= 0) {
                        total = downloaded;
                    }
                    state = State.COMPLETE;
                    errorMessage = "";
                } catch (Throwable error) {
                    state = State.FAILED;
                    errorMessage = friendlyError(error);
                }
                publish(true);
            }
        }, "FusionUpdateVerify");
        worker = thread;
        thread.start();
    }

    private static final class PauseSignal extends IOException {
        PauseSignal() {
            super("paused");
        }
    }

    private void download(UpdateInfo target, File targetFile) {
        HttpURLConnection connection = null;
        try {
            long existing = targetFile.exists() ? targetFile.length() : 0L;
            String currentUrl = target.assetUrl;
            int redirects = 0;
            while (true) {
                URL url = new URL(currentUrl);
                connection = (HttpURLConnection) url.openConnection();
                activeConnection = connection;
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(20000);
                connection.setRequestMethod("GET");
                connection.setInstanceFollowRedirects(false);
                connection.setRequestProperty("User-Agent", "FusionApp-IDE-Updater");
                connection.setRequestProperty("Accept", "application/octet-stream");
                connection.setRequestProperty("Accept-Encoding", "identity");
                if (existing > 0) {
                    connection.setRequestProperty("Range", "bytes=" + existing + "-");
                }
                int code = connection.getResponseCode();
                if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
                    String location = connection.getHeaderField("Location");
                    connection.disconnect();
                    activeConnection = null;
                    if (location == null || location.isEmpty() || ++redirects > 5) {
                        throw new IOException("下载地址重定向异常");
                    }
                    currentUrl = new URL(url, location).toString();
                    continue;
                }
                if (code == 416) {
                    long serverTotal = parseContentRangeTotal(
                            connection.getHeaderField("Content-Range"));
                    connection.disconnect();
                    activeConnection = null;
                    boolean complete = existing > 0 && (total > 0
                            ? existing == total
                            : (serverTotal > 0 && existing == serverTotal));
                    if (complete) {
                        downloaded = existing;
                        if (total <= 0) {
                            total = serverTotal > 0 ? serverTotal : existing;
                        }
                        state = State.VERIFYING;
                        publish(true);
                        if (hasDigest(target) && !matchesDigest(targetFile, target.assetDigest)) {
                            targetFile.delete();
                            downloaded = 0L;
                            throw new IOException("安装包 SHA-256 校验失败，请重新下载");
                        }
                        state = State.COMPLETE;
                        errorMessage = "";
                        publish(true);
                        return;
                    }
                    targetFile.delete();
                    downloaded = 0L;
                    throw new IOException("断点已失效，已清除旧数据，请重试下载");
                }
                if (code != HttpURLConnection.HTTP_OK
                        && code != HttpURLConnection.HTTP_PARTIAL) {
                    throw new IOException("下载服务器返回 HTTP " + code);
                }
                boolean append = code == HttpURLConnection.HTTP_PARTIAL && existing > 0;
                if (code == HttpURLConnection.HTTP_OK && existing > 0) {
                    // Server ignored Range: restart this response from byte zero.
                    append = false;
                    existing = 0L;
                    downloaded = 0L;
                }
                long contentLength = parseLong(connection.getHeaderField("Content-Length"), -1L);
                long responseTotal = target.assetSize;
                if (code == HttpURLConnection.HTTP_PARTIAL) {
                    long rangeTotal = parseContentRangeTotal(
                            connection.getHeaderField("Content-Range"));
                    if (rangeTotal > 0) {
                        responseTotal = rangeTotal;
                    }
                } else if (contentLength >= 0) {
                    responseTotal = existing + contentLength;
                }
                total = responseTotal;
                downloaded = existing;
                publish(true);
                File parent = targetFile.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }
                long position = existing;
                try (InputStream input = connection.getInputStream();
                     FileOutputStream output = new FileOutputStream(targetFile, append)) {
                    byte[] buffer = new byte[64 * 1024];
                    while (true) {
                        if (pauseRequested || Thread.currentThread().isInterrupted()) {
                            output.flush();
                            throw new PauseSignal();
                        }
                        int read = input.read(buffer);
                        if (read == -1) {
                            break;
                        }
                        output.write(buffer, 0, read);
                        position += read;
                        downloaded = position;
                        if (pauseRequested) {
                            output.flush();
                            throw new PauseSignal();
                        }
                        publish(false);
                    }
                    output.flush();
                }
                if (pauseRequested) {
                    throw new PauseSignal();
                }
                long finalSize = targetFile.length();
                downloaded = finalSize;
                if (total > 0 && finalSize < total) {
                    throw new IOException("连接提前结束，只收到 " + finalSize + " / " + total + " 字节");
                }
                if (target.assetSize > 0 && finalSize != target.assetSize) {
                    throw new IOException("安装包大小不一致（" + finalSize + " / "
                            + target.assetSize + " 字节）");
                }
                if (total <= 0) {
                    total = finalSize;
                }
                state = State.VERIFYING;
                publish(true);
                if (hasDigest(target) && !matchesDigest(targetFile, target.assetDigest)) {
                    targetFile.delete();
                    downloaded = 0L;
                    throw new IOException("安装包 SHA-256 校验失败，已删除损坏文件，请重试");
                }
                state = State.COMPLETE;
                errorMessage = "";
                publish(true);
                return;
            }
        } catch (PauseSignal paused) {
            errorMessage = "";
            state = State.PAUSED;
            publish(true);
        } catch (Throwable error) {
            if (pauseRequested) {
                errorMessage = "";
                state = State.PAUSED;
            } else {
                errorMessage = friendlyError(error);
                state = State.FAILED;
                Log.w(TAG, "update download failed at " + downloaded + "/" + total, error);
            }
            publish(true);
        } finally {
            activeConnection = null;
            if (connection != null) {
                try {
                    connection.disconnect();
                } catch (Throwable ignored) {
                }
            }
            if (worker == Thread.currentThread()) {
                worker = null;
            }
        }
    }

    private static String friendlyError(Throwable error) {
        if (error instanceof SocketTimeoutException) {
            return "连接超时，请检查网络后重试";
        }
        if (error instanceof UnknownHostException) {
            return "无法连接下载服务器，请检查网络后重试";
        }
        String message = error == null ? "" : error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            message = error == null ? "未知错误" : error.getClass().getSimpleName();
        }
        String lower = message.toLowerCase(java.util.Locale.US);
        if (lower.contains("unexpected end of stream")
                || lower.contains("connection reset")
                || lower.contains("broken pipe")
                || lower.contains("connection abort")) {
            return "网络连接中断，下载未完成";
        }
        return message;
    }

    private static long parseLong(String value, long fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (Throwable ignored) {
            return fallback;
        }
    }

    private static long parseContentRangeTotal(String value) {
        if (value == null) {
            return -1L;
        }
        int slash = value.lastIndexOf('/');
        if (slash < 0) {
            return -1L;
        }
        String tail = value.substring(slash + 1).trim();
        if ("*".equals(tail)) {
            return -1L;
        }
        return parseLong(tail, -1L);
    }

    private static String safeFileName(UpdateInfo update) {
        String name = update.assetName;
        if (name == null || name.trim().isEmpty()) {
            name = "FusionApp-" + update.tagName + ".apk";
        }
        name = name.replaceAll("[^A-Za-z0-9._-]", "_");
        if (name.startsWith(".")) {
            name = "update" + name;
        }
        if (!name.toLowerCase(java.util.Locale.US).endsWith(".apk")) {
            name += ".apk";
        }
        return name;
    }

    private static boolean hasDigest(UpdateInfo update) {
        return update.assetDigest != null && update.assetDigest.length() >= 71
                && update.assetDigest.toLowerCase(java.util.Locale.US).startsWith("sha256:");
    }

    private static boolean matchesDigest(File target, String digest) throws Exception {
        String expected = digest.substring(digest.indexOf(':') + 1).trim();
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        try (InputStream input = new FileInputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = input.read(buffer)) != -1) {
                sha.update(buffer, 0, read);
            }
        }
        byte[] value = sha.digest();
        StringBuilder hex = new StringBuilder(value.length * 2);
        for (byte b : value) {
            hex.append(Character.forDigit((b >>> 4) & 0xf, 16));
            hex.append(Character.forDigit(b & 0xf, 16));
        }
        return expected.equalsIgnoreCase(hex.toString());
    }

    private void publish(boolean force) {
        long now = SystemClock.uptimeMillis();
        if (!force && now - lastPublishAt < 120L) {
            return;
        }
        lastPublishAt = now;
        mainHandler.post(new Runnable() {
            @Override
            public void run() {
                for (Listener listener : new ArrayList<>(listeners)) {
                    try {
                        listener.onUpdateDownloadChanged();
                    } catch (Throwable ignored) {
                    }
                }
            }
        });
    }
}
