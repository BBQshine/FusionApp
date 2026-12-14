import java.util.Properties

plugins {
    id("com.android.application")
}

android {
    namespace = "net.fusionapp"
    compileSdk = 35

    defaultConfig {
        applicationId = "net.fusionapp"
        minSdk = 23
        targetSdk = 28
        versionCode = 27
        versionName = "2.0.0-beta8.7.2"
        multiDexEnabled = true
        ndk {
            abiFilters += "arm64-v8a"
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
    // 否则 duplicate class。sora-editor 需要的新版本类已从 jar 中剥离，见 tools/strip_jar_sora.py。
    implementation(files("libs/fusionapp-libs.jar"))
    // sora-editor：保留 AAR 形式，才能合并它的 res 并生成 io.github.rosemoe.sora.R
    implementation(files("libs/editor-0.24.4.aar"))
    implementation(files("libs/kotlin-stdlib-2.2.21.jar"))
    implementation(files("libs/collection-1.5.0.jar"))
}

// ---------------------------------------------------------------------------
// 打包模板：先构建 :template 的 release 包，再把它复制成 assets/app.apk。
// 这样每次构建 IDE 都会带上最新的 FusionCore 模板（WelcomeActivity/FusionActivity 等）。
// ---------------------------------------------------------------------------
val templateReleaseApk = rootProject.layout.projectDirectory
    .dir("template/build/outputs/apk/release")
    .file("template-release.apk")

val syncCoreTemplate by tasks.registering(Copy::class) {
    group = "build"
    description = "Build :template release and copy it to app/src/main/assets/app.apk"
    dependsOn(":template:assembleRelease")
    from(templateReleaseApk)
    into(layout.projectDirectory.dir("src/main/assets"))
    rename { "app.apk" }
    // 模板 APK 可能在不同构建里被重新签名（字节不同、内容等价），这里始终执行一次拷贝，
    // 保证 assets/app.apk 与 :template 的产物逐字节一致；内容没变时下游 mergeAssets 仍是 UP-TO-DATE。
    outputs.upToDateWhen { false }
}

// 让 assets 合并（以及所有先于它的任务）等模板就绪；preBuild 兜底。
tasks.named("preBuild") { dependsOn(syncCoreTemplate) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }
    .configureEach { dependsOn(syncCoreTemplate) }
