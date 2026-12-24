plugins {
    alias(libs.plugins.android.app.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.license.report.convention.plugin)
}

android {
    namespace = "de.mohit.locmock"
    defaultConfig {
        applicationId = "de.mohit.locmock"
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:framework"))
    implementation(project(":core:ui"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // Compose Extensions
    implementation(libs.androidx.activity.compose)
}