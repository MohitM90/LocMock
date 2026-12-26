package plugins.jacoco

import com.android.build.api.variant.AndroidComponentsExtension
import de.mohit.locmock.libs
import org.gradle.api.Project
import org.gradle.api.tasks.testing.Test
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType
import org.gradle.testing.jacoco.plugins.JacocoPluginExtension
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile


private const val KOTLIN_SRC_DIR = "src/main/kotlin"
private const val JAVA_SRC_DIR = "src/main/java"

internal val JACOCO_EXCLUSIONS = listOf(
    // Android
    "**/R.class",
    "**/R$*.class",
    "**/BuildConfig.*",
    "**/Manifest*.*",
    // Hilt / Dagger generated
    "**/Hilt_*.class",
    "**/*_HiltModules*.class",
    "**/*_Factory.class",
    "**/*_Factory$*.class",
    "**/*_MembersInjector.class",
    "**/*ComponentTreeDeps*.class",
    "**/dagger/hilt/**",
    "hilt_aggregated_deps/**",
    // Room generated
    "**/*_Impl.class",
    $$$"**/*_Impl$*.class",
    // Jetpack Compose generated
    "**/ComposableSingletons*",
    $$$"**/*$$ExternalSynthetic*",
    $$$"**/*$$Lambda*.class",
    // Jetpack Compose UI components
    "**/ui/compose/**"
)

/**
 * Configures JaCoCo code coverage for Android modules. Registers one jacocoTestReport<Variant>
 * task per variant, and configures it to run after the corresponding unit test task.
 * Excludes generated classes from the coverage metrics.
 */
internal fun Project.configureAndroidJacoco(androidComponents: AndroidComponentsExtension<*, *, *>) {
    configureJacocoPlugin()
    androidComponents.onVariants { variant ->
        val variantName = variant.name
        val cap = variantName.replaceFirstChar { it.uppercase() }
        val testTaskName = "test${cap}UnitTest"

        val reportTask = tasks.register("jacocoTestReport$cap", JacocoReport::class) {
            applyBaseConfiguration()
            sourceDirectories.setFrom(project.files(KOTLIN_SRC_DIR, JAVA_SRC_DIR))
            classDirectories.setFrom(
                project.fileTree(
                    project.layout.buildDirectory.dir(
                        "intermediates/built_in_kotlinc/$variantName/compile${cap}Kotlin/classes"
                    )
                ) { exclude(JACOCO_EXCLUSIONS) }
            )
            // The `jacoco` Gradle plugin attaches its own agent to every Test task
            // and writes exec files to build/jacoco/<taskName>.exec.
            // Do NOT also set enableUnitTestCoverage = true in the Android build type:
            // that would attach a second agent and double-count every covered line.
            executionData.setFrom(
                project.fileTree(project.layout.buildDirectory) {
                    include("jacoco/$testTaskName.exec")
                }
            )
        }

        // tasks.matching() returns a live TaskCollection: no UnknownTaskException is
        // thrown if the unit test task is not yet registered when onVariants fires.
        val unitTests = tasks.matching { it.name == testTaskName }
        reportTask.configure { dependsOn(unitTests) }
    }
}

/**
 * Configures JaCoCo code coverage for JVM modules. Configures the jacocoTestReport task to run
 * after the test task, and excludes generated classes from the coverage metrics.
 */
internal fun Project.configureJvmJacoco() {
    configureJacocoPlugin()
    tasks.named("jacocoTestReport", JacocoReport::class) {
        applyBaseConfiguration()
        dependsOn(tasks.withType<KotlinCompile>())
        dependsOn(tasks.withType<Test>())
        sourceDirectories.setFrom(project.files(KOTLIN_SRC_DIR, JAVA_SRC_DIR))
        classDirectories.setFrom(
            project.fileTree(project.layout.buildDirectory.dir("classes/kotlin/main")) {
                exclude(JACOCO_EXCLUSIONS)
            }
        )
        executionData.setFrom(
            project.fileTree(project.layout.buildDirectory) {
                include("jacoco/test.exec")
            }
        )
    }
}

/**
 * Configures JaCoCo aggregated coverage for the root project. Discovers every variant that
 * submodules expose by inspecting their registered jacocoTestReport<Variant> tasks, then
 * registers one jacocoAggregatedReport<Variant> task per variant that merges execution data,
 * sources, and class directories from all submodules into a single HTML + XML report.
 *
 * JVM-only modules (jacocoTestReport, no variant suffix) are included in every variant report.
 */
internal fun Project.configureAggregatedJacoco() {
    configureJacocoPlugin()

    gradle.projectsEvaluated {
        // Collect capitalized variant names from per-module report tasks, e.g. "Debug", "Release".
        // The JVM task is named exactly "jacocoTestReport" (empty suffix) and is handled separately.
        val variantCaps = subprojects
            .asSequence()
            .flatMap { sub -> sub.tasks.names }
            .filter { it.startsWith("jacocoTestReport") }
            .map { it.removePrefix("jacocoTestReport") }
            .filter { it.isNotEmpty() }
            .toSortedSet()

        variantCaps.forEach { cap ->
            val variantName = cap.replaceFirstChar { it.lowercase() }

            val execFiles  = project.files()
            val classDirs  = project.files()
            val sourceDirs = project.files()

            // Per-module jacocoTestReport<Variant> tasks for this variant, plus any JVM
            // jacocoTestReport tasks – all must run before the aggregated report reads their output.
            val perModuleReportTasks = subprojects.flatMap { sub ->
                sub.tasks.matching { it.name == "jacocoTestReport$cap" || it.name == "jacocoTestReport" }
            }

            subprojects.forEach { sub ->
                // Execution data
                execFiles.from(
                    sub.fileTree(sub.layout.buildDirectory) {
                        include(
                            "jacoco/test.exec",     // kotlin-jvm
                            "jacoco/test${cap}UnitTest.exec",  // android variant
                        )
                    }
                )

                // Source directories
                listOf(KOTLIN_SRC_DIR, JAVA_SRC_DIR).forEach { srcPath ->
                    val dir = sub.file(srcPath)
                    if (dir.exists()) sourceDirs.from(dir)
                }

                // Class directories – kotlin-jvm
                classDirs.from(
                    sub.fileTree(sub.layout.buildDirectory.dir("classes/kotlin/main")) {
                        exclude(JACOCO_EXCLUSIONS)
                    }
                )

                // Class directories – Android variant
                classDirs.from(
                    sub.fileTree(
                        sub.layout.buildDirectory.dir(
                            "intermediates/built_in_kotlinc/$variantName/compile${cap}Kotlin/classes"
                        )
                    ) { exclude(JACOCO_EXCLUSIONS) }
                )
            }

            tasks.register("jacocoAggregatedReport$cap", JacocoReport::class) {
                applyBaseConfiguration(
                    group = "Reporting",
                    description = "Aggregated JaCoCo coverage report for the $variantName variant."
                )
                dependsOn(perModuleReportTasks)
                executionData.setFrom(execFiles)
                sourceDirectories.setFrom(sourceDirs)
                classDirectories.setFrom(classDirs)
            }
        }
    }
}

private fun Project.configureJacocoPlugin() {
    extensions.configure<JacocoPluginExtension> {
        toolVersion = libs.versions.jacoco.get()
    }
}

private fun JacocoReport.applyBaseConfiguration(
    group: String = "Reporting",
    description: String = "JaCoCo coverage report for unit tests."
) {
    this.group = group
    this.description = description
    reports {
        xml.required.set(true)
        html.required.set(true)
    }
}
