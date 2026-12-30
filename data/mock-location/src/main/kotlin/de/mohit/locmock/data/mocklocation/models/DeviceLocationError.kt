package de.mohit.locmock.data.mocklocation.models

/**
 * The typed reasons why the device's current location could not be determined. They are returned
 * as the failure of the [Result] of
 * [de.mohit.locmock.data.mocklocation.repositories.DeviceLocationRepository.currentLocation].
 */
sealed class DeviceLocationError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /**
     * LocMock is not allowed to read the location.
     *
     * @param cause The platform exception that revealed it.
     */
    class PermissionMissing(cause: Throwable? = null) :
        DeviceLocationError("The location permission is not granted", cause)

    /**
     * No location is available, for example because location is turned off or no fix arrived in time.
     *
     * @param cause The underlying error, if any.
     */
    class Unavailable(cause: Throwable? = null) : DeviceLocationError("No current location is available", cause)
}
