package net.fusionapp.mcp;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Looper;
import android.os.SystemClock;

import net.fusionapp.debug.DebugConsole;
import net.fusionapp.ui.fragment.tools.CodeEditorActivity;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/** MCP tools that read/control the standalone Tools -> Code editor scratchpad. */
public final class McpCodeEditorTools {
    private static final int MAX_TEXT_CHARS = 200000;
    private static final AtomicLong RUN_SEQUENCE = new AtomicLong();

    private McpCodeEditorTools() {
    }

    public static JSONObject state(Context context, JSONObject args) throws Exception {
        Activity activity = McpActivityTracker.getResumedActivity();
        JSONObject result = new JSONObject();
        if (activity == null) {
            result.put("open", false);
            result.put("screen", "none");
            result.put("note", "当前没有处于前台的 Activity（IDE 可能在后台或已关闭）");
            return result;
        }
        result.put("screen", activity.getClass().getSimpleName());
        result.put("screenClass", activity.getClass().getName());
        if (!(activity instanceof CodeEditorActivity) || activity.isFinishing()
                || activity.isDestroyed()) {
            result.put("open", false);
            result.put("note", "当前前台不是 Tools→代码编辑器；可先调用 code_editor_open");
            return result;
        }
        final CodeEditorActivity editorActivity = (CodeEditorActivity) activity;
        final boolean includeText = args == null || !args.has("include_text")
                || args.optBoolean("include_text", true);
        int maxChars = args == null ? 100000 : args.optInt("max_chars", 100000);
        maxChars = Math.max(1, Math.min(maxChars, MAX_TEXT_CHARS));
        final int textLimit = maxChars;
        return onUi(editorActivity, new Callable<JSONObject>() {
            @Override
            public JSONObject call() throws Exception {
                JSONObject out = new JSONObject();
                out.put("open", true);
                out.put("screen", "CodeEditorActivity");
                out.put("screenClass", CodeEditorActivity.class.getName());
                out.put("mode", editorActivity.mcpIsManualTest() ? "manual" : "draft");
                File draft = editorActivity.mcpGetDraftFile();
                out.put("draftFile", draft == null ? "" : draft.getName());
                out.put("draftPath", draft == null ? "" : draft.getAbsolutePath());
                Uri document = editorActivity.mcpGetDocumentUri();
                out.put("hasDocument", document != null);
                out.put("documentUri", document == null ? JSONObject.NULL : document.toString());
                out.put("preparing", editorActivity.mcpIsPreparing());
                String text = editorActivity.mcpGetText();
                out.put("length", text.length());
                out.put("lineCount", text.isEmpty() ? 0 : text.split("\n", -1).length);
                int selectionStart = editorActivity.mcpGetSelectionStart();
                int selectionEnd = editorActivity.mcpGetSelectionEnd();
                out.put("selectionStart", selectionStart);
                out.put("selectionEnd", selectionEnd);
                int[] cursor = lineColumn(text, selectionStart);
                out.put("cursorLine", cursor[0]);
                out.put("cursorColumn", cursor[1]);
                if (includeText) {
                    boolean truncated = text.length() > textLimit;
                    if (truncated) {
                        int cut = textLimit;
                        if (cut > 0 && Character.isHighSurrogate(text.charAt(cut - 1))) {
                            cut--;
                        }
                        out.put("text", text.substring(0, cut));
                    } else {
                        out.put("text", text);
                    }
                    out.put("textTruncated", truncated);
                } else {
                    out.put("textTruncated", false);
                }
                return out;
            }
        });
    }

    public static JSONObject open(Context context, JSONObject args) throws Exception {
        String mode = args == null ? "draft" : args.optString("mode", "draft").trim();
        if (mode.isEmpty()) {
            mode = "draft";
        }
        mode = mode.toLowerCase(java.util.Locale.ROOT);
        if ("normal".equals(mode) || "tool".equals(mode)) {
            mode = "draft";
        }
        if ("manual_test".equals(mode) || "test".equals(mode)) {
            mode = "manual";
        }
        if (!"draft".equals(mode) && !"manual".equals(mode)) {
            throw new IllegalArgumentException("mode 只支持 draft 或 manual");
        }
        boolean hasText = args != null && args.has("text") && !args.isNull("text");
        String text = hasText ? args.optString("text", "") : null;
        Activity current = McpActivityTracker.getResumedActivity();
        if (current != null && !current.isFinishing() && !current.isDestroyed()
                && current instanceof CodeEditorActivity) {
            final CodeEditorActivity open = (CodeEditorActivity) current;
            boolean currentManual = onUi(open, new Callable<Boolean>() {
                @Override
                public Boolean call() {
                    return open.mcpIsManualTest();
                }
            });
            boolean wantsManual = "manual".equals(mode);
            if (currentManual == wantsManual) {
                if (hasText) {
                    final String value = text;
                    onUi(open, new Callable<Void>() {
                        @Override
                        public Void call() {
                            open.mcpSetText(value, value.length(), value.length());
                            return null;
                        }
                    });
                }
                JSONObject result = state(context, args);
                result.put("opened", true);
                result.put("alreadyOpen", true);
                return result;
            }
        }

        Intent intent;
        if ("manual".equals(mode)) {
            String initial = text;
            if (initial == null) {
                File existing = new File(context.getFilesDir(), "code_editor/manual_test.lua");
                try {
                    initial = existing.isFile()
                            ? readText(existing)
                            : "";
                } catch (Throwable ignored) {
                    initial = "";
                }
            }
            intent = CodeEditorActivity.manualTestIntent(context, initial);
        } else {
            intent = new Intent(context, CodeEditorActivity.class);
        }
        Activity launcher = current;
        if (launcher != null && (launcher.isFinishing() || launcher.isDestroyed())) {
            launcher = null;
        }
        if (launcher != null) {
            launcher.startActivity(intent);
        } else {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        }

        CodeEditorActivity opened = null;
        long deadline = SystemClock.uptimeMillis() + 6000L;
        while (SystemClock.uptimeMillis() < deadline) {
            Activity resumed = McpActivityTracker.getResumedActivity();
            if (resumed instanceof CodeEditorActivity && !resumed.isFinishing()
                    && !resumed.isDestroyed()) {
                opened = (CodeEditorActivity) resumed;
                break;
            }
            Thread.sleep(50L);
        }
        if (opened == null) {
            throw new IllegalStateException("代码编辑器未能打开到前台（应用可能处于后台限制）");
        }
        final CodeEditorActivity finalOpened = opened;
        if (hasText && "draft".equals(mode)) {
            final String value = text;
            onUi(finalOpened, new Callable<Void>() {
                @Override
                public Void call() {
                    finalOpened.mcpSetText(value, value.length(), value.length());
                    return null;
                }
            });
        }
        JSONObject result = state(context, args);
        result.put("opened", true);
        result.put("alreadyOpen", false);
        return result;
    }

    public static JSONObject setText(Context context, JSONObject args) throws Exception {
        String text = args == null || args.isNull("text")
                ? null : args.optString("text", null);
        if (text == null) {
            throw new IllegalArgumentException("text 不能为空（可以是空字符串）");
        }
        final CodeEditorActivity editor = requireOpen();
        final String value = text;
        boolean hasStart = args.has("selection_start") && !args.isNull("selection_start");
        boolean hasEnd = args.has("selection_end") && !args.isNull("selection_end");
        int start = hasStart ? args.optInt("selection_start", text.length()) : text.length();
        int end = hasEnd ? args.optInt("selection_end", start) : (hasStart ? start : text.length());
        final int selectionStart = start;
        final int selectionEnd = end;
        onUi(editor, new Callable<Void>() {
            @Override
            public Void call() {
                editor.mcpSetText(value, selectionStart, selectionEnd);
                return null;
            }
        });
        return state(context, args);
    }

    public static JSONObject save(Context context, JSONObject args) throws Exception {
        final CodeEditorActivity editor = requireOpen();
        onUi(editor, new Callable<Void>() {
            @Override
            public Void call() {
                editor.mcpSave();
                return null;
            }
        });
        JSONObject result = state(context, args);
        result.put("saved", true);
        return result;
    }

    public static JSONObject run(Context context, JSONObject args) throws Exception {
        final CodeEditorActivity editor = requireOpen();
        int closeAfterMs = args == null ? 3000 : args.optInt("close_after_ms", 3000);
        closeAfterMs = Math.max(0, Math.min(closeAfterMs, 30000));
        final String text = onUi(editor, new Callable<String>() {
            @Override
            public String call() {
                return editor.mcpGetText();
            }
        });
        boolean busy = onUi(editor, new Callable<Boolean>() {
            @Override
            public Boolean call() {
                return editor.mcpIsPreparing();
            }
        });
        if (busy) {
            throw new IllegalStateException("代码编辑器正在准备上一次运行，请稍后再试");
        }
        String runId = "code-run-" + Long.toString(System.currentTimeMillis(), 36) + "-"
                + RUN_SEQUENCE.incrementAndGet();
        DebugConsole.setCurrentRunId(runId);
        DebugConsole.addSystemMarker("MCP code_editor_run " + runId + " preview open");
        boolean started = onUi(editor, new Callable<Boolean>() {
            @Override
            public Boolean call() {
                return editor.mcpRun();
            }
        });
        if (!started) {
            throw new IllegalStateException("代码编辑器正在准备上一次运行，请稍后再试");
        }
        // Same behavior as project_run: wait for the new FusionActivity preview,
        // keep it open for the requested time, then close it and wait until it is
        // really finishing before returning. The code editor itself stays open.
        McpTools.autoClosePreview(editor, closeAfterMs, runId, "code_editor_run");
        JSONObject result = new JSONObject();
        result.put("started", true);
        result.put("closed", true);
        result.put("closeAfterMs", closeAfterMs);
        result.put("runId", runId);
        result.put("preparing", false);
        result.put("codeLength", text == null ? 0 : text.length());
        result.put("hint", "预览页面已自动关闭；可用 runtime_log 查看输出，"
                + "代码编辑器保持打开（文件编辑器草稿会先保存）。");
        return result;
    }

    private static CodeEditorActivity requireOpen() {
        Activity activity = McpActivityTracker.getResumedActivity();
        if (!(activity instanceof CodeEditorActivity) || activity.isFinishing()
                || activity.isDestroyed()) {
            throw new IllegalStateException("代码编辑器未打开；请先调用 code_editor_open");
        }
        return (CodeEditorActivity) activity;
    }

    private static String readText(File file) throws Exception {
        try (InputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }

    private static int[] lineColumn(String text, int offset) {
        int index = Math.max(0, Math.min(offset, text.length()));
        int line = 1;
        int lineStart = 0;
        for (int i = 0; i < index; i++) {
            if (text.charAt(i) == '\n') {
                line++;
                lineStart = i + 1;
            }
        }
        return new int[]{line, index - lineStart + 1};
    }

    private static <T> T onUi(Activity activity, Callable<T> task) throws Exception {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return task.call();
        }
        final CountDownLatch latch = new CountDownLatch(1);
        final Object[] result = new Object[1];
        final Throwable[] error = new Throwable[1];
        activity.runOnUiThread(new Runnable() {
            @Override
            public void run() {
                try {
                    result[0] = task.call();
                } catch (Throwable throwable) {
                    error[0] = throwable;
                } finally {
                    latch.countDown();
                }
            }
        });
        if (!latch.await(8L, TimeUnit.SECONDS)) {
            throw new IllegalStateException("等待代码编辑器 UI 线程超时");
        }
        if (error[0] != null) {
            Throwable throwable = error[0];
            if (throwable instanceof Exception) {
                throw (Exception) throwable;
            }
            if (throwable instanceof Error) {
                throw (Error) throwable;
            }
            throw new RuntimeException(throwable);
        }
        @SuppressWarnings("unchecked")
        T value = (T) result[0];
        return value;
    }
}
