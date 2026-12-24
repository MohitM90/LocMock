package plugins.jacoco

import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.plugins.BasePlugin
import org.gradle.kotlin.dsl.apply
import org.gradle.testing.jacoco.plugins.JacocoPlugin

class JacocoAggregatedReportConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        apply<JacocoPlugin>()
        apply<BasePlugin>() // Brings in the lifecycle tasks: clean, assemble, check, build

        configureAggregatedJacoco()
    }
}
