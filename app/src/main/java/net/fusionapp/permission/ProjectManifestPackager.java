package net.fusionapp.permission;

import android.util.Log;

import com.reandroid.apk.ApkModule;
import com.reandroid.apk.xmlencoder.XMLEncodeSource;
import com.reandroid.arsc.chunk.PackageBlock;
import com.reandroid.arsc.chunk.TableBlock;
import com.reandroid.xml.source.XMLFileParserSource;

import net.fusionapp.project.g;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Compiles the project's editable AndroidManifest.xml preset into the binary Android
 * manifest placed in the generated APK.
 *
 * <p>ARSCLib resolves android:* attributes through its bundled framework table and
 * resolves @style/@drawable/@xml references against the template APK's resources.arsc,
 * so edited components and attributes are compiled rather than merged by name.</p>
 */
public final class ProjectManifestPackager {

    private static final String TAG = "FusionBuild";
    private static final int TEMPLATE_FRAMEWORK_VERSION = 35;
    private static final String ERROR_ACTIVITY_NAME = "net.fusionapp.crash.ErrorActivity";
    private static final String PAGE_ENTRY_ACTIVITY_NAME = "net.fusionapp.core.PageEntryActivity";
    private static final String ERROR_ACTIVITY_DECLARATION =
            "        <activity\n"
            + "            android:name=\"" + ERROR_ACTIVITY_NAME + "\"\n"
            + "            android:excludeFromRecents=\"true\"\n"
            + "            android:exported=\"false\"\n"
            + "            android:launchMode=\"singleTask\"\n"
            + "            android:process=\":crash\"\n"
            + "            android:theme=\"@style/ErrorTheme\" />\n";
    private static final String PAGE_ENTRY_ACTIVITY_DECLARATION =
            "        <activity\n"
            + "            android:name=\"" + PAGE_ENTRY_ACTIVITY_NAME + "\"\n"
            + "            android:excludeFromRecents=\"true\"\n"
            + "            android:exported=\"false\"\n"
            + "            android:noHistory=\"true\"\n"
            + "            android:theme=\"@android:style/Theme.Translucent.NoTitleBar\" />\n";
    private static final String STARTUP_PROVIDER_NAME =
            "androidx.startup.InitializationProvider";
    private static final String STARTUP_PROVIDER_DECLARATION_TEMPLATE =
            "        <provider\n"
            + "            android:name=\"androidx.startup.InitializationProvider\"\n"
            + "            android:authorities=\"%s.androidx-startup\"\n"
            + "            android:exported=\"false\">\n"
            + "            <meta-data\n"
            + "                android:name=\"androidx.emoji2.text.EmojiCompatInitializer\"\n"
            + "                android:value=\"androidx.startup\" />\n"
            + "            <meta-data\n"
            + "                android:name=\"androidx.lifecycle.ProcessLifecycleInitializer\"\n"
            + "                android:value=\"androidx.startup\" />\n"
            + "            <meta-data\n"
            + "                android:name=\"androidx.profileinstaller.ProfileInstallerInitializer\"\n"
            + "                android:value=\"androidx.startup\" />\n"
            + "        </provider>\n";

    private ProjectManifestPackager() {
    }

    /**
     * Called from ProjectBuilder.f(File), where the argument is the extracted template's
     * binary AndroidManifest.xml in the build_temp directory.
     */
    public static void compileForPackaging(g projectInfo, File targetManifest) {
        if (projectInfo == null || targetManifest == null) {
            throw new IllegalStateException("打包清单参数为空");
        }
        File projectDir = projectInfo.j();
        if (projectDir == null) {
            throw new IllegalStateException("无法读取项目目录");
        }
        PermissionXml.ensure(projectDir);
        File source = PermissionXml.fileFor(projectDir);
        if (!source.isFile()) {
            throw new IllegalStateException("项目缺少 AndroidManifest.xml");
        }
        String sourceText = PermissionXml.read(source);
        PermissionXml.ValidationResult check = PermissionXml.validate(sourceText);
        if (!check.valid) {
            String reason = check.message + (check.line > 0 ? "（第 " + check.line + " 行）" : "");
            throw new IllegalStateException("AndroidManifest.xml 校验失败：" + reason);
        }

        // Projects created before the template crash page existed keep an older
        // copy of the manifest preset in their own directory. Inject the
        // template-owned crash activity into the compiled copy so every
        // packaged app can launch ErrorActivity without editing user projects.
        sourceText = ensureCrashActivity(sourceText);
        sourceText = ensurePageEntryActivity(sourceText);
        sourceText = ensureStartupProvider(sourceText);

        File resources = new File(targetManifest.getParentFile(), "resources.arsc");
        if (!resources.isFile()) {
            throw new IllegalStateException("模板缺少 resources.arsc，无法编译 AndroidManifest.xml");
        }

        // ARSCLib 1.4.0's text XML encoder emits an invalid AXML chunk tree for comments.
        // Comments are editor-only anyway, so compile a comment-free copy while keeping the
        // project's original AndroidManifest.xml (including all comments) untouched.
        File encodingSource = new File(targetManifest.getParentFile(),
                "AndroidManifest.xml.encoding-source");
        byte[] binary;
        try (ApkModule module = new ApkModule()) {
            TableBlock table = new TableBlock();
            table.readBytes(resources);
            module.setTableBlock(table);
            module.initializeAndroidFramework(table,
                    Integer.valueOf(TEMPLATE_FRAMEWORK_VERSION));
            PackageBlock packageBlock = table.pickOne();
            if (packageBlock == null) {
                throw new IOException("模板 resources.arsc 中没有包数据");
            }
            String commentFree = sourceText.replaceAll("(?s)<!--.*?-->", "");
            try (FileOutputStream out = new FileOutputStream(encodingSource)) {
                out.write(commentFree.getBytes(StandardCharsets.UTF_8));
            }
            XMLEncodeSource encoder = new XMLEncodeSource(packageBlock,
                    new XMLFileParserSource(PermissionXml.FILE_NAME, encodingSource));
            binary = encoder.getBytes();
        } catch (Throwable t) {
            //noinspection ResultOfMethodCallIgnored
            encodingSource.delete();
            throw new IllegalStateException("AndroidManifest.xml 编译失败："
                    + messageOf(t), t);
        }
        //noinspection ResultOfMethodCallIgnored
        encodingSource.delete();
        if (binary == null || binary.length == 0) {
            throw new IllegalStateException("AndroidManifest.xml 编译结果为空");
        }

        File compiled = new File(targetManifest.getParentFile(),
                "AndroidManifest.xml.compiling");
        try {
            try (FileOutputStream out = new FileOutputStream(compiled)) {
                out.write(binary);
                out.flush();
            }
            if (targetManifest.exists() && !targetManifest.delete()) {
                throw new IOException("无法替换模板清单: " + targetManifest);
            }
            if (!compiled.renameTo(targetManifest)) {
                throw new IOException("无法写入编译后的清单: " + targetManifest);
            }
        } catch (IOException e) {
            //noinspection ResultOfMethodCallIgnored
            compiled.delete();
            throw new IllegalStateException("写入编译后的 AndroidManifest.xml 失败："
                    + e.getMessage(), e);
        }
        Log.i(TAG, "AndroidManifest.xml compiled from project preset, "
                + binary.length + " bytes");
        net.fusionapp.project.ProjectBuildEvents.log("AndroidManifest.xml 编译完成："
                + binary.length + " 字节");
    }

    /**
     * Adds the template's isolated crash-screen component to the manifest that
     * is compiled into the APK. The project's own AndroidManifest.xml is left
     * untouched; newer manifests may already contain the declaration.
     */
    public static String ensureCrashActivity(String manifest) {
        if (manifest == null || manifest.contains(ERROR_ACTIVITY_NAME)) {
            return manifest;
        }
        int close = manifest.lastIndexOf("</application>");
        if (close < 0) {
            throw new IllegalStateException("AndroidManifest.xml 缺少 application 结束标签");
        }
        return manifest.substring(0, close) + ERROR_ACTIVITY_DECLARATION
                + manifest.substring(close);
    }

    /**
     * Adds the template's transparent page-entry trampoline so project
     * activity-alias declarations can map launcher icons directly to Lua pages.
     */
    public static String ensurePageEntryActivity(String manifest) {
        // Do not mistake an activity-alias targetActivity reference for the
        // actual <activity android:name="..."> declaration.
        if (manifest == null
                || manifest.contains("android:name=\"" + PAGE_ENTRY_ACTIVITY_NAME + "\"")
                || manifest.contains("android:name='" + PAGE_ENTRY_ACTIVITY_NAME + "'")) {
            return manifest;
        }
        int close = manifest.lastIndexOf("</application>");
        if (close < 0) {
            throw new IllegalStateException("AndroidManifest.xml 缺少 application 结束标签");
        }
        // PackageManager requires an activity-alias to be declared after its
        // target activity. Inject at the start of <application> so the target
        // precedes every user alias (and never matches "<activity-alias" in
        // a commented-out manifest example).
        int application = manifest.indexOf("<application");
        int insert = application < 0 ? -1 : manifest.indexOf('>', application) + 1;
        if (insert <= 0 || insert > close) {
            throw new IllegalStateException("AndroidManifest.xml 缺少有效的 application 标签");
        }
        return manifest.substring(0, insert) + PAGE_ENTRY_ACTIVITY_DECLARATION
                + manifest.substring(insert);
    }

    /**
     * Adds androidx.startup's InitializationProvider to older project manifests.
     * The T2 Material 3 runtime initializes ProcessLifecycleOwner, EmojiCompat and
     * ProfileInstaller through App Startup; projects created before T2 only carry
     * the legacy ProcessLifecycleOwnerInitializer provider, which the template now
     * provides as a compatibility shim. Like the other template-owned components
     * this is injected into the compiled copy, leaving the project file untouched.
     */
    public static String ensureStartupProvider(String manifest) {
        if (manifest == null || manifest.contains(STARTUP_PROVIDER_NAME)) {
            return manifest;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\bpackage\\s*=\\s*[\"']([^\"']+)[\"']")
                .matcher(manifest);
        if (!matcher.find()) {
            throw new IllegalStateException(
                    "AndroidManifest.xml 缺少 package 属性，无法注入 InitializationProvider");
        }
        String authority = matcher.group(1).trim() + ".androidx-startup";
        String declaration = String.format(STARTUP_PROVIDER_DECLARATION_TEMPLATE, authority);
        int application = manifest.indexOf("<application");
        int close = manifest.lastIndexOf("</application>");
        int insert = application < 0 ? -1 : manifest.indexOf('>', application) + 1;
        if (insert <= 0 || insert > close) {
            throw new IllegalStateException("AndroidManifest.xml 缺少有效的 application 标签");
        }
        // Insert as the first component so InitializationProvider runs before
        // any legacy ProcessLifecycleOwnerInitializer provider.
        return manifest.substring(0, insert) + declaration + manifest.substring(insert);
    }

    private static String messageOf(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return error.getClass().getSimpleName();
        }
        return message;
    }
}
