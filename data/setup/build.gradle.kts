plugins {
    alias(libs.plugins.android.lib.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.data.setup"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
}
