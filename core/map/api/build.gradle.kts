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

    // The contract's signature exposes Modifier and PaddingValues.
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation.layout)

    // Modules
    api(project(":core:common"))
}
