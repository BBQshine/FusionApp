package net.fusionapp.ui.fragment.tools;

import android.content.Context;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Internal scratch project used by the standalone Tools -> Code editor.
 *
 * <p>It is deliberately kept outside the visible projects directory so it never appears in
 * the project list. Before each run the editor's text becomes pages/main/main.lua and every
 * DEX from the built-in DEX warehouse is materialised in libs/; FusionActivity's normal
 * preview path then exposes them to Lua exactly like a project-local libs folder.</p>
 */
final class CodeEditorWorkspace {

    private static final String WORKSPACE_DIR = "code_editor_workspace";
    /**
     * Normal FusionApp pages start with require "import"; the standalone editor's
     * preview should expose the same basics (import, loadlayout, loadbitmap...)
     * without asking the user to write this boilerplate.
     */
    private static final String RUNTIME_PRELUDE = "require \"import\"\n";
    private static final String APP_JSON = "{"
            + "\"modules\":[],"
            + "\"name\":\"代码编辑器\","
            + "\"packageName\":\"net.fusionapp.codeeditor\","
            + "\"theme\":\"Default_Light.json\","
            + "\"userPermission\":[\"INTERNET\",\"ACCESS_NETWORK_STATE\"],"
            + "\"versionCode\":1,"
            + "\"versionName\":\"1.0.0\""
            + "}";

    private CodeEditorWorkspace() {
    }

    static File getDir(Context context) {
        return new File(context.getFilesDir(), WORKSPACE_DIR);
    }

    static File getMainFile(Context context) {
        return new File(getDir(context), "pages/main/main.lua");
    }

    static File getLibsDir(Context context) {
        return new File(getDir(context), "libs");
    }

    /** Make the built-in DEX repository available without touching the preview main.lua. */
    static void ensureDexLibrary(Context context) throws IOException {
        File libs = getLibsDir(context);
        mkdirs(libs);
        ensureAllDex(context, libs);
    }

    /**
     * Rebuilds the minimal project and refreshes its libs from DEX warehouse.
     * Blocking IO: call from a background thread.
     */
    static void prepare(Context context, String code) throws IOException {
        File dir = getDir(context);
        File page = new File(dir, "pages/main");
        File theme = new File(dir, "theme");
        File images = new File(dir, "images");
        File libs = new File(dir, "libs");
        mkdirs(page);
        mkdirs(theme);
        mkdirs(images);
        mkdirs(libs);

        writeUtf8(new File(dir, "app.json"), APP_JSON);
        copyAsset(context, "project/Default_Light.json",
                new File(theme, "Default_Light.json"));
        writeUtf8(new File(page, "main.lua"),
                RUNTIME_PRELUDE + (code == null ? "" : code));

        ensureAllDex(context, libs);
    }

    private static void ensureAllDex(Context context, File libs) throws IOException {
        List<DexRepository.Entry> entries = DexRepository.loadEntries(context);
        Set<String> expected = new HashSet<>();
        List<String> missing = new ArrayList<>();
        for (DexRepository.Entry entry : entries) {
            expected.add(entry.name);
            File target = new File(libs, entry.name);
            if (!target.isFile() || target.length() != entry.size) {
                missing.add(entry.name);
            }
        }

        File[] existing = libs.listFiles();
        if (existing != null) {
            for (File file : existing) {
                if (file.isFile() && !expected.contains(file.getName())) {
                    //noinspection ResultOfMethodCallIgnored
                    file.delete();
                }
            }
        }
        if (missing.isEmpty()) {
            return;
        }

        DexRepository.Result result = DexRepository.add(context, getDir(context), missing);
        if (result.failed > 0) {
            throw new IOException("DEX copy failed: " + result.failedNames);
        }
        for (DexRepository.Entry entry : entries) {
            File target = new File(libs, entry.name);
            if (!target.isFile() || target.length() != entry.size) {
                throw new IOException("DEX not ready: " + entry.name);
            }
        }
    }

    private static void mkdirs(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("cannot create workspace directory: " + dir);
        }
    }

    private static void writeUtf8(File file, String text) throws IOException {
        try (FileOutputStream out = new FileOutputStream(file, false)) {
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static void copyAsset(Context context, String assetPath, File target)
            throws IOException {
        try (InputStream in = context.getAssets().open(assetPath);
             ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int count;
            while ((count = in.read(buffer)) != -1) {
                bytes.write(buffer, 0, count);
            }
            try (FileOutputStream out = new FileOutputStream(target, false)) {
                out.write(bytes.toByteArray());
            }
        } catch (IOException error) {
            throw new IOException("cannot copy " + assetPath + ": " + error.getMessage(), error);
        }
    }
}
