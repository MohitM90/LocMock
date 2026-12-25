package de.mohit.locmock.data.setup.models

/**
 * A device-level prerequisite that every provider app requires, in the order in which the common
 * onboarding presents them.
 */
enum class CommonPrerequisite {

    /** The precise location permission; approximate location alone is not sufficient. */
    PRECISE_LOCATION,

    /** The notification permission; only required on Android versions with a runtime permission. */
    NOTIFICATIONS,

    /** LocMock is selected as the mock location app, in the developer options or through ADB. */
    MOCK_LOCATION_APP,
}
