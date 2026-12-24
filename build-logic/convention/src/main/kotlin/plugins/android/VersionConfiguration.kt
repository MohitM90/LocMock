package plugins.android

import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import java.util.Properties

private const val VERSION_PROPERTIES_FILE = "version.properties"
private const val MAX_MINOR_PATCH = 99
private const val SHORT_HASH_LENGTH = 7
private const val DEV_SUFFIX = "dev"

// Environment variables provided by GitHub Actions
private const val ENV_COMMIT_HASH = "GITHUB_SHA"
private const val ENV_PR_SOURCE_BRANCH = "GITHUB_HEAD_REF"
private const val ENV_BRANCH_NAME = "GITHUB_REF_NAME"
private val RELEASE_BRANCHES = setOf("main", "master")

/**
 * Reads `major`, `minor` and `patch` from `version.properties` in the root project and sets
 * `versionCode` to `major * 10000 + minor * 100 + patch` and `versionName` to [readVersionName].
 */
internal fun Project.configureAppVersion() {
    val (major, minor, patch) = readBaseVersion()
    val name = readVersionName()

    extensions.configure<ApplicationExtension> {
        defaultConfig {
            versionCode = major * 10_000 + minor * 100 + patch
            versionName = name
        }
    }
}

/**
 * Returns the version name, which depends on the optional build metadata (see [readBuildMetadata]):
 * - `main`/`master` branch (production builds):  `major.minor.patch`
 * - any other branch with commit hash (e.g. CI): `major.minor.patch-shortHash`
 * - otherwise (local builds):                    `major.minor.patch-dev`
 */
internal fun Project.readVersionName(): String {
    val baseVersion = readBaseVersion().toString()
    val metadata = readBuildMetadata()
    val commitHash = metadata.commitHash

    return when {
        metadata.branch in RELEASE_BRANCHES -> baseVersion
        commitHash != null -> "$baseVersion-${commitHash.take(SHORT_HASH_LENGTH)}"
        else -> "$baseVersion-$DEV_SUFFIX"
    }
}

internal data class BaseVersion(val major: Int, val minor: Int, val patch: Int) {
    override fun toString() = "$major.$minor.$patch"
}

/** Reads `major`, `minor` and `patch` from `version.properties` in the root project. */
internal fun Project.readBaseVersion(): BaseVersion {
    val file = rootProject.layout.projectDirectory.file(VERSION_PROPERTIES_FILE)
    // Read via the providers API so the file is tracked as a configuration cache input.
    val content = providers.fileContents(file).asText.orNull
        ?: throw GradleException(
            "$VERSION_PROPERTIES_FILE not found in the project root. Create it with:\n\n" +
                "  major=1\n  minor=0\n  patch=0\n"
        )
    val properties = Properties().apply { load(content.reader()) }

    return BaseVersion(
        major = properties.readVersionPart("major"),
        minor = properties.readVersionPart("minor", MAX_MINOR_PATCH),
        patch = properties.readVersionPart("patch", MAX_MINOR_PATCH),
    )
}

private class BuildMetadata(val branch: String?, val commitHash: String?)

/**
 * Reads the optional build metadata. Gradle properties (`-PcommitHash`, `-Pbranch`)
 * take precedence over the environment variables provided by GitHub Actions. In local builds
 * none of them are set.
 */
private fun Project.readBuildMetadata(): BuildMetadata {
    fun read(property: String, vararg envVars: String): String? =
        (sequenceOf(providers.gradleProperty(property)) + envVars.map {
            providers.environmentVariable(
                it
            )
        }).firstNotNullOfOrNull { it.orNull?.trim()?.takeIf(String::isNotEmpty) }

    val commitHash = read("commitHash", ENV_COMMIT_HASH)?.also { value ->
        if (!value.matches(Regex("[0-9a-fA-F]+"))) {
            throw GradleException("Commit hash must be hexadecimal, but was '$value'.")
        }
    }?.lowercase()
    // android.ENV_PR_SOURCE_BRANCH holds the source branch for pull requests, android.ENV_BRANCH_NAME otherwise.
    val branch = read("branch", ENV_PR_SOURCE_BRANCH, ENV_BRANCH_NAME)

    return BuildMetadata(branch, commitHash)
}

private fun Properties.readVersionPart(key: String, max: Int = Int.MAX_VALUE / 10_000): Int {
    val value = getProperty(key)?.trim()
        ?: throw GradleException("'$key' is missing in $VERSION_PROPERTIES_FILE.")
    val number = value.toIntOrNull()
        ?: throw GradleException("'$key' in $VERSION_PROPERTIES_FILE must be an integer, but was '$value'.")
    if (number !in 0..max) {
        throw GradleException("'$key' in $VERSION_PROPERTIES_FILE must be between 0 and $max, but was $number.")
    }
    return number
}
