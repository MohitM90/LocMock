plugins {
    alias(libs.plugins.android.app.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.license.report.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.app.mapbox"
    defaultConfig {
        applicationId = "de.mohit.locmock.mapbox"
    }
}

dependencies {
    // Modules
    implementation(project(":app:shell"))
    implementation(project(":core:common"))

    // Mapbox modules
    implementation(project(":feature:mapbox-setup"))
    implementation(project(":core:map:mapbox"))
    implementation(project(":data:routing:mapbox"))
    implementation(project(":data:mapbox-token"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)
}
