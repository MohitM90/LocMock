package de.mohit.locmock

import org.gradle.accessors.dm.LibrariesForLibs
import org.gradle.api.Project
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.the
import org.gradle.plugin.use.PluginDependency

/**
 * Type-safe `libs` accessors of the version catalog. The generated [LibrariesForLibs] class is
 * made available at compile time via `compileOnly(files(...))` in build-logic's build script.
 */
internal val Project.libs: LibrariesForLibs
    get() = the<LibrariesForLibs>()

/** Applies a plugin declared in the `[plugins]` section of the version catalog. */
internal fun Project.applyPlugin(plugin: Provider<PluginDependency>) {
    pluginManager.apply(plugin.get().pluginId)
}
