plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.hilt.android.plugin)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp.plugin)
}

android {
    namespace = "de.mohit.locmock.app.shell"
    buildFeatures {
        compose = true
    }
}

dependencies {
    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material3.adaptive)
    implementation(libs.androidx.compose.material3.adaptive.navigation.suite)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Modules
    implementation(project(":core:common"))
    implementation(project(":core:framework"))
    implementation(project(":core:ui"))
    implementation(project(":core:simulation"))
    implementation(project(":core:map:api"))
    implementation(project(":data:routing:api"))
    implementation(project(":data:settings"))
    implementation(project(":data:setup"))
    implementation(project(":data:simulations"))
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:simulations"))
    implementation(project(":feature:editor"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:remote-control"))

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.android.compiler)

    // Compose Extensions
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // KotlinX
    implementation(libs.kotlinx.coroutines.core)

    // Navigation 3
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    // Splash screen
    implementation(libs.androidx.core.splashscreen)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}
