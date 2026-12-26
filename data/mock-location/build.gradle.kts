plugins {
    alias(libs.plugins.android.lib.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.data.mocklocation"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
}
