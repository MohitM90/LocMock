plugins {
    alias(libs.plugins.android.lib.convention.plugin)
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
    implementation(project(":core:common"))
    api(project(":data:routing:api"))

    // Room
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
}
