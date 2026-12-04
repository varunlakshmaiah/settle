import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "dev.oneos.launcher"
    compileSdk = 37

    defaultConfig {
        applicationId = "dev.oneos.launcher"
        minSdk = 28
        targetSdk = 37
        versionCode = 21
        versionName = "0.14.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release key lives outside the repo. Without its properties file, release builds are unsigned.
    val releaseKey = File(System.getProperty("user.home"), ".android/settle-release.properties")
    if (releaseKey.exists()) {
        val p = Properties()
        releaseKey.inputStream().use { p.load(it) }
        signingConfigs.create("release") {
            storeFile = file(p.getProperty("storeFile"))
            storePassword = p.getProperty("storePassword")
            keyAlias = p.getProperty("keyAlias")
            keyPassword = p.getProperty("keyPassword")
        }
        buildTypes.getByName("release").signingConfig = signingConfigs.getByName("release")
    }

    // Unused code and resources are left out of a release, which makes it a fraction of the size and quicker to start.
    buildTypes.getByName("release") {
        isMinifyEnabled = true
        isShrinkResources = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
    }

    buildFeatures {
        compose = true
    }

    // Lets a unit test build an `App`, which holds two of Android's classes. They do nothing in a test.
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

// Nothing here may need network access at run time (REQUIREMENTS.md section 6, rule 1).
dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.0")

    testImplementation("junit:junit:4.13.2")

    // N-12. Never `connectedAndroidTest`: it runs on every phone attached. See docs/ARCHITECTURE.md.
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    // N-5: Android's accessibility checks, in tests only.
    androidTestImplementation("androidx.compose.ui:ui-test-junit4-accessibility")
    // What Compose asks for is too old for API 37.
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")
    androidTestImplementation("androidx.test:runner:1.7.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
