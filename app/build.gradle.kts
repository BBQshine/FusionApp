import java.util.Properties

plugins {
    id("com.android.application")
    id("androidx.baselineprofile")
}

android {
    namespace = "net.fusionapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.fusionapp"
        minSdk = 23
        targetSdk = 34
        versionCode = 60
        versionName = "3.0.0"
        multiDexEnabled = true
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
        buildConfig = true
    }

    // 原包是 R8 处理过的，jar 字节码里的 R 常量是烧死的数值；用原包 public.xml
    // 生成 --stable-ids，把重编后的资源 ID 强制对齐回原包，否则 findViewById 会错位。
    androidResources {
        noCompress += listOf("lua", "luac", "zip", "apk", "so")
        additionalParameters += listOf(
            "--stable-ids",
            rootProject.file("tools/stable-ids.txt").absolutePath
        )
    }

    // 16KB page size 对齐（Android 15+ 16KB 设备）；对老设备无副作用
    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += listOf(
                "META-INF/*.kotlin_module",
                "META-INF/*.version",
                "kotlin/**",
                "DebugProbesKt.bin"
            )
        }
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}

dependencies {
    // dex2jar 导出的全量字节码：jar 提供本工程没有源码编译的类。
    // 注意：jar 里已含 androidx/material/google 等第三方类，不能再引 Maven 依赖，
    // 否则 duplicate class。sora-editor 需要的新版本类已由 tools/rebuild_jar.py 在重建 jar 时剥离。
    implementation(files("libs/fusionapp-libs.jar"))
    // Official Android APK signing library: used by the on-device builder to produce
    // a proper v1 + v2 signed APK and to preserve UTF-8 ZIP entry names.
    implementation(files("libs/apksig-8.13.2.jar"))
    // sora-editor：保留 AAR 形式，才能合并它的 res 并生成 io.github.rosemoe.sora.R
    implementation(files("libs/editor-0.24.4.aar"))
    implementation(files("libs/kotlin-stdlib-2.2.21.jar"))
    implementation(files("libs/collection-1.5.0.jar"))
    // SoraEditor 的 HTML 等语言模块运行时使用 ANTLR4，例如
    // io.github.rosemoe.editor.langs.html.HTMLAnalyzer 会解析
    // org.antlr.v4.runtime.CharStreams。项目 libs 的 LuaDexClassLoader 以 IDE 的
    // app classloader 为父，IDE 内置该 runtime 后预览不再因缺类杀死进程。
    implementation(files("libs/antlr4-runtime-4.9.1.jar"))
    // Non-SDK API reflection compatibility for targetSdk 34 (luajava.bindClass/
    // new/override on legacy framework classes). Vendored from
    // org.lsposed.hiddenapibypass:hiddenapibypass:6.2 (Apache-2.0).
    implementation(files("libs/hiddenapibypass-6.2.jar"))
    // On-device DEX merge for packaging (DEX migration setting). Standalone
    // repackaging of AOSP dx's DexMerger (Apache-2.0), runs in the IDE app.
    implementation(files("libs/dalvik-dx-16.0.1.jar"))
    // On-device DEX redistribution ("DEX 重新划分"): smali-dexlib2 (BSD-3-Clause)
    // pools every class of the root classes*.dex and rewrites them into the minimum
    // number of DEX files (max 65536 entries per 16-bit index pool). Guava
    // (Apache-2.0) is its only runtime dependency.
    implementation(files("libs/smali-dexlib2-3.0.9.jar"))
    implementation(files("libs/guava-31.1-android.jar"))
    // Compiles a project's editable AndroidManifest.xml text into binary AXML for packaging.
    // ARSCLib uses the template APK's own resources.arsc and its bundled Android framework
    // tables to resolve android:* attributes and @drawable/@style/@xml references on-device.
    implementation(files("libs/ARSCLib-1.4.0.jar"))
    // Material Design 3 runtime. The vendored fusionapp-libs.jar is rebuilt by
    // tools/rebuild_jar.py to strip the old library packages and their R classes.
    implementation("com.google.android.material:material:1.13.0") {
        // This project vendors its own newer Kotlin stdlib and collection jar.
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
        exclude(group = "androidx.collection")
    }
}

// guava-31.1-android already contains com.google.common.util.concurrent.ListenableFuture.
// A transitive androidx dependency still pulls the old standalone listenablefuture-1.0,
// which would make checkDebugDuplicateClasses fail on that same class.
configurations.configureEach {
    exclude(group = "com.google.guava", module = "listenablefuture")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk7")
    exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-jdk8")
}

tasks.register("printDebugRuntimeClasspath") {
    group = "help"
    description = "Print every module coordinate and file on debugRuntimeClasspath"
    doLast {
        configurations.getByName("debugRuntimeClasspath").incoming.artifacts.artifacts
            .sortedBy { it.id.componentIdentifier.displayName + ":" + it.file.name }
            .forEach { artifact ->
                val id = artifact.id.componentIdentifier
                logger.lifecycle("CLASSPATH ${id.displayName} -> ${artifact.file.absolutePath}")
            }
    }
}

// ---------------------------------------------------------------------------
// 打包模板：先构建 :template 的 release 包，再把它复制成 assets/app.apk。
// 这样每次构建 IDE 都会带上最新的 FusionCore 模板（WelcomeActivity/FusionActivity 等）。
// ---------------------------------------------------------------------------
val templateReleaseApk = rootProject.layout.projectDirectory
    .dir("template/build/outputs/apk/release")
    .file("template-release-injected.apk")

// 模板不进源码目录：每次构建时先构建 :template，再把注入后的模板放进这个生成目录，
// 由 AGP 作为额外的 assets 源目录合并进 IDE。
// 这样 app/src/main/assets 里不再需要长期保存 app.apk，也不会出现“提交了旧模板”的问题。
val generatedTemplateAssets = layout.buildDirectory.dir("generated/templateAssets")
android.sourceSets.getByName("main").assets.srcDir(generatedTemplateAssets)

val syncCoreTemplate by tasks.registering {
    group = "build"
    description = "Build :template release and put it into generated assets (app.apk)"
    // injectEngineDex 自己依赖 :template:packageRelease，并且设了 outputs.upToDateWhen(false)，
    // 直接依赖它即可保证先产出 template-release-injected.apk；不要再依赖 assembleRelease
    // （它在 parallel 构建里可能先于 finalizer 完成，导致 sync 抢跑找不到注入产物）。
    dependsOn(":template:injectEngineDex")

    val source = templateReleaseApk.asFile
    val outDir = generatedTemplateAssets.get().asFile

    // 不用 Copy 任务：clean 后注入产物在配置阶段还不存在，Copy 的输入会被解析成空集合（NO-SOURCE）。
    // 这里在 doLast（执行期）再解析路径，并且每次先清空生成目录，避免残留旧模板。
    doLast {
        if (!source.exists()) {
            throw GradleException("模板注入产物不存在: ${source.absolutePath}")
        }
        outDir.deleteRecursively()
        outDir.mkdirs()
        source.copyTo(outDir.resolve("app.apk"), overwrite = true)
        logger.lifecycle("synced template ${source.length()} bytes -> ${outDir.resolve("app.apk")}")
    }
}

val cleanupCoreTemplate by tasks.registering {
    group = "build"
    description = "Delete the temporary template app.apk from generated assets after packaging"
    doLast {
        val outDir = generatedTemplateAssets.get().asFile
        val apk = outDir.resolve("app.apk")
        if (apk.delete()) {
            logger.lifecycle("removed temporary template asset: ${apk.absolutePath}")
        }
        // 目录空了就一起删掉；下次构建会由 syncCoreTemplate 重新生成。
        outDir.delete()
    }
}

// 让 assets 合并（以及所有先于它的任务）等模板就绪；preBuild 兜底。
tasks.named("preBuild") { dependsOn(syncCoreTemplate) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }
    .configureEach { dependsOn(syncCoreTemplate) }

// 测试运行（assembleDebug）和构建 release IDE（assembleRelease）后，
// APK 已经打包完，再删除生成的临时模板 app.apk。
tasks.matching { it.name == "assembleDebug" || it.name == "assembleRelease" }
    .configureEach { finalizedBy(cleanupCoreTemplate) }

// Baseline Profile produced by :baselineprofile (run :app:generateReleaseBaselineProfile).
dependencies {
    baselineProfile(project(":baselineprofile"))
    // Receives the ART profile broadcast used during generation and lets the
    // packaged Baseline Profile be installed on Android versions before API 31.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1") {
        // This project vendors a newer Kotlin stdlib and its own androidx.annotation
        // classes in fusionapp-libs.jar. Only the Java profileinstaller classes are new.
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib")
        exclude(group = "org.jetbrains.kotlin", module = "kotlin-stdlib-common")
        exclude(group = "androidx.annotation")
        exclude(group = "androidx.concurrent", module = "concurrent-futures")
    }
}

// One startup profile is shared by debug and release builds.
baselineProfile {
    mergeIntoMain = true
}

// AGP discovers src/main/baselineProfiles by default; also register the plugin's
// merged output directory so debug builds share the same generated startup profile.
android.sourceSets.getByName("main").baselineProfiles
    .srcDir("src/main/generated/baselineProfiles")
