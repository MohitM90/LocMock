package plugins.sonarqube

import de.mohit.locmock.applyPlugin
import de.mohit.locmock.libs
import org.gradle.api.Plugin
import org.gradle.api.Project

/**
 * Applies the SonarQube scanner plugin and configures it against SonarQube Cloud. Intended for
 * the root project, where `sonar` analyzes all modules.
 *
 * The authentication token is read by the scanner from the `SONAR_TOKEN` environment variable.
 *
 * Usage: `./gradlew sonar`. Unit tests, the aggregated coverage report and Android Lint run
 * automatically before the analysis.
 */
class SonarQubeConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) = with(target) {
        applyPlugin(libs.plugins.sonarqube.plugin)

        configureSonarQube()
    }
}