plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.core.map.mapbox"
}

dependencies {
    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:map:api"))

    // Mapbox
    implementation(libs.mapbox.maps.android)
    implementation(libs.mapbox.maps.compose)
}
