plugins {
    alias(libs.plugins.android.lib.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.core.framework"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}