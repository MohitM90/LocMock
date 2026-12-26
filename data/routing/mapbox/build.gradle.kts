plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.kotlinx.serialization.plugin)
}

android {
    namespace = "de.mohit.locmock.data.routing.mapbox"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
    implementation(project(":data:mapbox-token"))
    implementation(project(":data:routing:api"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // KotlinX
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    // Retrofit
    implementation(libs.retrofit)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}
