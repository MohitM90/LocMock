plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.ksp.plugin)
    alias(libs.plugins.androidx.room.plugin)
}

android {
    namespace = "de.mohit.locmock.data.simulations"

    buildFeatures {
        compose = false
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // Modules
    api(project(":core:common"))
    api(project(":data:routing:api"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // KotlinX Coroutines
    implementation(libs.kotlinx.coroutines.core)

    // Room
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}