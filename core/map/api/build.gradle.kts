plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.core.map.api"
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))

    // Modules
    api(project(":core:common"))
}
