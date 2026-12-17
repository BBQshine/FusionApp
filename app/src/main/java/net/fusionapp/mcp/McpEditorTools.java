package net.fusionapp.mcp;

import android.app.Activity;
import android.content.Context;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.ViewModelProvider;

import net.fusionapp.core.config.AppConfig;
import net.fusionapp.editor.bean.FileBean;
import net.fusionapp.editor.ui.activity.EditorActivity;
import net.fusionapp.editor.ui.fragment.LuaEditorFragmentEditor;
import net.fusionapp.project.g;
import net.fusionapp.ui.view.luaeditor.LuaEditor;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** MCP tools that inspect the currently open editor. */
public final class McpEditorTools {

    private static final int MAX_CURSOR_FILE_BYTES = 2 * 1024 * 1024;

    private McpEditorTools() {
    }

    public static JSONObject state(Context context) throws Exception {
        Activity activity = McpActivityTracker.getResumedActivity();
        JSONObject result = new JSONObject();
        if (activity == null) {
            result.put("editorOpen", false);
            result.put("screen", "none");
            result.put("note", "当前没有处于前台的 Activity（IDE 可能在后台或已关闭）");
            return result;
        }
        result.put("screen", activity.getClass().getSimpleName());
        result.put("screenClass", activity.getClass().getName());
        if (!(activity instanceof EditorActivity)) {
            result.put("editorOpen", false);
            return result;
        }

        EditorActivity editor = (EditorActivity) activity;
        result.put("editorOpen", true);
        net.fusionapp.e.c.a model = new ViewModelProvider(editor).get(net.fusionapp.e.c.a.class);
        g projectInfo = model.c().getValue();
        JSONObject project = new JSONObject();
        if (projectInfo != null) {
            File projectDir = projectInfo.j();
            if (projectDir != null) {
                project.put("name", projectDir.getName());
                project.put("path", projectDir.getAbsolutePath());
            }
            AppConfig config = projectInfo.b();
            if (config != null) {
                project.put("appName", config.getName());
                project.put("packageName", config.getPackageName());
                project.put("versionName", config.getVersionName());
                project.put("versionCode", config.getVersionCode());
                project.put("theme", config.getTheme());
            }
        }
        String pageName = readStringField(editor, "i");
        if (pageName != null) {
            project.put("page", pageName);
        }
        result.put("project", project);

        LuaEditorFragmentEditor codeFragment = findCodeEditor(
                editor.getSupportFragmentManager());
        List<FileBean> liveFiles = readLiveFiles(codeFragment);
        List<FileBean> files = liveFiles != null && !liveFiles.isEmpty()
                ? liveFiles : model.a().getValue();
        JSONArray openFiles = new JSONArray();
        if (files != null) {
            for (FileBean file : files) {
                JSONObject item = new JSONObject();
                item.put("name", file.name == null ? "" : file.name);
                item.put("path", file.file == null ? "" : file.file);
                openFiles.put(item);
            }
        }
        result.put("openFiles", openFiles);
        result.put("openFilesSource", liveFiles != null && !liveFiles.isEmpty() ? "live" : "saved");

        String currentFile = model.d().getValue();
        if (codeFragment != null) {
            Object currentBean = readField(codeFragment, "f2438k");
            if (currentBean instanceof FileBean && ((FileBean) currentBean).file != null) {
                currentFile = ((FileBean) currentBean).file;
            } else {
                Object current = readField(codeFragment, "f2433f");
                if (current instanceof File) {
                    currentFile = ((File) current).getAbsolutePath();
                }
            }
        }
        if (currentFile != null && !currentFile.isEmpty()) {
            result.put("currentFile", currentFile);
            boolean liveCursor = false;
            if (codeFragment != null) {
                try {
                    LuaEditor liveEditor = codeFragment.F();
                    if (liveEditor != null) {
                        int offset = liveEditor.getSelectionStart();
                        String text = liveEditor.getText().toString();
                        result.put("cursorOffset", offset);
                        int[] position = lineColumn(text, offset);
                        if (position != null) {
                            result.put("cursorLine", position[0]);
                            result.put("cursorColumn", position[1]);
                        }
                        result.put("cursorSource", "live");
                        liveCursor = true;
                    }
                } catch (Throwable ignored) {
                }
            }
            if (!liveCursor) {
                try {
                    int offset = new net.fusionapp.e.b.b.c(editor).b(currentFile);
                    if (offset >= 0) {
                        result.put("cursorOffset", offset);
                        int[] position = lineColumn(new File(currentFile), offset);
                        if (position != null) {
                            result.put("cursorLine", position[0]);
                            result.put("cursorColumn", position[1]);
                        }
                        result.put("cursorSource", "saved");
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        return result;
    }

    /** Returns the project directory currently open in the resumed EditorActivity, if any. */
    public static File currentProjectDir() {
        Activity activity = McpActivityTracker.getResumedActivity();
        if (!(activity instanceof EditorActivity)) {
            return null;
        }
        try {
            net.fusionapp.e.c.a model = new ViewModelProvider((EditorActivity) activity)
                    .get(net.fusionapp.e.c.a.class);
            g projectInfo = model.c().getValue();
            return projectInfo == null ? null : projectInfo.j();
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Used by page_delete to avoid deleting files under the page that is currently open in the
     * editor. Returns false when the editor is not the resumed activity.
     */
    public static boolean isCurrentEditorPage(File project, String pageName) {
        Activity activity = McpActivityTracker.getResumedActivity();
        if (!(activity instanceof EditorActivity) || project == null || pageName == null) {
            return false;
        }
        EditorActivity editor = (EditorActivity) activity;
        if (!pageName.equals(readStringField(editor, "i"))) {
            return false;
        }
        try {
            net.fusionapp.e.c.a model = new ViewModelProvider(editor)
                    .get(net.fusionapp.e.c.a.class);
            g projectInfo = model.c().getValue();
            if (projectInfo == null || projectInfo.j() == null) {
                return false;
            }
            return projectInfo.j().getCanonicalFile().equals(project.getCanonicalFile());
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static String readStringField(Object target, String name) {
        Object value = readField(target, name);
        return value instanceof String ? (String) value : null;
    }

    private static Object readField(Object target, String name) {
        if (target == null) {
            return null;
        }
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static List<FileBean> readLiveFiles(Object fragment) {
        Object value = readField(fragment, "f2437j");
        return value instanceof List ? (List<FileBean>) value : null;
    }

    private static LuaEditorFragmentEditor findCodeEditor(FragmentManager manager) {
        if (manager == null) {
            return null;
        }
        LuaEditorFragmentEditor fallback = null;
        try {
            List<Fragment> fragments = manager.getFragments();
            for (Fragment fragment : fragments) {
                if (fragment instanceof LuaEditorFragmentEditor) {
                    LuaEditorFragmentEditor candidate = (LuaEditorFragmentEditor) fragment;
                    if (candidate.getView() != null) {
                        if (candidate.isVisible()) {
                            return candidate;
                        }
                        if (fallback == null) {
                            fallback = candidate;
                        }
                    }
                }
                try {
                    LuaEditorFragmentEditor child = findCodeEditor(fragment.getChildFragmentManager());
                    if (child != null && child.isVisible()) {
                        return child;
                    }
                    if (fallback == null) {
                        fallback = child;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return fallback;
    }

    private static int[] lineColumn(File file, int offset) {
        if (file == null || !file.isFile() || file.length() > MAX_CURSOR_FILE_BYTES) {
            return null;
        }
        try {
            return lineColumn(readText(file), offset);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static int[] lineColumn(String text, int offset) {
        if (text == null) {
            return null;
        }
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

    private static String readText(File file) throws IOException {
        try (FileInputStream input = new FileInputStream(file);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString(StandardCharsets.UTF_8.name());
        }
    }
}
