// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    // Gradle plugins
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.androidx.room.plugin) apply false
    alias(libs.plugins.kotlin.jvm.plugin) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlinx.serialization.plugin) apply false
    alias(libs.plugins.ksp.plugin) apply false
    alias(libs.plugins.hilt.android.plugin) apply false
    alias(libs.plugins.gradle.license.plugin) apply false
    alias(libs.plugins.dependency.check.plugin) apply false
    alias(libs.plugins.sonarqube.plugin) apply false
    // Convention plugins
    alias(libs.plugins.android.app.convention.plugin) apply false
    alias(libs.plugins.android.lib.convention.plugin) apply false
    alias(libs.plugins.kotlin.jvm.convention.plugin) apply false
    alias(libs.plugins.license.report.convention.plugin) apply false
    alias(libs.plugins.dependency.check.convention.plugin)  // OWASP vulnerability scan (dependencyCheckAggregate)
    alias(libs.plugins.jacoco.aggregated.report.convention.plugin)  // aggregated coverage
    alias(libs.plugins.sonarqube.convention.plugin)  // SonarQube Cloud analysis (sonar)
}