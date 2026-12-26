plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.ksp.plugin)
}

android {
    namespace = "de.mohit.locmock.core.map.mapbox"
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation.layout)

    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:map:api"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // Mapbox
    implementation(libs.mapbox.maps.android)
    implementation(libs.mapbox.maps.compose)
}
