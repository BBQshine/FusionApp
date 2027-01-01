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
}

// 模板的 classes.dex 是引擎的原始字节码（dex2jar 往返会破坏部分类的校验器语义，
// 实测 WindowInsetsCompat$BuilderImpl29 在 Android 15 上 VerifyError）。
// 所以 java 源码集为空，构建完资源后把 engine/classes.dex 直接塞回 APK 并重新签名。
val engineDex = layout.projectDirectory.file("engine/classes.dex")
// The template's real startup code lives in this prebuilt engine DEX, not in
// AGP's module DEX. ArtProfile compilation needs it as a rule-resolution input;
// otherwise every fusion engine class in the generated profile is dropped.
tasks.withType(com.android.build.gradle.internal.tasks.CompileArtProfileTask::class.java)
    .configureEach {
        dexFolders.from(engineDex)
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
    description = "把 engine/classes.dex 与模板模块类合并成单个 classes.dex 并用 debug key 重新签名"
    dependsOn("packageRelease", "compileReleaseJavaWithJavac")
    val apkDir = layout.buildDirectory.dir("outputs/apk/release")
    val engine = engineDex.asFile
    val moduleClassesDir = layout.buildDirectory.dir(
        "intermediates/javac/release/compileReleaseJavaWithJavac/classes"
    )
    val mergedDexDir = layout.buildDirectory.dir("intermediates/templateMergedDex")
    val engineHash = providers.provider { if (engine.exists()) sha256(engine) else "" }
    inputs.file(engineDex)
    inputs.dir(moduleClassesDir)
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
        // classes.dex from the module itself must exist (sanity check that packageRelease is the module APK).
        if (current == null) {
            throw GradleException("template-release.apk has no classes.dex (crash logger missing)")
        }

        // 模块源码（CrashLogger / LuaErrorRecovery）单独编译成的 class，不含 AGP 生成的 R 类，
        // 避免与引擎 dex 里已有的 net.fusionapp.core.R 重名。用 D8 与引擎 dex 合并成单个 dex。
        val classFiles = moduleClassesDir.get().asFile.walkTopDown()
            .filter { it.isFile && it.extension == "class" }
            .toList()
        if (classFiles.isEmpty()) {
            throw GradleException(
                "template module classes not found: ${moduleClassesDir.get().asFile.absolutePath}"
            )
        }
        val dexOut = mergedDexDir.get().asFile
        dexOut.deleteRecursively()
        dexOut.mkdirs()
        // The engine DEX is a prebuilt legacy artifact, so AGP's dependency DEX files
        // are otherwise discarded when classes.dex is replaced. Carry over the small
        // profileinstaller runtime (receiver/installer + startup/tracing helpers) so
        // the embedded Baseline Profile can still be installed on Android < 12 and
        // can be flushed during profile generation.
        val profileRuntimeJars = File(mergedDexDir.get().asFile.parentFile, "profileRuntimeJars")
        profileRuntimeJars.deleteRecursively()
        profileRuntimeJars.mkdirs()
        val profileRuntimeNames = setOf(
            "profileinstaller", "startup-runtime", "concurrent-futures",
            "tracing", "listenablefuture"
        )
        val embeddedProfileJars = mutableListOf<File>()
        configurations.getByName("releaseRuntimeClasspath").files.forEach { artifact ->
            if (artifact.isFile && profileRuntimeNames.any { artifact.name.startsWith("$it-") }) {
                if (artifact.extension == "aar") {
                    val extracted = File(profileRuntimeJars, artifact.nameWithoutExtension + ".jar")
                    ZipFile(artifact).use { aar ->
                        val entry = aar.getEntry("classes.jar")
                            ?: throw GradleException("classes.jar missing in ${artifact.name}")
                        aar.getInputStream(entry).use { input ->
                            extracted.outputStream().buffered().use { output -> input.copyTo(output) }
                        }
                    }
                    embeddedProfileJars.add(extracted)
                } else {
                    embeddedProfileJars.add(artifact)
                }
            }
        }
        // Non-transitive R classes for profileinstaller/startup/tracing are generated
        // by AGP into R.jar. Copy only androidx/** (not net.fusionapp.core.R*, which
        // already exists in the prebuilt engine DEX) into a tiny jar for D8.
        val generatedRJar = layout.buildDirectory.file(
            "intermediates/compile_and_runtime_not_namespaced_r_class_jar/release/" +
                "processReleaseResources/R.jar"
        ).get().asFile
        if (!generatedRJar.isFile) {
            throw GradleException("generated R.jar not found: ${generatedRJar.absolutePath}")
        }
        val runtimeRJar = File(profileRuntimeJars, "profile-runtime-r-classes.jar")
        ZipFile(generatedRJar).use { source ->
            ZipOutputStream(runtimeRJar.outputStream().buffered()).use { output ->
                val rEntries = source.entries()
                while (rEntries.hasMoreElements()) {
                    val rEntry = rEntries.nextElement()
                    if (rEntry.isDirectory || !rEntry.name.startsWith("androidx/")) continue
                    output.putNextEntry(ZipEntry(rEntry.name))
                    source.getInputStream(rEntry).use { it.copyTo(output) }
                    output.closeEntry()
                }
            }
        }
        embeddedProfileJars.add(runtimeRJar)
        if (embeddedProfileJars.isEmpty()) {
            throw GradleException("profileinstaller runtime jars were not resolved")
        }
        val d8Cmd = mutableListOf(
            File(buildTools, "d8.bat").absolutePath,
            "--min-api", "23",
            "--output", dexOut.absolutePath,
            engine.absolutePath
        )
        val hiddenApiJar = rootProject.file("app/libs/hiddenapibypass-6.2.jar")
        if (!hiddenApiJar.isFile) {
            throw GradleException("hiddenapibypass jar not found: ${hiddenApiJar.absolutePath}")
        }
        classFiles.forEach { d8Cmd.add(it.absolutePath) }
        d8Cmd.add(hiddenApiJar.absolutePath)
        embeddedProfileJars.forEach { d8Cmd.add(it.absolutePath) }
        logger.lifecycle("embedded profile runtime jars: " + embeddedProfileJars.joinToString { it.name })
        val d8Proc = ProcessBuilder(d8Cmd).redirectErrorStream(true).start()
        val d8Log = d8Proc.inputStream.bufferedReader().readText()
        if (d8Proc.waitFor() != 0) {
            throw GradleException("d8 merge failed: $d8Log")
        }
        val mergedDex = File(dexOut, "classes.dex")
        if (!mergedDex.exists()) {
            throw GradleException("d8 merge produced no classes.dex: $d8Log")
        }
        val extraDex = dexOut.listFiles { f ->
            f.isFile && f.name.matches(Regex("classes\\d*\\.dex")) && f.name != "classes.dex"
        } ?: emptyArray()
        if (extraDex.isNotEmpty()) {
            throw GradleException(
                "merged template exceeds one dex (65536 method/field refs): " +
                    extraDex.joinToString { it.name }
            )
        }
        val mergedBytes = mergedDex.readBytes()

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
                    // AGP stores resources.arsc uncompressed; a fresh ZipEntry
                    // would otherwise default to DEFLATED and produce the
                    // Android 11+/16 install error -124 (targetSdk 34).
                    // Preserve STORED entries so zipalign below can align them.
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
                out.putNextEntry(ZipEntry("classes.dex"))
                out.write(mergedBytes)
                out.closeEntry()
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
            "merged engine/classes.dex (${engineBytes.size} bytes) + ${classFiles.size} module class " +
                "files -> single classes.dex (${mergedBytes.size} bytes) -> ${outApk.name}"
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
        val mergedDex = layout.buildDirectory.file(
            "intermediates/templateMergedDex/classes.dex"
        ).get().asFile
        if (!mergedDex.exists()) {
            throw GradleException("merged template DEX missing: ${mergedDex.absolutePath}")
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
                out.putNextEntry(ZipEntry("classes.dex"))
                mergedDex.inputStream().use { it.copyTo(out) }
                out.closeEntry()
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
