package plugins.android

import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import de.mohit.locmock.applyPlugin
import de.mohit.locmock.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.getByType
import org.gradle.testing.jacoco.plugins.JacocoPlugin
import plugins.jacoco.configureAndroidJacoco
import plugins.junit.configureJUnitPlatform
import plugins.kotlin.configureKotlin

class AndroidApplicationConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugin(libs.plugins.android.application)
        apply<JacocoPlugin>()

        configureKotlin()
        configureAndroidApplication()
        configureJUnitPlatform()
        configureAndroidJacoco(extensions.getByType<ApplicationAndroidComponentsExtension>())
    }
}
