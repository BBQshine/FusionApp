package net.fusionapp.mcp;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.core.app.NotificationCompat;

import net.fusionapp.R;

/**
 * 让 MCP 服务在 IDE 退到后台时仍然可用。用户从“我的 → MCP 服务”开启，
 * 或点击通知里的停止操作来关闭。
 */
public final class McpServerService extends Service {

    private static final String TAG = "FusionMcp";
    public static final String ACTION_START = "net.fusionapp.mcp.action.START";
    public static final String ACTION_STOP = "net.fusionapp.mcp.action.STOP";
    private static final String CHANNEL_ID = "mcp_service";
    private static final int NOTIFICATION_ID = 0x4d4350;

    private static volatile boolean sRunning;
    private static volatile boolean sStarting;
    private static volatile String sLastError;

    private McpServer server;

    public static boolean isRunning() {
        return sRunning;
    }

    public static boolean isStarting() {
        return sStarting;
    }

    public static String getLastError() {
        return sLastError;
    }

    public static void start(Context context) {
        Intent intent = new Intent(context, McpServerService.class);
        intent.setAction(ACTION_START);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent);
        } else {
            context.startService(intent);
        }
    }

    public static void stop(Context context) {
        McpPrefs.setEnabled(context, false);
        context.stopService(new Intent(context, McpServerService.class));
    }

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();
        if (ACTION_STOP.equals(action)) {
            McpPrefs.setEnabled(this, false);
            stopServer();
            sLastError = null;
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!McpPrefs.isEnabled(this)) {
            // 服务可能是由 startForegroundService() 启动后又立刻被关闭的，
            // 这种情况下仍需先进入前台，避免触发 FGS 启动超时。
            try {
                startForeground(NOTIFICATION_ID,
                        buildNotification(getString(R.string.mcp_status_off)));
            } catch (Throwable error) {
                Log.w(TAG, "Unable to show transient MCP notification", error);
            }
            stopServer();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(NOTIFICATION_ID,
                buildNotification(getString(R.string.mcp_notification_starting)));
        sLastError = null;
        stopServer();
        sStarting = true;
        try {
            server = new McpServer(getApplicationContext(), McpPrefs.getPort(this),
                    McpPrefs.isAllowLan(this), McpPrefs.isAuthRequired(this),
                    McpPrefs.getToken(this));
            server.start();
            sRunning = true;
            sStarting = false;
            updateNotification(buildNotification(
                    "127.0.0.1:" + McpPrefs.getPort(this) + " · 点击查看配置"));
        } catch (Throwable error) {
            Log.e(TAG, "Unable to start MCP server", error);
            sRunning = false;
            sStarting = false;
            sLastError = errorMessage(error);
            McpPrefs.setEnabled(this, false);
            stopServer();
            stopForeground(true);
            stopSelf();
            return START_NOT_STICKY;
        }
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        stopServer();
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private void stopServer() {
        sRunning = false;
        sStarting = false;
        if (server != null) {
            server.stop();
            server = null;
        }
    }

    private void updateNotification(Notification notification) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, notification);
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return;
        }
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (manager == null || manager.getNotificationChannel(CHANNEL_ID) != null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(CHANNEL_ID,
                getString(R.string.mcp_notification_channel),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.mcp_notification_channel_desc));
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification(String text) {
        Intent openIntent = new Intent(this, McpSettingsActivity.class);
        openIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPending = PendingIntent.getActivity(this, 1001, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent stopIntent = new Intent(this, McpServerService.class).setAction(ACTION_STOP);
        PendingIntent stopPending = PendingIntent.getService(this, 1002, stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_mcp_notification)
                .setContentTitle(getString(R.string.mcp_notification_title))
                .setContentText(text)
                .setContentIntent(openPending)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(0, getString(R.string.mcp_notification_stop), stopPending)
                .build();
    }

    private static String errorMessage(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isEmpty()
                ? error.getClass().getSimpleName() : message;
    }
}
