package net.fusionapp.mcp;

import net.fusionapp.debug.DebugConsole;
import net.fusionapp.debug.LogEntry;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** MCP runtime diagnostics: preview debug-console history and Android logcat. */
public final class McpDeviceTools {

    private static final int MAX_COMMAND_OUTPUT = 2 * 1024 * 1024;
    private static final int COMMAND_TIMEOUT_MS = 6000;

    private McpDeviceTools() {
    }

    public static JSONObject runtimeLog(JSONObject args) throws Exception {
        int limit = optionalInt(args, "limit", 50);
        limit = Math.max(1, Math.min(limit, 1000));
        boolean errorsOnly = optionalBoolean(args, "errors_only", false);
        String runId = optionalString(args, "run_id", "").trim();
        List<LogEntry> entries = DebugConsole.historySnapshot(limit, errorsOnly, runId);
        JSONArray array = new JSONArray();
        for (LogEntry entry : entries) {
            JSONObject item = new JSONObject();
            item.put("time", entry.time);
            item.put("source", entry.source);
            item.put("error", entry.error);
            item.put("message", entry.message);
            item.put("runId", entry.runId);
            array.put(item);
        }
        JSONObject result = new JSONObject();
        result.put("entries", array);
        result.put("count", array.length());
        result.put("errorsOnly", errorsOnly);
        result.put("runIdFilter", runId);
        return result;
    }

    public static JSONObject runtimeLogClear(JSONObject args) throws Exception {
        String runId = optionalString(args, "run_id", "").trim();
        int cleared = DebugConsole.clearHistory(runId);
        JSONObject result = new JSONObject();
        result.put("cleared", cleared);
        result.put("runIdFilter", runId);
        return result;
    }

    public static JSONObject logcat(JSONObject args) throws Exception {
        int lines = optionalInt(args, "lines", 200);
        lines = Math.max(1, Math.min(lines, 2000));
        boolean all = optionalBoolean(args, "all", false);
        String tag = optionalString(args, "tag", "").trim();
        String[] command;
        String scope;
        if (!tag.isEmpty()) {
            String spec = tag.indexOf(':') >= 0 ? tag : tag + ":V";
            command = new String[]{"/system/bin/logcat", "-d", "-t", String.valueOf(lines),
                    "-s", spec};
            scope = "tag:" + tag;
        } else if (all) {
            command = new String[]{"/system/bin/logcat", "-d", "-t", String.valueOf(lines)};
            scope = "all";
        } else {
            command = new String[]{"/system/bin/logcat", "-d", "-t", String.valueOf(lines),
                    "--pid=" + android.os.Process.myPid()};
            scope = "app";
        }
        CommandResult commandResult = runCommand(command, COMMAND_TIMEOUT_MS);
        JSONObject result = new JSONObject();
        result.put("scope", scope);
        result.put("lines", lines);
        result.put("exitCode", commandResult.exitCode);
        result.put("timedOut", commandResult.timedOut);
        result.put("output", commandResult.output);
        if (commandResult.exitCode != 0) {
            result.put("error", "logcat 退出码 " + commandResult.exitCode
                    + "；完整系统日志可能需要 READ_LOGS/root 权限");
        }
        return result;
    }

    private static CommandResult runCommand(String[] command, int timeoutMs) throws Exception {
        Process process;
        try {
            process = new ProcessBuilder(command).redirectErrorStream(true).start();
        } catch (IOException error) {
            throw new IllegalStateException("无法启动命令 " + commandText(command)
                    + ": " + error.getMessage(), error);
        }
        final StringBuilder output = new StringBuilder();
        Thread reader = new Thread(new Runnable() {
            @Override
            public void run() {
                try (InputStream input = process.getInputStream()) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = input.read(buffer)) != -1) {
                        synchronized (output) {
                            if (output.length() < MAX_COMMAND_OUTPUT) {
                                output.append(new String(buffer, 0, read, StandardCharsets.UTF_8));
                            }
                        }
                    }
                } catch (Throwable ignored) {
                }
            }
        }, "mcp-command-output");
        reader.start();
        int exitCode = Integer.MIN_VALUE;
        boolean timedOut = false;
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (true) {
            try {
                exitCode = process.exitValue();
                break;
            } catch (IllegalThreadStateException stillRunning) {
                if (System.currentTimeMillis() >= deadline) {
                    timedOut = true;
                    process.destroy();
                    break;
                }
                try {
                    Thread.sleep(50);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    process.destroy();
                    break;
                }
            }
        }
        try {
            reader.join(1000);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
        String text;
        synchronized (output) {
            text = output.toString();
        }
        return new CommandResult(exitCode, timedOut, text);
    }

    private static String commandText(String[] command) {
        StringBuilder builder = new StringBuilder();
        for (String part : command) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(part);
        }
        return builder.toString();
    }

    private static int optionalInt(JSONObject args, String key, int defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        return args.optInt(key, defaultValue);
    }

    private static boolean optionalBoolean(JSONObject args, String key, boolean defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        return args.optBoolean(key, defaultValue);
    }

    private static String optionalString(JSONObject args, String key, String defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        Object value = args.opt(key);
        return value instanceof String ? (String) value : defaultValue;
    }

    private static final class CommandResult {
        final int exitCode;
        final boolean timedOut;
        final String output;

        CommandResult(int exitCode, boolean timedOut, String output) {
            this.exitCode = exitCode;
            this.timedOut = timedOut;
            this.output = output;
        }
    }
}
