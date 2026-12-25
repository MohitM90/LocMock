plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.ksp.plugin)
}

android {
    namespace = "de.mohit.locmock.data.mocklocation"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    api(project(":core:common"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // KotlinX Coroutines
    implementation(libs.kotlinx.coroutines.core)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}
