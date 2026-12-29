plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "net.fusionapp.templatebaselineprofile"
    compileSdk = 35

    defaultConfig {
        minSdk = 28
        targetSdk = 35
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":template"
}

dependencies {
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.4.1")
}

baselineProfile {
    useConnectedDevices = true
}

// The template engine is injected into its synthetic release APK by :template.
// Make sure that injected APK is on disk before this module's test task installs it.
tasks.configureEach {
    if (name == "connectedNonMinifiedReleaseAndroidTest") {
        dependsOn(":template:injectEngineDexNonMinifiedRelease")
    }
}
