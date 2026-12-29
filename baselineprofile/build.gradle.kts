plugins {
    id("com.android.test")
    id("androidx.baselineprofile")
}

android {
    namespace = "net.fusionapp.baselineprofile"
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

    targetProjectPath = ":app"
}

dependencies {
    implementation("androidx.test.ext:junit:1.3.0")
    implementation("androidx.test.uiautomator:uiautomator:2.3.0")
    implementation("androidx.benchmark:benchmark-macro-junit4:1.4.1")
}

// The physical test device runs Android 15 (API 35), which can capture ART
// profiles without root. Generation is explicit and never runs during normal builds.
baselineProfile {
    useConnectedDevices = true
}
