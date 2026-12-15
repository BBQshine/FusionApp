package net.fusionapp.permission;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.PermissionGroupInfo;
import android.content.pm.PermissionInfo;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builds the searchable "common permissions" panel from the device's permission metadata. */
public final class PermissionDictionary {

    public static final class Entry {
        public final String shortName;
        public final String fullName;
        public final String label;
        public final String description;

        public Entry(String shortName, String fullName, String label, String description) {
            this.shortName = shortName;
            this.fullName = fullName;
            this.label = label;
            this.description = description;
        }
    }

    /**
     * Curated list, ordered so the permissions people usually need for a WebView/FusionApp
     * project appear near the top. It deliberately does not expose every signature-level
     * permission in the platform.
     */
    private static final String[] COMMON = {
            "CAMERA",
            "RECORD_AUDIO",
            "READ_CONTACTS",
            "WRITE_CONTACTS",
            "GET_ACCOUNTS",
            "READ_CALENDAR",
            "WRITE_CALENDAR",
            "ACCESS_FINE_LOCATION",
            "ACCESS_COARSE_LOCATION",
            "ACCESS_BACKGROUND_LOCATION",
            "READ_SMS",
            "SEND_SMS",
            "RECEIVE_SMS",
            "RECEIVE_MMS",
            "READ_PHONE_STATE",
            "READ_PHONE_NUMBERS",
            "CALL_PHONE",
            "ANSWER_PHONE_CALLS",
            "READ_CALL_LOG",
            "WRITE_CALL_LOG",
            "ADD_VOICEMAIL",
            "USE_SIP",
            "READ_EXTERNAL_STORAGE",
            "WRITE_EXTERNAL_STORAGE",
            "MANAGE_EXTERNAL_STORAGE",
            "READ_MEDIA_IMAGES",
            "READ_MEDIA_VIDEO",
            "READ_MEDIA_AUDIO",
            "ACCESS_MEDIA_LOCATION",
            "INTERNET",
            "ACCESS_NETWORK_STATE",
            "ACCESS_WIFI_STATE",
            "CHANGE_WIFI_STATE",
            "CHANGE_NETWORK_STATE",
            "REQUEST_INSTALL_PACKAGES",
            "INSTALL_PACKAGES",
            "DELETE_PACKAGES",
            "REQUEST_DELETE_PACKAGES",
            "POST_NOTIFICATIONS",
            "VIBRATE",
            "WAKE_LOCK",
            "FOREGROUND_SERVICE",
            "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
            "RECEIVE_BOOT_COMPLETED",
            "SYSTEM_ALERT_WINDOW",
            "WRITE_SETTINGS",
            "MODIFY_AUDIO_SETTINGS",
            "BLUETOOTH",
            "BLUETOOTH_ADMIN",
            "BLUETOOTH_CONNECT",
            "BLUETOOTH_SCAN",
            "BLUETOOTH_ADVERTISE",
            "NFC",
            "ACTIVITY_RECOGNITION",
            "BODY_SENSORS",
            "USE_BIOMETRIC",
            "USE_FINGERPRINT",
            "REQUEST_IGNORE_BATTERY_OPTIMIZATIONS",
            "SCHEDULE_EXACT_ALARM",
            "USE_EXACT_ALARM",
            "GET_TASKS",
            "REORDER_TASKS",
            "KILL_BACKGROUND_PROCESSES",
            "EXPAND_STATUS_BAR",
            "DISABLE_KEYGUARD",
            "FLASHLIGHT",
            "RECEIVE_USER_PRESENT",
            "READ_SYNC_SETTINGS",
            "WRITE_SYNC_SETTINGS",
            "READ_SYNC_STATS",
            "AUTHENTICATE_ACCOUNTS",
            "MANAGE_ACCOUNTS",
            "USE_CREDENTIALS",
            "READ_PROFILE",
            "WRITE_PROFILE",
            "QUERY_ALL_PACKAGES",
            "ACCESS_NOTIFICATION_POLICY",
    };

    private PermissionDictionary() {
    }

    public static List<Entry> load(Context context, Collection<String> extraFullNames) {
        List<Entry> entries = new ArrayList<>();
        if (context == null) {
            return entries;
        }
        PackageManager packageManager = context.getPackageManager();
        Set<String> seen = new HashSet<>();

        for (String shortName : COMMON) {
            String fullName = "android.permission." + shortName;
            Entry entry = resolve(packageManager, shortName, fullName);
            if (entry != null && seen.add(fullName)) {
                entries.add(entry);
            }
        }

        if (extraFullNames != null) {
            for (String fullName : extraFullNames) {
                if (fullName == null || fullName.trim().isEmpty()) {
                    continue;
                }
                fullName = fullName.trim();
                if (!seen.add(fullName)) {
                    continue;
                }
                String shortName = fullName.startsWith("android.permission.")
                        ? fullName.substring("android.permission.".length()) : fullName;
                Entry entry = resolve(packageManager, shortName, fullName);
                if (entry != null) {
                    entries.add(entry);
                }
            }
        }
        return entries;
    }

    private static Entry resolve(PackageManager packageManager, String shortName, String fullName) {
        try {
            PermissionInfo info = packageManager.getPermissionInfo(fullName, 0);
            if (info == null) {
                return null;
            }
            String[] concise = concise(shortName);
            String label;
            String description;
            if (concise != null) {
                label = concise[0];
                description = concise[1];
            } else {
                label = safeText(info.loadLabel(packageManager));
                if (label.isEmpty()) {
                    label = shortName;
                }
                description = "";
                if (info.group != null) {
                    try {
                        PermissionGroupInfo group = packageManager.getPermissionGroupInfo(info.group, 0);
                        if (group != null) {
                            description = safeText(group.loadDescription(packageManager));
                        }
                    } catch (Throwable ignored) {
                    }
                }
                if (description.isEmpty()) {
                    description = safeText(info.loadDescription(packageManager));
                }
            }
            return new Entry(shortName, fullName, label, description);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** Concise Chinese copy for the permissions shown most often; other entries use system text. */
    private static String[] concise(String shortName) {
        switch (shortName) {
            case "CAMERA":
                return new String[]{"拍照", "使用相机拍摄照片和视频"};
            case "RECORD_AUDIO":
                return new String[]{"录音", "使用麦克风录制音频"};
            case "READ_CONTACTS":
                return new String[]{"读取联系人", "读取手机通讯录"};
            case "WRITE_CONTACTS":
                return new String[]{"修改联系人", "修改手机通讯录"};
            case "GET_ACCOUNTS":
                return new String[]{"查找设备上的账号", "获取设备上的账户列表"};
            case "READ_CALENDAR":
                return new String[]{"读取日历", "读取日历活动和详情"};
            case "WRITE_CALENDAR":
                return new String[]{"写入日历", "添加或修改日历活动"};
            case "ACCESS_FINE_LOCATION":
                return new String[]{"精确位置", "通过 GPS 获取精确位置"};
            case "ACCESS_COARSE_LOCATION":
                return new String[]{"大致位置", "通过网络获取大致位置"};
            case "ACCESS_BACKGROUND_LOCATION":
                return new String[]{"后台位置", "应用在后台时获取位置"};
            case "READ_SMS":
                return new String[]{"读取短信", "读取短信内容"};
            case "SEND_SMS":
                return new String[]{"发送短信", "发送短信"};
            case "RECEIVE_SMS":
                return new String[]{"接收短信", "接收短信"};
            case "READ_PHONE_STATE":
                return new String[]{"读取手机状态", "获取设备信息和通话状态"};
            case "CALL_PHONE":
                return new String[]{"拨打电话", "直接拨打电话"};
            case "READ_CALL_LOG":
                return new String[]{"读取通话记录", "读取通话记录"};
            case "WRITE_CALL_LOG":
                return new String[]{"写入通话记录", "修改通话记录"};
            case "READ_EXTERNAL_STORAGE":
                return new String[]{"读取外部存储", "读取共享存储中的文件"};
            case "WRITE_EXTERNAL_STORAGE":
                return new String[]{"写入外部存储", "修改共享存储中的文件"};
            case "READ_MEDIA_IMAGES":
                return new String[]{"读取图片", "读取共享存储中的图片"};
            case "READ_MEDIA_VIDEO":
                return new String[]{"读取视频", "读取共享存储中的视频"};
            case "READ_MEDIA_AUDIO":
                return new String[]{"读取音频", "读取共享存储中的音频"};
            case "POST_NOTIFICATIONS":
                return new String[]{"发送通知", "显示系统通知"};
            case "INTERNET":
                return new String[]{"访问网络", "拥有完全的网络访问权限"};
            case "ACCESS_NETWORK_STATE":
                return new String[]{"查看网络连接", "查看当前网络状态"};
            case "ACCESS_WIFI_STATE":
                return new String[]{"查看WLAN连接", "查看 WLAN 连接状态"};
            case "REQUEST_INSTALL_PACKAGES":
                return new String[]{"请求安装应用", "允许应用请求安装文件包"};
            case "SYSTEM_ALERT_WINDOW":
                return new String[]{"显示在其他应用上层", "允许悬浮窗显示"};
            case "FOREGROUND_SERVICE":
                return new String[]{"前台服务", "允许应用运行前台服务"};
            case "RECEIVE_BOOT_COMPLETED":
                return new String[]{"开机启动", "应用在开机后自动启动"};
            case "WRITE_SETTINGS":
                return new String[]{"修改系统设置", "修改部分系统设置"};
            default:
                return null;
        }
    }

    private static String safeText(CharSequence value) {
        return value == null ? "" : value.toString().trim();
    }
}
