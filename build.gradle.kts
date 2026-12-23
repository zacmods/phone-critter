// Top-level build file. Each module's own settings live in app/build.gradle.kts.
//
// 0.6 upgraded these on purpose: the brain's engine (LiteRT-LM) needs Kotlin 2.3 or newer,
// and Kotlin 2.3 needs Android Gradle Plugin 8.13.2 or newer. Keep declining upgrade prompts.
plugins {
    id("com.android.application") version "8.13.2" apply false
    id("org.jetbrains.kotlin.android") version "2.3.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.3.21" apply false
}
