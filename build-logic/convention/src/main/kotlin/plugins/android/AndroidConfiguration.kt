package plugins.android

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.CommonExtension
import com.android.build.api.variant.ApplicationAndroidComponentsExtension
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import java.util.Properties


private const val COMPILE_SDK = 37
private const val COMPILE_SDK_MINOR = 2

private const val TARGET_SDK = 37

private const val MIN_SDK = 28

private val RELEASE_SIGNING_TASKS = setOf(
    "validateSigningRelease",
    "packageRelease",
    "assembleRelease",
    "packageReleaseBundle",
    "signReleaseBundle",
    "bundleRelease",
)

internal fun Project.configureAndroidApplication() {
    configureAndroid()

    extensions.configure<ApplicationExtension> {
        defaultConfig {
            targetSdk {
                version = release(TARGET_SDK)
            }
        }

        val keystoreProperties = loadKeystoreProperties()
        val keystoreFilePath = keystoreProperties.getProperty("storeFile")
        val keystoreFile = keystoreFilePath?.let { rootProject.file(keystoreFilePath) }

        signingConfigs {
            create("release") {
                if (keystoreFile == null || !keystoreFile.exists()) {
                    failReleaseBuilds()
                    return@create
                }

                storeFile = keystoreFile
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }

        buildTypes {
            release {
                signingConfig = signingConfigs.getByName("release")
                optimization {
                    enable = true // Enables code and resource optimizations.
                }
            }
        }
    }

    configureAppVersion()

    extensions.configure<ApplicationAndroidComponentsExtension> {
        onVariants { variant ->
            variant.outputs.forEach { output ->
                output.outputFileName.set(
                    output.versionName.map { versionName ->
                        val name = rootProject.name.replaceFirstChar { it.uppercase() }
                        // Each map provider has its own application module, e.g. LocMock-Mapbox-release-1.0.0.apk.
                        val app = project.name.replaceFirstChar { it.uppercase() }
                        "$name-$app-${variant.name}-$versionName.apk"
                    }
                )
            }
        }
    }
}

internal fun Project.configureAndroidLibrary() {
    configureAndroid()
}

private fun Project.configureAndroid() {
    extensions.configure<CommonExtension> {
        compileSdk {
            version = release(COMPILE_SDK) {
                minorApiLevel = COMPILE_SDK_MINOR
            }
        }

        defaultConfig.apply {
            minSdk = MIN_SDK
            testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }

        testOptions.apply {
            execution = "ANDROIDX_TEST_ORCHESTRATOR"
            animationsDisabled = true
        }

        buildFeatures.apply {
            compose = true
            buildConfig = true
        }
    }
}

private fun Project.loadKeystoreProperties(): Properties {
    val properties = Properties()
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    if (!keystorePropertiesFile.exists()) {
        return properties
    }
    return properties.apply { load(keystorePropertiesFile.inputStream()) }
}

/**
 * Makes the tasks that produce a signed APK or App Bundle fail if no keystore is configured.
 * Only these final tasks are guarded, so release unit tests, lint and reports still work without
 * a keystore (they depend on intermediate tasks like `packageReleaseResources`).
 */
private fun Project.failReleaseBuilds() {
    tasks.matching { it.name in RELEASE_SIGNING_TASKS }.configureEach {
        doFirst {
            showKeystoreMissingError()
        }
    }
}

private fun showKeystoreMissingError() {
    error(
        "Keystore file not found. " +
            "Release signing is not configured. " +
            "Create a keystore.properties file in the project root with:\n\n" +
            "  storeFile=release.jks\n" +
            "  storePassword=<password>\n" +
            "  keyAlias=<alias>\n" +
            "  keyPassword=<password>\n\n" +
            "and place the .jks file in the project root folder."
    )
}