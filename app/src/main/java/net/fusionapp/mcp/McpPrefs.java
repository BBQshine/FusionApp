package net.fusionapp.mcp;

import android.content.Context;
import android.content.SharedPreferences;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.security.SecureRandom;
import java.util.Collections;
import java.util.List;

/**
 * MCP 服务的本地配置。端口和令牌保存在应用私有的 SharedPreferences 中，
 * 令牌只在本机设置页展示，不会写入日志。
 */
public final class McpPrefs {

    public static final int DEFAULT_PORT = 8765;

    private static final String PREFS_NAME = "mcp_settings";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_AUTO_START = "auto_start";
    private static final String KEY_PORT = "port";
    private static final String KEY_ALLOW_LAN = "allow_lan";
    private static final String KEY_REQUIRE_AUTH = "require_auth";
    private static final String KEY_TOKEN = "token";

    private McpPrefs() {
    }

    public static SharedPreferences preferences(Context context) {
        return context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY_ENABLED, false);
    }

    public static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
    }

    /** 打开软件时是否自动启动 MCP 服务。默认关闭，与当前运行开关独立保存。 */
    public static boolean isAutoStartEnabled(Context context) {
        return preferences(context).getBoolean(KEY_AUTO_START, false);
    }

    public static void setAutoStartEnabled(Context context, boolean enabled) {
        // 同步写入：用户刚拨动开关就强停/重启软件时也不能丢设置。
        preferences(context).edit().putBoolean(KEY_AUTO_START, enabled).commit();
    }

    public static int getPort(Context context) {
        int port = preferences(context).getInt(KEY_PORT, DEFAULT_PORT);
        return port >= 1024 && port <= 65535 ? port : DEFAULT_PORT;
    }

    public static boolean isValidPort(int port) {
        return port >= 1024 && port <= 65535;
    }

    public static void setPort(Context context, int port) {
        if (isValidPort(port)) {
            preferences(context).edit().putInt(KEY_PORT, port).apply();
        }
    }

    public static boolean isAllowLan(Context context) {
        return preferences(context).getBoolean(KEY_ALLOW_LAN, false);
    }

    public static void setAllowLan(Context context, boolean allow) {
        preferences(context).edit().putBoolean(KEY_ALLOW_LAN, allow).apply();
    }

    /** 默认不鉴权，与常见本机 MCP 服务保持一致；用户可在设置页显式开启。 */
    public static boolean isAuthRequired(Context context) {
        return preferences(context).getBoolean(KEY_REQUIRE_AUTH, false);
    }

    public static void setAuthRequired(Context context, boolean required) {
        preferences(context).edit().putBoolean(KEY_REQUIRE_AUTH, required).apply();
    }

    public static synchronized String getToken(Context context) {
        SharedPreferences prefs = preferences(context);
        String token = prefs.getString(KEY_TOKEN, null);
        if (token == null || token.isEmpty()) {
            token = newToken();
            prefs.edit().putString(KEY_TOKEN, token).apply();
        }
        return token;
    }

    public static synchronized String regenerateToken(Context context) {
        String token = newToken();
        preferences(context).edit().putString(KEY_TOKEN, token).apply();
        return token;
    }

    public static String localBaseUrl(Context context) {
        return "http://127.0.0.1:" + getPort(context) + "/mcp";
    }

    public static String localUrl(Context context) {
        return localBaseUrl(context) + "?token=" + getToken(context);
    }

    public static String lanUrl(Context context) {
        String base = lanBaseUrl(context);
        return base == null ? null : base + "?token=" + getToken(context);
    }

    /** 局域网访问关闭或没有可用的局域网 IPv4 地址时返回 null。 */
    public static String lanBaseUrl(Context context) {
        if (!isAllowLan(context)) {
            return null;
        }
        String address = findLanAddress();
        if (address == null) {
            return null;
        }
        return "http://" + address + ":" + getPort(context) + "/mcp";
    }

    /** 返回当前设备的一个非回环 IPv4 地址，没有则返回 null。 */
    public static String findLanAddress() {
        try {
            List<NetworkInterface> interfaces = Collections.list(NetworkInterface.getNetworkInterfaces());
            for (NetworkInterface networkInterface : interfaces) {
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }
                List<InetAddress> addresses = Collections.list(networkInterface.getInetAddresses());
                for (InetAddress address : addresses) {
                    if (address instanceof Inet4Address && !address.isLoopbackAddress()
                            && address.isSiteLocalAddress()) {
                        return address.getHostAddress();
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String newToken() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            int b = value & 0xff;
            builder.append(Character.forDigit(b >>> 4, 16));
            builder.append(Character.forDigit(b & 0x0f, 16));
        }
        return builder.toString();
    }
}
