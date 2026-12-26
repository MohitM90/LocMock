package plugins.sonarqube

import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.sonarqube.gradle.SonarExtension
import plugins.android.readVersionName
import plugins.jacoco.JACOCO_EXCLUSIONS
import java.io.File

private const val SONAR_ANDROID_VARIANT = "sonar.androidVariant"
private const val SONAR_SOURCES = "sonar.sources"
private const val SONAR_ORGANIZATION = "sonar.organization"

// build-logic is an included build, not a subproject, so the scanner plugin doesn't pick it up.
// Only checked-in files are listed, so build-logic/**/build (e.g. generated accessors) stays excluded.
private val BUILD_LOGIC_SOURCES = listOf(
    "build-logic/settings.gradle.kts",
    "build-logic/convention/build.gradle.kts",
    "build-logic/convention/src/main/kotlin",
)

/**
 * Configures the root project's analysis against SonarQube: connection, project metadata, and the
 * `build-logic` sources, which are analyzed but excluded from coverage.
 *
 * Connection and project are read from Gradle properties, defined in the root `gradle.properties`
 * and overridable via `-P`:
 * - `sonar.host.url`: optional. If unset, the scanner uses SonarQube Cloud. Set it to switch to
 *   SonarQube Server.
 * - `sonar.organization`: required for SonarQube Cloud only, SonarQube Server has no organizations.
 * - `sonar.projectKey`: required.
 * - `sonar.androidVariant`: required. The Android variant analyzed in every module, e.g. `release`.
 *
 * `sonar.projectVersion` is the app's version name (see [readVersionName]).
 *
 * The scanner waits for the quality gate result, so `sonar` fails if the quality gate fails.
 */
internal fun Project.configureSonarQube() {
    val hostUrl = optionalGradleProperty("sonar.host.url")
    val organization = if (hostUrl == null) {
        requireGradleProperty(SONAR_ORGANIZATION)
    } else {
        optionalGradleProperty(SONAR_ORGANIZATION)
    }
    val projectKey = requireGradleProperty("sonar.projectKey")
    val androidVariant = requireGradleProperty(SONAR_ANDROID_VARIANT)

    extensions.configure<SonarExtension> {
        properties {
            hostUrl?.let { property("sonar.host.url", it) }
            organization?.let { property(SONAR_ORGANIZATION, it) }
            property("sonar.projectKey", projectKey)
            property("sonar.projectName", rootProject.name)
            property("sonar.projectVersion", readVersionName())
            property("sonar.sourceEncoding", "UTF-8")
            // Without this, the scanner only uploads the analysis and `sonar` succeeds even if the
            // quality gate fails.
            property("sonar.qualitygate.wait", true)
            // build-logic is mostly build configuration, which every build exercises anyway.
            property("sonar.coverage.exclusions", "build-logic/**")
            // Appends to the root sources computed by the plugin (build scripts, .github).
            val buildLogicSources = BUILD_LOGIC_SOURCES.map(rootProject::file).filter { it.exists() }
            val existingSources = when (val value = properties[SONAR_SOURCES]) {
                null -> emptyList()
                is Iterable<*> -> value.filterNotNull()
                else -> value.toString().split(',').filter(String::isNotBlank)
            }
            property(SONAR_SOURCES, existingSources + buildLogicSources)
        }
    }
    configureSonarVariant(androidVariant)
    configureSonarCoverage(androidVariant)
    configureSonarTaskDependencies(androidVariant)
}

/**
 * Sets the analyzed Android variant in every module. The variant is a per-module setting, so
 * setting it only on the root would leave the submodules at the plugin's default (`debug`): they
 * would analyze the debug sources and look for lint-results-debug.xml.
 *
 * @param variantName Name of the analyzed variant, from [SONAR_ANDROID_VARIANT].
 */
private fun Project.configureSonarVariant(variantName: String) {
    allprojects {
        extensions.configure<SonarExtension> {
            setAndroidVariant(variantName)
        }
    }
}

/**
 * Points every submodule to the aggregated JaCoCo report. Each module only imports coverage for
 * its own sources, and the plugin sets per-module defaults that override inherited values.
 * The root is skipped: none of its sources (build scripts, build-logic) are covered.
 *
 * Sources that JaCoCo excludes are excluded here as well. Otherwise SonarQube counts them as
 * uncovered, and its coverage would differ from the JaCoCo report.
 */
private fun Project.configureSonarCoverage(variantName: String) {
    val coverageReport = aggregatedCoverageReport(variantName)
    subprojects {
        extensions.configure<SonarExtension> {
            properties {
                property("sonar.coverage.jacoco.xmlReportPaths", coverageReport.absolutePath)
                property("sonar.coverage.exclusions", JACOCO_EXCLUSIONS)
            }
        }
    }
}

/**
 * Makes `sonar` generate the reports it imports first: the aggregated coverage report and the
 * Android Lint reports (`lint<Variant>` writes build/reports/lint-results-<variant>.xml).
 */
private fun Project.configureSonarTaskDependencies(variantName: String) {
    val coverageTaskName = coverageTaskName(variantName)
    val lintTaskName = "lint${variantName.capitalized()}"
    // The aggregated report task is registered in projectsEvaluated, so it is matched lazily.
    tasks.named("sonar").configure {
        dependsOn(tasks.matching { it.name == coverageTaskName })
        dependsOn(subprojects.map { sub -> sub.tasks.matching { it.name == lintTaskName } })
    }
}

private fun Project.aggregatedCoverageReport(variantName: String): File {
    val taskName = coverageTaskName(variantName)
    return layout.buildDirectory.file("reports/jacoco/$taskName/$taskName.xml").get().asFile
}

private fun coverageTaskName(variantName: String): String = "jacocoAggregatedReport${variantName.capitalized()}"

private fun String.capitalized(): String = replaceFirstChar { it.uppercase() }

private fun Project.optionalGradleProperty(name: String): String? =
    providers.gradleProperty(name).orNull?.trim()?.takeIf(String::isNotEmpty)

private fun Project.requireGradleProperty(name: String): String =
    optionalGradleProperty(name)
        ?: throw GradleException("Gradle property '$name' is missing. Define it in the root gradle.properties or pass -P$name=<value>.")
