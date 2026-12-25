package de.mohit.locmock.data.setup.models

import kotlinx.coroutines.flow.Flow

/**
 * A setup step that only the installed provider app requires, for example the Mapbox access token.
 *
 * This is the extension point through which a provider app contributes its setup: it binds its
 * requirements into a Hilt multibound `Set<SetupRequirement>`. A provider app without its own
 * setup contributes nothing, and the set is empty.
 */
interface SetupRequirement {

    /** A stable identifier that names the requirement, for example in logs and ADB results. */
    val id: String

    /**
     * Observes whether the requirement is satisfied.
     *
     * @return A flow that emits the current state and emits again whenever it changes.
     */
    fun observeSatisfied(): Flow<Boolean>
}
