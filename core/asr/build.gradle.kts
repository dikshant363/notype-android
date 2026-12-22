import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "so.notype.android.core.asr"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig { minSdk = libs.versions.minSdk.get().toInt() }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    api(project(":core:common"))
    api(project(":core:audio"))
    api(libs.kotlinx.coroutines.core)
    // Prebuilt sherpa-onnx v2.0.4 AAR fetched & SHA-256 verified by GitHub Actions CI (kept out of Git).
    implementation(group = "", name = "sherpa-onnx-2.0.4", ext = "aar")
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
