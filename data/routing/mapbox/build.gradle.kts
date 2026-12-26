plugins {
    alias(libs.plugins.android.lib.convention.plugin)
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
}
