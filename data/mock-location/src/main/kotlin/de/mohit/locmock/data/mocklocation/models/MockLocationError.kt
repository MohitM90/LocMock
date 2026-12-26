package de.mohit.locmock.data.mocklocation.models

/**
 * The typed reasons why mock locations could not be published. They are returned as the failure of
 * the [Result]s of [de.mohit.locmock.data.mocklocation.repositories.MockLocationRepository].
 */
sealed class MockLocationError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /**
     * LocMock is not the selected mock location app, so the system does not accept its mock
     * locations.
     *
     * @param cause The platform exception that revealed it, if any.
     */
    class MockPermissionMissing(cause: Throwable? = null) :
        MockLocationError("LocMock is not selected as the mock location app", cause)
}
