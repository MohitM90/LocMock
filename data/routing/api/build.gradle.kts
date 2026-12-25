plugins {
    alias(libs.plugins.kotlin.jvm.convention.plugin)
}

dependencies {
    // Modules
    api(project(":core:common"))
}
