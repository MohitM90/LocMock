plugins {
    alias(libs.plugins.android.lib.convention.plugin)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "de.mohit.locmock.core.map.api"
}

dependencies {
    // Modules
    api(project(":core:common"))
}
