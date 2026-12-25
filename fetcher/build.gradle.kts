import org.jetbrains.kotlin.gradle.dsl.JvmTarget

// The Critter Fetcher helper: a separate, optional app with internet access that fetches weather
// and headlines for Critter. It's separate so that Critter itself never has internet access.
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.critter.fetcher"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.critter.fetcher"
        minSdk = 29
        targetSdk = 35
        versionCode = 1
        versionName = "0.11"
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

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}
