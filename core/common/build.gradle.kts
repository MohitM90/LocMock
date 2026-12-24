plugins {
    alias(libs.plugins.kotlin.jvm.convention.plugin)
    alias(libs.plugins.ksp.plugin)
}

dependencies {
    // Hilt
    implementation(libs.hilt.core)
    ksp(libs.hilt.compiler)

    // KotlinX Coroutines
    implementation(libs.kotlinx.coroutines.core)

    // KotlinX Serialization
    implementation(libs.kotlinx.serialization.json)

    // Retrofit
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.retrofit.converter.scalars)
    implementation(libs.okhttp3.logging.interceptor)

    // Unit Tests
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.mockk)
    testRuntimeOnly(libs.junit.platform)
}