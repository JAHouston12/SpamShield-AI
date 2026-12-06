// Top-level build file. Versions are chosen to work with Android Studio Bumblebee (2021.1.1):
// Android Gradle Plugin 7.1.x, Gradle 7.4, Kotlin 1.6.10 and Jetpack Compose 1.1.1.
plugins {
    id("com.android.application") version "7.3.0" apply false
    id("org.jetbrains.kotlin.android") version "1.6.10" apply false
}

// This repo lives in OneDrive, whose sync client can lock files in build/ and break Gradle
// ("Unable to delete directory"). Pass -Pspamshield.buildRoot=<folder outside OneDrive> (or put it in
// ~/.gradle/gradle.properties) to keep build output elsewhere. Without the property nothing changes.
(findProperty("spamshield.buildRoot") as String?)?.let { root ->
    allprojects {
        layout.buildDirectory.set(file("$root/${project.name}"))
    }
}
