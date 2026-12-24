package plugins.kotlin

import de.mohit.locmock.applyPlugin
import de.mohit.locmock.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.testing.jacoco.plugins.JacocoPlugin
import plugins.jacoco.configureJvmJacoco
import plugins.junit.configureJUnitPlatform

class KotlinJvmConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugin(libs.plugins.kotlin.jvm.plugin)
        apply<JacocoPlugin>()

        configureKotlin()
        configureJUnitPlatform()
        configureJvmJacoco()
    }
}
