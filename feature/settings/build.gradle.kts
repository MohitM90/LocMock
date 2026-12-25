plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.feature.settings"
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))

    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:ui"))
    implementation(project(":data:settings"))

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)
}
