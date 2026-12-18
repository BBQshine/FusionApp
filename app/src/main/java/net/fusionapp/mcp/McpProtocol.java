package net.fusionapp.mcp;

import android.content.Context;
import android.content.pm.PackageManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** MCP JSON-RPC 2.0 方法分发。 */
public final class McpProtocol {

    private static final String TAG = "FusionMcp";
    private static final String DEFAULT_PROTOCOL_VERSION = "2025-03-26";
    private static final Set<String> SUPPORTED_PROTOCOL_VERSIONS;

    static {
        Set<String> versions = new HashSet<>();
        versions.add("2024-11-05");
        versions.add("2025-03-26");
        versions.add("2025-06-18");
        SUPPORTED_PROTOCOL_VERSIONS = Collections.unmodifiableSet(versions);
    }

    private final Context appContext;
    private final String serverVersion;

    public McpProtocol(Context appContext) {
        this.appContext = appContext;
        String version = "2.0";
        try {
            version = appContext.getPackageManager()
                    .getPackageInfo(appContext.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
        }
        this.serverVersion = version == null || version.isEmpty() ? "2.0" : version;
    }

    /**
     * 处理一条 JSON-RPC 消息。通知（没有 id）返回 null；其余返回响应对象。
     */
    public JSONObject handle(JSONObject request) {
        boolean hasId = request.has("id");
        Object id = hasId ? request.opt("id") : null;

        if (!"2.0".equals(request.optString("jsonrpc"))) {
            return hasId ? errorResponse(id, -32600, "Invalid Request") : null;
        }

        String method = request.optString("method", "");
        if (method.isEmpty()) {
            return hasId ? errorResponse(id, -32600, "Invalid Request") : null;
        }

        if (!hasId) {
            // 目前只需要处理 initialized 等通知，不需要执行任何写操作。
            return null;
        }

        try {
            JSONObject params = request.optJSONObject("params");
            if (params == null) {
                params = new JSONObject();
            }
            switch (method) {
                case "initialize":
                    return resultResponse(id, initialize(params));
                case "ping":
                    return resultResponse(id, new JSONObject());
                case "tools/list": {
                    JSONObject result = new JSONObject();
                    result.put("tools", McpTools.listTools());
                    return resultResponse(id, result);
                }
                case "tools/call":
                    return resultResponse(id, callTool(params));
                case "notifications/initialized":
                case "notifications/cancelled":
                    return null;
                default:
                    return errorResponse(id, -32601, "Method not found: " + method);
            }
        } catch (RpcError error) {
            return errorResponse(id, error.code, error.getMessage());
        } catch (Exception error) {
            Log.w(TAG, "MCP request failed: " + method, error);
            return errorResponse(id, -32603, "Internal error: " + message(error));
        }
    }

    private JSONObject initialize(JSONObject params) throws JSONException {
        String requested = params.optString("protocolVersion", DEFAULT_PROTOCOL_VERSION);
        String negotiated = SUPPORTED_PROTOCOL_VERSIONS.contains(requested)
                ? requested : DEFAULT_PROTOCOL_VERSION;

        JSONObject capabilities = new JSONObject();
        JSONObject tools = new JSONObject();
        tools.put("listChanged", false);
        capabilities.put("tools", tools);

        JSONObject serverInfo = new JSONObject();
        serverInfo.put("name", "FusionApp IDE");
        serverInfo.put("version", serverVersion);

        JSONObject result = new JSONObject();
        result.put("protocolVersion", negotiated);
        result.put("capabilities", capabilities);
        result.put("serverInfo", serverInfo);
        result.put("instructions",
                "FusionApp IDE 本地 MCP 服务。project 参数是项目名（来自 project_list），"
                        + "path 参数是项目内相对路径。修改已有文件优先使用 file_patch；"
                        + "project_open 会在 IDE 编辑器中打开项目。"
                        + "icon_search 支持 source=local（本地 Material）和 source=network（iconfont），"
                        + "返回的 id/ref 可直接传给 icon 参数或用 icon_import 导入 images。"
                        + "code_editor_* 可读写/运行 Tools→代码编辑器的草稿；"
                        + "lua_manual_search/list/read 可离线检索学习内置 Lua 教学手册，"
                        + "lua_manual_open_in_code_editor 可把文章打开到代码编辑器运行。");
        return result;
    }

    private JSONObject callTool(JSONObject params) throws JSONException, RpcError {
        String name = params.optString("name", "");
        if (name.isEmpty()) {
            throw new RpcError(-32602, "Missing tool name");
        }
        if (!McpTools.hasTool(name)) {
            throw new RpcError(-32602, "Unknown tool: " + name);
        }

        JSONObject arguments = params.optJSONObject("arguments");
        if (arguments == null) {
            arguments = new JSONObject();
        }

        Log.i(TAG, "tools/call " + name);
        Object value;
        try {
            value = McpTools.execute(appContext, name, arguments);
        } catch (Throwable error) {
            Log.w(TAG, "Tool failed: " + name, error);
            return toolError("工具执行失败: " + message(error));
        }

        String text;
        if (value instanceof JSONObject) {
            text = ((JSONObject) value).toString(2);
        } else if (value instanceof JSONArray) {
            text = ((JSONArray) value).toString(2);
        } else if (value == null) {
            text = "null";
        } else {
            text = String.valueOf(value);
        }

        JSONObject result = new JSONObject();
        JSONArray content = new JSONArray();
        JSONObject textContent = new JSONObject();
        textContent.put("type", "text");
        textContent.put("text", text);
        content.put(textContent);
        result.put("content", content);
        result.put("isError", false);
        return result;
    }

    private JSONObject toolError(String message) throws JSONException {
        JSONObject result = new JSONObject();
        JSONArray content = new JSONArray();
        JSONObject textContent = new JSONObject();
        textContent.put("type", "text");
        textContent.put("text", message);
        content.put(textContent);
        result.put("content", content);
        result.put("isError", true);
        return result;
    }

    private static JSONObject resultResponse(Object id, Object result) {
        JSONObject response = new JSONObject();
        try {
            response.put("jsonrpc", "2.0");
            response.put("id", id == null ? JSONObject.NULL : id);
            response.put("result", result);
        } catch (JSONException ignored) {
        }
        return response;
    }

    public static JSONObject errorResponse(Object id, int code, String message) {
        JSONObject response = new JSONObject();
        try {
            response.put("jsonrpc", "2.0");
            response.put("id", id == null ? JSONObject.NULL : id);
            JSONObject error = new JSONObject();
            error.put("code", code);
            error.put("message", message);
            response.put("error", error);
        } catch (JSONException ignored) {
        }
        return response;
    }

    private static String message(Throwable error) {
        String message = error.getMessage();
        return message == null || message.isEmpty()
                ? error.getClass().getSimpleName() : message;
    }

    private static final class RpcError extends Exception {
        final int code;

        RpcError(int code, String message) {
            super(message);
            this.code = code;
        }
    }
}
