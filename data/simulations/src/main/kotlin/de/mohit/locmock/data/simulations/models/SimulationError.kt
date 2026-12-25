package de.mohit.locmock.data.simulations.models

/**
 * The typed reasons why a change to the saved simulations was rejected. They are returned as the
 * failure of the [Result]s of [de.mohit.locmock.data.simulations.repositories.SimulationRepository].
 */
sealed class SimulationError(message: String) : Exception(message) {

    /** The name is missing or consists only of whitespace. */
    class BlankName : SimulationError("The name must not be blank")

    /**
     * Another saved simulation already uses the name, ignoring letter case and leading or trailing
     * whitespace.
     *
     * @property name The rejected name.
     */
    class DuplicateName(val name: String) : SimulationError("A simulation named \"$name\" already exists")

    /**
     * No saved simulation has the ID.
     *
     * @property id The ID that was not found.
     */
    class NotFound(val id: Long) : SimulationError("No simulation with ID $id exists")
}
