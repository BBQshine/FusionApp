import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

plugins {
    id("com.android.application")
    id("androidx.baselineprofile")
}

android {
    namespace = "net.fusionapp.core"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.fusionapp.core"
        minSdk = 23
        targetSdk = 34
        versionCode = 10330
        versionName = "1.0"
        ndk {
            abiFilters += "arm64-v8a"
            abiFilters += "armeabi-v7a"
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
        // 只保留默认（英文）、英文与中文资源；其余 locale 的 values-* 不再进入模板 APK，
        // 减少 resources.arsc 体积（该表必须 STORED，是 APK 中最大的不可压缩项）。
        localeFilters += listOf("en", "zh", "zh-rCN", "zh-rHK", "zh-rTW")
        // native 库不再强制 STORED：配合下方 useLegacyPackaging=true 压缩打包并在安装时解压，
        // 模板 APK 体积可减少约 0.8MB；assets 中项目自带的 zip/apk 等仍保持不压缩。
        noCompress += listOf("lua", "luac", "zip", "apk")
        additionalParameters += listOf(
            "--stable-ids",
            file("stable-ids.txt").absolutePath
        )
    }

    packaging {
        jniLibs {
            // 压缩后的 .so 在安装时解压（Manifest 已有 extractNativeLibs=true），
            // 不依赖运行时 mmap 未压缩库，保持与原有 Android 6+ / 16KB 设备兼容。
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

dependencies {
    // targetSdk 34 的隐藏 API 豁免（与 IDE 同一份库）；D8 合并时还会把该 jar
    // 的 class 一起放进模板 classes.dex。
    implementation(files(rootProject.file("app/libs/hiddenapibypass-6.2.jar")))
    // T2: real Material 3 runtime/resources for the generated application.
    implementation("com.google.android.material:material:1.13.0") {
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
        exclude(group = "androidx.collection")
    }
    implementation(files(rootProject.file("app/libs/kotlin-stdlib-2.2.21.jar")))
    implementation(files(rootProject.file("app/libs/collection-1.5.0.jar")))
    // Already present at runtime through emoji2's runtimeOnly dependency; make
    // it a direct compile dependency for the legacy provider compatibility shim
    // (androidx.lifecycle.ProcessLifecycleOwnerInitializer).
    implementation("androidx.lifecycle:lifecycle-process:2.6.2")
    // Already contained in guava-31.1-android.jar on the IDE side; the template
    // does not package guava itself, so add the single-class artifact.
    implementation("com.google.guava:listenablefuture:1.0")
}

configurations.configureEach {
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
}

// T2 keeps the legacy engine's own core/Lua bytecode (it already contains the
// FusionActivity / WelcomeActivity / Lua runtime stack) and replaces only the
// old Material/AppCompat/Core library classes with the new Material 3 closure.

// 模板的 classes.dex 是引擎的原始字节码（dex2jar 往返会破坏部分类的校验器语义，
// 实测 WindowInsetsCompat$BuilderImpl29 在 Android 15 上 VerifyError）。
// 所以 java 源码集为空，构建完资源后把 engine/classes.dex 直接塞回 APK 并重新签名。
val engineDex = layout.projectDirectory.file("engine/classes.dex")
val filteredEngineDex = layout.projectDirectory.file("engine/classes-filtered.dex")
// The template's real startup code lives in this prebuilt engine DEX, not in
// AGP's module DEX. ArtProfile compilation needs it as a rule-resolution input;
// otherwise every fusion engine class in the generated profile is dropped.
tasks.withType(com.android.build.gradle.internal.tasks.CompileArtProfileTask::class.java)
    .configureEach {
        dexFolders.from(filteredEngineDex)
    }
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
    description = "Merge filtered legacy engine DEX with AGP Material 3 DEX files and re-sign"
    dependsOn("packageRelease", "compileReleaseJavaWithJavac")
    val apkDir = layout.buildDirectory.dir("outputs/apk/release")
    val filteredEngine = filteredEngineDex.asFile
    val mergedDexDir = layout.buildDirectory.dir("intermediates/templateMergedDex")
    inputs.file(filteredEngineDex)
    outputs.upToDateWhen { false }

    doLast {
        val srcApk = apkDir.get().file("template-release.apk").asFile
        val outApk = apkDir.get().file("template-release-injected.apk").asFile
        if (!srcApk.exists()) return@doLast
        outApk.delete()
        if (!filteredEngine.isFile) {
            throw GradleException("filtered engine DEX missing: ${filteredEngine.absolutePath}")
        }
        val dexOut = mergedDexDir.get().asFile
        dexOut.deleteRecursively()
        dexOut.mkdirs()
        val agpDexDir = File(mergedDexDir.get().asFile.parentFile, "agpDex")
        agpDexDir.deleteRecursively()
        agpDexDir.mkdirs()
        val agpDexFiles = mutableListOf<File>()
        ZipFile(srcApk).use { zip ->
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                if (!entry.isDirectory && entry.name.matches(Regex("classes\\d*\\.dex"))) {
                    val f = File(agpDexDir, entry.name)
                    zip.getInputStream(entry).use { input ->
                        f.outputStream().buffered().use { output -> input.copyTo(output) }
                    }
                    agpDexFiles.add(f)
                }
            }
        }
        if (agpDexFiles.isEmpty()) {
            throw GradleException("template-release.apk has no AGP dex files")
        }
        val d8Cmd = mutableListOf(
            File(buildTools, "d8.bat").absolutePath,
            "--min-api", "23",
            "--output", dexOut.absolutePath,
            filteredEngine.absolutePath
        )
        agpDexFiles.forEach { d8Cmd.add(it.absolutePath) }
        val d8Proc = ProcessBuilder(d8Cmd).redirectErrorStream(true).start()
        val d8Log = d8Proc.inputStream.bufferedReader().readText()
        if (d8Proc.waitFor() != 0) {
            throw GradleException("d8 merge failed: $d8Log")
        }
        fun dexIndex(name: String): Int {
            if (name == "classes.dex") return 1
            return Regex("classes(\\d+)\\.dex").find(name)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        }
        val mergedDexes = dexOut.listFiles { f ->
            f.isFile && f.name.matches(Regex("classes\\d*\\.dex"))
        }?.sortedBy { dexIndex(it.name) } ?: emptyList()
        if (mergedDexes.isEmpty()) {
            throw GradleException("d8 merge produced no dex files: $d8Log")
        }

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
                    if (entry.method == ZipEntry.STORED) {
                        copy.method = ZipEntry.STORED
                        copy.size = entry.size
                        copy.compressedSize = entry.compressedSize
                        copy.crc = entry.crc
                    }
                    out.putNextEntry(copy)
                    src.getInputStream(entry).use { it.copyTo(out) }
                    out.closeEntry()
                }
                mergedDexes.forEach { dex ->
                    out.putNextEntry(ZipEntry(dex.name))
                    dex.inputStream().use { it.copyTo(out) }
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
            "merged filtered engine (${filteredEngine.length()} bytes) + ${agpDexFiles.size} AGP dex " +
                "-> ${mergedDexes.size} dex (${mergedDexes.sumOf { it.length() }} bytes) -> ${outApk.name}"
        )
    }
}

tasks.matching { it.name == "packageRelease" }.configureEach {
    finalizedBy(injectEngineDex)
}

// The Baseline Profile producer builds the synthetic `nonMinifiedRelease` variant.
// Like release, its raw AGP APK only has the small crash module DEX. Put the merged
// engine + profileinstaller DEX back in-place (keeping the plugin-added profileable
// manifest flag) so Macrobenchmark can actually launch and capture the template.
val injectEngineDexNonMinifiedRelease = tasks.register("injectEngineDexNonMinifiedRelease") {
    group = "build"
    description = "Replace nonMinifiedRelease DEX with the engine + profileinstaller DEX for profile capture"
    // Must run after the raw synthetic APK is packaged and BEFORE the connected
    // instrumentation task installs it. A finalizedBy would run too late here.
    // mergedDex is produced by injectEngineDex (which itself is finalized by
    // packageRelease while the baseline-profile graph runs).
    dependsOn("packageNonMinifiedRelease")
    val rawApk = layout.buildDirectory.file(
        "outputs/apk/nonMinifiedRelease/template-nonMinifiedRelease.apk"
    ).get().asFile
    val workDir = layout.buildDirectory.dir(
        "intermediates/templateNonMinifiedInjected"
    ).get().asFile
    outputs.upToDateWhen { false }

    doLast {
        if (!rawApk.exists()) return@doLast
        val mergedDexDir = layout.buildDirectory.dir("intermediates/templateMergedDex").get().asFile
        val mergedDexes = mergedDexDir.listFiles { f ->
            f.isFile && f.name.matches(Regex("classes\\d*\\.dex"))
        }?.sortedBy { if (it.name == "classes.dex") 0 else 1 +
            (Regex("classes(\\d+)\\.dex").find(it.name)?.groupValues?.get(1)?.toIntOrNull() ?: 0) }
            ?: emptyList()
        if (mergedDexes.isEmpty()) {
            throw GradleException("merged template DEX missing: ${mergedDexDir.absolutePath}")
        }
        workDir.deleteRecursively()
        workDir.mkdirs()
        val unsigned = File(workDir, "template-nonMinifiedRelease.unsigned.apk")
        ZipFile(rawApk).use { src ->
            ZipOutputStream(unsigned.outputStream().buffered()).use { out ->
                val entries = src.entries()
                while (entries.hasMoreElements()) {
                    val entry = entries.nextElement()
                    val name = entry.name
                    if (name.matches(Regex("classes\\d*\\.dex"))) continue
                    if (name.startsWith("META-INF/") &&
                        (name.endsWith(".SF") || name.endsWith(".RSA") ||
                            name.endsWith(".DSA") || name.endsWith(".EC") ||
                            name == "META-INF/MANIFEST.MF")
                    ) continue
                    val copy = ZipEntry(name)
                    copy.time = entry.time
                    if (entry.method == ZipEntry.STORED) {
                        copy.method = ZipEntry.STORED
                        copy.size = entry.size
                        copy.compressedSize = entry.compressedSize
                        copy.crc = entry.crc
                    }
                    out.putNextEntry(copy)
                    src.getInputStream(entry).use { it.copyTo(out) }
                    out.closeEntry()
                }
                mergedDexes.forEach { dex ->
                    out.putNextEntry(ZipEntry(dex.name))
                    dex.inputStream().use { it.copyTo(out) }
                    out.closeEntry()
                }
            }
        }
        val aligned = File(workDir, "template-nonMinifiedRelease.aligned.apk")
        val alignProc = ProcessBuilder(
            zipalign.absolutePath, "-f", "4", unsigned.absolutePath, aligned.absolutePath
        ).redirectErrorStream(true).start()
        val alignOut = alignProc.inputStream.bufferedReader().readText()
        if (alignProc.waitFor() != 0) throw GradleException("zipalign failed: $alignOut")
        val signProc = ProcessBuilder(
            apksigner.absolutePath, "sign",
            "--ks", debugKeystore.absolutePath,
            "--ks-pass", "pass:android",
            "--key-pass", "pass:android",
            "--v1-signing-enabled", "true",
            "--v2-signing-enabled", "true",
            "--v3-signing-enabled", "false",
            "--out", rawApk.absolutePath, aligned.absolutePath
        ).redirectErrorStream(true).start()
        val signOut = signProc.inputStream.bufferedReader().readText()
        if (signProc.waitFor() != 0) throw GradleException("apksigner failed: $signOut")
        logger.lifecycle("injected engine DEX into ${rawApk.name} for Baseline Profile capture")
    }
}

tasks.matching { it.name == "connectedNonMinifiedReleaseAndroidTest" }.configureEach {
    dependsOn(injectEngineDexNonMinifiedRelease)
}

// Startup Baseline Profile produced by :templatebaselineprofile.
dependencies {
    baselineProfile(project(":templatebaselineprofile"))
    // Installer support for the template's embedded Baseline Profile.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1") {
        // The embedded engine already contains androidx.annotation; its Kotlin
        // transitive metadata would bloat the single-DEX template and is not used
        // by profileinstaller's Java runtime classes.
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
        exclude(group = "androidx.annotation")
    }
}

// Share the embedded engine startup profile across all template build variants.
baselineProfile {
    mergeIntoMain = true
}

// Make the shared generated profile visible to every template variant as well.
android.sourceSets.getByName("main").baselineProfiles
    .srcDir("src/main/generated/baselineProfiles")

// Only the Baseline Profile capture variant carries a representative sample
// project (app.json / theme / pages/main/main.lua). Without it FusionActivity
// stops right after WelcomeActivity and the generated profile never covers the
// real Lua startup path (ConfigJsonBase64, StorageLoader, LuaState, loadlayout
// and the view tree). The release template stays project-less.
android.sourceSets.maybeCreate("nonMinifiedRelease").assets
    .srcDir(layout.projectDirectory.dir("src/templateProfile/assets"))
