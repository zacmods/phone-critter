import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.critter.prototype"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.critter.prototype"
        minSdk = 29          // Android 10
        targetSdk = 35
        versionCode = 47
        versionName = "0.30.2"
    }

    // On GitHub, the build is handed Zac's Android Studio debug key (CRITTER_DEBUG_KEYSTORE, from the
    // repository secret), so its APKs install over the ones Android Studio put on the phone. On his PC
    // it isn't set, and Android Studio signs with that same key as always.
    System.getenv("CRITTER_DEBUG_KEYSTORE")?.takeIf { it.isNotBlank() }?.let { path ->
        signingConfigs.getByName("debug") {
            storeFile = file(path)
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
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

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }
}

// Kotlin 2.3 replaced the old "kotlinOptions { }" block with this one.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // The brain's engine: Google's LiteRT-LM runs small AI models on the phone itself.
    // Pinned, not "latest", so a surprise update can't break the build.
    implementation("com.google.ai.edge.litertlm:litertlm-android:0.19.1")
}
