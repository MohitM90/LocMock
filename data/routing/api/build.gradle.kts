plugins {
    alias(libs.plugins.kotlin.jvm.convention.plugin)
}

dependencies {
    // Modules
    api(project(":core:common"))

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform)
}
