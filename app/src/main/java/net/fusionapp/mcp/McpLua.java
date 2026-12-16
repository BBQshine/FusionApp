package net.fusionapp.mcp;

import com.luajava.LuaState;
import com.luajava.LuaStateFactory;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Standalone Lua test tools exposed over MCP.
 *
 * <p>A single long-lived Lua state is reused for all test snippets. libluajava's native state
 * teardown is fragile when many short-lived states are finalized, and killing a state while
 * other Lua work (for example the packaging scripts) is finalizing could corrupt the process.
 * Each snippet runs in its own Lua environment table, so globals do not leak between tests.</p>
 */
public final class McpLua {

    private static final int MAX_CODE_BYTES = 256 * 1024;
    private static final int MAX_OUTPUT_CHARS = 100000;
    private static final int DEFAULT_TIMEOUT_MS = 3000;
    private static final int MAX_TIMEOUT_MS = 30000;
    private static final String SETUP_CODE =
            "if os then os.exit=nil; os.execute=nil; os.remove=nil; os.rename=nil end\n"
                    + "if io then io.popen=nil end\n"
                    + "if package then package.loadlib=nil end\n";

    private static LuaState testState;

    private McpLua() {
    }

    public static JSONObject check(JSONObject args) throws Exception {
        String code = requireString(args, "code");
        requireCodeSize(code);
        synchronized (McpLua.class) {
            LuaState state = testState();
            state.setTop(0);
            int status = state.LloadBuffer(code.getBytes(StandardCharsets.UTF_8), "mcp_check");
            JSONObject result = new JSONObject();
            result.put("ok", status == 0);
            result.put("error", status == 0 ? "" : formatCompileError(state));
            state.setTop(0);
            return result;
        }
    }

    public static JSONObject run(JSONObject args) throws Exception {
        String code = requireString(args, "code");
        requireCodeSize(code);
        int timeoutMs = optionalInt(args, "timeout_ms", DEFAULT_TIMEOUT_MS);
        timeoutMs = Math.max(100, Math.min(timeoutMs, MAX_TIMEOUT_MS));
        synchronized (McpLua.class) {
            LuaState state = testState();
            long startedAt = System.currentTimeMillis();
            state.setTop(0);
            state.pushString(code);
            state.setGlobal("__mcp_test_code");
            String wrapper = "__mcp_output = {}\n"
                    + "local __src = __mcp_test_code\n"
                    + "__mcp_test_code = nil\n"
                    + "local __env = setmetatable({}, {__index = _G})\n"
                    + "__env._G = __env\n"
                    + "__env.print = function(...)\n"
                    + "  local n = select('#', ...)\n"
                    + "  local parts = {}\n"
                    + "  for i = 1, n do\n"
                    + "    parts[i] = tostring(select(i, ...))\n"
                    + "  end\n"
                    + "  __mcp_output[#__mcp_output + 1] = table.concat(parts, \"\\t\")\n"
                    + "end\n"
                    + "local __fn, __lerr\n"
                    + "if _VERSION == \"Lua 5.1\" then\n"
                    + "  __fn, __lerr = loadstring(__src, \"mcp_test\")\n"
                    + "  if __fn and setfenv then setfenv(__fn, __env) end\n"
                    + "else\n"
                    + "  __fn, __lerr = load(__src, \"mcp_test\", \"t\", __env)\n"
                    + "end\n"
                    + "if not __fn then error(__lerr, 0) end\n"
                    + "local __deadline = os.clock() + " + (timeoutMs / 1000.0) + "\n"
                    + "debug.sethook(function()\n"
                    + "  if os.clock() > __deadline then\n"
                    + "    error(\"Lua test timed out after " + timeoutMs + " ms\", 0)\n"
                    + "  end\n"
                    + "end, \"\", 1000)\n"
                    + "local __ok, __err = xpcall(__fn, debug.traceback)\n"
                    + "debug.sethook()\n"
                    + "if not __ok then error(__err, 0) end\n";
            String error;
            String output;
            try {
                error = runChunk(state, wrapper, "mcp_runner");
                output = readOutput(state);
            } finally {
                cleanupGlobals(state);
            }
            JSONObject result = new JSONObject();
            result.put("ok", error == null);
            result.put("output", truncate(output, MAX_OUTPUT_CHARS));
            result.put("error", error == null ? "" : error);
            result.put("timedOut", error != null && error.contains("Lua test timed out after"));
            result.put("timeoutMs", timeoutMs);
            result.put("durationMs", System.currentTimeMillis() - startedAt);
            return result;
        }
    }

    private static LuaState testState() throws Exception {
        if (testState == null) {
            LuaState state = LuaStateFactory.newPlainLuaState();
            state.openLibs();
            String error = runChunk(state, SETUP_CODE, "mcp_setup");
            if (error != null) {
                throw new IllegalStateException("无法初始化 Lua 测试环境: " + error);
            }
            testState = state;
        }
        return testState;
    }

    private static String runChunk(LuaState state, String code, String name) {
        state.setTop(0);
        int status = state.LloadBuffer(code.getBytes(StandardCharsets.UTF_8), name);
        if (status == 0) {
            status = state.pcall(0, 0, 0);
        }
        if (status == 0) {
            return null;
        }
        String error = state.toString(-1);
        state.setTop(0);
        return error == null ? "Lua error " + status : error;
    }

    private static String readOutput(LuaState state) {
        StringBuilder output = new StringBuilder();
        state.getGlobal("__mcp_output");
        if (!state.isTable(-1)) {
            state.pop(1);
            return "";
        }
        int length = state.objLen(-1);
        for (int i = 1; i <= length; i++) {
            state.rawGetI(-1, i);
            String line = state.toString(-1);
            state.pop(1);
            if (line != null) {
                output.append(line).append('\n');
            }
        }
        state.pop(1);
        return output.toString();
    }

    private static void cleanupGlobals(LuaState state) {
        try {
            state.setTop(0);
            state.pushNil();
            state.setGlobal("__mcp_output");
            state.pushNil();
            state.setGlobal("__mcp_test_code");
            state.setTop(0);
        } catch (Throwable ignored) {
        }
    }

    private static String formatCompileError(LuaState state) {
        String error = state.toString(-1);
        return error == null ? "Lua 语法错误" : error;
    }

    private static void requireCodeSize(String code) {
        if (code.getBytes(StandardCharsets.UTF_8).length > MAX_CODE_BYTES) {
            throw new IllegalArgumentException("code 超过大小限制 " + MAX_CODE_BYTES + " 字节");
        }
    }

    private static String truncate(String text, int maxChars) {
        if (text.length() <= maxChars) {
            return text;
        }
        return text.substring(0, maxChars) + "\n...[output truncated]";
    }

    private static String requireString(JSONObject args, String key) {
        if (!args.has(key) || args.isNull(key)) {
            throw new IllegalArgumentException("缺少参数: " + key);
        }
        Object value = args.opt(key);
        if (!(value instanceof String)) {
            throw new IllegalArgumentException(key + " 必须是字符串");
        }
        return (String) value;
    }

    private static int optionalInt(JSONObject args, String key, int defaultValue) {
        if (!args.has(key) || args.isNull(key)) {
            return defaultValue;
        }
        return args.optInt(key, defaultValue);
    }
}
