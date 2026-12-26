package de.mohit.locmock.data.setup.models

/**
 * The combined setup state of the common prerequisites and the provider app's requirements.
 *
 * @property missingCommonPrerequisites The common prerequisites that are not met, in onboarding
 * order; the first one is the step to show next.
 * @property missingProviderRequirements The IDs of the provider requirements that are not
 * satisfied, in the order the provider app contributed them.
 * @property developerOptionsEnabled Whether the developer options are enabled on the device. They
 * are needed to select the mock location app in the system settings, but not when the mock
 * location app was set through ADB, so they are not a prerequisite of their own.
 */
data class SetupState(
    val missingCommonPrerequisites: List<CommonPrerequisite>,
    val missingProviderRequirements: List<String>,
    val developerOptionsEnabled: Boolean,
) {

    /** Whether every common prerequisite is met. */
    val isCommonSetupComplete: Boolean
        get() = missingCommonPrerequisites.isEmpty()

    /** Whether every provider requirement is satisfied; `true` for a provider app without any. */
    val isProviderSetupComplete: Boolean
        get() = missingProviderRequirements.isEmpty()

    /** Whether the setup is complete, so the app and its background components may operate. */
    val isComplete: Boolean
        get() = isCommonSetupComplete && isProviderSetupComplete
}
