package plugins.license

import de.mohit.locmock.applyPlugin
import de.mohit.locmock.libs
import com.jaredsburrows.license.LicenseReportExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure

class LicenseReportConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugin(libs.plugins.gradle.license.plugin)

        extensions.configure<LicenseReportExtension> {
            generateCsvReport = false
            generateHtmlReport = true
            generateJsonReport = false
            generateTextReport = false

            copyHtmlReportToAssets = false
            useVariantSpecificAssetDirs = false

            showVersions = true
        }
    }
}
