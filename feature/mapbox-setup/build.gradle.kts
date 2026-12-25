plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.feature.mapboxsetup"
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
    implementation(project(":data:mapbox-token"))

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)
}
