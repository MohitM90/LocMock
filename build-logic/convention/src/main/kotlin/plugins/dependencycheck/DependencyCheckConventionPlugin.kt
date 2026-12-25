package plugins.dependencycheck

import de.mohit.locmock.applyPlugin
import de.mohit.locmock.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.owasp.dependencycheck.gradle.extension.DependencyCheckExtension

/**
 * Applies the OWASP dependency-check plugin. Intended for the root project, where
 * `dependencyCheckAggregate` scans the dependencies of all modules.
 *
 * Suppressions can be placed in `config/dependency-check/suppressions.xml`.
 *
 * Usage: `./gradlew dependencyCheckAggregate --no-parallel`. `--no-parallel` is required because the
 * aggregate task resolves configurations of other projects, which Gradle 9 rejects in parallel mode
 * (https://github.com/dependency-check/dependency-check-gradle/issues/462).
 */
class DependencyCheckConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugin(libs.plugins.dependency.check.plugin)

        val suppressionFile = rootProject.file("config/dependency-check/suppressions.xml")

        extensions.configure<DependencyCheckExtension> {
            failBuildOnCVSS.set(7.0f)
            format.set("HTML")
            if (suppressionFile.exists()) {
                suppressionFiles.add(suppressionFile.absolutePath)
            }
            // Only scan what ends up in the shipped artifacts
            skipConfigurations.set(listOf(
                "androidLintTool",
                "debugLintChecksClasspath",
                "releaseLintChecksClasspath",
                "debugCompileClasspath",
                "releaseCompileClasspath",
                "kotlinAbiValidationCompatClasspath",
                "kotlinBuildToolsApiClasspath",
                "kotlinCompilerClasspath",
                "kotlinCompilerPluginClasspath",
                "kotlinKlibCommonizerClasspath",
                "hiltAnnotationProcessorDebug",
                "hiltAnnotationProcessorRelease",
                "composeMappingProducerClasspath",
                "kspKotlinProcessorClasspath",
                "kspDebugKotlinProcessorClasspath",
                "kspReleaseKotlinProcessorClasspath",
                "kspPluginClasspath",
                "kspPluginClasspathNonEmbeddable",
                "_agp_internal_debug_kspClasspath",
                "_agp_internal_release_kspClasspath",
                "unified-test-platform-gradle-work-action"
            ))

            analyzers.apply {
                ossIndex {
                    enabled.set(false)
                }
            }
            nvd {
                datafeedUrl.set("https://dependency-check.github.io/DependencyCheck_Builder/nvd_cache/nvdcve-{0}.json.gz")
            }
        }
    }
}
