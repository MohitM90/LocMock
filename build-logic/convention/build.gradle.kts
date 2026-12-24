plugins {
    `kotlin-dsl`
}

group = "de.mohit.locmock.buildlogic"

kotlin {
    jvmToolchain(libs.versions.java.get().toInt())
}

dependencies {
    compileOnly(libs.android.gradle.plugin)
    compileOnly(libs.kotlin.jvm.gradle.plugin)
    compileOnly(libs.gradle.license.plugin)
    compileOnly(libs.dependency.check.gradle.plugin)
    compileOnly(libs.sonarqube.gradle.plugin)
    // Exposes the generated type-safe `libs` accessors (LibrariesForLibs) to the convention plugins
    // Workaround for https://github.com/gradle/gradle/issues/15383
    compileOnly(files((libs).javaClass.superclass.protectionDomain.codeSource.location))
}

tasks {
    validatePlugins {
        enableStricterValidation = true
        failOnWarning = true
    }
}

gradlePlugin {
    plugins {
        register("androidApplication") {
            id = libs.plugins.android.app.convention.plugin.get().pluginId
            implementationClass =
                "plugins.android.AndroidApplicationConventionPlugin"
        }
        register("androidLibrary") {
            id = libs.plugins.android.lib.convention.plugin.get().pluginId
            implementationClass =
                "plugins.android.AndroidLibraryConventionPlugin"
        }
        register("kotlinJvm") {
            id = libs.plugins.kotlin.jvm.convention.plugin.get().pluginId
            implementationClass =
                "plugins.kotlin.KotlinJvmConventionPlugin"
        }
        register("jacocoAggregatedReport") {
            id = libs.plugins.jacoco.aggregated.report.convention.plugin.get().pluginId
            implementationClass =
                "plugins.jacoco.JacocoAggregatedReportConventionPlugin"
        }
        register("licenseReport") {
            id = libs.plugins.license.report.convention.plugin.get().pluginId
            implementationClass =
                "plugins.license.LicenseReportConventionPlugin"
        }
        register("dependencyCheck") {
            id = libs.plugins.dependency.check.convention.plugin.get().pluginId
            implementationClass =
                "plugins.dependencycheck.DependencyCheckConventionPlugin"
        }
        register("sonarQube") {
            id = libs.plugins.sonarqube.convention.plugin.get().pluginId
            implementationClass =
                "plugins.sonarqube.SonarQubeConventionPlugin"
        }
    }
}
