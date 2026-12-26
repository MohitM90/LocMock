plugins {
    alias(libs.plugins.android.app.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.license.report.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.app.mapbox"
    defaultConfig {
        applicationId = "de.mohit.locmock.mapbox"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)

    // Modules
    implementation(project(":app:shell"))
    implementation(project(":core:common"))
    implementation(project(":core:map:api"))
    implementation(project(":data:routing:api"))
    implementation(project(":data:setup"))
    implementation(project(":feature:settings"))

    // Mapbox modules
    implementation(project(":feature:mapbox-setup"))
    implementation(project(":core:map:mapbox"))
    implementation(project(":data:routing:mapbox"))
    implementation(project(":data:mapbox-token"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // KotlinX
    implementation(libs.kotlinx.coroutines.core)

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}
