plugins {
    alias(libs.plugins.android.lib.convention.plugin)
}

android {
    namespace = "de.mohit.locmock.core.simulation"

    buildFeatures {
        compose = false
    }
}

dependencies {
    // Modules
    implementation(project(":core:common"))
    api(project(":data:simulations"))
    implementation(project(":data:mock-location"))
    implementation(project(":data:routing:api"))
}
