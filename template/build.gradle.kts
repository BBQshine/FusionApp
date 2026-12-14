import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    id("com.android.application")
}

android {
    namespace = "net.fusionapp.core"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.fusionapp.core"
        minSdk = 23
        targetSdk = 28
        versionCode = 10330
        versionName = "1.0"
        ndk {
            abiFilters += "arm64-v8a"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        buildConfig = false
    }

    // 模板里的资源要按原模板 public.xml 的 ID 重新生成，保证运行期按 ID 找资源不串。
    androidResources {
        noCompress += listOf("lua", "luac", "zip", "apk", "so")
        additionalParameters += listOf(
            "--stable-ids",
            file("stable-ids.txt").absolutePath
        )
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

// 模板的 classes.dex 是引擎的原始字节码（dex2jar 往返会破坏部分类的校验器语义，
// 实测 WindowInsetsCompat$BuilderImpl29 在 Android 15 上 VerifyError）。
// 所以 java 源码集为空，构建完资源后把 engine/classes.dex 直接塞回 APK 并重新签名。
val engineDex = layout.projectDirectory.file("engine/classes.dex")
val buildTools = File(android.sdkDirectory, "build-tools/35.0.0")
val zipalign = File(buildTools, "zipalign.exe")
val apksigner = File(buildTools, "apksigner.bat")
val debugKeystore = File(System.getProperty("user.home"), ".android/debug.keystore")

fun sha256(file: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buf = ByteArray(1 shl 16)
        while (true) {
            val n = input.read(buf)
            if (n <= 0) break
            md.update(buf, 0, n)
        }
    }
    return md.digest().joinToString("") { "%02x".format(it) }
}

val injectEngineDex = tasks.register("injectEngineDex") {
    group = "build"
    description = "把 engine/classes.dex 塞回 release APK 并用 debug key 重新签名"
    dependsOn("packageRelease")
    val apkDir = layout.buildDirectory.dir("outputs/apk/release")
    val engine = engineDex.asFile
    val engineHash = providers.provider { if (engine.exists()) sha256(engine) else "" }
    inputs.file(engineDex)
    outputs.upToDateWhen { false }

    doLast {
        // input: raw AGP output, never overwritten.  output: injected copy, used as assets/app.apk.
        val srcApk = apkDir.get().file("template-release.apk").asFile
        val outApk = apkDir.get().file("template-release-injected.apk").asFile
        if (!srcApk.exists()) return@doLast
        outApk.delete()
        val engineBytes = engine.readBytes()
        val current = runCatching {
            ZipFile(srcApk).use { zip ->
                zip.getEntry("classes.dex")?.let { zip.getInputStream(it).readBytes() }
            }
        }.getOrNull()
        if (current != null && current.contentEquals(engineBytes)) {
            // Should never happen: packageRelease must produce the module dex.  Fail loudly instead of
            // silently dropping classes2.dex (the old in-place implementation did exactly that).
            throw GradleException(
                "template-release.apk already contains engine/classes.dex; run `gradlew :template:clean` " +
                    "to regenerate the module APK"
            )
        }
        // classes.dex from the module itself: the crash logger that the engine dex calls into.
        if (current == null) {
            throw GradleException("template-release.apk has no classes.dex (crash logger missing)")
        }
        val moduleDex = current

        val tmp = File(srcApk.parentFile, "template-release.unsigned.apk")
        ZipFile(srcApk).use { src ->
            ZipOutputStream(tmp.outputStream().buffered()).use { out ->
                val entries = src.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    if (name.matches(Regex("classes\\d*\\.dex"))) continue
                    if (name.startsWith("META-INF/") && name.endsWith(".SF") ||
                        name.startsWith("META-INF/") && name.endsWith(".RSA") ||
                        name.startsWith("META-INF/") && name.endsWith(".DSA") ||
                        name.startsWith("META-INF/") && name.endsWith(".EC") ||
                        name == "META-INF/MANIFEST.MF"
                    ) continue
                    val copy = ZipEntry(name)
                    copy.time = entry.time
                    out.putNextEntry(copy)
                    src.getInputStream(entry).use { it.copyTo(out) }
                    out.closeEntry()
                }
                out.putNextEntry(ZipEntry("classes.dex"))
                out.write(engineBytes)
                out.closeEntry()
                if (moduleDex != null) {
                    out.putNextEntry(ZipEntry("classes2.dex"))
                    out.write(moduleDex)
                    out.closeEntry()
                }
            }
        }

        val aligned = File(srcApk.parentFile, "template-release.aligned.apk")
        aligned.delete()
        val alignProc = ProcessBuilder(zipalign.absolutePath, "-f", "4", tmp.absolutePath, aligned.absolutePath)
            .redirectErrorStream(true).start()
        val alignOut = alignProc.inputStream.bufferedReader().readText()
        if (alignProc.waitFor() != 0) {
            throw GradleException("zipalign failed: $alignOut")
        }

        val signProc = ProcessBuilder(
            apksigner.absolutePath, "sign",
            "--ks", debugKeystore.absolutePath,
            "--ks-pass", "pass:android",
            "--key-pass", "pass:android",
            "--v1-signing-enabled", "true",
            "--v2-signing-enabled", "true",
            "--v3-signing-enabled", "false",
            "--out", outApk.absolutePath, aligned.absolutePath
        ).redirectErrorStream(true).start()
        val signOut = signProc.inputStream.bufferedReader().readText()
        if (signProc.waitFor() != 0) {
            throw GradleException("apksigner failed: $signOut")
        }

        tmp.delete()
        aligned.delete()
        logger.lifecycle(
            "injected engine/classes.dex (${engineBytes.size} bytes) + module classes2.dex " +
                "(${moduleDex.size} bytes) -> ${outApk.name}"
        )
    }
}

tasks.matching { it.name == "packageRelease" }.configureEach {
    finalizedBy(injectEngineDex)
}
