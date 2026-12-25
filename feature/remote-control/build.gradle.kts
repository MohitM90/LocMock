plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.feature.remotecontrol"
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
    implementation(project(":core:simulation"))
    implementation(project(":data:settings"))
    implementation(project(":data:simulations"))

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)

    // Lifecycle
    implementation(libs.androidx.lifecycle.service)
}
